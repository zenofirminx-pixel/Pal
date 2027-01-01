package com.pal.app.ui

import com.pal.app.R
import com.pal.app.tr
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Done
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pal.app.data.SocialRepository
import kotlinx.coroutines.launch
import org.json.JSONObject

private val NotificationBlue = Color(0xFF087BFF)
private val NotificationCard = Color(0xFF0D1015)

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(
    onOpenProfile: (String) -> Unit = {},
    onUnreadChanged: (Boolean, Boolean) -> Unit = { _, _ -> }
) {
    val scope = rememberCoroutineScope()
    val notifications = remember { mutableStateListOf<JSONObject>() }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    var refreshing by remember { mutableStateOf(false) }

    suspend fun loadNotifications() {
        loading = true
        error = null

        try {
            val response = SocialRepository.getNotifications()

            if (!response.optBoolean("success")) {
                error = response.optString(
                    "message",
                    tr(R.string.err_notifications)
                )
            } else {
                notifications.clear()
                val array = response.optJSONArray("notifications")

                if (array != null) {
                    for (i in 0 until array.length()) {
                        array.optJSONObject(i)?.let { notifications.add(it) }
                    }
                }
            }
        } catch (e: Exception) {
            error = e.message ?: tr(R.string.err_connection)
        }

        loading = false

        val unreadNotifications = notifications.any { !it.optBoolean("read") }
        val unreadMessages = notifications.any {
            !it.optBoolean("read") && it.optString("type") == "message"
        }
        onUnreadChanged(unreadNotifications, unreadMessages)
    }

    LaunchedEffect(Unit) {
        loadNotifications()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .padding(horizontal = 16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                tr(R.string.notifications),
                color = Color.White,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.weight(1f))

            IconButton(
                onClick = { scope.launch { loadNotifications() } }
            ) {
                Icon(
                    Icons.Default.Refresh,
                    contentDescription = tr(R.string.refresh),
                    tint = NotificationBlue
                )
            }
        }

        androidx.compose.material3.pulltorefresh.PullToRefreshBox(
            isRefreshing = refreshing,
            onRefresh = {
                refreshing = true
                scope.launch {
                    try {
                        loadNotifications()
                    } finally {
                        refreshing = false
                    }
                }
            },
            modifier = Modifier.fillMaxSize()
        ) {
            when {
                loading && notifications.isEmpty() -> {
                    Box(
                        Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = NotificationBlue)
                    }
                }

                error != null && notifications.isEmpty() -> {
                    EmptyNotificationState(
                        message = error ?: tr(R.string.err_generic),
                        action = { scope.launch { loadNotifications() } }
                    )
                }

                notifications.isEmpty() -> {
                    EmptyNotificationState(
                        message = tr(R.string.no_notifications),
                        action = { scope.launch { loadNotifications() } }
                    )
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 20.dp)
                    ) {
                        items(
                            items = notifications,
                            key = { it.optString("id") }
                        ) { notification ->
                            NotificationItem(
                                notification = notification,
                                onClick = {
                                    val id = notification.optString("id")
                                    val type = notification.optString("type")
                                    val actorUid = notification.optString("actorUid")

                                    if (type == "friend_request" && actorUid.isNotBlank()) {
                                        onOpenProfile(actorUid)
                                    }

                                    if (id.isNotBlank() &&
                                        !notification.optBoolean("read")
                                    ) {
                                        scope.launch {
                                            try {
                                                val result =
                                                    SocialRepository.markNotificationRead(id)

                                                if (result.optBoolean("success")) {
                                                    notification.put("read", true)

                                                    val unreadNotifications =
                                                        notifications.any { !it.optBoolean("read") }
                                                    val unreadMessages =
                                                        notifications.any {
                                                            !it.optBoolean("read") &&
                                                            it.optString("type") == "message"
                                                        }

                                                    onUnreadChanged(
                                                        unreadNotifications,
                                                        unreadMessages
                                                    )
                                                }
                                            } catch (_: Exception) {
                                                error = tr(R.string.err_notification)
                                            }
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationItem(
    notification: JSONObject,
    onClick: () -> Unit
) {
    val read = notification.optBoolean("read")
    val actor = notification.optJSONObject("actor")

    val actorName = actor?.let {
        listOf(
            it.optString("firstName"),
            it.optString("lastName")
        ).filter { part -> part.isNotBlank() }.joinToString(" ")
    }.orEmpty().ifBlank {
        notification.optString("actorUid", tr(R.string.someone))
    }

    val type = notification.optString("type")

    val message = when (type) {
        "like" -> tr(R.string.n_like, actorName)
        "comment" -> tr(R.string.n_comment, actorName)
        "friend_request" -> tr(R.string.n_request, actorName)
        "friend_accepted" -> tr(R.string.n_accepted, actorName)
        "message" -> tr(R.string.n_message, actorName)
        else -> tr(R.string.n_activity, actorName)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (read) NotificationCard else Color(0xFF14243A)
        )
    ) {
        Row(
            modifier = Modifier.padding(15.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .background(
                        NotificationBlue.copy(alpha = 0.15f),
                        RoundedCornerShape(50)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.NotificationsNone,
                    contentDescription = null,
                    tint = NotificationBlue
                )
            }

            Spacer(Modifier.width(12.dp))

            Column(Modifier.weight(1f)) {
                Text(
                    message,
                    color = Color.White,
                    fontWeight = if (read) {
                        FontWeight.Normal
                    } else {
                        FontWeight.SemiBold
                    }
                )

                val date = notification.optString("createdAt")

                if (date.isNotBlank()) {
                    Spacer(Modifier.height(5.dp))
                    Text(
                        date,
                        color = Color(0xFF8C929D),
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }

            if (!read) {
                Spacer(Modifier.width(8.dp))
                Box(
                    Modifier
                        .size(9.dp)
                        .background(NotificationBlue, RoundedCornerShape(50))
                )
            } else {
                Icon(
                    Icons.Default.Done,
                    contentDescription = tr(R.string.read),
                    tint = Color(0xFF8C929D),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun EmptyNotificationState(
    message: String,
    action: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.padding(vertical = 60.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                Icons.Default.NotificationsNone,
                contentDescription = null,
                tint = Color(0xFF8C929D),
                modifier = Modifier.size(48.dp)
            )

            Spacer(Modifier.height(12.dp))

            Text(message, color = Color(0xFF8C929D))

            Spacer(Modifier.height(14.dp))

            TextButton(onClick = action) {
                Text(tr(R.string.retry), color = NotificationBlue)
            }
        }
    }
}
