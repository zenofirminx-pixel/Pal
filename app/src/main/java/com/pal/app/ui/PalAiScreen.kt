package com.pal.app.ui

import com.pal.app.AppStrings
import com.pal.app.ui.components.AssistantInputBar
import com.pal.app.R
import com.pal.app.tr
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.collectIsDraggedAsState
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

private val ATTACHMENT_MARKER = Regex("\\n?\\[Pièce jointe : ([^\\n]+)\\]\\s*$")

// Le serveur ne rend pas toujours l'image : le téléphone en garde une copie.
private fun sentImageFile(context: android.content.Context, name: String) =
    java.io.File(java.io.File(context.filesDir, "sora_images"), java.io.File(name).name)

private fun saveSentImage(context: android.content.Context, attachment: AiAttachment) {
    runCatching {
        val target = sentImageFile(context, attachment.name)
        target.parentFile?.mkdirs()
        target.writeBytes(attachment.bytes)
    }
}

private fun readSentImage(context: android.content.Context, name: String): ByteArray? =
    runCatching {
        sentImageFile(context, name).takeIf { it.isFile }?.readBytes()
    }.getOrNull()

private fun attachmentFromName(name: String): AiAttachment {
    val mime = when (name.substringAfterLast('.', "").lowercase()) {
        "jpg", "jpeg" -> "image/jpeg"
        "png" -> "image/png"
        "webp" -> "image/webp"
        "pdf" -> "application/pdf"
        "txt" -> "text/plain"
        "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
        else -> "application/octet-stream"
    }
    val type = if (mime.startsWith("image/")) "image" else "document"
    return AiAttachment(name, mime, type, ByteArray(0))
}

