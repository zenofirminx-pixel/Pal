package com.pal.app.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pal.app.data.SocialRepository
import kotlinx.coroutines.launch
import org.json.JSONObject

private fun decodeMessageImage(dataUrl: String): Bitmap? {
    return try {
        val encoded = dataUrl.substringAfter("base64,", "")
        if (encoded.isBlank()) return null
        val bytes = Base64.decode(encoded, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    } catch (_: Exception) {
        null
    }
}

private val MsgBlue = Color(0xFF087BFF)
private val MsgCard = Color(0xFF0D1015)
private val MsgMuted = Color(0xFF8C929D)

@Composable
fun MessagesScreen(
    onOpenPalAi: () -> Unit = {},
    initialUser: JSONObject? = null,
    onInitialUserOpened: () -> Unit = {},
    onConversationStateChanged: (Boolean) -> Unit = {}
) {
    val labels = rememberUiTranslations(
        labels[0],
        labels[1],
        labels[2],
        labels[3],
        labels[4],
        labels[5],
        labels[6],
        labels[7]
    )

    var conversations by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var selectedUser by remember { mutableStateOf<JSONObject?>(null) }

    val scope = rememberCoroutineScope()

    suspend fun loadConversations() {
        loading = true
        error = null
        try {
            val response = SocialRepository.getConversations()
            if (response.optBoolean("success")) {
                val array = response.optJSONArray("conversations")
                conversations = buildList {
                    if (array != null) {
                        for (i in 0 until array.length()) {
                            array.optJSONObject(i)?.let { add(it) }
                        }
                    }
                }
            } else {
                error = response.optString("message", labels[6])
            }
        } catch (e: Exception) {
            error = e.message ?: labels[7]
        }
        loading = false
    }

    LaunchedEffect(Unit) {
        loadConversations()
    }

    LaunchedEffect(initialUser) {
        if (initialUser != null && initialUser.optString("uid").isNotBlank()) {
            selectedUser = initialUser
            onInitialUserOpened()
        }
    }

    val current = selectedUser

    LaunchedEffect(current) {
        onConversationStateChanged(current != null)
    }

    if (current != null) {
        ConversationScreen(
            user = current,
            onBack = { selectedUser = null }
        )
    } else {
        Column(
            Modifier.fillMaxSize().background(Color.Black)
        ) {
            Row(
                Modifier.fillMaxWidth().padding(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    labels[0],
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = {
                    scope.launch { loadConversations() }
                }) {
                    Icon(Icons.Default.Refresh, labels[1], tint = MsgBlue)
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(MsgCard)
                            .clickable { onOpenPalAi() }
                            .padding(15.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .background(MsgBlue),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "AI",
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(Modifier.width(13.dp))

                        Column(Modifier.weight(1f)) {
                            Text(
                                "Pal AI",
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(5.dp))
                            Text(
                                labels[2],
                                color = MsgMuted,
                                maxLines = 1
                            )
                        }
                    }
                }

                when {
                    loading -> item {
                        Box(
                            Modifier.fillMaxWidth().padding(25.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = MsgBlue)
                        }
                    }

                    error != null -> item {
                        MessageNotice(error ?: "", labels[3]) {
                            scope.launch { loadConversations() }
                        }
                    }

                    conversations.isEmpty() -> item {
                        MessageNotice(
                            labels[4],
                            labels[1]
                        ) {
                            scope.launch { loadConversations() }
                        }
                    }

                    else -> items(
                        conversations,
                        key = { it.optString("id") }
                    ) { conversation ->
                        val user = conversation.optJSONObject("user")
                            ?: JSONObject()

                        val name = listOf(
                            user.optString("firstName"),
                            user.optString("lastName")
                        ).filter { it.isNotBlank() }
                            .joinToString(" ")
                            .ifBlank {
                                user.optString("username", labels[5])
                            }

                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(MsgCard)
                                .clickable { selectedUser = user }
                                .padding(15.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ProfileAvatar(
                                photoURL = user.optString("photoURL")
                                    .takeIf { it.isNotBlank() },
                                modifier = Modifier.size(50.dp),
                                fallbackText = name
                            )

                            Spacer(Modifier.width(13.dp))

                            Column(Modifier.weight(1f)) {
                                Text(
                                    name,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(Modifier.height(5.dp))
                                Text(
                                    conversation.optString("lastMessage"),
                                    color = MsgMuted,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ConversationScreen(
    user: JSONObject,
    onBack: () -> Unit
) {
    val labels = rememberUiTranslations(
        labels[0],
        labels[1],
        labels[2],
        labels[3],
        labels[4],
        labels[5],
        labels[6],
        labels[7],
        "Photo envoyée",
        "Aperçu de l'image",
        labels[10],
        "Retirer",
        "Envoyer une photo",
        "Écrire un message...",
        "Envoyer",
        labels[15],
        labels[16],
        "Cette image est trop volumineuse.",
        "✓✓ Lu",
        "✓ Envoyé"
    )

    val uid = user.optString("uid")
    val name = listOf(
        user.optString("firstName"),
        user.optString("lastName")
    ).filter { it.isNotBlank() }.joinToString(" ")
        .ifBlank { user.optString("username", labels[0]) }

    var messages by remember(uid) { mutableStateOf<List<JSONObject>>(emptyList()) }
    var text by remember { mutableStateOf("") }
    var loading by remember(uid) { mutableStateOf(true) }
    var sending by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var selectedBitmap by remember(uid) { mutableStateOf<Bitmap?>(null) }
    var imageBase64 by remember(uid) { mutableStateOf<String?>(null) }
    var selectingImage by remember { mutableStateOf(false) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                selectingImage = true
                error = null
                try {
                    val bitmap = withContext(Dispatchers.IO) {
                        val bounds = BitmapFactory.Options().apply {
                            inJustDecodeBounds = true
                        }

                        context.contentResolver.openInputStream(uri)?.use {
                            BitmapFactory.decodeStream(it, null, bounds)
                        }

                        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                            throw Exception(labels[1])
                        }

                        var sampleSize = 1
                        while (
                            bounds.outWidth / sampleSize > 1920 ||
                            bounds.outHeight / sampleSize > 1920
                        ) {
                            sampleSize *= 2
                        }

                        val options = BitmapFactory.Options().apply {
                            inSampleSize = sampleSize
                        }

                        context.contentResolver.openInputStream(uri)?.use {
                            BitmapFactory.decodeStream(it, null, options)
                        } ?: throw Exception(labels[2])
                    }

                    val encoded = withContext(Dispatchers.Default) {
                        compressMessageImage(bitmap, labels[17])
                    }

                    selectedBitmap = bitmap
                    imageBase64 = "data:image/webp;base64,$encoded"
                } catch (e: Exception) {
                    error = e.message ?: labels[3]
                } finally {
                    selectingImage = false
                }
            }
        }
    }

    suspend fun loadMessages() {
        try {
            val response = SocialRepository.getMessages(uid)
            if (response.optBoolean("success")) {
                val array = response.optJSONArray("messages")
                messages = buildList {
                    if (array != null) {
                        for (i in 0 until array.length()) {
                            array.optJSONObject(i)?.let { add(it) }
                        }
                    }
                }
                try {
                    SocialRepository.markMessagesRead(uid)
                } catch (_: Exception) {
                    // Le chargement des messages reste prioritaire.
                }
                error = null
            } else {
                error = response.optString("message", labels[4])
            }
        } catch (e: Exception) {
            error = e.message ?: labels[5]
        }
        loading = false
    }

    val chatListState = rememberLazyListState()

    LaunchedEffect(uid) {
        loadMessages()
    }

    LaunchedEffect(messages.size, loading) {
        if (!loading && messages.isNotEmpty()) {
            chatListState.scrollToItem(messages.size - 1)
        }
    }

    Column(
        Modifier.fillMaxSize().background(Color.Black)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Default.ArrowBack, labels[6], tint = Color.White)
            }

            ProfileAvatar(
                photoURL = user.optString("photoURL").takeIf {
                    it.isNotBlank() && it != "null"
                },
                modifier = Modifier.size(42.dp),
                fallbackText = name.firstOrNull()?.toString() ?: "P"
            )

            Spacer(Modifier.width(12.dp))

            Text(
                name,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleLarge
            )
        }

        if (loading) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = MsgBlue)
            }
        } else {
            LazyColumn(
                state = chatListState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                if (messages.isEmpty()) {
                    item {
                        Text(
                            labels[7],
                            color = MsgMuted
                        )
                    }
                }

                items(messages, key = { it.optString("id") }) { message ->
                    val mine = message.optString("senderUid") != uid
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start
                    ) {
                        Column(
                            horizontalAlignment = if (mine) Alignment.End else Alignment.Start,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            val imageData = message.optString("imageData")
                                .takeIf { it.startsWith("data:image/") }
                            val imageBitmap = remember(imageData) {
                                imageData?.let { decodeMessageImage(it) }
                            }

                            imageBitmap?.let { bitmap ->
                                Image(
                                    bitmap = bitmap.asImageBitmap(),
                                    contentDescription = labels[8],
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .widthIn(max = 290.dp)
                                        .heightIn(max = 320.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                )
                            }

                            if (message.optString("text").isNotBlank()) {
                                Text(
                                    message.optString("text"),
                                    color = Color.White,
                                    modifier = Modifier
                                        .widthIn(max = 290.dp)
                                        .clip(
                                            RoundedCornerShape(
                                                topStart = 17.dp,
                                                topEnd = 17.dp,
                                                bottomStart = if (mine) 17.dp else 4.dp,
                                                bottomEnd = if (mine) 4.dp else 17.dp
                                            )
                                        )
                                        .background(if (mine) MsgBlue else MsgCard)
                                        .padding(13.dp)
                                )
                            }

                            if (mine) {
                                val isRead = message.has("readAt") && !message.isNull("readAt")
                                Text(
                                    if (isRead) labels[18] else labels[19],
                                    color = if (isRead) MsgBlue else MsgMuted
                                )
                            }
                        }
                    }
                }
            }
        }

        error?.let {
            Text(it, color = Color(0xFFFF7777), modifier = Modifier.padding(horizontal = 12.dp))
        }

        selectedBitmap?.let { bitmap ->
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = labels[9],
                    modifier = Modifier.size(88.dp).clip(RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Crop
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    labels[10],
                    color = Color.White,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = {
                    selectedBitmap = null
                    imageBase64 = null
                }) {
                    Text(labels[11], color = MsgBlue)
                }
            }
        }

        Row(
            Modifier.fillMaxWidth().padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                enabled = !sending && !selectingImage,
                onClick = { imagePicker.launch("image/*") }
            ) {
                Icon(
                    Icons.Default.CameraAlt,
                    contentDescription = labels[12],
                    tint = MsgBlue
                )
            }

            BasicTextField(
                value = text,
                onValueChange = { if (it.length <= 4000) text = it },
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(25.dp))
                    .background(MsgCard)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                textStyle = androidx.compose.ui.text.TextStyle(color = Color.White),
                decorationBox = { inner ->
                    Box {
                        if (text.isEmpty()) Text(labels[13], color = MsgMuted)
                        inner()
                    }
                }
            )

            Spacer(Modifier.width(8.dp))

            IconButton(
                enabled = (text.isNotBlank() || imageBase64 != null) && !sending && !selectingImage && uid.isNotBlank(),
                onClick = {
                    val message = text.trim()
                    scope.launch {
                        sending = true
                        try {
                            val response = SocialRepository.sendMessage(
                                uid,
                                message,
                                imageBase64,
                                if (imageBase64 != null) "image/webp" else null
                            )
                            if (response.optBoolean("success")) {
                                text = ""
                                selectedBitmap = null
                                imageBase64 = null
                                loadMessages()
                            } else {
                                error = response.optString("message", labels[15])
                            }
                        } catch (e: Exception) {
                            error = e.message ?: labels[16]
                        }
                        sending = false
                    }
                }
            ) {
                Icon(Icons.Default.Send, labels[14], tint = MsgBlue)
            }
        }
    }
}

@Composable
private fun MessageNotice(
    message: String,
    action: String,
    onAction: () -> Unit
) {
    Column(
        Modifier.fillMaxSize().padding(25.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(message, color = MsgMuted)
        Spacer(Modifier.height(15.dp))
        Button(onClick = onAction, colors = ButtonDefaults.buttonColors(containerColor = MsgBlue)) {
            Text(action)
        }
    }
}

private fun compressMessageImage(source: Bitmap, tooLargeMessage: String): String {
    var width = source.width
    var height = source.height
    var bitmap = source

    while (true) {
        val output = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.WEBP, 82, output)
        val bytes = output.toByteArray()

        if (bytes.size <= 420_000) {
            return Base64.encodeToString(bytes, Base64.NO_WRAP)
        }

        if (width <= 160 || height <= 160) {
            throw Exception(tooLargeMessage)
        }

        width = (width * 0.8).toInt()
        height = (height * 0.8).toInt()
        bitmap = Bitmap.createScaledBitmap(bitmap, width, height, true)
    }
}
