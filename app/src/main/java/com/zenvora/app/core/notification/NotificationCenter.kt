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
    val type: String = "general",
    val buttonText: String? = null,
    val targetUrl: String? = null,
    val imageUrl: String? = null,
    val bannerStyle: String = "standard" // "standard" | "banner" | "image"
)

object NotificationCenter {
    private const val PREFS_NAME = "zenvora_notifications_pref"
    private const val KEY_NOTIFICATIONS = "notifications_json"
    private const val KEY_DELETED_IDS = "deleted_notification_ids"
    private const val KEY_FIRST_INSTALL_TIME = "first_install_time"

    private val _notifications = MutableStateFlow<List<InAppNotification>>(emptyList())
    val notifications: StateFlow<List<InAppNotification>> = _notifications.asStateFlow()

    private val _unreadCount = MutableStateFlow(0)
    val unreadCount: StateFlow<Int> = _unreadCount.asStateFlow()

    private var prefs: SharedPreferences? = null

    fun initialize(context: Context) {
        if (prefs == null) {
            prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            if (!prefs!!.contains(KEY_FIRST_INSTALL_TIME)) {
                val pkgInstallTime = try {
                    context.applicationContext.packageManager
                        .getPackageInfo(context.applicationContext.packageName, 0)
                        .firstInstallTime
                } catch (_: Exception) {
                    System.currentTimeMillis()
                }
                val baseline = maxOf(pkgInstallTime, System.currentTimeMillis() - 60_000L)
                prefs!!.edit().putLong(KEY_FIRST_INSTALL_TIME, baseline).apply()
            }
            loadNotifications()
        }
    }

    fun reload(context: Context) {
        if (prefs == null) {
            prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        }
        loadNotifications()
    }

    fun syncFromCloud(context: Context) {
        initialize(context)
        try {
            val firestore = com.google.firebase.firestore.FirebaseFirestore.getInstance()
            val uid = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid

            // 1. Sync user-specific inbox notifications (includes targeted tests & personalized pushes)
            if (!uid.isNullOrBlank()) {
                firestore.collection("users")
                    .document(uid)
                    .collection("notifications")
                    .orderBy("timestamp", com.google.firebase.firestore.Query.Direction.DESCENDING)
                    .limit(25)
                    .get()
                    .addOnSuccessListener { userSnap ->
                        if (userSnap != null && !userSnap.isEmpty) {
                            processCloudDocuments(userSnap.documents)
                        }
                    }
            }

            // 2. Sync global / segmented broadcasts
            firestore.collection("notification_broadcasts")
                .orderBy("createdMillis", com.google.firebase.firestore.Query.Direction.DESCENDING)
                .limit(25)
                .get()
                .addOnSuccessListener { snapshot ->
                    if (snapshot != null && !snapshot.isEmpty) {
                        val eligibleDocs = snapshot.documents.filter { doc ->
                            val targetType = doc.getString("targetType") ?: "all"
                            if (targetType == "specific") {
                                val targetIds = doc.get("targetUserIds") as? List<*>
                                uid != null && targetIds?.contains(uid) == true
                            } else {
                                targetType == "all"
                            }
                        }
                        if (eligibleDocs.isNotEmpty()) {
                            processCloudDocuments(eligibleDocs)
                        }
                    }
                }

            // 3. Fallback legacy announcements collection
            firestore.collection("announcements")
                .limit(25)
                .get()
                .addOnSuccessListener { snapshot ->
                    if (snapshot != null && !snapshot.isEmpty) {
                        processCloudDocuments(snapshot.documents)
                    }
                }
        } catch (e: Exception) {
            // Offline or firestore unavailable
        }
    }

