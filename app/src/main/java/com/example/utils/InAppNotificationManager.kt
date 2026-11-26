package com.example.utils

import android.content.Context
import android.content.SharedPreferences
import com.example.data.model.InAppNotification
import com.example.data.model.NotificationType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

object InAppNotificationManager {

  private const val PREFS_NAME = "esports_in_app_notifications"
  private const val KEY_NOTIFICATIONS = "notifications_json"

  private val _notifications = MutableStateFlow<List<InAppNotification>>(emptyList())
  val notifications: StateFlow<List<InAppNotification>> = _notifications.asStateFlow()

  private val _unreadCount = MutableStateFlow(0)
  val unreadCount: StateFlow<Int> = _unreadCount.asStateFlow()

  private var isInitialized = false

  fun init(context: Context) {
    if (isInitialized) return
    isInitialized = true
    loadNotifications(context)
  }

  @Synchronized
  private fun loadNotifications(context: Context) {
    val prefs = getPrefs(context)
    val jsonStr = prefs.getString(KEY_NOTIFICATIONS, null)

    val list = mutableListOf<InAppNotification>()
    if (jsonStr.isNullOrBlank()) {
      list.addAll(createInitialDemoNotifications())
      saveNotifications(context, list)
    } else {
      try {
        val jsonArray = JSONArray(jsonStr)
        for (i in 0 until jsonArray.length()) {
          val obj = jsonArray.getJSONObject(i)
          val typeStr = obj.optString("type", NotificationType.SYSTEM.name)
          val type = try {
            NotificationType.valueOf(typeStr)
          } catch (_: Exception) {
            NotificationType.SYSTEM
          }
          list.add(
            InAppNotification(
              id = obj.getString("id"),
              title = obj.getString("title"),
              message = obj.getString("message"),
              timestamp = obj.optLong("timestamp", System.currentTimeMillis()),
              type = type,
              isRead = obj.optBoolean("isRead", false),
              actionTag = obj.optString("actionTag", "")
            )
          )
        }
      } catch (e: Exception) {
        android.util.Log.e("NotificationManager", "Error parsing notifications", e)
      }
      if (list.isEmpty()) {
        list.addAll(createInitialDemoNotifications())
        saveNotifications(context, list)
      }
    }

    val sorted = list.sortedByDescending { it.timestamp }
    _notifications.value = sorted
    _unreadCount.value = sorted.count { !it.isRead }
  }

  private fun createInitialDemoNotifications(): List<InAppNotification> {
    return listOf(
      InAppNotification(
        id = "notif_schedule_2",
        title = "Match Schedule Update",
        message = "Daily Clash Squad Blitz registration is OPEN! Room ID & Password will be broadcasted 15 mins before match time.",
        timestamp = System.currentTimeMillis() - 5 * 60 * 1000,
        type = NotificationType.MATCH,
        isRead = true
      ),
      InAppNotification(
        id = "notif_welcome_1",
        title = "Welcome Bonus Active",
        message = "₹50,000 tournament wallet funds loaded. Join Free Fire MAX daily matches and custom rooms to win real cash prizes!",
        timestamp = System.currentTimeMillis() - 15 * 60 * 1000,
        type = NotificationType.WALLET,
        isRead = true
      ),
      InAppNotification(
        id = "notif_rule_3",
        title = "Tournament Fair Play Notice",
        message = "Zero tolerance for emulators or hacks. Check match rules and connect Free Fire MAX UID accurately.",
        timestamp = System.currentTimeMillis() - 60 * 60 * 1000,
        type = NotificationType.SYSTEM,
        isRead = true
      )
    )
  }

  fun simulateTestNotification(context: Context) {
    simulateMultipleTestNotifications(context, 1)
  }

  fun simulateMultipleTestNotifications(context: Context, count: Int) {
    val sampleAlerts = listOf(
      Triple("Room ID & Pass Broadcasted", "Free Fire MAX Room ID: 9481203, Password: 8899. Join custom room immediately!", NotificationType.MATCH),
      Triple("Kill Bounty Credited", "₹50 kill reward credited to your wallet for confirmed Booyah!", NotificationType.WALLET),
      Triple("Match Starting in 10 Mins", "Your registered squad match is about to start. Open Free Fire MAX and enter room.", NotificationType.MATCH),
      Triple("Withdrawal Processed", "₹200 UPI withdrawal successfully transferred to your bank account.", NotificationType.WALLET),
      Triple("New Daily Match Open", "Daily Solos Blitz registration open now! ₹500 prize pool.", NotificationType.MATCH)
    )
    for (i in 0 until count) {
      val alert = sampleAlerts[i % sampleAlerts.size]
      val uniqueTitle = if (count > 1) "${alert.first} #${System.currentTimeMillis() % 1000 + i}" else alert.first
      addNotification(context, uniqueTitle, alert.second, alert.third)
    }
  }

  fun resetToDefaultNotifications(context: Context) {
    val list = createInitialDemoNotifications()
    saveNotifications(context, list)
  }

  @Synchronized
  private fun saveNotifications(context: Context, list: List<InAppNotification>) {
    try {
      val jsonArray = JSONArray()
      for (item in list) {
        val obj = JSONObject().apply {
          put("id", item.id)
          put("title", item.title)
          put("message", item.message)
          put("timestamp", item.timestamp)
          put("type", item.type.name)
          put("isRead", item.isRead)
          put("actionTag", item.actionTag)
        }
        jsonArray.put(obj)
      }
      getPrefs(context).edit().putString(KEY_NOTIFICATIONS, jsonArray.toString()).apply()
      val sorted = list.sortedByDescending { it.timestamp }
      _notifications.value = sorted
      _unreadCount.value = sorted.count { !it.isRead }
    } catch (e: Exception) {
      android.util.Log.e("NotificationManager", "Error saving notifications", e)
    }
  }

  fun addNotification(
    context: Context,
    title: String,
    message: String,
    type: NotificationType = NotificationType.SYSTEM,
    actionTag: String = ""
  ) {
    init(context)
    val current = _notifications.value.toMutableList()
    // Avoid rapid duplicate notifications with same title and message within 3 seconds
    val isDuplicate = current.any {
      it.title == title && it.message == message && (System.currentTimeMillis() - it.timestamp) < 3000
    }
    if (isDuplicate) return

    val newNotification = InAppNotification(
      title = title,
      message = message,
      timestamp = System.currentTimeMillis(),
      type = type,
      isRead = false,
      actionTag = actionTag
    )
    current.add(0, newNotification)
    saveNotifications(context, current)
  }

  fun markAsRead(context: Context, id: String) {
    init(context)
    val current = _notifications.value.map {
      if (it.id == id) it.copy(isRead = true) else it
    }
    saveNotifications(context, current)
  }

  fun markAllAsRead(context: Context) {
    init(context)
    val current = _notifications.value.map { it.copy(isRead = true) }
    saveNotifications(context, current)
  }

  fun clearAll(context: Context) {
    saveNotifications(context, emptyList())
  }

  fun deleteNotification(context: Context, id: String) {
    init(context)
    val current = _notifications.value.filter { it.id != id }
    saveNotifications(context, current)
  }

  private fun getPrefs(context: Context): SharedPreferences {
    return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
  }
}
