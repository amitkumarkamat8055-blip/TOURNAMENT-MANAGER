package com.example.ui.custom

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.CustomProfileApplication
import com.example.data.model.CustomRoomChatMessage
import com.example.ui.theme.ElectricIndigo
import com.example.ui.theme.SuccessGreen
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ApplicationChatDialog(
  application: CustomProfileApplication,
  currentUserRole: String, // "Candidate" or "Host"
  messages: List<CustomRoomChatMessage>,
  onStartChat: () -> Unit,
  onStopChat: () -> Unit,
  onSendMessage: (String) -> Unit,
  onDismiss: () -> Unit
) {
  var messageText by remember { mutableStateOf("") }
  val listState = rememberLazyListState()
  val isCandidate = currentUserRole.equals("Candidate", ignoreCase = true)
  val roomName = application.profileName.ifBlank { "Custom Room" }
  val timeFormatter = remember { SimpleDateFormat("h:mm a", Locale.ENGLISH) }

  DisposableEffect(application.id) {
    onStartChat()
    onDispose {
      onStopChat()
    }
  }

  LaunchedEffect(messages.size) {
    if (messages.isNotEmpty()) {
      listState.animateScrollToItem(messages.size - 1)
    }
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
  ) {
    Surface(
      shape = RoundedCornerShape(20.dp),
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      tonalElevation = 8.dp,
      modifier = Modifier
        .fillMaxWidth(0.94f)
        .heightIn(min = 380.dp, max = 560.dp)
        .imePadding()
        .testTag("application_chat_dialog_${application.id}")
    ) {
      Column(modifier = Modifier.fillMaxWidth()) {
        // Header
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            .padding(horizontal = 16.dp, vertical = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
          ) {
            Box(
              modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(SuccessGreen.copy(alpha = 0.16f)),
              contentAlignment = Alignment.Center
            ) {
              Icon(
                imageVector = Icons.Default.Chat,
                contentDescription = null,
                tint = SuccessGreen,
                modifier = Modifier.size(20.dp)
              )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
              Text(
                text = if (isCandidate) "Chat with Host" else "Chat with Candidate",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
              val peerSubtitle = if (isCandidate) {
                val hostLabel = application.hostActualName.ifBlank { roomName }
                "$roomName • Host: $hostLabel"
              } else {
                val candLabel = application.candidateName.ifBlank { "Candidate" }
                val uidPart = application.uid.takeIf { it.isNotBlank() }?.let { " (UID: $it)" } ?: ""
                "$roomName • $candLabel$uidPart"
              }
              Text(
                text = peerSubtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
          }

          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Surface(
              shape = RoundedCornerShape(6.dp),
              color = SuccessGreen.copy(alpha = 0.18f)
            ) {
              Text(
                text = application.status.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                color = SuccessGreen,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
              )
            }
            IconButton(
              onClick = onDismiss,
              modifier = Modifier.size(36.dp).testTag("close_chat_dialog_button")
            ) {
              Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Close Chat",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

        // Messages Area
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .weight(1f)
            .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
          if (messages.isEmpty()) {
            Column(
              modifier = Modifier.align(Alignment.Center).padding(horizontal = 16.dp),
              horizontalAlignment = Alignment.CenterHorizontally
            ) {
              Icon(
                imageVector = Icons.Default.Chat,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                modifier = Modifier.size(36.dp)
              )
              Spacer(modifier = Modifier.height(8.dp))
              Text(
                text = "No messages yet",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = if (isCandidate) {
                  "Start a conversation with the host to coordinate your match."
                } else {
                  "Send a message to ${application.candidateName.ifBlank { "the candidate" }} to coordinate the match."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          } else {
            LazyColumn(
              state = listState,
              contentPadding = PaddingValues(vertical = 6.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
              modifier = Modifier.fillMaxWidth()
            ) {
              items(messages, key = { it.id }) { msg ->
                val isMine = msg.senderRole.equals(currentUserRole, ignoreCase = true)
                val timeStr = if (msg.timestamp > 0L) timeFormatter.format(Date(msg.timestamp)) else ""

                Column(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalAlignment = if (isMine) Alignment.End else Alignment.Start
                ) {
                  Surface(
                    shape = RoundedCornerShape(
                      topStart = 14.dp,
                      topEnd = 14.dp,
                      bottomStart = if (isMine) 14.dp else 4.dp,
                      bottomEnd = if (isMine) 4.dp else 14.dp
                    ),
                    color = if (isMine) ElectricIndigo else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.widthIn(max = 260.dp)
                  ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                      if (!isMine) {
                        Text(
                          text = msg.senderName.ifBlank { msg.senderRole },
                          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                          color = SuccessGreen
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                      }
                      Text(
                        text = msg.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isMine) Color.White else MaterialTheme.colorScheme.onSurface
                      )
                      if (timeStr.isNotBlank()) {
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                          text = timeStr,
                          style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                          color = if (isMine) Color.White.copy(alpha = 0.72f) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                      }
                    }
                  }
                }
              }
            }
          }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

        // Message Input Bar
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          OutlinedTextField(
            value = messageText,
            onValueChange = { messageText = it },
            placeholder = {
              Text(
                text = if (isCandidate) "Message host..." else "Message candidate...",
                style = MaterialTheme.typography.bodyMedium
              )
            },
            maxLines = 3,
            shape = RoundedCornerShape(24.dp),
            colors = OutlinedTextFieldDefaults.colors(
              focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
              unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
            ),
            modifier = Modifier
              .weight(1f)
              .testTag("chat_message_input")
          )

          val canSend = messageText.trim().isNotEmpty()
          Surface(
            shape = CircleShape,
            color = if (canSend) SuccessGreen else MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.size(48.dp)
          ) {
            IconButton(
              onClick = {
                val trimmed = messageText.trim()
                if (trimmed.isNotEmpty()) {
                  onSendMessage(trimmed)
                  messageText = ""
                }
              },
              enabled = canSend,
              modifier = Modifier.size(48.dp).testTag("chat_send_button")
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.Send,
                contentDescription = "Send Message",
                tint = if (canSend) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
              )
            }
          }
        }
      }
    }
  }
}
