package com.pal.app.ui

import com.pal.app.R
import com.pal.app.tr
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
            Text(tr(R.string.back_login_arrow), color = PalInfoBlue)
        }

        Spacer(Modifier.height(24.dp))

        Text(
            tr(R.string.learn_login_title),
            color = Color.White,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(12.dp))

        Text(
            tr(R.string.learn_intro),
            color = Color(0xFF8C929D),
            style = MaterialTheme.typography.bodyLarge
        )

        Spacer(Modifier.height(28.dp))

        val sections = listOf(
            tr(R.string.learn_1t) to
                tr(R.string.learn_1b),
            tr(R.string.learn_2t) to
                tr(R.string.learn_2b),
            tr(R.string.learn_3t) to
                tr(R.string.learn_3b),
            tr(R.string.learn_4t) to
                tr(R.string.learn_4b),
            tr(R.string.learn_5t) to
                tr(R.string.learn_5b)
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
            Text(tr(R.string.back_login))
        }
    }
}
