package com.pal.app.ui

import com.pal.app.AppStrings
import com.pal.app.R
import com.pal.app.tr
import android.content.Intent


import com.pal.app.data.models.PalStoryGroup
import com.pal.app.data.ProfileRepository
import androidx.compose.foundation.lazy.LazyRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pal.app.data.SocialRepository
import com.pal.app.data.models.PalPost
import kotlinx.coroutines.launch

private val FeedBlue = Color(0xFF087BFF)
private val FeedCard = Color(0xFF0D1015)
private val FeedMuted = Color(0xFF8C929D)

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun PalRealFeedContent(refreshKey: Int = 0) {
    var posts by remember { mutableStateOf<List<PalPost>>(emptyList()) }
    var storyGroups by remember { mutableStateOf<List<PalStoryGroup>>(emptyList()) }
    var selectedStoryGroup by remember { mutableStateOf<PalStoryGroup?>(null) }
    var selectedCommentsPost by remember { mutableStateOf<PalPost?>(null) }
    var myPhotoURL by remember { mutableStateOf<String?>(null) }
    var myDisplayName by remember { mutableStateOf(tr(R.string.me)) }
    var storiesLoading by remember { mutableStateOf(false) }
    var storyBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var storyPhotoBase64 by remember { mutableStateOf<String?>(null) }
    var selectingStoryPhoto by remember { mutableStateOf(false) }
    var creatingStory by remember { mutableStateOf(false) }
    var storyError by remember { mutableStateOf<String?>(null) }


    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current

    val scope = rememberCoroutineScope()

    val storyPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                selectingStoryPhoto = true
                storyError = null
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
                        compressPostPhoto(bitmap)
                    }
                    storyBitmap = bitmap
                    storyPhotoBase64 = encoded
                } catch (e: Exception) {
                    storyError = e.message ?: tr(R.string.err_image_load)
                } finally {
                    selectingStoryPhoto = false
                }
            }
        }
    }

    suspend fun loadFeed(spinner: Boolean = true) {
        loading = spinner
        error = null

        try {
            val result = SocialRepository.getFeed()
            if (result.success) {
                posts = result.posts
            } else {
                error = result.message.ifBlank {
                    tr(R.string.err_posts)
                }
            }
        } catch (e: Exception) {
            error = e.message ?: tr(R.string.err_server_connection)
        }

        loading = false
    }

    suspend fun loadStories() {
        storiesLoading = true
        try {
            val result = SocialRepository.getStories()
            if (result.success) storyGroups = result.groups

            val profile = ProfileRepository.getProfile()
            if (profile.success) {
                val data = profile.profile
                myPhotoURL = data?.optString("photoURL")
                    ?.takeIf { it.isNotBlank() && it != "null" }
                val first = data?.optString("firstName").orEmpty()
                myDisplayName = first.ifBlank { tr(R.string.me) }
            }
        } catch (_: Exception) {
            // Les publications restent accessibles même si les Stories échouent.
        } finally {
            storiesLoading = false
        }
    }


    suspend fun publishStory() {
        val encoded = storyPhotoBase64 ?: return
        creatingStory = true
        storyError = null
        try {
            val response = SocialRepository.createStory(
                photoData = "data:image/webp;base64,$encoded",
                photoMimeType = "image/webp"
            )
            if (response.optBoolean("success")) {
                storyBitmap = null
                storyPhotoBase64 = null
                loadStories()
            } else {
                storyError = response.optString(
                    "message",
                    tr(R.string.err_story_failed)
                )
            }
        } catch (e: Exception) {
            storyError = e.message ?: tr(R.string.err_story)
        } finally {
            creatingStory = false
        }
    }

    LaunchedEffect(refreshKey) {
        loadFeed()
        loadStories()
    }

    var refreshing by remember { mutableStateOf(false) }

    androidx.compose.material3.pulltorefresh.PullToRefreshBox(
        isRefreshing = refreshing,
        onRefresh = {
            refreshing = true
            scope.launch {
                try {
                    loadFeed(spinner = false)
                    loadStories()
                } finally {
                    refreshing = false
                }
            }
        },
        modifier = Modifier.fillMaxSize()
    ) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 12.dp,
            end = 12.dp,
            top = 12.dp,
            bottom = 16.dp
        ),
        verticalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(horizontal = 2.dp)
            ) {
                items(storyGroups) { group ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.width(82.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(76.dp)
                                .clip(CircleShape)
                                .background(FeedBlue)
                                .clickable { selectedStoryGroup = group }
                                .padding(3.dp)
                        ) {
                            StoryThumbnail(
                                photoData = group.stories.firstOrNull()?.photoData,
                                fallbackPhotoURL = group.author.photoURL,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            group.author.firstName.ifBlank {
                                group.author.username.ifBlank { "Pal" }
                            },
                            color = Color.White,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        if (storyBitmap != null) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(FeedCard)
                        .padding(12.dp)
                ) {
                    Text(tr(R.string.your_story_preview), color = Color.White)
                    Spacer(Modifier.height(10.dp))
                    Image(
                        bitmap = storyBitmap!!.asImageBitmap(),
                        contentDescription = tr(R.string.story_preview),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp)
                            .clip(RoundedCornerShape(14.dp)),
                        contentScale = ContentScale.Fit
                    )
                    storyError?.let {
                        Text(it, color = Color(0xFFFF6B6B))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TextButton(
                            onClick = {
                                storyBitmap = null
                                storyPhotoBase64 = null
                                storyError = null
                            },
                            enabled = !creatingStory
                        ) {
                            Text(tr(R.string.cancel), color = FeedMuted)
                        }
                        Button(
                            onClick = { scope.launch { publishStory() } },
                            enabled = !creatingStory &&
                                !selectingStoryPhoto &&
                                storyPhotoBase64 != null,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = FeedBlue
                            )
                        ) {
                            if (creatingStory) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = Color.White,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Text(tr(R.string.publish_story), color = Color.White)
                            }
                        }
                    }
                }
            }
        }

        if (storyError != null && storyBitmap == null) {
            item {
                Text(storyError!!, color = Color(0xFFFF6B6B))
            }
        }

        when {
            loading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 65.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = FeedBlue)
                    }
                }
            }

            error != null -> {
                item {
                    FeedMessage(
                        title = tr(R.string.load_failed),
                        message = error ?: "",
                        action = tr(R.string.retry),
                        onAction = {
                            scope.launch { loadFeed() }
                        }
                    )
                }
            }

            posts.isEmpty() -> {
                item {
                    FeedMessage(
                        title = tr(R.string.no_posts),
                        message = tr(R.string.posts_appear),
                        action = tr(R.string.refresh),
                        onAction = {
                            scope.launch { loadFeed() }
                        }
                    )
                }
            }

            else -> {
                items(posts, key = { it.id }) { post ->
                    RealPostCard(
                        post = post,
                        onLike = {
                            scope.launch {
                                try {
                                    val response =
                                        SocialRepository.likePost(post.id)

                                    if (response.optBoolean("success")) {
                                        val updated = posts.map { current ->
                                            if (current.id == post.id) {
                                                current.copy(
                                                    likedByMe = response.optBoolean(
                                                        "liked",
                                                        !current.likedByMe
                                                    ),
                                                    likesCount = response.optInt(
                                                        "likesCount",
                                                        current.likesCount
                                                    )
                                                )
                                            } else {
                                                current
                                            }
                                        }
                                        posts = updated
                                    }
                                } catch (_: Exception) {
                                    error = tr(R.string.err_like)
                                }
                            }
                        },
                        onFavorite = {
                            scope.launch {
                                try {
                                    val response = SocialRepository.toggleFavorite(post.id)
                                    if (response.optBoolean("success")) {
                                        posts = posts.map { current ->
                                            if (current.id == post.id) {
                                                current.copy(
                                                    favoritedByMe = response.optBoolean(
                                                        "favorited",
                                                        !current.favoritedByMe
                                                    )
                                                )
                                            } else current
                                        }
                                    }
                                } catch (_: Exception) {
                                    error = tr(R.string.err_favorite)
                                }
                            }
                        },
                        onCommentsClick = { selectedCommentsPost = post }
                    )
                }
            }
        }
    }

    }

    selectedStoryGroup?.let { group ->
        StoryViewer(
            group = group,
            onDismiss = { selectedStoryGroup = null }
        )
    }

    selectedCommentsPost?.let { selectedPost ->
        CommentsScreen(
            post = selectedPost,
            onDismiss = { selectedCommentsPost = null },
            onCommentCountChanged = { count ->
                posts = posts.map { current ->
                    if (current.id == selectedPost.id) {
                        current.copy(commentsCount = count)
                    } else {
                        current
                    }
                }
                selectedCommentsPost = selectedPost.copy(commentsCount = count)
            }
        )
    }

}

