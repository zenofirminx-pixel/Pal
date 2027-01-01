package com.pal.app.data

import com.pal.app.R
import com.pal.app.tr
import android.util.Base64
import com.pal.app.network.ApiClient
import com.pal.app.network.ApiConfig
import com.pal.app.network.SessionManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class AiAttachment(
    val name: String,
    val mimeType: String,
    val type: String,
    val bytes: ByteArray,
    val url: String? = null
)

object AssistantRepository {

    suspend fun sendMessage(
        message: String,
        language: String,
        attachment: AiAttachment? = null,
        onPartial: (String) -> Unit = {}
    ): String = withContext(Dispatchers.IO) {

        val body = JSONObject()
            .put("message", message)
            .put("history", JSONArray())
            .put("language", language)

        attachment?.let {
            body.put(
                "attachment",
                JSONObject()
                    .put("name", it.name)
                    .put("mimeType", it.mimeType)
                    .put("type", it.type)
                    .put(
                        "data",
                        Base64.encodeToString(it.bytes, Base64.NO_WRAP)
                    )
            )
        }

        val partial = StringBuilder()
        var finalReply: String? = null

        val response = ApiClient.postStream("/api/assistant/chat", body) { event ->
            // Arrête la lecture si l'écran a été quitté.
            coroutineContext.ensureActive()

            if (event.has("error")) {
                throw IllegalStateException(event.optString("error"))
            }

            val delta = event.optString("delta")
            if (delta.isNotEmpty()) {
                partial.append(delta)
                onPartial(partial.toString())
            }

            if (event.optBoolean("done")) {
                finalReply = event.optString("reply")
                    .ifBlank { partial.toString() }
            }
        }

        if (response == null) {
            // Flux terminé sans "done" : la réponse est incomplète.
            return@withContext finalReply?.takeIf { it.isNotBlank() }
                ?: throw IllegalStateException(tr(R.string.err_no_reply))
        }

        val data = response.optJSONObject("data")
            ?: response.optJSONObject("result")
            ?: response

        if (!response.optBoolean("success")) {
            throw IllegalStateException(
                response.optString(
                    "message",
                    tr(R.string.err_ai)
                )
            )
        }

        val reply = data.optString("reply")
            .ifBlank { response.optString("reply") }

        if (reply.isBlank()) {
            throw IllegalStateException(
                tr(R.string.err_no_reply)
            )
        }

        reply
    }

    suspend fun download(url: String): ByteArray = withContext(Dispatchers.IO) {
        // Les adresses relatives sont résolues par rapport au serveur de Pal.
        val base = java.net.URI(ApiConfig.BASE_URL)
        val target = base.resolve(url)
        val connection = target.toURL().openConnection()
        connection.connectTimeout = 15000
        connection.readTimeout = 30000
        // La session n'est envoyée qu'au serveur de Pal, jamais à un hébergeur externe.
        if (target.scheme == base.scheme && target.authority == base.authority) {
            SessionManager.getCookies(base).forEach { (name, values) ->
                if (values.isNotEmpty()) {
                    connection.setRequestProperty(name, values.joinToString("; "))
                }
            }
        }
        // Une redirection vers un autre hôte ne doit pas emporter la session.
        val http = connection as? java.net.HttpURLConnection
        http?.instanceFollowRedirects = false
        if (http != null && http.responseCode in 300..399) {
            val location = http.getHeaderField("Location")
                ?: throw java.io.IOException("Redirection sans adresse")
            return@withContext target.resolve(location).toURL().openStream().use { it.readBytes() }
        }
        connection.getInputStream().use { it.readBytes() }
    }

    suspend fun getHistory(): List<Triple<String, String, AiAttachment?>> =
        withContext(Dispatchers.IO) {
            val response = ApiClient.get("/api/assistant/history")

            if (!response.optBoolean("success")) {
                throw IllegalStateException(
                    response.optString(
                        "message",
                        tr(R.string.err_get_history)
                    )
                )
            }

            val data = response.optJSONObject("data")
                ?: response.optJSONObject("result")
                ?: response

            val messages = data.optJSONArray("messages") ?: JSONArray()

            buildList {
                for (index in 0 until messages.length()) {
                    val item = messages.optJSONObject(index) ?: continue
                    val role = item.optString("role")
                    val content = item.optString("content")

                    if (
                        (role == "user" || role == "assistant") &&
                        content.isNotBlank()
                    ) {
                        val file = item.optJSONObject("attachment")?.let {
                            AiAttachment(
                                it.optString("name"), it.optString("mimeType"), it.optString("type"),
                                ByteArray(0), it.optString("url").ifBlank { null }
                            )
                        }
                        add(Triple(role, content, file))
                    }
                }
            }
        }
}
