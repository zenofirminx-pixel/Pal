package com.pal.app.data

import android.util.Base64
import com.pal.app.network.ApiClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class AiAttachment(
    val name: String,
    val mimeType: String,
    val type: String,
    val bytes: ByteArray
)

object AssistantRepository {

    suspend fun sendMessage(
        message: String,
        language: String,
        attachment: AiAttachment? = null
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

        val response = ApiClient.post("/api/assistant/chat", body)

        val data = response.optJSONObject("data")
            ?: response.optJSONObject("result")
            ?: response

        if (!response.optBoolean("success")) {
            throw IllegalStateException(
                response.optString(
                    "message",
                    "Impossible de contacter Pal AI."
                )
            )
        }

        val reply = data.optString("reply")
            .ifBlank { response.optString("reply") }

        if (reply.isBlank()) {
            throw IllegalStateException(
                "Le serveur n'a retourné aucune réponse."
            )
        }

        reply
    }

    suspend fun getHistory(): List<Pair<String, String>> =
        withContext(Dispatchers.IO) {
            val response = ApiClient.get("/api/assistant/history")

            if (!response.optBoolean("success")) {
                throw IllegalStateException(
                    response.optString(
                        "message",
                        "Impossible de récupérer les conversations."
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
                        add(role to content)
                    }
                }
            }
        }
}
