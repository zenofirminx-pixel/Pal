package com.pal.app

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.pal.app.data.AuthRepository
import com.pal.app.data.ProfileRepository
import com.pal.app.network.SessionManager
import com.pal.app.ui.LoginScreen
import com.pal.app.ui.LoginInformationScreen
import com.pal.app.ui.PalHomeScreen
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        SessionManager.initialize(applicationContext)

        if (AppCompatDelegate.getApplicationLocales().isEmpty) {
            AppCompatDelegate.setApplicationLocales(
                LocaleListCompat.forLanguageTags("en")
            )
        }

        setContent {
            PalTheme {
                PalApp()
            }
        }
    }
}

@Composable
private fun PalApp() {
    var checkingSession by remember { mutableStateOf(true) }
    var authenticated by remember { mutableStateOf(false) }
    var showLoginInfo by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    val languagePreferences = remember {
        context.getSharedPreferences(
            "pal_language_settings",
            android.content.Context.MODE_PRIVATE
        )
    }

    LaunchedEffect(Unit) {
        if (SessionManager.hasSession()) {
            try {
                val result = AuthRepository.currentUser()
                authenticated = result.success && result.user != null

                if (authenticated) {
                    try {
                        val profileResult = ProfileRepository.getProfile()
                        val serverLanguage = profileResult.profile
                            ?.optString("language")
                            ?.takeIf { it.matches(Regex("^[a-zA-Z]{2,3}(-[a-zA-Z0-9]{2,8})*$")) }

                        if (profileResult.success && serverLanguage != null) {
                            languagePreferences.edit()
                                .putString("language_tag", serverLanguage)
                                .apply()

                            AppCompatDelegate.setApplicationLocales(
                                LocaleListCompat.forLanguageTags(serverLanguage)
                            )
                        }
                    } catch (_: Exception) {
                        val cachedLanguage = languagePreferences
                            .getString("language_tag", "en") ?: "en"

                        AppCompatDelegate.setApplicationLocales(
                            LocaleListCompat.forLanguageTags(cachedLanguage)
                        )
                    }
                } else {
                    SessionManager.clear()
                }
            } catch (_: Exception) {
                authenticated = false
                SessionManager.clear()
            }
        }

        checkingSession = false
    }

    when {
        checkingSession -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.pal_logo),
                        contentDescription = "Logo Pal",
                        modifier = Modifier.size(190.dp)
                    )
                    CircularProgressIndicator(color = Color(0xFF087BFF))
                }
            }
        }

        authenticated -> {
            PalHomeScreen(
                onLogout = {
                    scope.launch {
                        val result = AuthRepository.logout()
                        if (result.success) {
                            authenticated = false
                        } else {
                            Toast.makeText(
                                context,
                                result.message,
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                }
            )
        }

        !authenticated && showLoginInfo -> {
            LoginInformationScreen(
                onBack = { showLoginInfo = false }
            )
        }

        else -> {
            LoginScreen(
                onAuthenticated = {
                    authenticated = true
                    scope.launch {
                        try {
                            val profileResult = ProfileRepository.getProfile()
                            val serverLanguage = profileResult.profile
                                ?.optString("language")
                                ?.takeIf { it.matches(Regex("^[a-zA-Z]{2,3}(-[a-zA-Z0-9]{2,8})*$")) }

                            if (profileResult.success && serverLanguage != null) {
                                languagePreferences.edit()
                                    .putString("language_tag", serverLanguage)
                                    .apply()

                                AppCompatDelegate.setApplicationLocales(
                                    LocaleListCompat.forLanguageTags(serverLanguage)
                                )
                            }
                        } catch (_: Exception) {
                            // Keep the locally saved language if the server is unavailable.
                        }
                    }
                },
                onLearnMore = {
                    showLoginInfo = true
                }
            )
        }
    }
}

@Composable
private fun PalTheme(content: @Composable () -> Unit) {
    val colors = darkColorScheme(
        primary = Color(0xFF087BFF),
        background = Color(0xFF000000),
        surface = Color(0xFF101319),
        onBackground = Color.White,
        onSurface = Color.White
    )

    MaterialTheme(
        colorScheme = colors,
        content = content
    )
}
