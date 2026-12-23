package com.felixbrucker.simklcalendar.ui.composable

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxState
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.felixbrucker.simklcalendar.data.database.entities.PersistentNotification
import com.felixbrucker.simklcalendar.ui.theme.ErrorPink
import com.felixbrucker.simklcalendar.ui.theme.PurpleLight
import com.felixbrucker.simklcalendar.ui.theme.SurfaceDark
import com.felixbrucker.simklcalendar.ui.theme.TextPrimary
import com.felixbrucker.simklcalendar.ui.theme.TextSubtle
import com.felixbrucker.simklcalendar.ui.viewmodel.PersistentNotificationViewModel
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun PersistentNotificationTopAppBarAction(
    modifier: Modifier = Modifier,
    viewModel: PersistentNotificationViewModel = hiltViewModel()
) {
    val notifications by viewModel.notifications.collectAsState()
    val unreadCount by viewModel.unreadCount.collectAsState()

    PersistentNotificationIconButton(
        notifications = notifications,
        unreadCount = unreadCount,
        onMarkAsRead = { id -> viewModel.markAsRead(id) },
        onDeleteNotification = { id -> viewModel.deleteNotification(id) },
        modifier = modifier
    )
}

@Composable
fun PersistentNotificationIconButton(
    notifications: List<PersistentNotification>,
    unreadCount: Int,
    onMarkAsRead: (Long) -> Unit,
    onDeleteNotification: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    if (notifications.isEmpty()) return

    var showPopover by remember { mutableStateOf(false) }
    var anchorBounds by remember { mutableStateOf<Rect?>(null) }
    var selectedNotification by remember { mutableStateOf<PersistentNotification?>(null) }

    IconButton(
        onClick = { showPopover = !showPopover },
        modifier = modifier
            .testTag("persistent_notifications_button")
            .onGloballyPositioned { coordinates ->
                anchorBounds = coordinates.boundsInWindow()
            }
    ) {
        PersistentNotificationBadgeIcon(unreadCount = unreadCount)
    }

    AlignedPopover(
        isVisible = showPopover,
        anchorBounds = anchorBounds,
        onDismissRequest = { showPopover = false }
    ) {
        PersistentNotificationPopoverContent(
            notifications = notifications,
            onCardClick = { notification ->
                onMarkAsRead(notification.id)
                selectedNotification = notification
            },
            onDeleteNotification = onDeleteNotification
        )
    }

    selectedNotification?.let { notification ->
        PersistentNotificationDetailDialog(
            notification = notification,
            onDismiss = { selectedNotification = null },
            onDelete = { id ->
                onDeleteNotification(id)
                selectedNotification = null
            }
        )
    }
}

@Composable
private fun PersistentNotificationBadgeIcon(unreadCount: Int) {
    BadgedBox(
        badge = {
            if (unreadCount > 0) {
                Badge(
                    containerColor = Color.Red,
                    contentColor = Color.White
                ) {
                    Text(
                        text = if (unreadCount > 99) "99+" else unreadCount.toString(),
                        fontSize = 10.sp
                    )
                }
            }
        }
    ) {
        Icon(
            imageVector = Icons.Default.Notifications,
            contentDescription = "Notifications",
            tint = Color.White
        )
    }
}

@Composable
private fun PersistentNotificationPopoverContent(
    notifications: List<PersistentNotification>,
    onCardClick: (PersistentNotification) -> Unit,
    onDeleteNotification: (Long) -> Unit
) {
    Column(
        modifier = Modifier
            .widthIn(max = 360.dp)
            .heightIn(max = 380.dp)
    ) {
        PersistentNotificationHeader()
        PersistentNotificationList(
            notifications = notifications,
            onCardClick = onCardClick,
            onDeleteNotification = onDeleteNotification
        )
    }
}

@Composable
private fun PersistentNotificationHeader() {
    Text(
        text = "Notifications",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = TextPrimary,
        modifier = Modifier.padding(bottom = 8.dp)
    )
}

@Composable
private fun PersistentNotificationList(
    notifications: List<PersistentNotification>,
    onCardClick: (PersistentNotification) -> Unit,
    onDeleteNotification: (Long) -> Unit
) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        items(
            items = notifications,
            key = { it.id }
        ) { notification ->
            PersistentNotificationSwipeableCard(
                notification = notification,
                onCardClick = onCardClick,
                onRemoveNotification = onDeleteNotification,
                modifier = Modifier.animateItem()
            )
        }
    }
}

@Composable
private fun PersistentNotificationSwipeableCard(
    notification: PersistentNotification,
    onCardClick: (PersistentNotification) -> Unit,
    onRemoveNotification: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val currentOnRemove by rememberUpdatedState(onRemoveNotification)
    val dismissState = remember(notification.id, density) {
        SwipeToDismissBoxState(
            initialValue = SwipeToDismissBoxValue.Settled,
            positionalThreshold = { with(density) { 56.dp.toPx() } }
        )
    }

    val onDismiss = remember(notification.id, dismissState) {
        { value: SwipeToDismissBoxValue ->
            if (value == SwipeToDismissBoxValue.StartToEnd) {
                currentOnRemove(notification.id)
            }
        }
    }

    SwipeToDismissBox(
        state = dismissState,
        backgroundContent = { PersistentNotificationDismissBackground() },
        onDismiss = onDismiss,
        enableDismissFromEndToStart = false,
        enableDismissFromStartToEnd = true,
        modifier = modifier
    ) {
        PersistentNotificationCardContent(
            notification = notification,
            onCardClick = onCardClick
        )
    }
}

