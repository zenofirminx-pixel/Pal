package com.pal.app.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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
    var displayName by remember { mutableStateOf("Moi") }
    var username by remember { mutableStateOf("") }

    var selectedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var photoBase64 by remember { mutableStateOf<String?>(null) }

    var selectingPhoto by remember { mutableStateOf(false) }
    var publishing by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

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
                    .ifBlank { "Moi" }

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
                            throw Exception("Image illisible.")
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
                        } ?: throw Exception("Impossible de lire cette image.")
                    }

                    val encoded = withContext(Dispatchers.Default) {
                        compressCreatePostPhoto(bitmap)
                    }

                    selectedBitmap = bitmap
                    photoBase64 = encoded
                } catch (e: Exception) {
                    error = e.message ?: "Impossible de charger cette image."
                } finally {
                    selectingPhoto = false
                }
            }
        }
    }

    BackHandler(onBack = onBack)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CreatePostBlack)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.Default.ArrowBack,
                    contentDescription = "Retour",
                    tint = Color.White
                )
            }

            Text(
                "Créer une publication",
                color = Color.White,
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
                                    "La publication a échoué."
                                )
                            }
                        } catch (e: Exception) {
                            error = e.message
                                ?: "Erreur lors de la publication."
                        } finally {
                            publishing = false
                        }
                    }
                },
                enabled = (postText.isNotBlank() || photoBase64 != null) &&
                    !publishing && !selectingPhoto,
                colors = ButtonDefaults.buttonColors(
                    containerColor = CreatePostBlue
                ),
                shape = RoundedCornerShape(20.dp)
            ) {
                if (publishing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text("Publier", fontWeight = FontWeight.Bold)
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                ProfileAvatar(
                    photoURL = profilePhoto,
                    modifier = Modifier.size(48.dp),
                    fallbackText = displayName.take(1).uppercase()
                )

                Spacer(Modifier.width(12.dp))

                Column {
                    Text(
                        displayName,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    if (username.isNotBlank()) {
                        Text(
                            username,
                            color = CreatePostMuted,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            OutlinedTextField(
                value = postText,
                onValueChange = {
                    if (it.length <= 5000) postText = it
                    error = null
                },
                modifier = Modifier.fillMaxWidth(),
                placeholder = {
                    Text(
                        "Quoi de neuf ?",
                        color = CreatePostMuted
                    )
                },
                minLines = 5,
                maxLines = 12,
                enabled = !publishing,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = CreatePostBlue,
                    unfocusedBorderColor = CreatePostMuted,
                    cursorColor = CreatePostBlue
                )
            )

            selectedBitmap?.let { bitmap ->
                Spacer(Modifier.height(16.dp))

                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = "Aperçu de la publication",
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    contentScale = ContentScale.Fit
                )

                TextButton(
                    onClick = {
                        selectedBitmap = null
                        photoBase64 = null
                    },
                    enabled = !publishing
                ) {
                    Text("Retirer la photo", color = CreatePostMuted)
                }
            }

            error?.let {
                Spacer(Modifier.height(10.dp))
                Text(
                    it,
                    color = Color(0xFFFF6B6B)
                )
            }

            Spacer(Modifier.height(16.dp))

            OutlinedButton(
                onClick = { photoPicker.launch("image/*") },
                enabled = !publishing && !selectingPhoto,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = CreatePostBlue
                )
            ) {
                Text(
                    if (selectingPhoto) "Chargement de la photo..."
                    else "Ajouter une photo"
                )
            }

            Text(
                "${postText.length}/5000",
                color = CreatePostMuted,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier
                    .align(Alignment.End)
                    .padding(top = 8.dp)
            )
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
            throw Exception("Cette image est trop volumineuse.")
        }

        width = (width * 0.8).toInt()
        height = (height * 0.8).toInt()
        bitmap = Bitmap.createScaledBitmap(bitmap, width, height, true)
    }
}
