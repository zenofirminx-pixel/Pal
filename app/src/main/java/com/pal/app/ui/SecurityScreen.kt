package com.pal.app.ui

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
    val labels = rememberUiTranslations(
        labels[0],
        labels[1],
        labels[2],
        labels[3],
        labels[4],
        labels[5],
        labels[6],
        labels[7],
        labels[8],
        labels[9],
        labels[10],
        labels[11],
        labels[12],
        labels[13],
        labels[14],
        labels[15],
        labels[16],
        labels[17],
        labels[18],
        labels[19],
        labels[20],
        labels[21],
        labels[22],
        labels[23],
        labels[24],
        labels[25],
        labels[26],
        labels[27],
        labels[28],
        labels[29],
        labels[30]
    )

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
                } ?: throw Exception("Impossible d'écrire le fichier.")

                Toast.makeText(context, labels[4], Toast.LENGTH_LONG).show()
            } catch (e: Exception) {
                Toast.makeText(
                    context,
                    "Erreur d'enregistrement : ${e.message}",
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
                    labels[2]
                }
            }
        } catch (e: Exception) {
            error = e.message ?: labels[3]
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
                    contentDescription = labels[0],
                    tint = Color.White
                )
            }
            Text(
                labels[1],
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
                        labels[5],
                        color = SecurityBlue,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        labels[6],
                        color = Color.White
                    )

                    SecurityField(
                        label = labels[7],
                        value = password,
                        onValueChange = { password = it },
                        password = true
                    )

                    SecurityField(
                        label = labels[8],
                        value = code,
                        onValueChange = { code = it }
                    )

                    Button(
                        onClick = {
                            if (password.isBlank() || code.isBlank()) {
                                error = labels[9]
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
                                        message = labels[10]
                                    } else {
                                        error = result.message
                                    }
                                } catch (e: Exception) {
                                    error = e.message ?: labels[11]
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
                        Text(labels[12])
                    }
                } else if (!qrCode.isNullOrBlank()) {
                    Text(
                        labels[13],
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleLarge
                    )

                    Text(
                        labels[14],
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
                            contentDescription = labels[15],
                            modifier = Modifier
                                .size(220.dp)
                                .align(Alignment.CenterHorizontally)
                                .background(Color.White)
                                .padding(8.dp)
                        )
                    } else {
                        Text(
                            labels[16],
                            color = Color(0xFFFF6B6B)
                        )
                    }

                    Text(
                        labels[17],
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
                                Toast.makeText(context, labels[18], Toast.LENGTH_SHORT).show()
                            }
                    )

                    Text(
                        labels[19],
                        color = SecurityMuted
                    )

                    SecurityField(
                        label = labels[20],
                        value = code,
                        onValueChange = {
                            code = it.filter(Char::isDigit).take(6)
                        }
                    )

                    Button(
                        onClick = {
                            if (!code.matches(Regex("\\d{6}"))) {
                                error = labels[21]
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
                                            .ifBlank { labels[22] }
                                    } else {
                                        error = result.message
                                    }
                                } catch (e: Exception) {
                                    error = e.message ?: labels[23]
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
                        Text(labels[24])
                    }
                } else if (enabled == false) {
                    Text(
                        labels[25],
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleLarge
                    )

                    Text(
                        labels[26],
                        color = SecurityMuted
                    )

                    SecurityField(
                        label = labels[7],
                        value = password,
                        onValueChange = { password = it },
                        password = true
                    )

                    Button(
                        onClick = {
                            if (password.isBlank()) {
                                error = labels[27]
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
                                            error = "Le serveur n'a pas fourni les informations de configuration."
                                            qrCode = ""
                                        }
                                    } else {
                                        error = result.message
                                    }
                                } catch (e: Exception) {
                                    error = e.message ?: "Impossible de préparer la 2FA."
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
                        Text("Activer la 2FA")
                    }
                }

                if (recoveryCodes.isNotEmpty()) {
                    HorizontalDivider(color = SecurityMuted)

                    Text(
                        "Codes de récupération",
                        color = SecurityBlue,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        "Conserve ces codes dans un endroit sûr. Chacun ne peut être utilisé qu'une seule fois. Ils ne seront plus affichés après avoir quitté cet écran.",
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
                                labels[28],
                                Toast.LENGTH_SHORT
                            ).show()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SecurityBlue
                        )
                    ) {
                        Text(labels[29])
                    }

                    OutlinedButton(
                        onClick = {
                            recoveryCodesLauncher.launch("Pal-recovery-codes.json")
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            labels[30],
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