@Composable
private fun StoryThumbnail(
    photoData: String?,
    fallbackPhotoURL: String,
    modifier: Modifier = Modifier
) {
    val bitmap = remember(photoData) {
        runCatching {
            val data = photoData?.takeIf { it.isNotBlank() } ?: return@remember null
            val encoded = data.substringAfter(",", data)
            val bytes = Base64.decode(encoded, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull()
    }

    if (bitmap != null) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = tr(R.string.story_photo),
            modifier = modifier,
            contentScale = ContentScale.Crop
        )
    } else {
        ProfileAvatar(
            photoURL = fallbackPhotoURL,
            modifier = modifier
        )
    }
}

@Composable
private fun StoryViewer(
    group: PalStoryGroup,
    onDismiss: () -> Unit
) {
    var currentIndex by remember(group) { mutableIntStateOf(0) }

    if (group.stories.isEmpty()) {
        onDismiss()
        return
    }

    val story = group.stories[currentIndex]
    val bitmap = remember(story.photoData) {
        runCatching {
            val encoded = story.photoData.substringAfter(",", story.photoData)
            val bytes = Base64.decode(encoded, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull()
    }

    val authorName = listOf(
        group.author.firstName,
        group.author.lastName
    ).filter { it.isNotBlank() }.joinToString(" ")
        .ifBlank { group.author.username.ifBlank { tr(R.string.pal_user) } }

    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(
            usePlatformDefaultWidth = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = tr(R.string.story_of, authorName),
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit
                )
            } else {
                Text(
                    tr(R.string.err_image_load),
                    color = Color.White,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.Center)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(420.dp)
                        .clickable {
                            if (currentIndex > 0) currentIndex--
                        }
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(420.dp)
                        .clickable {
                            if (currentIndex < group.stories.lastIndex) {
                                currentIndex++
                            } else {
                                onDismiss()
                            }
                        }
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .background(Color(0x99000000))
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ProfileAvatar(
                    photoURL = group.author.photoURL,
                    modifier = Modifier.size(42.dp),
                    fallbackText = authorName
                )

                Spacer(Modifier.width(10.dp))

                Column(Modifier.weight(1f)) {
                    Text(
                        authorName,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    if (group.author.username.isNotBlank()) {
                        Text(
                            "@${group.author.username}",
                            color = FeedMuted,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }

                Text(
                    "${currentIndex + 1}/${group.stories.size}",
                    color = Color.White
                )

                TextButton(onClick = onDismiss) {
                    Text("✕", color = Color.White)
                }
            }

            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TextButton(
                    onClick = { if (currentIndex > 0) currentIndex-- },
                    enabled = currentIndex > 0
                ) {
                    Text(tr(R.string.previous), color = Color.White)
                }

                TextButton(
                    onClick = {
                        if (currentIndex < group.stories.lastIndex) {
                            currentIndex++
                        } else {
                            onDismiss()
                        }
                    }
                ) {
                    Text(
                        if (currentIndex < group.stories.lastIndex) tr(R.string.next) else tr(R.string.close),
                        color = FeedBlue
                    )
                }
            }
        }
    }
}

@Composable
private fun RealPostCard(
    post: PalPost,
    onLike: () -> Unit,
    onFavorite: () -> Unit,
    onCommentsClick: () -> Unit
) {
    val context = LocalContext.current

    var translatedText by remember(post.id, post.text) {
        mutableStateOf<String?>(null)
    }
    var showTranslation by remember(post.id, post.text) {
        mutableStateOf(false)
    }
    var translationLoading by remember(post.id, post.text) {
        mutableStateOf(false)
    }
    var translationError by remember(post.id, post.text) {
        mutableStateOf<String?>(null)
    }
    val translationScope = rememberCoroutineScope()


    val authorName = listOf(
        post.author.firstName,
        post.author.lastName
    ).filter { it.isNotBlank() }.joinToString(" ")
        .ifBlank { post.author.username.ifBlank { tr(R.string.pal_user) } }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        val postAgeMillis =
            (System.currentTimeMillis() - post.createdAt).coerceAtLeast(0L)

        val postTimeLabel = when {
            post.createdAt <= 0L -> ""
            postAgeMillis < 60_000L -> tr(R.string.just_now)
            postAgeMillis < 3_600_000L -> tr(R.string.age_min, postAgeMillis / 60_000L)
            postAgeMillis < 86_400_000L -> tr(R.string.age_h, postAgeMillis / 3_600_000L)
            postAgeMillis < 604_800_000L -> tr(R.string.age_d, postAgeMillis / 86_400_000L)
            else -> tr(R.string.age_w, postAgeMillis / 604_800_000L)
        }

        Row(verticalAlignment = Alignment.Top) {
            ProfileAvatar(
                photoURL = post.author.photoURL,
                modifier = Modifier.size(42.dp),
                fallbackText = authorName
            )

            Spacer(Modifier.width(10.dp))

            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        authorName,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )

                    Spacer(Modifier.weight(1f))

                    if (postTimeLabel.isNotBlank()) {
                        Text(
                            postTimeLabel,
                            color = FeedMuted,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }

                if (post.author.username.isNotBlank()) {
                    Text(
                        "@${post.author.username}",
                        color = FeedMuted,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        if (post.text.isNotBlank()) {
            Text(
                text = if (showTranslation) translatedText ?: post.text else post.text,
                color = Color.White,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(
                    start = 4.dp,
                    top = 15.dp,
                    bottom = 8.dp
                )
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    enabled = !translationLoading,
                    onClick = {
                        if (translatedText != null) {
                            showTranslation = !showTranslation
                            translationError = null
                        } else {
                            translationScope.launch {
                                translationLoading = true
                                translationError = null
                                try {
                                    val targetLanguage =
                                        AppStrings.language

                                    val response = SocialRepository.translatePost(
                                        text = post.text,
                                        targetLanguage = targetLanguage
                                    )

                                    val data = response.optJSONObject("data")
                                        ?: response.optJSONObject("result")
                                        ?: response

                                    val resultText = data.optString("translatedText")

                                    if (response.optBoolean("success") &&
                                        resultText.isNotBlank()
                                    ) {
                                        translatedText = resultText
                                        showTranslation = true
                                    } else {
                                        translationError = response.optString(
                                            "message",
                                            tr(R.string.err_translate)
                                        )
                                    }
                                } catch (e: Exception) {
                                    translationError = e.message
                                        ?: tr(R.string.err_translate_net)
                                } finally {
                                    translationLoading = false
                                }
                            }
                        }
                    },
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = when {
                            translationLoading -> tr(R.string.translating)
                            showTranslation -> tr(R.string.see_original)
                            translatedText != null -> tr(R.string.see_translation)
                            else -> tr(R.string.translate)
                        },
                        color = FeedBlue,
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                if (translationLoading) {
                    Spacer(Modifier.width(8.dp))
                    CircularProgressIndicator(
                        modifier = Modifier.size(15.dp),
                        color = FeedBlue,
                        strokeWidth = 2.dp
                    )
                }
            }

            translationError?.let { message ->
                Text(
                    text = message,
                    color = FeedMuted,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
                )
            }
        }

        post.photoData?.takeIf { it.isNotBlank() }?.let { photo ->
            PostPhoto(photoData = photo)
        }

        HorizontalDivider(color = Color(0xFF252B35))

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.clickable { onLike() },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    if (post.likedByMe) Icons.Default.Favorite
                    else Icons.Default.FavoriteBorder,
                    contentDescription = tr(R.string.like),
                    tint = if (post.likedByMe) FeedBlue else FeedMuted
                )

                Spacer(Modifier.width(6.dp))

                Text(
                    post.likesCount.toString(),
                    color = Color.White
                )
            }

            Row(
                modifier = Modifier.clickable { onFavorite() },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    if (post.favoritedByMe) Icons.Default.Bookmark
                    else Icons.Default.BookmarkBorder,
                    contentDescription = tr(R.string.favorites),
                    tint = if (post.favoritedByMe) FeedBlue else FeedMuted
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    tr(R.string.favorites),
                    color = if (post.favoritedByMe) FeedBlue else Color.White
                )
            }

            Spacer(Modifier.width(25.dp))

            Row(
                modifier = Modifier.clickable {
                    onCommentsClick()
                },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Default.ChatBubbleOutline,
                    contentDescription = tr(R.string.comments),
                    tint = FeedMuted
                )

                Spacer(Modifier.width(6.dp))

                Text(
                    post.commentsCount.toString(),
                    color = Color.White
                )
            }

            Spacer(Modifier.width(25.dp))

            Row(
                modifier = Modifier.clickable {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(
                            Intent.EXTRA_TEXT,
                            tr(R.string.share_text, post.author.username, post.text)
                        )
                    }
                    context.startActivity(
                        Intent.createChooser(shareIntent, tr(R.string.share_post))
                    )
                },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Default.Share,
                    contentDescription = tr(R.string.share),
                    tint = FeedMuted
                )
                Spacer(Modifier.width(6.dp))
                Text(tr(R.string.share), color = Color.White)
            }
        }

        Spacer(Modifier.height(12.dp))
        HorizontalDivider(color = Color(0xFF252B35))
    }


}

@Composable
private fun FeedMessage(
    title: String,
    message: String,
    action: String,
    onAction: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 45.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            title,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.titleMedium
        )

        Spacer(Modifier.height(8.dp))

        Text(
            message,
            color = FeedMuted
        )

        Spacer(Modifier.height(15.dp))

        Button(
            onClick = onAction,
            colors = ButtonDefaults.buttonColors(
                containerColor = FeedBlue
            )
        ) {
            Text(action)
        }
    }
}


@Composable
private fun PostPhoto(photoData: String) {
    val bitmap = remember(photoData) {
        runCatching {
            val encoded = photoData.substringAfter(",", photoData)
            val bytes = Base64.decode(encoded, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull()
    }

    bitmap?.let {
        Image(
            bitmap = it.asImageBitmap(),
            contentDescription = tr(R.string.post_photo),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 420.dp)
                .clip(RoundedCornerShape(14.dp)),
            contentScale = ContentScale.Fit
        )
    }
}

private fun compressPostPhoto(source: Bitmap): String {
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
