package com.pal.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private val PalInfoBlue = Color(0xFF087BFF)

@Composable
fun LoginInformationScreen(onBack: () -> Unit) {
    val labels = rememberUiTranslations(
        "← Retour à la connexion",
        "En savoir plus sur la connexion",
        "Tout ce qu'il faut savoir pour accéder à ton compte Pal.",
        "1. Connexion à ton compte",
        "Saisis l'adresse e-mail et le mot de passe associés à ton compte Pal pour te connecter.",
        "2. Double authentification",
        "Si la double authentification est activée, Pal te demandera un code de vérification ou un code de récupération.",
        "3. Vérification du compte",
        "Une vérification supplémentaire peut être nécessaire pour confirmer ton compte avant d'accéder à Pal.",
        "4. Protection de ton compte",
        "Ne partage jamais ton mot de passe, tes codes de vérification ou tes codes de récupération.",
        "5. Session de connexion",
        "Après une connexion réussie, une session sécurisée te permet d'utiliser les fonctionnalités de Pal."
    )

    BackHandler(onBack = onBack)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.Start
    ) {
        TextButton(onClick = onBack) {
            Text(labels[0], color = PalInfoBlue)
        }

        Spacer(Modifier.height(24.dp))

        Text(
            labels[1],
            color = Color.White,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(12.dp))

        Text(
            labels[2],
            color = Color(0xFF8C929D),
            style = MaterialTheme.typography.bodyLarge
        )

        Spacer(Modifier.height(28.dp))

        val sections = listOf(
            labels[3] to
                labels[4],
            labels[5] to
                labels[6],
            labels[7] to
                labels[8],
            labels[9] to
                labels[10],
            labels[11] to
                labels[12]
        )

        sections.forEach { (title, description) ->
            Text(
                text = title,
                color = PalInfoBlue,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(8.dp))

            Text(
                text = description,
                color = Color.White,
                style = MaterialTheme.typography.bodyMedium
            )

            Spacer(Modifier.height(24.dp))
        }

        Button(
            onClick = onBack,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = PalInfoBlue
            )
        ) {
            Text(labels[0])
        }
    }
}
