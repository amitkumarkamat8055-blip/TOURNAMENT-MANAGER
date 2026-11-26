package com.example.data.model

enum class NotificationType(val label: String) {
  MATCH("Match Alert"),
  WALLET("Wallet Update"),
  CUSTOM_ROOM("Custom Room"),
  SYSTEM("System Notice")
}

data class InAppNotification(
  val id: String = java.util.UUID.randomUUID().toString(),
  val title: String,
  val message: String,
  val timestamp: Long = System.currentTimeMillis(),
  val type: NotificationType = NotificationType.SYSTEM,
  val isRead: Boolean = false,
  val actionTag: String = ""
)
