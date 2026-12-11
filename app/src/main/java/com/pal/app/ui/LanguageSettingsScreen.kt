package com.pal.app.ui

import android.widget.Toast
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import androidx.core.os.LocaleListCompat
import com.pal.app.data.ProfileRepository
import kotlinx.coroutines.launch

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
    val scope = rememberCoroutineScope()
    val preferences = remember {
        context.getSharedPreferences("pal_language_settings", android.content.Context.MODE_PRIVATE)
    }

    var selectedTag by remember {
        mutableStateOf(
            AppCompatDelegate.getApplicationLocales()
                .get(0)?.language
                ?: preferences.getString("language_tag", "en")
                ?: "en"
        )
    }

    var saving by remember { mutableStateOf(false) }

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
                    contentDescription = "Back",
                    tint = Color.White
                )
            }

            Spacer(Modifier.width(8.dp))

            Text(
                "Language",
                color = Color.White,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        }

        Text(
            "Choose your language",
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
                        .clickable(enabled = !saving) {
                            if (selectedTag != language.tag) {
                                selectedTag = language.tag

                                preferences.edit()
                                    .putString("language_tag", language.tag)
                                    .apply()

                                AppCompatDelegate.setApplicationLocales(
                                    LocaleListCompat.forLanguageTags(language.tag)
                                )

                                scope.launch {
                                    saving = true
                                    try {
                                        val result = ProfileRepository.updateLanguage(language.tag)

                                        if (!result.success) {
                                            Toast.makeText(
                                                context,
                                                result.message.ifBlank {
                                                    "Unable to synchronize language with server."
                                                },
                                                Toast.LENGTH_LONG
                                            ).show()
                                        }
                                    } catch (_: Exception) {
                                        Toast.makeText(
                                            context,
                                            "Language saved locally. Server synchronization failed.",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    } finally {
                                        saving = false
                                    }
                                }
                            }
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

        if (saving) {
            CircularProgressIndicator(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(top = 18.dp),
                color = LanguageBlue
            )
        }
    }
}
