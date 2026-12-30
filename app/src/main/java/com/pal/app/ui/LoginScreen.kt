package com.pal.app.ui

import com.pal.app.R
import com.pal.app.tr
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.pal.app.data.AuthRepository
import kotlinx.coroutines.launch

private val PalBlue = Color(0xFF087BFF)

@Composable
fun LoginScreen(
    onAuthenticated: () -> Unit,
    onLearnMore: () -> Unit
) {
    var registering by remember { mutableStateOf(false) }
    var twoFactor by remember { mutableStateOf(false) }
    var accountVerification by remember { mutableStateOf(false) }

    var firstName by remember { mutableStateOf("") }
    var lastName by remember { mutableStateOf("") }
    var birthDate by remember { mutableStateOf("") }
    var gender by remember { mutableStateOf("prefer_not_say") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var verificationPassword by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var showVerificationPassword by remember { mutableStateOf(false) }

    var message by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "P",
            color = PalBlue,
            style = MaterialTheme.typography.displayLarge,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(12.dp))

        Text(
            text = when {
                accountVerification -> tr(R.string.verify_account)
                twoFactor -> tr(R.string.security_check)
                registering -> tr(R.string.join_pal)
                else -> tr(R.string.signin_pal)
            },
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )

        Spacer(Modifier.height(24.dp))

        if (accountVerification) {
            Text(
                text = tr(R.string.finish_signup),
                color = Color.LightGray,
                style = MaterialTheme.typography.bodyMedium
            )

            Spacer(Modifier.height(20.dp))

            OutlinedTextField(
                value = verificationPassword,
                onValueChange = { verificationPassword = it },
                label = { Text(tr(R.string.confirm_password)) },
                visualTransformation = if (showVerificationPassword) {
                    androidx.compose.ui.text.input.VisualTransformation.None
                } else {
                    PasswordVisualTransformation()
                },
                trailingIcon = {
                    IconButton(onClick = {
                        showVerificationPassword = !showVerificationPassword
                    }) {
                        Icon(
                            imageVector = if (showVerificationPassword) Icons.Filled.VisibilityOff
                            else Icons.Filled.Visibility,
                            contentDescription = if (showVerificationPassword) tr(R.string.hide_password)
                            else tr(R.string.show_password),
                            tint = PalBlue
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
        } else {
            if (registering && !twoFactor) {
                OutlinedTextField(
                    value = firstName,
                    onValueChange = { firstName = it },
                    label = { Text(tr(R.string.first_name)) },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))

                OutlinedTextField(
                    value = lastName,
                    onValueChange = { lastName = it },
                    label = { Text(tr(R.string.last_name)) },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))

                OutlinedTextField(
                    value = birthDate,
                    onValueChange = { birthDate = it },
                    label = { Text(tr(R.string.birth_date)) },
                    placeholder = { Text(tr(R.string.date_placeholder)) },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))

                Text(tr(R.string.gender), color = Color.White)

                Column(Modifier.fillMaxWidth()) {
                    listOf(
                        "female" to tr(R.string.female),
                        "male" to tr(R.string.male),
                        "other" to tr(R.string.other),
                        "prefer_not_say" to tr(R.string.prefer_not)
                    ).forEach { (value, label) ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(
                                selected = gender == value,
                                onClick = { gender = value },
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = PalBlue
                                )
                            )
                            Text(label, color = Color.White)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
            }

            if (twoFactor) {
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it },
                    label = { Text(tr(R.string.verify_or_recovery)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            } else {
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text(tr(R.string.email)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Spacer(Modifier.height(12.dp))

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text(tr(R.string.password)) },
                    visualTransformation = if (showPassword) {
                        androidx.compose.ui.text.input.VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    trailingIcon = {
                        IconButton(onClick = {
                            showPassword = !showPassword
                        }) {
                            Icon(
                                imageVector = if (showPassword) Icons.Filled.VisibilityOff
                                else Icons.Filled.Visibility,
                                contentDescription = if (showPassword) tr(R.string.hide_password)
                                else tr(R.string.show_password),
                                tint = PalBlue
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }
        }

        if (message.isNotBlank()) {
            Spacer(Modifier.height(12.dp))
            Text(
                text = message,
                color = if (accountVerification && !loading) Color(0xFF80CBC4)
                else Color(0xFFFF8A80)
            )
        }

        Spacer(Modifier.height(20.dp))

        Button(
            onClick = {
                if (loading) return@Button

                message = ""
                loading = true

                scope.launch {
                    try {
                        if (accountVerification) {
                            val result = AuthRepository.verifyAccountPassword(
                                verificationPassword
                            )

                            if (result.success) {
                                onAuthenticated()
                            } else {
                                message = result.message.ifBlank {
                                    tr(R.string.err_verify)
                                }
                            }
                        } else {
                            val result = when {
                                twoFactor ->
                                    AuthRepository.verifyTwoFactor(code)

                                registering ->
                                    AuthRepository.register(
                                        firstName = firstName,
                                        lastName = lastName,
                                        birthDate = birthDate,
                                        gender = gender,
                                        email = email,
                                        password = password
                                    )

                                else ->
                                    AuthRepository.login(email, password)
                            }

                            if (!result.success) {
                                message = result.message.ifBlank {
                                    tr(R.string.err_http, result.httpStatus)
                                }
                            } else if (twoFactor) {
                                twoFactor = false
                                code = ""

                                val verified = result.user?.optBoolean(
                                    "emailVerified", false
                                ) ?: false

                                if (verified) {
                                    onAuthenticated()
                                } else {
                                    accountVerification = true
                                    message = tr(R.string.confirm_to_activate)
                                }
                            } else if (registering) {
                                registering = false
                                accountVerification = true
                                verificationPassword = ""
                                password = ""
                                message = tr(R.string.account_created)
                            } else if (result.twoFactorRequired) {
                                twoFactor = true
                                message = tr(R.string.enter_2fa)
                            } else {
                                val verified = result.user?.optBoolean(
                                    "emailVerified", false
                                ) ?: false

                                if (verified) {
                                    onAuthenticated()
                                } else {
                                    accountVerification = true
                                    verificationPassword = ""
                                    message = tr(R.string.confirm_to_activate)
                                }
                            }
                        }
                    } catch (exception: Exception) {
                        message = exception.message ?: tr(R.string.err_server)
                    } finally {
                        loading = false
                    }
                }
            },
            enabled = !loading &&
                (!accountVerification || verificationPassword.isNotBlank()),
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = PalBlue)
        ) {
            Text(
                when {
                    loading -> tr(R.string.loading)
                    accountVerification -> tr(R.string.verify_continue)
                    twoFactor -> tr(R.string.verify)
                    registering -> tr(R.string.create_account)
                    else -> tr(R.string.sign_in)
                }
            )
        }

        Spacer(Modifier.height(12.dp))

        if (!accountVerification) {
            TextButton(
                onClick = {
                    registering = !registering
                    twoFactor = false
                    code = ""
                    message = ""
                },
                enabled = !loading && !twoFactor
            ) {
                Text(
                    if (registering) tr(R.string.have_account)
                    else tr(R.string.new_account),
                    color = PalBlue
                )
            }
        }

        if (twoFactor && !accountVerification) {
            TextButton(
                onClick = {
                    twoFactor = false
                    code = ""
                    message = ""
                },
                enabled = !loading
            ) {
                Text(tr(R.string.back), color = PalBlue)
            }
        }

        if (accountVerification) {
            TextButton(
                onClick = {
                    accountVerification = false
                    registering = false
                    twoFactor = false
                    verificationPassword = ""
                    password = ""
                    message = ""
                },
                enabled = !loading
            ) {
                Text(tr(R.string.back_login), color = PalBlue)
            }
        }

        Spacer(Modifier.height(24.dp))

        if (!accountVerification && !twoFactor) {
            TextButton(
                onClick = onLearnMore
            ) {
                Text(
                    tr(R.string.learn_more),
                    color = PalBlue,
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
    }
}
