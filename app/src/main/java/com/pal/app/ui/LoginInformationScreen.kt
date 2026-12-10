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
    BackHandler(onBack = onBack)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.Start
    ) {
        TextButton(onClick = onBack) {
            Text("← Retour à la connexion", color = PalInfoBlue)
        }

        Spacer(Modifier.height(24.dp))

        Text(
            "Learn More About Login",
            color = Color.White,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(12.dp))

        Text(
            "Tout ce qu'il faut savoir pour accéder à ton compte Pal.",
            color = Color(0xFF8C929D),
            style = MaterialTheme.typography.bodyLarge
        )

        Spacer(Modifier.height(28.dp))

        val sections = listOf(
            "1. Connexion à ton compte" to
                "Saisis l'adresse e-mail et le mot de passe associés à ton compte Pal pour te connecter.",
            "2. Double authentification" to
                "Si la double authentification est activée, Pal te demandera un code de vérification ou un code de récupération.",
            "3. Vérification du compte" to
                "Une vérification supplémentaire peut être nécessaire pour confirmer ton compte avant d'accéder à Pal.",
            "4. Protection de ton compte" to
                "Ne partage jamais ton mot de passe, tes codes de vérification ou tes codes de récupération.",
            "5. Session de connexion" to
                "Après une connexion réussie, une session sécurisée te permet d'utiliser les fonctionnalités de Pal."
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
            Text("Retour à la connexion")
        }
    }
}
