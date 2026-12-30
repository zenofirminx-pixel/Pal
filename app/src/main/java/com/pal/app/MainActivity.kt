package com.pal.app

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.background
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.core.view.WindowCompat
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
import com.pal.app.network.SessionManager
import com.pal.app.ui.LoginScreen
import com.pal.app.ui.LoginInformationScreen
import com.pal.app.ui.PalHomeScreen
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        AppStrings.context = this
        SessionManager.initialize(applicationContext)
        WindowCompat.setDecorFitsSystemWindows(window, false)

        setContent {
            PalTheme {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Color.Black)
                        .safeDrawingPadding()
                ) {
                    PalApp()
                }
            }
        }
    }

    override fun onDestroy() {
        if (AppStrings.context === this) AppStrings.context = null
        super.onDestroy()
    }
}

@Composable
private fun PalApp() {
    var checkingSession by rememberSaveable { mutableStateOf(true) }
    var authenticated by rememberSaveable { mutableStateOf(false) }
    var showLoginInfo by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        if (!checkingSession) return@LaunchedEffect
        if (SessionManager.hasSession()) {
            try {
                val result = AuthRepository.currentUser()
                if (result.success && result.user != null) {
                    authenticated = true
                } else if (result.httpStatus == 401 || result.httpStatus == 403) {
                    SessionManager.clear()
                } else {
                    authenticated = true
                }
            } catch (_: Exception) {
                // Offline or server unavailable: keep the saved session.
                authenticated = true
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
                onAuthenticated = { authenticated = true },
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
