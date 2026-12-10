package com.pal.app.ui

import com.pal.app.R

import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat

private data class AppLanguage(
    val name: String,
    val nativeName: String,
    val tag: String
)

private val appLanguages = listOf(
    AppLanguage("English", "English", "en"),
    AppLanguage("French", "Français", "fr"),
    AppLanguage("Spanish", "Español", "es"),
    AppLanguage("Portuguese", "Português", "pt"),
    AppLanguage("Arabic", "العربية", "ar"),
    AppLanguage("Chinese", "中文", "zh"),
    AppLanguage("German", "Deutsch", "de"),
    AppLanguage("Swahili", "Kiswahili", "sw"),
    AppLanguage("Japanese", "日本語", "ja"),
    AppLanguage("Russian", "Русский", "ru")
)

private val LanguageBlue = Color(0xFF087BFF)
private val LanguageBlack = Color(0xFF000000)
private val LanguageCard = Color(0xFF0D1015)
private val LanguageMuted = Color(0xFF8C929D)

@Composable
fun LanguageSettingsScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val languagePrefs = remember {
        context.getSharedPreferences("pal_language_settings", android.content.Context.MODE_PRIVATE)
    }
    var selectedTag by remember {
        mutableStateOf(
            languagePrefs.getString("language_tag", null)
                ?: AppCompatDelegate.getApplicationLocales().get(0)?.language
                ?: "en"
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(LanguageBlack)
            .padding(horizontal = 20.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.Default.ArrowBack,
                    contentDescription = stringResource(R.string.back),
                    tint = Color.White
                )
            }

            Spacer(Modifier.width(8.dp))

            Text(
                stringResource(R.string.language_title),
                color = Color.White,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        }

        Text(
            stringResource(R.string.choose_your_language),
            color = LanguageMuted,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 4.dp, bottom = 12.dp)
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(LanguageCard, RoundedCornerShape(18.dp))
                .padding(horizontal = 16.dp)
        ) {
            appLanguages.forEachIndexed { index, language ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            selectedTag = language.tag
                            languagePrefs.edit().putString("language_tag", language.tag).apply()
                            AppCompatDelegate.setApplicationLocales(
                                LocaleListCompat.forLanguageTags(language.tag)
                            )
                        }
                        .padding(vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            language.nativeName,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            language.name,
                            color = LanguageMuted,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    if (selectedTag == language.tag) {
                        Icon(
                            Icons.Default.Check,
                            contentDescription = "Selected",
                            tint = LanguageBlue
                        )
                    }
                }

                if (index != appLanguages.lastIndex) {
                    HorizontalDivider(color = Color(0xFF20242B))
                }
            }
        }
    }
}
