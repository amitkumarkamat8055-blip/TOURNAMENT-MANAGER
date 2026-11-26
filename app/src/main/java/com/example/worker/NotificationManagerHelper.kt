package com.example.worker

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.Data
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit
import com.example.MainActivity

object NotificationManagerHelper {

    private const val CHANNEL_ID = "match_notifications"

    fun scheduleNotification(context: Context, title: String, message: String, delayMillis: Long, tag: String) {
        val data = Data.Builder()
            .putString("title", title)
            .putString("message", message)
            .build()

        val workRequest = OneTimeWorkRequestBuilder<MatchNotificationWorker>()
            .setInputData(data)
            .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
            .addTag(tag)
            .build()

        WorkManager.getInstance(context).enqueue(workRequest)
    }

    fun showImmediateNotification(context: Context, title: String, message: String) {
        // Also record in-app notification so user can see it in Notification Center
        try {
            val type = when {
                title.contains("Room", ignoreCase = true) || title.contains("Match", ignoreCase = true) -> com.example.data.model.NotificationType.MATCH
                title.contains("Wallet", ignoreCase = true) || title.contains("Payout", ignoreCase = true) || title.contains("Prize", ignoreCase = true) -> com.example.data.model.NotificationType.WALLET
                title.contains("Custom", ignoreCase = true) -> com.example.data.model.NotificationType.CUSTOM_ROOM
                else -> com.example.data.model.NotificationType.SYSTEM
            }
            com.example.utils.InAppNotificationManager.addNotification(context, title, message, type)
        } catch (e: Exception) {
            android.util.Log.e("NotificationHelper", "Failed to add in-app notification", e)
        }

        try {
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Tournament Match Alerts",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Match room ID, password and start alerts"
                    enableVibration(true)
                }
                notificationManager.createNotificationChannel(channel)
            }

            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notificationId = (System.currentTimeMillis() % 100000).toInt()
            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(com.example.R.drawable.ic_notification)
                .setContentTitle(title)
                .setContentText(message)
                .setStyle(NotificationCompat.BigTextStyle().bigText(message))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .build()

            notificationManager.notify(notificationId, notification)
        } catch (e: Exception) {
            val data = Data.Builder()
                .putString("title", title)
                .putString("message", message)
                .build()

            val workRequest = OneTimeWorkRequestBuilder<MatchNotificationWorker>()
                .setInputData(data)
                .build()

            WorkManager.getInstance(context).enqueue(workRequest)
        }
    }

    fun showImmediateNotificationOnce(context: Context, key: String, title: String, message: String): Boolean {
        val prefs = context.getSharedPreferences("room_broadcast_notifications", Context.MODE_PRIVATE)
        if (prefs.getBoolean(key, false)) {
            return false
        }
        showImmediateNotification(context, title, message)
        prefs.edit().putBoolean(key, true).apply()
        return true
    }
}
