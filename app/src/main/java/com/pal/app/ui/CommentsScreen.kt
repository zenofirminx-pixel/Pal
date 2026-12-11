package com.pal.app.ui

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.pal.app.data.SocialRepository
import com.pal.app.data.models.PalPost
import kotlinx.coroutines.launch
import org.json.JSONObject

private val CommentsBlue = Color(0xFF087BFF)
private val CommentsBlack = Color(0xFF000000)
private val CommentsCard = Color(0xFF0D1015)
private val CommentsMuted = Color(0xFF8C929D)

@Composable
fun CommentsScreen(
    post: PalPost,
    onDismiss: () -> Unit,
    onCommentCountChanged: (Int) -> Unit
) {
    var comments by remember(post.id) {
        mutableStateOf<List<JSONObject>>(emptyList())
    }
    var commentText by remember(post.id) { mutableStateOf("") }
    var loading by remember(post.id) { mutableStateOf(true) }
    var sending by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var commentCount by remember(post.id) {
        mutableIntStateOf(post.commentsCount)
    }

    val scope = rememberCoroutineScope()

    suspend fun loadComments() {
        loading = true
        error = null

        try {
            val response = SocialRepository.getComments(post.id)
            val data = response.optJSONObject("data")
                ?: response.optJSONObject("result")
                ?: response

            if (response.optBoolean("success")) {
                val array = data.optJSONArray("comments")
                comments = (0 until (array?.length() ?: 0)).mapNotNull {
                    array?.optJSONObject(it)
                }
            } else {
                error = response.optString(
                    "message",
                    "Impossible de charger les commentaires."
                )
            }
        } catch (e: Exception) {
            error = e.message ?: "Erreur de connexion."
        } finally {
            loading = false
        }
    }

    LaunchedEffect(post.id) {
        loadComments()
    }

    BackHandler(onBack = onDismiss)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = CommentsBlack
        ) {
            Column(Modifier.fillMaxSize()) {

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CommentsCard)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(
                            Icons.Default.ArrowBack,
                            contentDescription = "Retour",
                            tint = Color.White
                        )
                    }

                    Column(Modifier.weight(1f)) {
                        Text(
                            "Commentaires",
                            color = Color.White,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "$commentCount commentaire${if (commentCount > 1) "s" else ""}",
                            color = CommentsMuted,
                            fontSize = 12.sp
                        )
                    }

                    IconButton(
                        onClick = { scope.launch { loadComments() } },
                        enabled = !loading
                    ) {
                        Icon(
                            Icons.Default.Refresh,
                            contentDescription = "Actualiser",
                            tint = CommentsBlue
                        )
                    }
                }

                HorizontalDivider(color = Color(0xFF252B35))

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(CommentsCard)
                                .padding(14.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ProfileAvatar(
                                    photoURL = post.author.photoURL,
                                    modifier = Modifier.size(42.dp),
                                    fallbackText = post.author.firstName
                                )

                                Spacer(Modifier.width(10.dp))

                                Column {
                                    Text(
                                        listOf(
                                            post.author.firstName,
                                            post.author.lastName
                                        ).filter { it.isNotBlank() }
                                            .joinToString(" ")
                                            .ifBlank { post.author.username },
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        "@${post.author.username}",
                                        color = CommentsMuted,
                                        fontSize = 12.sp
                                    )
                                }
                            }

                            if (post.text.isNotBlank()) {
                                Spacer(Modifier.height(12.dp))
                                Text(
                                    post.text,
                                    color = Color.White,
                                    lineHeight = 21.sp
                                )
                            }

                            post.photoData?.let { photo ->
                                val bitmap = remember(photo) {
                                    runCatching {
                                        val encoded = photo.substringAfter(",")
                                        val bytes = Base64.decode(
                                            encoded,
                                            Base64.DEFAULT
                                        )
                                        BitmapFactory.decodeByteArray(
                                            bytes,
                                            0,
                                            bytes.size
                                        )
                                    }.getOrNull()
                                }

                                bitmap?.let {
                                    Spacer(Modifier.height(12.dp))
                                    androidx.compose.foundation.Image(
                                        bitmap = it.asImageBitmap(),
                                        contentDescription = "Photo de la publication",
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(max = 320.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Text(
                            "Discussion",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp
                        )
                    }

                    when {
                        loading -> {
                            item {
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(30.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(
                                        color = CommentsBlue
                                    )
                                }
                            }
                        }

                        error != null -> {
                            item {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        error ?: "",
                                        color = CommentsMuted
                                    )
                                    TextButton(
                                        onClick = {
                                            scope.launch { loadComments() }
                                        }
                                    ) {
                                        Text(
                                            "Réessayer",
                                            color = CommentsBlue
                                        )
                                    }
                                }
                            }
                        }

                        comments.isEmpty() -> {
                            item {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 28.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        "Aucun commentaire pour le moment.",
                                        color = CommentsMuted
                                    )
                                    Spacer(Modifier.height(5.dp))
                                    Text(
                                        "Sois le premier à réagir à cette publication.",
                                        color = CommentsMuted,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }

                        else -> {
                            items(comments) { comment ->
                                val author = comment.optJSONObject("author")
                                    ?: JSONObject()

                                val firstName = author.optString("firstName")
                                val lastName = author.optString("lastName")
                                val username = author.optString("username")

                                val name = listOf(firstName, lastName)
                                    .filter { it.isNotBlank() }
                                    .joinToString(" ")
                                    .ifBlank {
                                        username.ifBlank { "Utilisateur Pal" }
                                    }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    ProfileAvatar(
                                        photoURL = author.optString("photoURL")
                                            .takeIf {
                                                it.isNotBlank() && it != "null"
                                            },
                                        modifier = Modifier.size(38.dp),
                                        fallbackText = firstName
                                    )

                                    Spacer(Modifier.width(10.dp))

                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(CommentsCard)
                                            .padding(12.dp)
                                    ) {
                                        Text(
                                            name,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp
                                        )

                                        Spacer(Modifier.height(5.dp))

                                        Text(
                                            comment.optString("text"),
                                            color = Color.White,
                                            fontSize = 14.sp,
                                            lineHeight = 20.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = Color(0xFF252B35))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CommentsCard)
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BasicTextField(
                        value = commentText,
                        onValueChange = {
                            if (it.length <= 2000) commentText = it
                        },
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(24.dp))
                            .background(CommentsBlack)
                            .padding(horizontal = 16.dp, vertical = 13.dp),
                        enabled = !sending,
                        textStyle = androidx.compose.ui.text.TextStyle(
                            color = Color.White,
                            fontSize = 14.sp
                        ),
                        decorationBox = { innerTextField ->
                            Box {
                                if (commentText.isEmpty()) {
                                    Text(
                                        "Écrire un commentaire...",
                                        color = CommentsMuted,
                                        fontSize = 14.sp
                                    )
                                }
                                innerTextField()
                            }
                        }
                    )

                    Spacer(Modifier.width(10.dp))

                    IconButton(
                        onClick = {
                            scope.launch {
                                sending = true
                                error = null

                                try {
                                    val response = SocialRepository.addComment(
                                        post.id,
                                        commentText.trim()
                                    )

                                    if (response.optBoolean("success")) {
                                        commentText = ""
                                        commentCount++
                                        onCommentCountChanged(commentCount)
                                        loadComments()
                                    } else {
                                        error = response.optString(
                                            "message",
                                            "Impossible d'ajouter le commentaire."
                                        )
                                    }
                                } catch (e: Exception) {
                                    error = e.message
                                        ?: "Erreur lors de l'envoi."
                                } finally {
                                    sending = false
                                }
                            }
                        },
                        enabled = commentText.isNotBlank() && !sending,
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(
                                if (commentText.isNotBlank() && !sending)
                                    CommentsBlue
                                else Color(0xFF252B35)
                            )
                    ) {
                        if (sending) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(19.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                Icons.Default.Send,
                                contentDescription = "Envoyer",
                                tint = Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}
