package com.pal.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Field = Color(0xFF15181E)
private val Edge = Color(0xFF2A2F39)
private val Muted = Color(0xFF8C929D)
private val Accent = Color(0xFF087BFF)

@Composable
private fun InputText(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    enabled: Boolean,
    modifier: Modifier
) {
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        enabled = enabled,
        maxLines = 6,
        textStyle = TextStyle(color = Color.White, fontSize = 16.sp, lineHeight = 22.sp),
        cursorBrush = SolidColor(Accent),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        decorationBox = { inner ->
            Box {
                if (value.isEmpty()) Text(placeholder, color = Muted, fontSize = 16.sp)
                inner()
            }
        }
    )
}

@Composable
private fun SendButton(enabled: Boolean, busy: Boolean, description: String, onClick: () -> Unit) {
    FilledIconButton(
        onClick = onClick,
        enabled = enabled && !busy,
        modifier = Modifier.size(40.dp),
        shape = CircleShape,
        colors = IconButtonDefaults.filledIconButtonColors(
            containerColor = Accent,
            contentColor = Color.White,
            disabledContainerColor = Edge,
            disabledContentColor = Muted
        )
    ) {
        if (busy) CircularProgressIndicator(Modifier.size(18.dp), Color.White, 2.dp)
        else Icon(Icons.Default.ArrowUpward, description, Modifier.size(22.dp))
    }
}

/** Assistant composer: text on top, actions underneath, inside one rounded card. */
@Composable
fun AssistantInputBar(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    sendDescription: String,
    canSend: Boolean,
    busy: Boolean,
    onSend: () -> Unit,
    attachDescription: String,
    attachEnabled: Boolean,
    onAttach: () -> Unit,
    attachMenu: @Composable () -> Unit,
    preview: @Composable () -> Unit
) {
    Surface(
        color = Field,
        shape = RoundedCornerShape(26.dp),
        border = BorderStroke(1.dp, Edge),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Column(Modifier.padding(8.dp)) {
            preview()
            InputText(
                value, onValueChange, placeholder, true,
                Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 10.dp)
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box {
                    OutlinedIconButton(
                        onClick = onAttach,
                        enabled = attachEnabled,
                        modifier = Modifier.size(40.dp),
                        border = BorderStroke(1.dp, Edge)
                    ) {
                        Icon(Icons.Default.Add, attachDescription, tint = Color.White)
                    }
                    attachMenu()
                }
                Spacer(Modifier.weight(1f))
                SendButton(canSend, busy, sendDescription, onSend)
            }
        }
    }
}

/** Person-to-person composer: optional action, growing pill field, send button. */
@Composable
fun ChatInputBar(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    sendDescription: String,
    canSend: Boolean,
    busy: Boolean,
    onSend: () -> Unit,
    leading: @Composable () -> Unit = {}
) {
    Column(Modifier.fillMaxWidth()) {
        HorizontalDivider(color = Edge)
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            leading()
            Surface(
                color = Field,
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, Edge),
                modifier = Modifier.weight(1f).padding(horizontal = 4.dp)
            ) {
                InputText(
                    value, onValueChange, placeholder, !busy,
                    Modifier.padding(horizontal = 16.dp, vertical = 11.dp)
                )
            }
            Box(Modifier.padding(start = 4.dp, bottom = 2.dp)) {
                SendButton(canSend, busy, sendDescription, onSend)
            }
        }
    }
}
