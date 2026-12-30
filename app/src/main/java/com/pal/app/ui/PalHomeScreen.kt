package com.pal.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.saveable.rememberSaveable
import com.pal.app.R
import com.pal.app.tr
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.VideoCall
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.json.JSONObject

private val PalBlue = Color(0xFF087BFF)
private val PalBlack = Color(0xFF000000)
private val Card = Color(0xFF0D1015)
private val Muted = Color(0xFF8C929D)


@Composable
fun PalHomeScreen(onLogout: () -> Unit = {}) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var liked by remember { mutableStateOf(false) }
    var previousTab by rememberSaveable { mutableIntStateOf(0) }
    var settingsPage by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedPublicUserUid by remember { mutableStateOf<String?>(null) }
    var pendingChatUser by remember { mutableStateOf<JSONObject?>(null) }
    var isUserConversationOpen by remember { mutableStateOf(false) }
    var hasUnreadNotifications by remember { mutableStateOf(false) }
    var hasUnreadMessages by remember { mutableStateOf(false) }
    var profilePhotoURL by remember { mutableStateOf<String?>(null) }
    var createPostReturnPage by remember { mutableStateOf<String?>(null) }
    var feedRefreshKey by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        runCatching {
            val result = com.pal.app.data.ProfileRepository.getProfile()
            profilePhotoURL = result.profile
                ?.optString("photoURL")
                ?.takeIf { it.isNotBlank() && it != "null" }
        }
    }

    LaunchedEffect(Unit) {
        try {
            val response = com.pal.app.data.SocialRepository.getNotifications()
            if (response.optBoolean("success")) {
                val array = response.optJSONArray("notifications")
                var unreadNotifications = false
                var unreadMessages = false

                if (array != null) {
                    for (i in 0 until array.length()) {
                        val item = array.optJSONObject(i) ?: continue
                        if (!item.optBoolean("read")) {
                            unreadNotifications = true
                            if (item.optString("type") == "message") {
                                unreadMessages = true
                            }
                        }
                    }
                }

                hasUnreadNotifications = unreadNotifications
                hasUnreadMessages = unreadMessages
            }
        } catch (_: Exception) {
        }
    }

    BackHandler(
        enabled = settingsPage != null || selectedPublicUserUid != null || selectedTab != 0
    ) {
        when {
            settingsPage == "main" -> settingsPage = null
            settingsPage != null -> settingsPage = "main"
            selectedPublicUserUid != null -> selectedPublicUserUid = null
            selectedTab == 4 -> selectedTab = previousTab
            else -> selectedTab = 0
        }
    }

    Surface(color = PalBlack, modifier = Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {

            if (settingsPage == null && selectedPublicUserUid == null &&
                !isUserConversationOpen && selectedTab != 4
            ) {
                TopBar(profilePhotoURL = profilePhotoURL, onMenuClick = { settingsPage = "main" })
            }

            if (settingsPage != null) {
                when (settingsPage) {
                    "main" -> SettingsScreen(
                        onBack = { settingsPage = null },
                        onEditPhoto = { settingsPage = "photo" },
                        onEditProfile = { settingsPage = "profile" },
                        onSecurity = { settingsPage = "security" },
                        onLanguage = { settingsPage = "language" },
                        onFavorites = { settingsPage = "favorites" },
                        onLogout = onLogout
                    )

                    "profile" -> ProfileEditScreen(
                    onBack = { settingsPage = "main" },
                    onCreatePost = {
                        createPostReturnPage = "profile"
                        settingsPage = "create_post"
                    }
                )
                "create_post" -> CreatePostScreen(
                    onBack = { settingsPage = createPostReturnPage },
                    onPublished = {
                        feedRefreshKey++
                        settingsPage = createPostReturnPage
                    }
                )
                    "photo" -> AvatarEditScreen(
                        onBack = { settingsPage = "main" }
                    )
                    "security" -> SecurityScreen(
                        onBack = { settingsPage = "main" }
                    )
                    "favorites" -> FavoritesScreen(
                        onBack = { settingsPage = "main" }
                    )
                    "language" -> LanguageSettingsScreen(
                        onBack = { settingsPage = "main" }
                    )
                    else -> SettingsPlaceholderScreen(
                        title = when (settingsPage) {
                            "photo" -> tr(R.string.profile_photo_title)
                            "security" -> tr(R.string.two_factor_title)
                            else -> tr(R.string.settings)
                        },
                        onBack = { settingsPage = "main" }
                    )
                }
            } else {
                if (selectedPublicUserUid != null) {
                    PublicProfileScreen(
                        uid = selectedPublicUserUid!!,
                        onBack = { selectedPublicUserUid = null },
                        onOpenChat = { user ->
                            pendingChatUser = user
                            selectedPublicUserUid = null
                            selectedTab = 1
                        }
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        when (selectedTab) {
                            0 -> PalRealFeedContent(refreshKey = feedRefreshKey)

                            1 -> MessagesScreen(
                                onOpenPalAi = {
                                    previousTab = 1
                                    selectedTab = 4
                                },
                                initialUser = pendingChatUser,
                                onInitialUserOpened = {
                                    pendingChatUser = null
                                },
                                onConversationStateChanged = { isUserConversationOpen = it }
                            )

                            2 -> NotificationsScreen(
                                onOpenProfile = { uid ->
                                    selectedPublicUserUid = uid
                                },
                                onUnreadChanged = { unreadNotifications, unreadMessages ->
                                    hasUnreadNotifications = unreadNotifications
                                    hasUnreadMessages = unreadMessages
                                }
                            )

                            3 -> SearchScreen(
                                onOpenProfile = { uid ->
                                    selectedPublicUserUid = uid
                                },
                                onOpenChat = { user ->
                                    pendingChatUser = user
                                    selectedTab = 1
                                }
                            )

                            4 -> PalAiScreen(
                                onBack = { selectedTab = previousTab }
                            )
                        }

                        if (selectedTab == 0) {
                            FloatingActionButton(
                                onClick = {
                                    createPostReturnPage = null
                                    settingsPage = "create_post"
                                },
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(end = 18.dp, bottom = 18.dp),
                                shape = CircleShape,
                                containerColor = PalBlue,
                                contentColor = Color.White
                            ) {
                                Icon(
                                    Icons.Default.Add,
                                    contentDescription = tr(R.string.create_publication),
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                        }
                    }

                    if (!isUserConversationOpen && selectedTab != 4) {
                    BottomBar(
                        selected = selectedTab,
                        hasUnreadNotifications = hasUnreadNotifications,
                        hasUnreadMessages = hasUnreadMessages
                    ) { tab ->
                        if (tab == 4) {
                            previousTab = selectedTab
                        }
                        selectedTab = tab
                    }
                    }

                }
            }
        }
    }
}

@Composable
private fun SettingsPlaceholderScreen(
    title: String,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PalBlack)
            .padding(20.dp)
    ) {
        Text(
            tr(R.string.back_chevron),
            color = PalBlue,
            modifier = Modifier
                .clickable(onClick = onBack)
                .padding(vertical = 12.dp)
        )

        Text(
            title,
            color = Color.White,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun TopBar(profilePhotoURL: String?, onMenuClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PalMark(Modifier.size(42.dp))
        Spacer(Modifier.width(10.dp))
        Text(
            "Pal",
            color = PalBlue,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.headlineMedium
        )
        Text(
            " Messenger",
            color = Color.White,
            style = MaterialTheme.typography.headlineMedium
        )
        Spacer(Modifier.weight(1f))
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .clickable(onClick = onMenuClick),
            contentAlignment = Alignment.Center
        ) {
            ProfileAvatar(
                photoURL = profilePhotoURL,
                modifier = Modifier.size(36.dp),
                fallbackText = "P"
            )
        }
    }
}

