package com.example.smartattendance.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.smartattendance.data.network.NotificationDto
import com.example.smartattendance.data.repository.ApiResult
import com.example.smartattendance.data.repository.SmartAttendanceRepository
import com.example.smartattendance.ui.components.EmptyState
import com.example.smartattendance.ui.components.staggeredEntrance
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(
    userId: String,
    onBack: () -> Unit
) {
    val repository = androidx.hilt.navigation.compose.hiltViewModel<RepositoryViewModel>().repository
    val uid = userId.toLongOrNull() ?: 1L
    val scope = rememberCoroutineScope()

    var notifications by remember { mutableStateOf<List<NotificationDto>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(uid) {
        when (val result = repository.getNotifications(uid)) {
            is ApiResult.Success -> { notifications = result.data; errorMessage = null }
            is ApiResult.Error -> errorMessage = result.message
        }
        isLoading = false
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Notifications") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (notifications.any { !it.isRead }) {
                        TextButton(onClick = {
                            scope.launch {
                                repository.markAllNotificationsRead(uid)
                                notifications = notifications.map { it.copy(isRead = true) }
                            }
                        }) {
                            Text("Mark all read")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            )
        }
    ) { padding ->
        when {
            isLoading -> {
                Box(
                    modifier = Modifier.fillMaxSize().padding(padding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
            errorMessage != null && notifications.isEmpty() -> {
                Box(
                    modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    EmptyState(
                        title = "Couldn't load notifications",
                        message = errorMessage ?: "Please check your connection and try again."
                    )
                }
            }
            notifications.isEmpty() -> {
                Box(
                    modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    EmptyState(
                        title = "No notifications",
                        message = "You're all caught up! New alerts will show up here."
                    )
                }
            }
            else -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(notifications.size) { index ->
                        val notif = notifications[index]
                        NotificationItem(
                            notification = notif,
                            modifier = Modifier.staggeredEntrance(index),
                            onClick = {
                                notifications = notifications.toMutableList().also {
                                    it[index] = it[index].copy(isRead = true)
                                }
                            }
                        )
                    }
                    item { Spacer(modifier = Modifier.height(8.dp)) }
                }
            }
        }
    }
}

@Composable
private fun NotificationItem(
    notification: NotificationDto,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val (icon, tint, bg) = notificationStyle(notification.type)

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = if (notification.isRead)
                MaterialTheme.colorScheme.surface
            else
                MaterialTheme.colorScheme.surfaceVariant
        ),
        elevation = CardDefaults.cardElevation(if (notification.isRead) 0.dp else 2.dp),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            Surface(
                shape = CircleShape,
                color = bg,
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    notification.title,
                    fontWeight = if (notification.isRead) FontWeight.Medium else FontWeight.Bold,
                    style = MaterialTheme.typography.titleSmall
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    notification.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    relativeTime(notification.timestamp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (!notification.isRead) {
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(MaterialTheme.colorScheme.primary, CircleShape)
                )
            }
        }
    }
}

private fun notificationStyle(type: String): Triple<ImageVector, Color, Color> {
    return when (type) {
        "ATTENDANCE_MARKED" -> Triple(
            Icons.Filled.CheckCircle,
            com.example.smartattendance.ui.theme.Green600,
            com.example.smartattendance.ui.theme.Green50
        )
        "ATTENDANCE_MISSED" -> Triple(
            Icons.Filled.Warning,
            com.example.smartattendance.ui.theme.Red600,
            com.example.smartattendance.ui.theme.Red200
        )
        "QR_GENERATED" -> Triple(
            Icons.Filled.QrCode,
            com.example.smartattendance.ui.theme.Brand600,
            com.example.smartattendance.ui.theme.Brand100
        )
        "SESSION_EXPIRING" -> Triple(
            Icons.Filled.NotificationsActive,
            com.example.smartattendance.ui.theme.Amber600,
            com.example.smartattendance.ui.theme.Amber200
        )
        else -> Triple(
            Icons.Filled.Info,
            com.example.smartattendance.ui.theme.Brand600,
            com.example.smartattendance.ui.theme.Brand100
        )
    }
}

/** Backend sends ISO-8601 local date-time strings, e.g. "2024-01-15T09:30:00" */
private fun relativeTime(isoTimestamp: String): String {
    return try {
        val then = LocalDateTime.parse(isoTimestamp, DateTimeFormatter.ISO_LOCAL_DATE_TIME)
        val mins = ChronoUnit.MINUTES.between(then, LocalDateTime.now())
        when {
            mins < 1 -> "Just now"
            mins < 60 -> "$mins min ago"
            mins < 1440 -> "${mins / 60} hr ago"
            else -> "${mins / 1440} day(s) ago"
        }
    } catch (e: Exception) {
        isoTimestamp
    }
}
