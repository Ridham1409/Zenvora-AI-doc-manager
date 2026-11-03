package com.zenvora.app.core.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.zenvora.app.MainActivity
import com.zenvora.app.R
import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

data class InAppNotification(
    val id: String = System.currentTimeMillis().toString(),
    val title: String,
    val message: String,
    val timestamp: Long = System.currentTimeMillis(),
    val isRead: Boolean = false,
    val type: String = "general"
)

object NotificationCenter {
    private const val PREFS_NAME = "zenvora_notifications_pref"
    private const val KEY_NOTIFICATIONS = "notifications_json"

    private val _notifications = MutableStateFlow<List<InAppNotification>>(emptyList())
    val notifications: StateFlow<List<InAppNotification>> = _notifications.asStateFlow()

    private val _unreadCount = MutableStateFlow(0)
    val unreadCount: StateFlow<Int> = _unreadCount.asStateFlow()

    private var prefs: SharedPreferences? = null

    fun initialize(context: Context) {
        if (prefs == null) {
            prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            loadNotifications()
        }
    }

    private fun loadNotifications() {
        val jsonStr = prefs?.getString(KEY_NOTIFICATIONS, null)
        val list = mutableListOf<InAppNotification>()
        if (!jsonStr.isNullOrBlank()) {
            try {
                val array = JSONArray(jsonStr)
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    list.add(
                        InAppNotification(
                            id = obj.getString("id"),
                            title = obj.getString("title"),
                            message = obj.getString("message"),
                            timestamp = obj.getLong("timestamp"),
                            isRead = obj.getBoolean("isRead"),
                            type = obj.optString("type", "general")
                        )
                    )
                }
            } catch (e: Exception) {
                // Ignore parse errors
            }
        } else {
            // Default welcome notifications if empty
            list.add(
                InAppNotification(
                    id = "welcome_1",
                    title = "Your Documents Are Safe 🛡️",
                    message = "All scanned documents, confidential receipts and notes are encrypted on-device. Zero cloud leakage.",
                    timestamp = System.currentTimeMillis(),
                    isRead = false,
                    type = "security"
                )
            )
            list.add(
                InAppNotification(
                    id = "welcome_2",
                    title = "Set Zenvora As Default ⚡",
                    message = "Tap any PDF from WhatsApp or Files and choose 'Open with Zenvora' for instant 5ms viewing.",
                    timestamp = System.currentTimeMillis() - 3600000,
                    isRead = false,
                    type = "tip"
                )
            )
        }
        _notifications.value = list
        updateUnreadCount()
        saveNotifications()
    }

    fun addNotification(title: String, message: String, type: String = "general") {
        val newNotif = InAppNotification(
            id = System.currentTimeMillis().toString(),
            title = title,
            message = message,
            timestamp = System.currentTimeMillis(),
            isRead = false,
            type = type
        )
        val updated = listOf(newNotif) + _notifications.value
        _notifications.value = updated
        updateUnreadCount()
        saveNotifications()
    }

    fun markAsRead(id: String) {
        val updated = _notifications.value.map {
            if (it.id == id) it.copy(isRead = true) else it
        }
        _notifications.value = updated
        updateUnreadCount()
        saveNotifications()
    }

    fun markAllAsRead() {
        val updated = _notifications.value.map { it.copy(isRead = true) }
        _notifications.value = updated
        updateUnreadCount()
        saveNotifications()
    }

    fun deleteNotification(id: String) {
        val updated = _notifications.value.filter { it.id != id }
        _notifications.value = updated
        updateUnreadCount()
        saveNotifications()
    }

    private fun updateUnreadCount() {
        _unreadCount.value = _notifications.value.count { !it.isRead }
    }

    private fun saveNotifications() {
        try {
            val array = JSONArray()
            _notifications.value.take(50).forEach { notif ->
                val obj = JSONObject()
                obj.put("id", notif.id)
                obj.put("title", notif.title)
                obj.put("message", notif.message)
                obj.put("timestamp", notif.timestamp)
                obj.put("isRead", notif.isRead)
                obj.put("type", notif.type)
                array.put(obj)
            }
            prefs?.edit()?.putString(KEY_NOTIFICATIONS, array.toString())?.apply()
        } catch (e: Exception) {
            // Ignore save failure
        }
    }

    fun showSystemNotification(context: Context, title: String, message: String) {
        try {
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val channelId = "zenvora_rewards_channel"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    channelId,
                    "Zenvora Rewards & Quests",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Referral and quest completion rewards"
                    enableVibration(true)
                }
                notificationManager.createNotificationChannel(channel)
            }

            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra("OPEN_FROM_NOTIFICATION", true)
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                (System.currentTimeMillis() % 10000).toInt(),
                intent,
                PendingIntent.FLAG_ONE_SHOT or PendingIntent.FLAG_IMMUTABLE
            )

            val notification = NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle(title)
                .setContentText(message)
                .setStyle(NotificationCompat.BigTextStyle().bigText(message))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setDefaults(NotificationCompat.DEFAULT_ALL)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .build()

            notificationManager.notify((System.currentTimeMillis() % 10000).toInt(), notification)
        } catch (e: Exception) {
            android.util.Log.w("NotificationCenter", "Failed to show system notification: ${e.message}")
        }
    }
}