@Composable
private fun PersistentNotificationDismissBackground() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(ErrorPink.copy(alpha = 0.3f))
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Icon(
            imageVector = Icons.Default.Delete,
            contentDescription = "Delete Notification",
            tint = ErrorPink
        )
    }
}

@Composable
private fun PersistentNotificationCardContent(
    notification: PersistentNotification,
    onCardClick: (PersistentNotification) -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = SurfaceDark),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCardClick(notification) }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(8.dp)
        ) {
            PersistentNotificationUnreadDot(isUnread = notification.isUnread)
            Spacer(modifier = Modifier.width(8.dp))
            PersistentNotificationTextColumn(notification = notification)
        }
    }
}

@Composable
private fun PersistentNotificationUnreadDot(isUnread: Boolean) {
    val alpha by animateFloatAsState(
        targetValue = if (isUnread) 1f else 0f,
        animationSpec = tween(durationMillis = 300),
        label = "unreadDotAlpha"
    )
    Box(
        modifier = Modifier
            .size(8.dp)
            .alpha(alpha)
            .clip(CircleShape)
            .background(PurpleLight)
    )
}

@Composable
private fun RowScope.PersistentNotificationTextColumn(notification: PersistentNotification) {
    Column(modifier = Modifier.weight(1f)) {
        PersistentNotificationCardHeader(
            title = notification.title,
            createdAt = notification.createdAt
        )
        if (!notification.subtitle.isNullOrBlank()) {
            PersistentNotificationSubtitle(subtitle = notification.subtitle)
        }
        PersistentNotificationMessageText(message = notification.message)
    }
}

@Composable
private fun PersistentNotificationCardHeader(
    title: String,
    createdAt: Instant
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = formatRelativeTime(createdAt),
            style = MaterialTheme.typography.labelSmall,
            color = TextSubtle,
            modifier = Modifier.padding(start = 4.dp)
        )
    }
}

@Composable
private fun PersistentNotificationSubtitle(subtitle: String) {
    Text(
        text = subtitle,
        style = MaterialTheme.typography.labelSmall,
        color = PurpleLight,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
private fun PersistentNotificationMessageText(message: String) {
    Text(
        text = message,
        style = MaterialTheme.typography.bodySmall,
        color = TextSubtle,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
fun PersistentNotificationDetailDialog(
    notification: PersistentNotification,
    onDismiss: () -> Unit,
    onDelete: (Long) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { PersistentNotificationDialogTitle(title = notification.title) },
        text = { PersistentNotificationDialogBody(notification = notification) },
        confirmButton = {
            PersistentNotificationDialogConfirmButton(onDismiss = onDismiss)
        },
        dismissButton = {
            PersistentNotificationDialogDeleteButton(
                id = notification.id,
                onDelete = onDelete
            )
        },
        containerColor = SurfaceDark,
        titleContentColor = TextPrimary,
        textContentColor = TextPrimary
    )
}

@Composable
private fun PersistentNotificationDialogTitle(title: String) {
    Text(
        text = title,
        fontWeight = FontWeight.Bold
    )
}

@Composable
private fun PersistentNotificationDialogBody(notification: PersistentNotification) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
    ) {
        Text(
            text = formatFullDateTime(notification.createdAt),
            style = MaterialTheme.typography.labelMedium,
            color = TextSubtle
        )
        if (!notification.subtitle.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = notification.subtitle,
                style = MaterialTheme.typography.titleSmall,
                color = PurpleLight
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = notification.message,
            style = MaterialTheme.typography.bodyMedium,
            color = TextPrimary
        )
    }
}

@Composable
private fun PersistentNotificationDialogConfirmButton(onDismiss: () -> Unit) {
    TextButton(onClick = onDismiss) {
        Text("Close", color = PurpleLight)
    }
}

@Composable
private fun PersistentNotificationDialogDeleteButton(
    id: Long,
    onDelete: (Long) -> Unit
) {
    TextButton(onClick = { onDelete(id) }) {
        Text("Delete", color = ErrorPink)
    }
}

private fun formatRelativeTime(createdAt: Instant): String {
    val now = Instant.now()
    val duration = Duration.between(createdAt, now)
    val seconds = duration.seconds
    return when {
        seconds < 60 -> "Just now"
        seconds < 3600 -> "${seconds / 60}m ago"
        seconds < 86400 -> "${seconds / 3600}h ago"
        seconds < 604800 -> "${seconds / 86400}d ago"
        else -> DateTimeFormatter.ofPattern("MMM d")
            .withZone(ZoneId.systemDefault())
            .format(createdAt)
    }
}

private fun formatFullDateTime(createdAt: Instant): String {
    return DateTimeFormatter.ofPattern("MMM d, yyyy HH:mm")
        .withZone(ZoneId.systemDefault())
        .format(createdAt)
}