@Composable
private fun PalMark(modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        // A simple native vector approximation of PAL's blue ribbon P mark.
        val path = androidx.compose.ui.graphics.Path().apply {
            moveTo(w*.13f,h*.08f); lineTo(w*.62f,h*.08f)
            cubicTo(w*.88f,h*.10f,w*.96f,h*.27f,w*.88f,h*.43f)
            cubicTo(w*.82f,h*.54f,w*.69f,h*.58f,w*.47f,h*.58f)
            lineTo(w*.28f,h*.72f); lineTo(w*.28f,h*.96f); lineTo(w*.08f,h*.96f)
            lineTo(w*.08f,h*.62f); cubicTo(w*.08f,h*.52f,w*.18f,h*.45f,w*.34f,h*.45f)
            lineTo(w*.68f,h*.45f); cubicTo(w*.77f,h*.45f,w*.78f,h*.39f,w*.77f,h*.31f)
            cubicTo(w*.76f,h*.23f,w*.70f,h*.22f,w*.61f,h*.22f)
            lineTo(w*.13f,h*.22f); close()
        }
        drawPath(path, Brush.linearGradient(listOf(Color(0xFF17B5FF), Color(0xFF0757FF), Color(0xFF0034A8))))
    }
}


@Composable
private fun BottomBar(
    selected: Int,
    hasUnreadNotifications: Boolean,
    hasUnreadMessages: Boolean,
    onSelect: (Int) -> Unit
) {
    val items = listOf(
        Triple(0, tr(R.string.home), 0),
        Triple(3, tr(R.string.search), 1),
        Triple(4, "Pal AI", 2),
        Triple(2, tr(R.string.notifications), 3),
        Triple(1, tr(R.string.messages), 4)
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(PalBlack)
    ) {
        HorizontalDivider(
            color = Color(0xFF20242B),
            thickness = 0.7.dp
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { (index, label, iconType) ->
                val active = selected == index

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable { onSelect(index) },
                    contentAlignment = Alignment.Center
                ) {
                    val showDot = when (index) {
                        1 -> hasUnreadMessages
                        2 -> hasUnreadNotifications
                        else -> false
                    }

                    Canvas(Modifier.size(27.dp)) {
                        val c = if (active) PalBlue else Color.White
                        val s = size.minDimension
                        val stroke = s * 0.085f
                        val style = Stroke(width = stroke, cap = StrokeCap.Round)

                        when (iconType) {
                            0 -> {
                                val path = androidx.compose.ui.graphics.Path().apply {
                                    moveTo(s*.12f,s*.46f)
                                    lineTo(s*.50f,s*.12f)
                                    lineTo(s*.88f,s*.46f)
                                    moveTo(s*.22f,s*.40f)
                                    lineTo(s*.22f,s*.88f)
                                    lineTo(s*.78f,s*.88f)
                                    lineTo(s*.78f,s*.40f)
                                }
                                drawPath(path,c,style=style)
                                drawLine(c,Offset(s*.43f,s*.88f),Offset(s*.43f,s*.59f),stroke,StrokeCap.Round)
                                drawLine(c,Offset(s*.57f,s*.59f),Offset(s*.57f,s*.88f),stroke,StrokeCap.Round)
                            }
                            1 -> {
                                drawCircle(c,s*.29f,Offset(s*.43f,s*.43f),style=style)
                                drawLine(c,Offset(s*.64f,s*.64f),Offset(s*.90f,s*.90f),stroke,StrokeCap.Round)
                            }
                            2 -> {
                                drawLine(c,Offset(s*.50f,s*.08f),Offset(s*.50f,s*.92f),stroke,StrokeCap.Round)
                                drawLine(c,Offset(s*.08f,s*.50f),Offset(s*.92f,s*.50f),stroke,StrokeCap.Round)
                                drawLine(c,Offset(s*.20f,s*.20f),Offset(s*.80f,s*.80f),stroke,StrokeCap.Round)
                                drawLine(c,Offset(s*.80f,s*.20f),Offset(s*.20f,s*.80f),stroke,StrokeCap.Round)
                                drawCircle(c,s*.10f,Offset(s*.50f,s*.50f))
                            }
                            3 -> {
                                val path = androidx.compose.ui.graphics.Path().apply {
                                    moveTo(s*.22f,s*.75f)
                                    cubicTo(s*.30f,s*.65f,s*.29f,s*.48f,s*.32f,s*.35f)
                                    cubicTo(s*.38f,s*.08f,s*.62f,s*.08f,s*.68f,s*.35f)
                                    cubicTo(s*.71f,s*.48f,s*.70f,s*.65f,s*.78f,s*.75f)
                                }
                                drawPath(path,c,style=style)
                                drawLine(c,Offset(s*.22f,s*.75f),Offset(s*.78f,s*.75f),stroke,StrokeCap.Round)
                                drawArc(c,0f,180f,false,Offset(s*.39f,s*.69f),Size(s*.22f,s*.18f),style=style)
                            }
                            4 -> {
                                val path = androidx.compose.ui.graphics.Path().apply {
                                    moveTo(s*.15f,s*.20f)
                                    quadraticTo(s*.15f,s*.12f,s*.25f,s*.12f)
                                    lineTo(s*.75f,s*.12f)
                                    quadraticTo(s*.85f,s*.12f,s*.85f,s*.22f)
                                    lineTo(s*.85f,s*.68f)
                                    quadraticTo(s*.85f,s*.78f,s*.75f,s*.78f)
                                    lineTo(s*.39f,s*.78f)
                                    lineTo(s*.20f,s*.92f)
                                    lineTo(s*.23f,s*.78f)
                                    quadraticTo(s*.15f,s*.77f,s*.15f,s*.68f)
                                    close()
                                }
                                drawPath(path,c,style=style)
                                drawCircle(c,s*.035f,Offset(s*.38f,s*.45f))
                                drawCircle(c,s*.035f,Offset(s*.50f,s*.45f))
                                drawCircle(c,s*.035f,Offset(s*.62f,s*.45f))
                            }
                        }

                    }
                    if (showDot) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 12.dp, end = 24.dp)
                                .size(7.dp)
                                .background(PalBlue, CircleShape)
                        )
                    }
                }
            }
        }
    }
}
