package com.pal.app.ui

import com.pal.app.R
import com.pal.app.tr
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pal.app.data.SocialRepository
import com.pal.app.data.models.PalPost

private val FavoritesBlue = Color(0xFF087BFF)
private val FavoritesBlack = Color(0xFF000000)
private val FavoritesCard = Color(0xFF0D1015)
private val FavoritesMuted = Color(0xFF8C929D)

@Composable
fun FavoritesScreen(onBack: () -> Unit) {
    var posts by remember { mutableStateOf<List<PalPost>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var removingId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        try {
            posts = SocialRepository.getFavorites()
        } catch (_: Exception) {
            error = tr(R.string.err_favorites)
        } finally {
            loading = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FavoritesBlack)
            .padding(horizontal = 18.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.Default.ArrowBack,
                    contentDescription = tr(R.string.back),
                    tint = Color.White
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                tr(R.string.my_favorites),
                color = Color.White,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        }

        when {
            loading -> Box(
                Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = FavoritesBlue)
            }

            error != null -> Text(
                error!!,
                color = Color.White,
                modifier = Modifier.padding(top = 20.dp)
            )

            posts.isEmpty() -> Box(
                Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Default.Bookmark,
                        contentDescription = null,
                        tint = FavoritesBlue,
                        modifier = Modifier.size(42.dp)
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(tr(R.string.no_favorites), color = FavoritesMuted)
                }
            }

            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(posts, key = { it.id }) { post ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(FavoritesCard)
                            .padding(16.dp)
                    ) {
                        Text(
                            "@${post.author.username}",
                            color = FavoritesBlue,
                            fontWeight = FontWeight.SemiBold
                        )

                        if (post.text.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text(post.text, color = Color.White)
                        }

                        post.photoData?.let { photo ->
                            val bitmap = remember(photo) {
                                runCatching {
                                    val encoded = photo.substringAfter(",", photo)
                                    val bytes = Base64.decode(encoded, Base64.DEFAULT)
                                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                                        ?.asImageBitmap()
                                }.getOrNull()
                            }

                            bitmap?.let {
                                Spacer(Modifier.height(12.dp))
                                androidx.compose.foundation.Image(
                                    bitmap = it,
                                    contentDescription = tr(R.string.post_photo),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 320.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (removingId == null) {
                                        removingId = post.id
                                        error = null
                                    }
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.Bookmark,
                                contentDescription = null,
                                tint = FavoritesBlue
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                if (removingId == post.id) tr(R.string.removing) else tr(R.string.remove_favorite),
                                color = FavoritesBlue
                            )
                        }
                    }
                }
            }
        }
    }

    LaunchedEffect(removingId) {
        val id = removingId ?: return@LaunchedEffect
        try {
            SocialRepository.toggleFavorite(id)
            posts = posts.filterNot { it.id == id }
        } catch (_: Exception) {
            error = tr(R.string.err_remove_favorite)
        } finally {
            removingId = null
        }
    }
}
