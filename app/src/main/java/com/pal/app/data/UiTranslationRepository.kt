package com.pal.app.data

import android.content.Context
import com.pal.app.network.ApiClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.security.MessageDigest

object UiTranslationRepository {

    private const val PREFS = "pal_ui_translation_cache"

    suspend fun translate(
        context: Context,
        texts: List<String>,
        targetLanguage: String
    ): List<String> = withContext(Dispatchers.IO) {

        if (targetLanguage == "en" || texts.isEmpty()) {
            return@withContext texts
        }

        val prefs = context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)

        val results = texts.toMutableList()

        texts.forEachIndexed { index, source ->
            val key = cacheKey(targetLanguage, source)
            val cached = prefs.getString(key, null)

            if (!cached.isNullOrBlank()) {
                results[index] = cached
                return@forEachIndexed
            }

            try {
                val response = ApiClient.post(
                    "/api/translation/translate",
                    JSONObject()
                        .put("text", source)
                        .put("targetLanguage", targetLanguage)
                )

                if (!response.optBoolean("success", true) ||
                    response.optInt("httpStatus", 200) !in 200..299
                ) {
                    return@forEachIndexed
                }

                val translated = response.optString("translatedText").trim()

                if (translated.isNotBlank()) {
                    results[index] = translated
                    prefs.edit()
                        .putString(key, translated)
                        .apply()
                }
            } catch (_: Exception) {
                // En cas d'erreur, conserver le libellé original.
            }
        }

        results
    }

    private fun cacheKey(language: String, text: String): String {
        val bytes = MessageDigest.getInstance("SHA-256")
            .digest(text.toByteArray(Charsets.UTF_8))

        val hash = bytes.joinToString("") { "%02x".format(it) }
        return "${language}_$hash"
    }
}
