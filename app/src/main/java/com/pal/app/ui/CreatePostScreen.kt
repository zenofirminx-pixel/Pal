package com.pal.app.ui

import com.pal.app.R
import com.pal.app.tr
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material.icons.filled.SentimentSatisfiedAlt
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pal.app.data.ProfileRepository
import com.pal.app.data.SocialRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

private val CreatePostBlue = Color(0xFF087BFF)
private val CreatePostBlack = Color(0xFF000000)
private val CreatePostCard = Color(0xFF0D1015)
private val CreatePostMuted = Color(0xFF8C929D)

@Composable
fun CreatePostScreen(
    onBack: () -> Unit,
    onPublished: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var postText by remember { mutableStateOf("") }
    var profilePhoto by remember { mutableStateOf<String?>(null) }
    var displayName by remember { mutableStateOf(tr(R.string.me)) }
    var username by remember { mutableStateOf("") }

    var selectedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var photoBase64 by remember { mutableStateOf<String?>(null) }

    var selectingPhoto by remember { mutableStateOf(false) }
    var publishing by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var emojiMenuExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        runCatching {
            val result = ProfileRepository.getProfile()
            if (result.success) {
                val data = result.profile
                profilePhoto = data?.optString("photoURL")
                    ?.takeIf { it.isNotBlank() && it != "null" }

                val first = data?.optString("firstName").orEmpty()
                val last = data?.optString("lastName").orEmpty()
                displayName = listOf(first, last)
                    .filter { it.isNotBlank() }
                    .joinToString(" ")
                    .ifBlank { tr(R.string.me) }

                username = data?.optString("username")
                    ?.takeIf { it.isNotBlank() && it != "null" }
                    ?.let { "@$it" }.orEmpty()
            }
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                selectingPhoto = true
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
                            throw Exception(tr(R.string.err_image_unreadable))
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
                        } ?: throw Exception(tr(R.string.err_image_read))
                    }

                    val encoded = withContext(Dispatchers.Default) {
                        compressCreatePostPhoto(bitmap)
                    }

                    selectedBitmap = bitmap
                    photoBase64 = encoded
                } catch (e: Exception) {
                    error = e.message ?: tr(R.string.err_image_load)
                } finally {
                    selectingPhoto = false
                }
            }
        }
    }

    fun appendToPost(value: String) {
        postText = if (postText.isBlank()) value else "$postText$value"
    }

    BackHandler(onBack = onBack)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CreatePostBlack)
    ) {
        // En-tête
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .border(
                    width = 0.5.dp,
                    color = CreatePostMuted.copy(alpha = 0.25f)
                )
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.Default.ArrowBack,
                    contentDescription = tr(R.string.back),
                    tint = Color.White
                )
            }

            Text(
                tr(R.string.new_post),
                color = Color.White,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )

            Button(
                onClick = {
                    scope.launch {
                        publishing = true
                        error = null

                        try {
                            val response = SocialRepository.createPost(
                                text = postText.trim(),
                                photoData = photoBase64?.let {
                                    "data:image/webp;base64,$it"
                                },
                                photoMimeType = photoBase64?.let { "image/webp" }
                            )

                            if (response.optBoolean("success")) {
                                onPublished()
                            } else {
                                error = response.optString(
                                    "message",
                                    tr(R.string.err_post_failed)
                                )
                            }
                        } catch (e: Exception) {
                            error = e.message
                                ?: tr(R.string.err_publishing)
                        } finally {
                            publishing = false
                        }
                    }
                },
                enabled = (postText.isNotBlank() || photoBase64 != null) &&
                    !publishing && !selectingPhoto,
                colors = ButtonDefaults.buttonColors(
                    containerColor = CreatePostBlue,
                    disabledContainerColor = CreatePostBlue.copy(alpha = 0.35f)
                ),
                shape = RoundedCornerShape(22.dp),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp)
            ) {
                if (publishing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(tr(R.string.publish), fontWeight = FontWeight.Bold)
                }
            }
        }

        // Contenu
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 22.dp, bottom = 20.dp)
        ) {
            // Identité du créateur
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                ProfileAvatar(
                    photoURL = profilePhoto,
                    modifier = Modifier
                        .size(58.dp)
                        .border(2.dp, CreatePostBlue, CircleShape),
                    fallbackText = displayName.take(1).uppercase()
                )

                Spacer(Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        displayName,
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )

                    if (username.isNotBlank()) {
                        Text(
                            username,
                            color = CreatePostMuted,
                            fontSize = 13.sp
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = CreatePostCard
                ) {
                    Text(
                        tr(R.string.public_audience),
                        color = CreatePostMuted,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(
                            horizontal = 14.dp,
                            vertical = 8.dp
                        )
                    )
                }
            }

            Spacer(Modifier.height(24.dp))

            // Zone de rédaction
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 250.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(CreatePostCard)
                    .border(
                        1.dp,
                        CreatePostBlue.copy(alpha = 0.35f),
                        RoundedCornerShape(22.dp)
                    )
                    .padding(20.dp)
            ) {
                BasicTextField(
                    value = postText,
                    onValueChange = {
                        if (it.length <= 5000) postText = it
                        error = null
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 28.dp),
                    textStyle = TextStyle(
                        color = Color.White,
                        fontSize = 18.sp,
                        lineHeight = 27.sp
                    ),
                    cursorBrush = SolidColor(CreatePostBlue),
                    enabled = !publishing,
                    decorationBox = { innerTextField ->
                        Box {
                            if (postText.isEmpty()) {
                                Text(
                                    tr(R.string.whats_new),
                                    color = CreatePostMuted,
                                    fontSize = 19.sp
                                )
                            }
                            innerTextField()
                        }
                    }
                )

                Text(
                    "${postText.length}/5000",
                    color = CreatePostMuted,
                    fontSize = 11.sp,
                    modifier = Modifier.align(Alignment.BottomEnd)
                )
            }

            // Aperçu de la photo
            selectedBitmap?.let { bitmap ->
                Spacer(Modifier.height(20.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(CreatePostCard)
                ) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = tr(R.string.post_preview),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 380.dp)
                            .clip(RoundedCornerShape(22.dp)),
                        contentScale = ContentScale.Fit
                    )

                    IconButton(
                        onClick = {
                            selectedBitmap = null
                            photoBase64 = null
                        },
                        enabled = !publishing,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp)
                            .size(36.dp)
                            .background(
                                CreatePostBlack.copy(alpha = 0.8f),
                                CircleShape
                            )
                    ) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = tr(R.string.remove_photo),
                            tint = Color.White
                        )
                    }
                }
            }

            // Erreurs
            error?.let {
                Spacer(Modifier.height(14.dp))
                Text(
                    it,
                    color = CreatePostBlue,
                    fontSize = 13.sp
                )
            }

            if (selectingPhoto) {
                Spacer(Modifier.height(16.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = CreatePostBlue,
                        strokeWidth = 2.dp
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        tr(R.string.preparing_photo),
                        color = CreatePostMuted,
                        fontSize = 13.sp
                    )
                }
            }
        }

        // Barre d'outils
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(CreatePostBlack)
                .border(
                    width = 0.5.dp,
                    color = CreatePostMuted.copy(alpha = 0.25f)
                )
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Photo
                PostToolbarButton(
                    onClick = { photoPicker.launch("image/*") },
                    enabled = !publishing && !selectingPhoto,
                    contentDescription = tr(R.string.add_photo),
                    tint = CreatePostBlue
                ) {
                    Icon(
                        Icons.Default.Image,
                        contentDescription = null,
                        modifier = Modifier.size(25.dp)
                    )
                }

                // Emojis
                Box {
                    PostToolbarButton(
                        onClick = { emojiMenuExpanded = true },
                        enabled = !publishing,
                        contentDescription = tr(R.string.add_emoji),
                        tint = Color.White
                    ) {
                        Icon(
                            Icons.Default.SentimentSatisfiedAlt,
                            contentDescription = null,
                            modifier = Modifier.size(25.dp)
                        )
                    }

                    DropdownMenu(
                        expanded = emojiMenuExpanded,
                        onDismissRequest = { emojiMenuExpanded = false },
                        containerColor = CreatePostCard
                    ) {
                        listOf("😀", "😂", "❤️", "🔥", "👏", "😍", "🎉", "💙").forEach { emoji ->
                            DropdownMenuItem(
                                text = {
                                    Text(emoji, fontSize = 23.sp)
                                },
                                onClick = {
                                    appendToPost(emoji)
                                    emojiMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                // Mention
                PostToolbarButton(
                    onClick = { appendToPost("@") },
                    enabled = !publishing,
                    contentDescription = tr(R.string.mention),
                    tint = Color.White
                ) {
                    Icon(
                        Icons.Default.AlternateEmail,
                        contentDescription = null,
                        modifier = Modifier.size(25.dp)
                    )
                }

                // Hashtag
                PostToolbarButton(
                    onClick = { appendToPost("#") },
                    enabled = !publishing,
                    contentDescription = tr(R.string.add_hashtag),
                    tint = Color.White
                ) {
                    Icon(
                        Icons.Default.Tag,
                        contentDescription = null,
                        modifier = Modifier.size(25.dp)
                    )
                }

                // Localisation à compléter
                PostToolbarButton(
                    onClick = { appendToPost("📍 ") },
                    enabled = !publishing,
                    contentDescription = tr(R.string.add_location),
                    tint = CreatePostBlue
                ) {
                    Icon(
                        Icons.Default.LocationOn,
                        contentDescription = null,
                        modifier = Modifier.size(25.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun PostToolbarButton(
    onClick: () -> Unit,
    enabled: Boolean,
    contentDescription: String,
    tint: Color,
    content: @Composable () -> Unit
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.size(48.dp)
    ) {
        CompositionLocalProvider(
            LocalContentColor provides tint.copy(
                alpha = if (enabled) 1f else 0.35f
            )
        ) {
            content()
        }
    }
}

private fun compressCreatePostPhoto(source: Bitmap): String {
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
            throw Exception(tr(R.string.err_image_large))
        }

        width = (width * 0.8).toInt()
        height = (height * 0.8).toInt()
        bitmap = Bitmap.createScaledBitmap(bitmap, width, height, true)
    }
}
