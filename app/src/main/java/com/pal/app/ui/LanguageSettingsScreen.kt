package com.pal.app.ui

import com.pal.app.AppStrings
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.pal.app.R
import com.pal.app.tr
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
    AppLanguage("Swahili", "Kiswahili", "sw")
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
    // An empty tag means "follow the phone language".
    val selectedTag = AppCompatDelegate.getApplicationLocales().get(0)?.language ?: ""
    val options = listOf(AppLanguage("", tr(R.string.system_default), "")) + appLanguages

    var saving by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(LanguageBlack)
            .verticalScroll(rememberScrollState())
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
                    contentDescription = tr(R.string.back_en),
                    tint = Color.White
                )
            }

            Spacer(Modifier.width(8.dp))

            Text(
                tr(R.string.language),
                color = Color.White,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        }

        Text(
            tr(R.string.choose_language_title),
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
            options.forEachIndexed { index, language ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = !saving) {
                            if (selectedTag != language.tag) {
                                AppCompatDelegate.setApplicationLocales(
                                    if (language.tag.isEmpty()) LocaleListCompat.getEmptyLocaleList()
                                    else LocaleListCompat.forLanguageTags(language.tag)
                                )

                                scope.launch {
                                    saving = true
                                    try {
                                        val result = ProfileRepository.updateLanguage(
                                            language.tag.ifEmpty { AppStrings.language }
                                        )

                                        if (!result.success) {
                                            Toast.makeText(
                                                context,
                                                result.message.ifBlank {
                                                    tr(R.string.err_sync)
                                                },
                                                Toast.LENGTH_LONG
                                            ).show()
                                        }
                                    } catch (_: Exception) {
                                        Toast.makeText(
                                            context,
                                            tr(R.string.err_sync_local),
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
                        if (language.name.isNotEmpty()) Text(
                            language.name,
                            color = LanguageMuted,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    if (selectedTag == language.tag) {
                        Icon(
                            Icons.Default.Check,
                            contentDescription = tr(R.string.selected),
                            tint = LanguageBlue
                        )
                    }
                }

                if (index != options.lastIndex) {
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
