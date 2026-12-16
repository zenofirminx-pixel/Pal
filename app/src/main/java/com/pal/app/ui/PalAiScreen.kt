package com.pal.app.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pal.app.data.AssistantRepository
import com.pal.app.data.AiAttachment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import com.pal.app.ui.components.AiMarkdownContent
import kotlinx.coroutines.launch

private val AiBlue = Color(0xFF087BFF)
private val AiCard = Color(0xFF0D1015)

private data class AiMessage(
    val fromUser: Boolean,
    val text: String,
    val attachment: AiAttachment? = null
)

@Composable
fun PalAiScreen(onBack: () -> Unit = {}) {

    var messages by remember {
        mutableStateOf(
            listOf(
                AiMessage(
                    false,
                    "Bonjour ! Je suis Sora. Comment puis-je t'aider aujourd'hui ?"
                )
            )
        )
    }

    var input by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    var loadingHistory by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var selectedAttachment by remember { mutableStateOf<AiAttachment?>(null) }
    var attachmentMenuExpanded by remember { mutableStateOf(false) }

    val imagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    selectedAttachment = withContext(Dispatchers.IO) {
                        readAiAttachment(context, uri, true)
                    }
                    error = null
                } catch (e: Exception) {
                    error = e.message ?: "Impossible de lire cette image."
                }
            }
        }
    }

    val documentPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    selectedAttachment = withContext(Dispatchers.IO) {
                        readAiAttachment(context, uri, false)
                    }
                    error = null
                } catch (e: Exception) {
                    error = e.message ?: "Impossible de lire ce document."
                }
            }
        }
    }

    val selectedLanguage = remember(context) {
        context.getSharedPreferences(
            "pal_language_settings",
            android.content.Context.MODE_PRIVATE
        ).getString("language_tag", "en") ?: "en"
    }

    LaunchedEffect(Unit) {
        try {
            val history = AssistantRepository.getHistory()

            if (history.isNotEmpty()) {
                messages = history.map { (role, content) ->
                    AiMessage(
                        fromUser = role == "user",
                        text = content
                    )
                }
            }
        } catch (e: Exception) {
            error = e.message
                ?: "Impossible de récupérer les anciennes conversations."
        } finally {
            loadingHistory = false
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {

        Row(
            Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {

            IconButton(onClick = onBack) {
                Icon(
                    Icons.Default.ArrowBack,
                    contentDescription = "Retour",
                    tint = Color.White
                )
            }

            androidx.compose.foundation.Image(
                painter = androidx.compose.ui.res.painterResource(
                    com.pal.app.R.drawable.sora_logo
                ),
                contentDescription = "Sora",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(45.dp)
                    .clip(CircleShape)
            )

            Spacer(Modifier.width(12.dp))

            Column {
                Text(
                    "Sora",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleLarge
                )

                Text(
                    "Assistant intelligent",
                    color = AiBlue,
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }

        HorizontalDivider(color = AiCard)

        val aiListState = rememberLazyListState()
        val aiLastItemIndex = messages.size - 1 +
            (if (loadingHistory) 1 else 0) +
            (if (sending) 1 else 0)

        LaunchedEffect(messages.size, loadingHistory, sending) {
            if (aiLastItemIndex >= 0) {
                aiListState.scrollToItem(aiLastItemIndex)
            }
        }

        LazyColumn(
            state = aiListState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(15.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            itemsIndexed(messages) { _, message ->

                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = if (message.fromUser) {
                        Arrangement.End
                    } else {
                        Arrangement.Start
                    }
                ) {

                    Surface(
                        color = if (message.fromUser) {
                            AiBlue
                        } else {
                            AiCard
                        },
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.widthIn(max = 310.dp)
                    ) {

                        Column(
                            Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            message.attachment?.let { attachment ->
                                AiAttachmentPreview(attachment)
                            }

                            if (message.text.isNotBlank()) {
                                if (message.fromUser) {
                                    Text(
                                        message.text,
                                        color = Color.White
                                    )
                                } else {
                                    AiMarkdownContent(
                                        content = message.text
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (loadingHistory) {
                item {
                    Text(
                        "Récupération de la conversation...",
                        color = AiBlue,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }

            if (sending) {
                item {
                    Text(
                        "Sora réfléchit...",
                        color = AiBlue,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }
        }

        error?.let {
            Text(
                it,
                color = Color(0xFFFF7777),
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }

        selectedAttachment?.let { attachment ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(AiCard)
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Default.AttachFile,
                    contentDescription = null,
                    tint = AiBlue
                )
                Text(
                    attachment.name,
                    color = Color.White,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp),
                    maxLines = 1
                )
                IconButton(
                    onClick = { selectedAttachment = null },
                    enabled = !sending
                ) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = "Retirer le fichier",
                        tint = Color.Gray
                    )
                }
            }
        }

        Row(
            Modifier
                .fillMaxWidth()
                .background(AiCard)
                .navigationBarsPadding()
                .imePadding()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box {
                IconButton(
                    enabled = !sending && !loadingHistory,
                    onClick = { attachmentMenuExpanded = true }
                ) {
                    Icon(
                        Icons.Default.AttachFile,
                        contentDescription = "Ajouter une pièce jointe",
                        tint = AiBlue
                    )
                }

                DropdownMenu(
                    expanded = attachmentMenuExpanded,
                    onDismissRequest = { attachmentMenuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Image") },
                        onClick = {
                            attachmentMenuExpanded = false
                            imagePicker.launch("image/*")
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Document") },
                        onClick = {
                            attachmentMenuExpanded = false
                            documentPicker.launch(
                                arrayOf(
                                    "application/pdf",
                                    "text/plain",
                                    "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
                                )
                            )
                        }
                    )
                }
            }

            BasicTextField(
                value = input,
                onValueChange = { input = it },
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp, vertical = 12.dp),
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    color = Color.White
                ),
                decorationBox = { innerTextField ->
                    Box {
                        if (input.isEmpty()) {
                            Text(
                                "Écris à Sora...",
                                color = Color.Gray
                            )
                        }
                        innerTextField()
                    }
                }
            )

            IconButton(
                enabled = !sending &&
                    !loadingHistory &&
                    (input.isNotBlank() || selectedAttachment != null),
                onClick = {
                    val attachment = selectedAttachment
                    val message = input.trim().ifBlank {
                        attachment?.let { "Analyse ce fichier : ${it.name}" }.orEmpty()
                    }

                    if (message.isNotBlank()) {
                        val displayMessage = input.trim()

                        messages = messages + AiMessage(
                            fromUser = true,
                            text = displayMessage,
                            attachment = attachment
                        )
                        input = ""
                        selectedAttachment = null
                        error = null
                        sending = true

                        scope.launch {
                            try {
                                val reply = AssistantRepository.sendMessage(
                                    message,
                                    selectedLanguage,
                                    attachment
                                )

                                messages = messages + AiMessage(false, reply)
                            } catch (e: Exception) {
                                error = e.message ?: "Une erreur est survenue."
                            } finally {
                                sending = false
                            }
                        }
                    }
                }
            ) {
                Icon(
                    Icons.Default.Send,
                    contentDescription = "Envoyer",
                    tint = AiBlue
                )
            }
        }
    }
}

@Composable
private fun AiAttachmentPreview(attachment: AiAttachment) {
    if (attachment.type == "image") {
        val bitmap = remember(attachment) {
            BitmapFactory.decodeByteArray(
                attachment.bytes,
                0,
                attachment.bytes.size
            )
        }

        bitmap?.let {
            androidx.compose.foundation.Image(
                bitmap = it.asImageBitmap(),
                contentDescription = attachment.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 230.dp)
                    .clip(RoundedCornerShape(12.dp))
            )
        }
    } else {
        Surface(
            color = Color(0xFF171D27),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Default.AttachFile,
                    contentDescription = "Document",
                    tint = AiBlue,
                    modifier = Modifier.size(26.dp)
                )
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        attachment.name,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2
                    )
                    Text(
                        attachment.mimeType,
                        color = Color.LightGray,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }
    }
}

private fun readAiAttachment(
    context: android.content.Context,
    uri: Uri,
    isImage: Boolean
): AiAttachment {
    val resolver = context.contentResolver

    val name = resolver.query(uri, null, null, null, null)?.use { cursor ->
        val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        if (index >= 0 && cursor.moveToFirst()) cursor.getString(index) else null
    } ?: "document"

    val mime = resolver.getType(uri) ?: "application/octet-stream"

    if (isImage) {
        require(mime.startsWith("image/")) {
            "Ce fichier n'est pas une image valide."
        }

        val bounds = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }

        resolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, bounds)
        } ?: throw IllegalStateException("Impossible de lire l'image.")

        require(bounds.outWidth > 0 && bounds.outHeight > 0) {
            "Image invalide."
        }

        var sample = 1
        while (bounds.outWidth / sample > 1600 ||
            bounds.outHeight / sample > 1600
        ) {
            sample *= 2
        }

        val options = BitmapFactory.Options().apply {
            inSampleSize = sample
        }

        val bitmap = resolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, options)
        } ?: throw IllegalStateException("Impossible de décoder l'image.")

        try {
            val output = ByteArrayOutputStream()
            var quality = 85

            do {
                output.reset()
                bitmap.compress(Bitmap.CompressFormat.JPEG, quality, output)
                quality -= 10
            } while (output.size() > 1_500_000 && quality >= 45)

            val bytes = output.toByteArray()

            require(bytes.size <= 1_500_000) {
                "Cette image est trop volumineuse après compression."
            }

            return AiAttachment(
                name = name.substringBeforeLast(".", name) + ".jpg",
                mimeType = "image/jpeg",
                type = "image",
                bytes = bytes
            )
        } finally {
            bitmap.recycle()
        }
    }

    val supported = mime in setOf(
        "application/pdf",
        "text/plain",
        "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
    )

    require(supported) {
        "Format non accepté. Choisis un PDF, TXT ou DOCX."
    }

    val bytes = resolver.openInputStream(uri)?.use { input ->
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        val maxSize = 3 * 1024 * 1024
        var total = 0
        var count: Int

        while (input.read(buffer).also { count = it } != -1) {
            total += count
            require(total <= maxSize) {
                "Le document dépasse la limite de 3 Mo."
            }
            output.write(buffer, 0, count)
        }

        output.toByteArray()
    } ?: throw IllegalStateException("Impossible de lire le document.")

    require(bytes.isNotEmpty()) {
        "Ce document est vide."
    }

    return AiAttachment(
        name = name,
        mimeType = mime,
        type = "document",
        bytes = bytes
    )
}
