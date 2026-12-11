package com.pal.app.ui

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
    val labels = rememberUiTranslations(
        "Vérification de ton compte",
        "Vérification de sécurité",
        "Rejoindre Pal",
        "Connexion au réseau Pal",
        "Pour terminer la création de ton compte, confirme ton mot de passe. Cette vérification temporaire permet d'activer ton compte Pal.",
        "Confirme ton mot de passe",
        "Masquer le mot de passe",
        "Afficher le mot de passe",
        "Prénom",
        "Nom",
        "Date de naissance",
        "AAAA-MM-JJ",
        "Genre",
        "Femme",
        "Homme",
        "Autre",
        "Préfère ne pas répondre",
        "Code de vérification ou code de récupération",
        "Adresse e-mail",
        "Mot de passe",
        "Mot de passe incorrect ou vérification échouée.",
        "Une erreur est survenue (HTTP ${result.httpStatus}).",
        "Confirme ton mot de passe pour activer ton compte.",
        "Compte créé. Confirme ton mot de passe pour continuer.",
        "Saisis ton code 2FA ou un code de récupération.",
        "Impossible de contacter le serveur.",
        "Chargement...",
        "Vérifier et continuer",
        "Vérifier",
        "Créer mon compte",
        "Se connecter",
        "Déjà inscrit ? Se connecter",
        "Sign in for a new account",
        "Retour",
        "Retour à la connexion"
    )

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
                accountVerification -> labels[0]
                twoFactor -> labels[1]
                registering -> labels[2]
                else -> labels[3]
            },
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )

        Spacer(Modifier.height(24.dp))

        if (accountVerification) {
            Text(
                text = labels[4],
                color = Color.LightGray,
                style = MaterialTheme.typography.bodyMedium
            )

            Spacer(Modifier.height(20.dp))

            OutlinedTextField(
                value = verificationPassword,
                onValueChange = { verificationPassword = it },
                label = { Text(labels[5]) },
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
                            contentDescription = if (showVerificationPassword) labels[6]
                            else labels[7],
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
                    label = { Text(labels[8]) },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))

                OutlinedTextField(
                    value = lastName,
                    onValueChange = { lastName = it },
                    label = { Text(labels[9]) },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))

                OutlinedTextField(
                    value = birthDate,
                    onValueChange = { birthDate = it },
                    label = { Text(labels[10]) },
                    placeholder = { Text(labels[11]) },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))

                Text(labels[12], color = Color.White)

                Column(Modifier.fillMaxWidth()) {
                    listOf(
                        "female" to labels[13],
                        "male" to labels[14],
                        "other" to labels[15],
                        "prefer_not_say" to labels[16]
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
                    label = { Text(labels[17]) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            } else {
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text(labels[18]) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Spacer(Modifier.height(12.dp))

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text(labels[19]) },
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
                                contentDescription = if (showPassword) labels[6]
                                else labels[7],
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
                                    labels[20]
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
                                    labels[21]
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
                                    message = labels[22]
                                }
                            } else if (registering) {
                                registering = false
                                accountVerification = true
                                verificationPassword = ""
                                password = ""
                                message = labels[23]
                            } else if (result.twoFactorRequired) {
                                twoFactor = true
                                message = labels[24]
                            } else {
                                val verified = result.user?.optBoolean(
                                    "emailVerified", false
                                ) ?: false

                                if (verified) {
                                    onAuthenticated()
                                } else {
                                    accountVerification = true
                                    verificationPassword = ""
                                    message = labels[22]
                                }
                            }
                        }
                    } catch (exception: Exception) {
                        message = exception.message ?: labels[25]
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
                    loading -> labels[26]
                    accountVerification -> labels[27]
                    twoFactor -> labels[28]
                    registering -> labels[29]
                    else -> labels[30]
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
                    if (registering) labels[31]
                    else labels[32],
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
                Text(labels[33], color = PalBlue)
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
                Text(labels[34], color = PalBlue)
            }
        }

        Spacer(Modifier.height(24.dp))

        if (!accountVerification && !twoFactor) {
            TextButton(
                onClick = onLearnMore
            ) {
                Text(
                    "Learn more for login",
                    color = PalBlue,
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
    }
}