@Composable
fun PalAiScreen(onBack: () -> Unit = {}) {

    var messages by remember {
        mutableStateOf(
            listOf(
                AiMessage(
                    false,
                    tr(R.string.sora_hello)
                )
            )
        )
    }

    var input by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    var loadingHistory by remember { mutableStateOf(true) }
    var streaming by remember { mutableStateOf("") }
    var followReply by remember { mutableStateOf(true) }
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
                    error = e.message ?: tr(R.string.err_image_read)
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
                    error = e.message ?: tr(R.string.err_doc_read)
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        try {
            val history = AssistantRepository.getHistory()

            if (history.isNotEmpty()) {
                messages = history.map { (role, content, file) ->
                    val fromUser = role == "user"
                    // Sans métadonnées du serveur, on reconstruit la carte depuis la mention.
                    val marker = if (fromUser) ATTACHMENT_MARKER.find(content) else null
                    AiMessage(
                        fromUser = fromUser,
                        text = if (file != null || marker != null) {
                            content.substring(0, ATTACHMENT_MARKER.find(content)?.range?.first ?: content.length)
                        } else content,
                        attachment = file ?: marker?.let { attachmentFromName(it.groupValues[1]) }
                    )
                }
                // D'abord les copies gardées sur le téléphone.
                messages = withContext(Dispatchers.IO) {
                    messages.map { message ->
                        val file = message.attachment
                        val saved = if (file?.type == "image") readSentImage(context, file.name) else null
                        if (file != null && saved != null) {
                            message.copy(attachment = file.copy(mimeType = "image/jpeg", bytes = saved))
                        } else message
                    }
                }
                // Les images arrivent après le texte, une par une.
                scope.launch {
                    for (file in messages.mapNotNull { it.attachment }) {
                        val url = file.url ?: continue
                        if (file.type != "image" || file.bytes.isNotEmpty()) continue
                        runCatching { AssistantRepository.download(url) }.onSuccess { bytes ->
                            messages = messages.map {
                                if (it.attachment?.url == url) it.copy(attachment = file.copy(bytes = bytes)) else it
                            }
                        }
                    }
                }
            }
        } catch (e: Exception) {
            error = e.message
                ?: tr(R.string.err_history)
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
                    contentDescription = tr(R.string.back),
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
                    tr(R.string.smart_assistant),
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

        // Le défilement automatique s'arrête si l'utilisateur remonte.
        val dragged by aiListState.interactionSource.collectIsDraggedAsState()
        LaunchedEffect(dragged) {
            followReply = !dragged && !aiListState.canScrollForward
        }

        LaunchedEffect(messages.size, loadingHistory, sending) {
            if (aiLastItemIndex >= 0) {
                aiListState.scrollToItem(aiLastItemIndex)
            }
        }

        LaunchedEffect(streaming) {
            if (streaming.isNotEmpty() && followReply) {
                // Le grand décalage amène au bas de la bulle en cours.
                aiListState.scrollToItem(aiLastItemIndex, Int.MAX_VALUE / 2)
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

                    val isImage = message.fromUser && message.attachment?.type == "image" &&
                        message.attachment?.bytes?.isNotEmpty() == true

                    Surface(
                        color = if (isImage) Color.Transparent else if (message.fromUser) {
                            AiBlue
                        } else {
                            AiCard
                        },
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.widthIn(max = 310.dp)
                    ) {

                        Column(
                            Modifier.padding(if (isImage) 0.dp else 14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalAlignment = if (isImage) Alignment.End else Alignment.Start
                        ) {
                            message.attachment?.let { attachment ->
                                AiAttachmentPreview(attachment)
                            }

                            if (message.text.isNotBlank()) {
                                if (message.fromUser) {
                                    Text(
                                        message.text,
                                        color = Color.White,
                                        modifier = if (isImage) Modifier.background(AiBlue, RoundedCornerShape(18.dp)).padding(14.dp) else Modifier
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
                        tr(R.string.loading_history),
                        color = AiBlue,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }

            if (sending) {
                item {
                    if (streaming.isEmpty()) {
                        Text(
                            tr(R.string.sora_thinking),
                            color = AiBlue,
                            modifier = Modifier.padding(8.dp)
                        )
                    } else {
                        Surface(
                            color = AiCard,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.widthIn(max = 310.dp)
                        ) {
                            AiMarkdownContent(
                                content = streaming,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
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

        AssistantInputBar(
            value = input,
            onValueChange = { input = it },
            placeholder = tr(R.string.ask_sora),
            sendDescription = tr(R.string.send),
            canSend = !loadingHistory && (input.isNotBlank() || selectedAttachment != null),
            busy = sending,
            onSend = send@{
                if (sending) return@send
                    val attachment = selectedAttachment
                    val message = input.trim().ifBlank {
                        attachment?.let { tr(R.string.analyze_file, it.name) }.orEmpty()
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
                        streaming = ""
                        followReply = true

                        scope.launch {
                            if (attachment?.type == "image") {
                                withContext(Dispatchers.IO) { saveSentImage(context, attachment) }
                            }
                            try {
                                val reply = AssistantRepository.sendMessage(
                                    message,
                                    AppStrings.language,
                                    attachment
                                ) { streaming = it }

                                messages = messages + AiMessage(false, reply)
                            } catch (e: Exception) {
                                error = e.message ?: tr(R.string.err_generic)
                                // Give the draft back so nothing is lost.
                                messages = messages.dropLast(1)
                                if (input.isBlank()) input = displayMessage
                                if (selectedAttachment == null) selectedAttachment = attachment
                            } finally {
                                sending = false
                                streaming = ""
                            }
                        }
                    }
                            },
            attachDescription = tr(R.string.add_attachment),
            attachEnabled = !sending && !loadingHistory,
            onAttach = { attachmentMenuExpanded = true },
            attachMenu = {
                DropdownMenu(
                    expanded = attachmentMenuExpanded,
                    onDismissRequest = { attachmentMenuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text(tr(R.string.image)) },
                        onClick = {
                            attachmentMenuExpanded = false
                            imagePicker.launch("image/*")
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(tr(R.string.document_label)) },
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
            },
            preview = {
        selectedAttachment?.let { attachment ->
            Row(
                Modifier
                    .fillMaxWidth()
                    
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
                        contentDescription = tr(R.string.remove_file),
                        tint = Color.Gray
                    )
                }
            }
        }
            }
        )
    }
}

@Composable
private fun AiAttachmentPreview(attachment: AiAttachment) {
    if (attachment.type == "image" && attachment.bytes.isNotEmpty()) {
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
                    contentDescription = tr(R.string.document_label),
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
            tr(R.string.err_not_image)
        }

        val bounds = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }

        (resolver.openInputStream(uri) ?: throw IllegalStateException(tr(R.string.err_read_img))).use {
            BitmapFactory.decodeStream(it, null, bounds)
        }

        require(bounds.outWidth > 0 && bounds.outHeight > 0) {
            tr(R.string.err_invalid_image)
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
        } ?: throw IllegalStateException(tr(R.string.err_decode))

        try {
            val upright = uprightOnWhite(context, uri, bitmap)
            val output = ByteArrayOutputStream()
            var quality = 85

            do {
                output.reset()
                upright.compress(Bitmap.CompressFormat.JPEG, quality, output)
                quality -= 10
            } while (output.size() > 1_500_000 && quality >= 45)

            val bytes = output.toByteArray()

            require(bytes.size <= 1_500_000) {
                tr(R.string.err_large_after)
            }

            return AiAttachment(
                name = name.substringBeforeLast(".", name) + "_" + System.currentTimeMillis() + ".jpg",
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
        tr(R.string.err_format)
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
                tr(R.string.err_doc_size)
            }
            output.write(buffer, 0, count)
        }

        output.toByteArray()
    } ?: throw IllegalStateException(tr(R.string.err_read_doc))

    require(bytes.isNotEmpty()) {
        tr(R.string.err_empty_doc)
    }

    return AiAttachment(
        name = name,
        mimeType = mime,
        type = "document",
        bytes = bytes
    )
}

private fun uprightOnWhite(context: android.content.Context, uri: Uri, source: Bitmap): Bitmap {
    val orientation = runCatching {
        context.contentResolver.openInputStream(uri)?.use {
            android.media.ExifInterface(it).getAttributeInt(android.media.ExifInterface.TAG_ORIENTATION, 1)
        }
    }.getOrNull() ?: 1
    val matrix = android.graphics.Matrix()
    when (orientation) {
        2 -> matrix.setScale(-1f, 1f)
        3 -> matrix.setRotate(180f)
        4 -> matrix.setScale(1f, -1f)
        5 -> { matrix.setRotate(90f); matrix.postScale(-1f, 1f) }
        6 -> matrix.setRotate(90f)
        7 -> { matrix.setRotate(270f); matrix.postScale(-1f, 1f) }
        8 -> matrix.setRotate(270f)
    }
    val turned = Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
    if (!turned.hasAlpha()) return turned
    val result = Bitmap.createBitmap(turned.width, turned.height, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(result)
    canvas.drawColor(android.graphics.Color.WHITE)
    canvas.drawBitmap(turned, 0f, 0f, null)
    return result
}