    private fun processCloudDocuments(docs: List<com.google.firebase.firestore.DocumentSnapshot>) {
        val currentList = _notifications.value.toMutableList()
        val deletedSet = prefs?.getStringSet(KEY_DELETED_IDS, emptySet()) ?: emptySet()
        val installTime = prefs?.getLong(KEY_FIRST_INSTALL_TIME, 0L) ?: 0L
        var hasNew = false

        for (doc in docs) {
            val title = doc.getString("title") ?: doc.getString("name") ?: continue
            val message = doc.getString("message") ?: doc.getString("body") ?: ""
            val type = doc.getString("type") ?: "general"
            val buttonText = doc.getString("buttonText")
            val targetUrl = doc.getString("targetUrl") ?: doc.getString("actionUrl")
            val imageUrl = doc.getString("imageUrl")?.takeIf { it.isNotBlank() }
            val bannerStyle = doc.getString("bannerStyle")?.takeIf { it.isNotBlank() } ?: "standard"
            val timestamp = doc.getLong("timestamp")
                ?: doc.getLong("createdMillis")
                ?: doc.getTimestamp("createdAt")?.toDate()?.time
                ?: doc.getTimestamp("timestamp")?.toDate()?.time
                ?: 0L

            // Strictly ignore broadcasts created before install time (prevents new users seeing old alerts)
            if (deletedSet.contains(doc.id) || deletedSet.contains("${title}_${message}")) {
                continue
            }
            if (timestamp <= 0L || (installTime > 0L && timestamp < installTime)) {
                continue
            }

            val exists = currentList.any { it.id == doc.id || (it.title == title && it.message == message) }
            if (!exists) {
                val newNotif = InAppNotification(
                    id = doc.id,
                    title = title,
                    message = message,
                    timestamp = timestamp,
                    isRead = false,
                    type = type,
                    buttonText = buttonText,
                    targetUrl = targetUrl,
                    imageUrl = imageUrl,
                    bannerStyle = bannerStyle
                )
                currentList.add(0, newNotif)
                hasNew = true
            }
        }

        if (hasNew) {
            val sorted = currentList.sortedByDescending { it.timestamp }
            _notifications.value = sorted
            updateUnreadCount()
            saveNotifications()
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
                    val id = obj.getString("id")
                    // Purge legacy hardcoded mock welcome notifications
                    if (id == "welcome_1" || id == "welcome_2") {
                        continue
                    }
                    list.add(
                        InAppNotification(
                            id = id,
                            title = obj.getString("title"),
                            message = obj.getString("message"),
                            timestamp = obj.getLong("timestamp"),
                            isRead = obj.getBoolean("isRead"),
                            type = obj.optString("type", "general"),
                            buttonText = if (obj.has("buttonText") && !obj.isNull("buttonText")) obj.getString("buttonText") else null,
                            targetUrl = if (obj.has("targetUrl") && !obj.isNull("targetUrl")) obj.getString("targetUrl") else null,
                            imageUrl = if (obj.has("imageUrl") && !obj.isNull("imageUrl")) obj.getString("imageUrl") else null,
                            bannerStyle = obj.optString("bannerStyle", "standard")
                        )
                    )
                }
            } catch (e: Exception) {
                // Ignore parse errors
            }
        }
        // Zero hardcoded mock notifications: Notification inbox starts empty until authentic FCM/system alerts arrive
        _notifications.value = list
        updateUnreadCount()
        saveNotifications()
    }

    fun addNotification(
        title: String,
        message: String,
        type: String = "general",
        buttonText: String? = null,
        targetUrl: String? = null,
        imageUrl: String? = null,
        bannerStyle: String = "standard"
    ) {
        val newNotif = InAppNotification(
            id = System.currentTimeMillis().toString(),
            title = title,
            message = message,
            timestamp = System.currentTimeMillis(),
            isRead = false,
            type = type,
            buttonText = buttonText,
            targetUrl = targetUrl,
            imageUrl = imageUrl,
            bannerStyle = bannerStyle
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
        val target = _notifications.value.find { it.id == id }
        val updated = _notifications.value.filter { it.id != id }
        _notifications.value = updated
        updateUnreadCount()
        saveNotifications()

        // Persist deleted ID and title_message hash so it is never re-added from cloud sync
        try {
            val deletedSet = (prefs?.getStringSet(KEY_DELETED_IDS, emptySet()) ?: emptySet()).toMutableSet()
            deletedSet.add(id)
            if (target != null) {
                deletedSet.add("${target.title}_${target.message}")
            }
            prefs?.edit()?.putStringSet(KEY_DELETED_IDS, deletedSet)?.apply()
        } catch (e: Exception) {
            // Ignore
        }
    }

    fun deleteAllNotifications() {
        val allNotifs = _notifications.value
        _notifications.value = emptyList()
        updateUnreadCount()
        saveNotifications()

        try {
            val deletedSet = (prefs?.getStringSet(KEY_DELETED_IDS, emptySet()) ?: emptySet()).toMutableSet()
            allNotifs.forEach {
                deletedSet.add(it.id)
                deletedSet.add("${it.title}_${it.message}")
            }
            prefs?.edit()?.putStringSet(KEY_DELETED_IDS, deletedSet)?.apply()
        } catch (e: Exception) {
            // Ignore
        }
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
                if (notif.buttonText != null) {
                    obj.put("buttonText", notif.buttonText)
                }
                if (notif.targetUrl != null) {
                    obj.put("targetUrl", notif.targetUrl)
                }
                if (notif.imageUrl != null) {
                    obj.put("imageUrl", notif.imageUrl)
                }
                obj.put("bannerStyle", notif.bannerStyle)
                array.put(obj)
            }
            prefs?.edit()?.putString(KEY_NOTIFICATIONS, array.toString())?.apply()
        } catch (e: Exception) {
            // Ignore save failure
        }
    }

    fun showSystemNotification(
        context: Context,
        title: String,
        message: String,
        targetUrl: String? = null
    ) {
        try {
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val channelId = "zenvora_reminders_channel"

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    channelId,
                    "Zenvora Reminders & Alerts",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Document expiry reminders and urgent alerts"
                    enableLights(true)
                    enableVibration(true)
                    setShowBadge(true)
                }
                notificationManager.createNotificationChannel(channel)
            }

            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra("OPEN_FROM_NOTIFICATION", true)
                if (!targetUrl.isNullOrBlank()) {
                    putExtra("TARGET_URL", targetUrl)
                }
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                System.currentTimeMillis().toInt(),
                intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )

            val defaultSound = android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_NOTIFICATION)
            val notification = NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.drawable.ic_notification_bell)
                .setContentTitle(title)
                .setContentText(message)
                .setStyle(NotificationCompat.BigTextStyle().bigText(message))
                .setSound(defaultSound)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setDefaults(NotificationCompat.DEFAULT_ALL)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .build()

            notificationManager.notify(System.currentTimeMillis().toInt(), notification)
        } catch (e: Exception) {
            // Notification failed
        }
    }
}
