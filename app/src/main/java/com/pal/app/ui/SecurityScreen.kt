package com.pal.app.ui

import com.pal.app.R
import com.pal.app.tr
import android.content.Context
import android.content.ClipData
import android.content.ClipboardManager
import android.widget.Toast
import androidx.compose.foundation.clickable
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.pal.app.data.SecurityRepository
import kotlinx.coroutines.launch

private val SecurityBlue = Color(0xFF087BFF)
private val SecurityBlack = Color(0xFF000000)
private val SecurityCard = Color(0xFF0D1015)
private val SecurityMuted = Color(0xFF8C929D)

@Composable
fun SecurityScreen(onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current

    var enabled by remember { mutableStateOf<Boolean?>(null) }
    var loading by remember { mutableStateOf(true) }
    var processing by remember { mutableStateOf(false) }

    var password by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }

    var qrCode by remember { mutableStateOf("") }
    var manualKey by remember { mutableStateOf("") }
    var recoveryCodes by remember { mutableStateOf<List<String>>(emptyList()) }

    val recoveryCodesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            try {
                val json = org.json.JSONObject()
                    .put("app", "Pal")
                    .put("type", "2FA recovery codes")
                    .put("codes", org.json.JSONArray(recoveryCodes))
                    .toString(2)

                context.contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use {
                    it.write(json)
                } ?: throw Exception(tr(R.string.err_write_file))

                Toast.makeText(context, tr(R.string.json_saved), Toast.LENGTH_LONG).show()
            } catch (e: Exception) {
                Toast.makeText(
                    context,
                    tr(R.string.err_save_detail, e.message),
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    var error by remember { mutableStateOf("")}
    var message by remember { mutableStateOf("") }

    BackHandler(onBack = onBack)

    LaunchedEffect(Unit) {
        try {
            val result = SecurityRepository.getStatus()
            if (result.success) {
                enabled = result.twoFactorEnabled
            } else {
                error = result.message.ifBlank {
                    tr(R.string.err_security_check)
                }
            }
        } catch (e: Exception) {
            error = e.message ?: tr(R.string.err_connection)
        }
        loading = false
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SecurityBlack)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.Default.ArrowBack,
                    contentDescription = tr(R.string.back),
                    tint = Color.White
                )
            }
            Text(
                tr(R.string.two_factor_title),
                color = Color.White,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleLarge
            )
        }

        if (loading) {
            Box(
                Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = SecurityBlue)
            }
        } else {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (enabled == true) {
                    Text(
                        tr(R.string.protection_on),
                        color = SecurityBlue,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        tr(R.string.uses_2fa),
                        color = Color.White
                    )

                    SecurityField(
                        label = tr(R.string.current_password),
                        value = password,
                        onValueChange = { password = it },
                        password = true
                    )

                    SecurityField(
                        label = tr(R.string.app_or_recovery_code),
                        value = code,
                        onValueChange = { code = it }
                    )

                    Button(
                        onClick = {
                            if (password.isBlank() || code.isBlank()) {
                                error = tr(R.string.err_password_code)
                                return@Button
                            }

                            scope.launch {
                                processing = true
                                error = ""
                                message = ""
                                try {
                                    val result = SecurityRepository.disable(
                                        password,
                                        code
                                    )
                                    if (result.success) {
                                        enabled = false
                                        password = ""
                                        code = ""
                                        message = tr(R.string.tfa_disabled)
                                    } else {
                                        error = result.message
                                    }
                                } catch (e: Exception) {
                                    error = e.message ?: tr(R.string.err_disable)
                                }
                                processing = false
                            }
                        },
                        enabled = !processing,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SecurityBlue
                        ),
                        shape = RoundedCornerShape(13.dp)
                    ) {
                        Text(tr(R.string.disable_2fa))
                    }
                } else if (!qrCode.isNullOrBlank()) {
                    Text(
                        tr(R.string.setup_app),
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleLarge
                    )

                    Text(
                        tr(R.string.scan_qr),
                        color = SecurityMuted
                    )

                    val qrBitmap = remember(qrCode) {
                        try {
                            val encoded = qrCode.substringAfter(
                                ",",
                                qrCode
                            )
                            val bytes = Base64.decode(
                                encoded,
                                Base64.DEFAULT
                            )
                            BitmapFactory.decodeByteArray(
                                bytes,
                                0,
                                bytes.size
                            )
                        } catch (_: Exception) {
                            null
                        }
                    }

                    if (qrBitmap != null) {
                        Image(
                            bitmap = qrBitmap.asImageBitmap(),
                            contentDescription = tr(R.string.qr_desc),
                            modifier = Modifier
                                .size(220.dp)
                                .align(Alignment.CenterHorizontally)
                                .background(Color.White)
                                .padding(8.dp)
                        )
                    } else {
                        Text(
                            tr(R.string.qr_failed),
                            color = Color(0xFFFF6B6B)
                        )
                    }

                    Text(
                        tr(R.string.manual_key),
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = manualKey,
                        color = SecurityBlue,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                                clipboard.setPrimaryClip(
                                    android.content.ClipData.newPlainText("Pal 2FA", manualKey)
                                )
                                Toast.makeText(context, tr(R.string.key_copied), Toast.LENGTH_SHORT).show()
                            }
                    )

                    Text(
                        tr(R.string.enter_six),
                        color = SecurityMuted
                    )

                    SecurityField(
                        label = tr(R.string.six_digit),
                        value = code,
                        onValueChange = {
                            code = it.filter(Char::isDigit).take(6)
                        }
                    )

                    Button(
                        onClick = {
                            if (!code.matches(Regex("\\d{6}"))) {
                                error = tr(R.string.err_six)
                                return@Button
                            }

                            scope.launch {
                                processing = true
                                error = ""
                                try {
                                    val result = SecurityRepository.confirm(code)
                                    if (result.success) {
                                        enabled = true
                                        qrCode = ""
                                        manualKey = ""
                                        code = ""
                                        recoveryCodes = result.recoveryCodes
                                        message = result.message
                                            .ifBlank { tr(R.string.tfa_enabled) }
                                    } else {
                                        error = result.message
                                    }
                                } catch (e: Exception) {
                                    error = e.message ?: tr(R.string.err_code)
                                }
                                processing = false
                            }
                        },
                        enabled = !processing,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SecurityBlue
                        ),
                        shape = RoundedCornerShape(13.dp)
                    ) {
                        Text(tr(R.string.confirm_activation))
                    }
                } else if (enabled == false) {
                    Text(
                        tr(R.string.extra_protection),
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleLarge
                    )

                    Text(
                        tr(R.string.enable_hint),
                        color = SecurityMuted
                    )

                    SecurityField(
                        label = tr(R.string.current_password),
                        value = password,
                        onValueChange = { password = it },
                        password = true
                    )

                    Button(
                        onClick = {
                            if (password.isBlank()) {
                                error = tr(R.string.err_current_password)
                                return@Button
                            }

                            scope.launch {
                                processing = true
                                error = ""
                                message = ""
                                try {
                                    val result = SecurityRepository.setup(password)
                                    if (result.success) {
                                        qrCode = result.qrCode.orEmpty()
                                        manualKey = result.manualEntryKey.orEmpty()
                                        password = ""

                                        if (qrCode.isBlank() || manualKey.isBlank()) {
                                            error = tr(R.string.err_no_setup)
                                            qrCode = ""
                                        }
                                    } else {
                                        error = result.message
                                    }
                                } catch (e: Exception) {
                                    error = e.message ?: tr(R.string.err_prepare)
                                }
                                processing = false
                            }
                        },
                        enabled = !processing,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SecurityBlue
                        ),
                        shape = RoundedCornerShape(13.dp)
                    ) {
                        Text(tr(R.string.enable_2fa))
                    }
                }

                if (recoveryCodes.isNotEmpty()) {
                    HorizontalDivider(color = SecurityMuted)

                    Text(
                        tr(R.string.recovery_codes),
                        color = SecurityBlue,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        tr(R.string.recovery_warning),
                        color = Color.White
                    )

                    recoveryCodes.forEach { recoveryCode ->
                        Text(
                            recoveryCode,
                            color = Color.White,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    SecurityCard,
                                    RoundedCornerShape(8.dp)
                                )
                                .padding(12.dp)
                        )
                    }

                    Button(
                        onClick = {
                            val clipboard = context.getSystemService(
                                Context.CLIPBOARD_SERVICE
                            ) as ClipboardManager

                            clipboard.setPrimaryClip(
                                ClipData.newPlainText(
                                    "Pal recovery codes",
                                    recoveryCodes.joinToString("\\n")
                                )
                            )

                            Toast.makeText(
                                context,
                                tr(R.string.codes_copied),
                                Toast.LENGTH_SHORT
                            ).show()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SecurityBlue
                        )
                    ) {
                        Text(tr(R.string.copy_codes))
                    }

                    OutlinedButton(
                        onClick = {
                            recoveryCodesLauncher.launch("Pal-recovery-codes.json")
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            tr(R.string.download_json),
                            color = Color.White
                        )
                    }
                }

                if (error.isNotBlank()) {
                    Text(error, color = Color(0xFFFF6B6B))
                }

                if (message.isNotBlank()) {
                    Text(message, color = SecurityBlue)
                }

                if (processing) {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                        color = SecurityBlue
                    )
                }
            }
        }
    }
}

@Composable
private fun SecurityField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    password: Boolean = false
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        visualTransformation = if (password) {
            PasswordVisualTransformation()
        } else {
            androidx.compose.ui.text.input.VisualTransformation.None
        },
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = SecurityBlue,
            unfocusedBorderColor = Color(0xFF303640),
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White,
            focusedContainerColor = SecurityCard,
            unfocusedContainerColor = SecurityCard,
            focusedLabelColor = SecurityBlue,
            unfocusedLabelColor = SecurityMuted,
            cursorColor = SecurityBlue
        )
    )
}
