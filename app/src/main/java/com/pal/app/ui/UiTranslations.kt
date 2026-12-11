package com.pal.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.pal.app.data.UiTranslationRepository

@Composable
fun rememberUiTranslations(vararg sourceTexts: String): List<String> {
    val context = LocalContext.current

    val languageTag = remember {
        context.getSharedPreferences(
            "pal_language_settings",
            android.content.Context.MODE_PRIVATE
        ).getString("language_tag", "en") ?: "en"
    }

    val originalTexts = sourceTexts.toList()

    var translatedTexts by remember(languageTag, originalTexts) {
        mutableStateOf(originalTexts)
    }

    LaunchedEffect(languageTag, originalTexts) {
        translatedTexts = UiTranslationRepository.translate(
            context = context,
            texts = originalTexts,
            targetLanguage = languageTag
        )
    }

    return translatedTexts
}
