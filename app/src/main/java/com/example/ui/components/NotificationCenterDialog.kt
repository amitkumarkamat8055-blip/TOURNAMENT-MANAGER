package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Badge
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.InAppNotification
import com.example.data.model.NotificationType
import com.example.ui.theme.AlertRed
import com.example.ui.theme.ElectricIndigo
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TrophyGold
import com.example.utils.InAppNotificationManager

@Composable
fun NotificationCenterDialog(
  notifications: List<InAppNotification>,
  onDismiss: () -> Unit,
  onMarkAsRead: (String) -> Unit,
  onMarkAllAsRead: () -> Unit,
  onClearAll: () -> Unit,
  onDeleteNotification: (String) -> Unit = {}
) {
  val context = LocalContext.current
  var selectedFilter by remember { mutableStateOf("All") }
  val unreadCount = remember(notifications) { notifications.count { !it.isRead } }

  // Automatically mark all notifications as read when the user views the notification messages
  androidx.compose.runtime.LaunchedEffect(Unit) {
    onMarkAllAsRead()
  }

  val filteredList = remember(notifications, selectedFilter) {
    when (selectedFilter) {
      "Unread" -> notifications.filter { !it.isRead }
      "Match" -> notifications.filter { it.type == NotificationType.MATCH }
      "Wallet" -> notifications.filter { it.type == NotificationType.WALLET }
      else -> notifications
    }
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false)
  ) {
    Card(
      modifier = Modifier
        .fillMaxWidth(0.94f)
        .fillMaxHeight(0.85f)
        .testTag("notification_center_dialog"),
      shape = RoundedCornerShape(24.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = androidx.compose.foundation.BorderStroke(
        1.dp,
        MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
      )
    ) {
      Column(modifier = Modifier.fillMaxSize()) {
        // 1. Header Bar
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 14.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(
              shape = CircleShape,
              color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
              modifier = Modifier.size(36.dp)
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = if (unreadCount > 0) Icons.Default.NotificationsActive else Icons.Default.Notifications,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onSurface,
                  modifier = Modifier.size(20.dp)
                )
              }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                  text = "Notifications",
                  style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                  color = MaterialTheme.colorScheme.onSurface
                )
                if (unreadCount > 0) {
                  Spacer(modifier = Modifier.width(8.dp))
                  Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = AlertRed
                  ) {
                    Text(
                      text = "$unreadCount New",
                      style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Black,
                        fontSize = 10.sp
                      ),
                      color = Color.White,
                      modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                  }
                }
              }
              Text(
                text = "Match alerts, room credentials & wallet events",
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }

          IconButton(
            onClick = onDismiss,
            modifier = Modifier
              .size(32.dp)
              .testTag("btn_close_notifications")
          ) {
            Icon(Icons.Default.Close, contentDescription = "Close", tint = MaterialTheme.colorScheme.onSurfaceVariant)
          }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))

        // 2. Action Controls & Filter Row
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("All", "Unread", "Match", "Wallet").forEach { filter ->
              val isSelected = selectedFilter == filter
              FilterChip(
                selected = isSelected,
                onClick = { selectedFilter = filter },
                label = {
                  Text(
                    text = when (filter) {
                      "All" -> "All (${notifications.size})"
                      "Unread" -> "Unread ($unreadCount)"
                      else -> filter
                    },
                    style = MaterialTheme.typography.labelSmall.copy(
                      fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                    )
                  )
                },
                colors = FilterChipDefaults.filterChipColors(
                  selectedContainerColor = if (filter == "Unread" && unreadCount > 0) AlertRed.copy(alpha = 0.2f) else MaterialTheme.colorScheme.primaryContainer,
                  selectedLabelColor = if (filter == "Unread" && unreadCount > 0) AlertRed else MaterialTheme.colorScheme.onPrimaryContainer
                ),
                shape = RoundedCornerShape(10.dp)
              )
            }
          }

          Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(
              onClick = { InAppNotificationManager.simulateMultipleTestNotifications(context, 1) },
              contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
            ) {
              Text("+1 Msg", style = MaterialTheme.typography.labelSmall, color = TrophyGold)
            }
            TextButton(
              onClick = { InAppNotificationManager.simulateMultipleTestNotifications(context, 3) },
              contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
            ) {
              Text("+3 Msg", style = MaterialTheme.typography.labelSmall, color = TrophyGold)
            }
            if (unreadCount > 0) {
              TextButton(
                onClick = onMarkAllAsRead,
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
              ) {
                Icon(Icons.Default.DoneAll, contentDescription = null, modifier = Modifier.size(14.dp), tint = SuccessGreen)
                Spacer(modifier = Modifier.width(3.dp))
                Text("Read All", style = MaterialTheme.typography.labelSmall, color = SuccessGreen)
              }
            }
            if (notifications.isNotEmpty()) {
              TextButton(
                onClick = onClearAll,
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
              ) {
                Icon(Icons.Default.DeleteOutline, contentDescription = null, modifier = Modifier.size(14.dp), tint = AlertRed.copy(alpha = 0.8f))
                Spacer(modifier = Modifier.width(3.dp))
                Text("Clear", style = MaterialTheme.typography.labelSmall, color = AlertRed.copy(alpha = 0.8f))
              }
            }
          }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.08f))

        // 3. Notification List
        if (filteredList.isEmpty()) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .weight(1f)
              .padding(32.dp),
            contentAlignment = Alignment.Center
          ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.size(64.dp)
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = Icons.Default.Notifications,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                    modifier = Modifier.size(32.dp)
                  )
                }
              }
              Spacer(modifier = Modifier.height(14.dp))
              Text(
                text = if (selectedFilter == "Unread") "No Unread Notifications" else "No Notifications Yet",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = "Important tournament match updates, room credentials, and wallet rewards will appear here.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
              )
              Spacer(modifier = Modifier.height(16.dp))
              androidx.compose.material3.OutlinedButton(
                onClick = { InAppNotificationManager.resetToDefaultNotifications(context) }
              ) {
                Icon(Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Restore Demo Alerts (2 New)")
              }
            }
          }
        } else {
          LazyColumn(
            modifier = Modifier
              .fillMaxWidth()
              .weight(1f),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            items(filteredList, key = { it.id }) { item ->
              NotificationCard(
                notification = item,
                onClick = { onMarkAsRead(item.id) },
                onDelete = { onDeleteNotification(item.id) }
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun NotificationCard(
  notification: InAppNotification,
  onClick: () -> Unit,
  onDelete: () -> Unit
) {
  val (typeColor, typeIcon, typeLabel) = when (notification.type) {
    NotificationType.MATCH -> Triple(NeonCyan, Icons.Default.SportsEsports, "Match Alert")
    NotificationType.WALLET -> Triple(TrophyGold, Icons.Default.AccountBalanceWallet, "Esports Wallet")
    NotificationType.CUSTOM_ROOM -> Triple(ElectricIndigo, Icons.Default.Group, "Custom Room")
    NotificationType.SYSTEM -> Triple(SuccessGreen, Icons.Default.Campaign, "Official Notice")
  }

  Surface(
    shape = RoundedCornerShape(14.dp),
    color = if (!notification.isRead) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f),
    border = androidx.compose.foundation.BorderStroke(
      1.dp,
      if (!notification.isRead) typeColor.copy(alpha = 0.35f)
      else MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)
    ),
    modifier = Modifier
      .fillMaxWidth()
      .clickable { onClick() }
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(12.dp),
      verticalAlignment = Alignment.Top
    ) {
      // Type Icon in circular bubble
      Surface(
        shape = CircleShape,
        color = typeColor.copy(alpha = 0.15f),
        border = androidx.compose.foundation.BorderStroke(0.8.dp, typeColor.copy(alpha = 0.4f)),
        modifier = Modifier.size(36.dp)
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = typeIcon,
            contentDescription = null,
            tint = typeColor,
            modifier = Modifier.size(18.dp)
          )
        }
      }

      Spacer(modifier = Modifier.width(10.dp))

      Column(modifier = Modifier.weight(1f)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(
              shape = RoundedCornerShape(6.dp),
              color = typeColor.copy(alpha = 0.18f)
            ) {
              Text(
                text = typeLabel,
                style = MaterialTheme.typography.labelSmall.copy(
                  fontSize = 9.sp,
                  fontWeight = FontWeight.Bold
                ),
                color = typeColor,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
              )
            }
            if (!notification.isRead) {
              Spacer(modifier = Modifier.width(6.dp))
              Box(
                modifier = Modifier
                  .size(7.dp)
                  .background(AlertRed, CircleShape)
              )
            }
          }

          Text(
            text = formatRelativeTime(notification.timestamp),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }

        Spacer(modifier = Modifier.height(4.dp))

        Text(
          text = notification.title,
          style = MaterialTheme.typography.titleSmall.copy(
            fontWeight = if (!notification.isRead) FontWeight.Bold else FontWeight.SemiBold
          ),
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(2.dp))

        Text(
          text = notification.message,
          style = MaterialTheme.typography.bodySmall.copy(
            fontSize = 12.sp,
            lineHeight = 16.sp
          ),
          color = if (!notification.isRead) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
                 else MaterialTheme.colorScheme.onSurfaceVariant
        )
      }

      Spacer(modifier = Modifier.width(6.dp))

      IconButton(
        onClick = onDelete,
        modifier = Modifier.size(24.dp)
      ) {
        Icon(
          imageVector = Icons.Default.Close,
          contentDescription = "Delete",
          tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
          modifier = Modifier.size(14.dp)
        )
      }
    }
  }
}

private fun formatRelativeTime(timestamp: Long): String {
  val diff = System.currentTimeMillis() - timestamp
  val seconds = diff / 1000
  val minutes = seconds / 60
  val hours = minutes / 60
  val days = hours / 24

  return when {
    seconds < 60 -> "Just now"
    minutes < 60 -> "${minutes}m ago"
    hours < 24 -> "${hours}h ago"
    days == 1L -> "Yesterday"
    days < 7 -> "${days}d ago"
    else -> {
      val sdf = java.text.SimpleDateFormat("dd MMM", java.util.Locale.getDefault())
      sdf.format(java.util.Date(timestamp))
    }
  }
}
