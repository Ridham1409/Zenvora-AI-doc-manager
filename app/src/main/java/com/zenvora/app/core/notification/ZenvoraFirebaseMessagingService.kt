package com.zenvora.app.core.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import java.net.HttpURLConnection
import java.net.URL
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.zenvora.app.MainActivity
import com.zenvora.app.R

/**
 * Privacy-compliant Firebase Cloud Messaging Service for Zenvora.
 *
 * Guarantees WhatsApp-style heads-up status bar notifications with sound,
 * vibration, and auto-wake capability even when the application is completely
 * closed or phone is locked.
 *
 * Supports interactive action buttons and custom deep links / target URLs.
 */
class ZenvoraFirebaseMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.d(TAG, "New FCM Token generated: $token")
        syncFcmTokenToFirestore(token)
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)
        Log.d(TAG, "FCM Message received from: ${remoteMessage.from}")

        val title = remoteMessage.notification?.title
            ?: remoteMessage.data["title"]
            ?: "Zenvora Document Manager"
        val body = remoteMessage.notification?.body
            ?: remoteMessage.data["body"]
            ?: "Your documents are securely protected."

        val buttonText = remoteMessage.data["buttonText"]
        val targetUrl = remoteMessage.data["targetUrl"] ?: remoteMessage.data["actionUrl"]
        val imageUrl = remoteMessage.data["imageUrl"]?.takeIf { it.isNotBlank() }
            ?: remoteMessage.notification?.imageUrl?.toString()?.takeIf { it.isNotBlank() }
        val bannerStyle = remoteMessage.data["bannerStyle"]?.takeIf { it.isNotBlank() }
            ?: if (!imageUrl.isNullOrBlank()) "banner" else "standard"

        NotificationCenter.initialize(applicationContext)
        NotificationCenter.addNotification(
            title = title,
            message = body,
            type = remoteMessage.data["actionType"] ?: "general",
            buttonText = buttonText,
            targetUrl = targetUrl,
            imageUrl = imageUrl,
            bannerStyle = bannerStyle
        )

        showSystemNotification(title, body, buttonText, targetUrl, imageUrl, bannerStyle)
    }

    private fun downloadNotificationBitmap(imageUrl: String?): Bitmap? {
        if (imageUrl.isNullOrBlank() || !imageUrl.startsWith("https://")) return null
        return try {
            val conn = (URL(imageUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 3500
                readTimeout = 4500
                doInput = true
                connect()
            }
            if (conn.responseCode in 200..299) {
                conn.inputStream.use { stream ->
                    BitmapFactory.decodeStream(stream)
                }
            } else null
        } catch (_: Exception) {
            null
        }
    }

    private fun showSystemNotification(
        title: String,
        body: String,
        buttonText: String? = null,
        targetUrl: String? = null,
        imageUrl: String? = null,
        bannerStyle: String = "standard"
    ) {
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra("OPEN_FROM_NOTIFICATION", true)
            if (!targetUrl.isNullOrBlank()) {
                putExtra("TARGET_URL", targetUrl)
            }
        }

        val pendingIntent = PendingIntent.getActivity(
            this,
            System.currentTimeMillis().toInt(),
            intent,
            PendingIntent.FLAG_ONE_SHOT or PendingIntent.FLAG_IMMUTABLE
        )

        val channelId = CHANNEL_ID
        val defaultSoundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

        val bitmap = downloadNotificationBitmap(imageUrl)

        val notificationBuilder = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(
                if (bitmap != null) {
                    NotificationCompat.BigPictureStyle()
                        .bigPicture(bitmap)
                        .setBigContentTitle(title)
                        .setSummaryText(body)
                } else {
                    NotificationCompat.BigTextStyle().bigText(body)
                }
            )
            .apply {
                if (bitmap != null && bannerStyle != "banner") {
                    setLargeIcon(bitmap)
                }
            }
            .setAutoCancel(true)
            .setSound(defaultSoundUri)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setContentIntent(pendingIntent)

        // Add custom interactive action button if configured by Admin
        if (!buttonText.isNullOrBlank()) {
            val isSafeExternal = com.zenvora.app.core.security.UriSecurityValidator.isSafeActionUrl(targetUrl) &&
                (targetUrl?.startsWith("https://") == true || targetUrl?.startsWith("market://") == true)
            val actionIntent = if (isSafeExternal && !targetUrl.isNullOrBlank()) {
                Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            } else {
                Intent(this, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    putExtra("OPEN_FROM_NOTIFICATION", true)
                    if (com.zenvora.app.core.security.UriSecurityValidator.isSafeActionUrl(targetUrl) && !targetUrl.isNullOrBlank()) {
                        putExtra("TARGET_URL", targetUrl)
                    }
                }
            }

            val actionPendingIntent = PendingIntent.getActivity(
                this,
                (System.currentTimeMillis() + 1).toInt(),
                actionIntent,
                PendingIntent.FLAG_ONE_SHOT or PendingIntent.FLAG_IMMUTABLE
            )

            notificationBuilder.addAction(
                R.drawable.ic_launcher_foreground,
                buttonText,
                actionPendingIntent
            )
        }

        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Zenvora Announcements & Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Critical document status, updates, and reminders"
                enableLights(true)
                enableVibration(true)
                setShowBadge(true)
            }
            notificationManager.createNotificationChannel(channel)
        }

        notificationManager.notify(System.currentTimeMillis().toInt(), notificationBuilder.build())
    }

    private fun syncFcmTokenToFirestore(token: String) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        try {
            FirebaseFirestore.getInstance()
                .collection("users")
                .document(uid)
                .set(mapOf("fcmToken" to token, "tokenUpdatedAt" to System.currentTimeMillis()), SetOptions.merge())
        } catch (e: Exception) {
            Log.w(TAG, "Failed to sync FCM token: ${e.message}")
        }
    }

    companion object {
        private const val TAG = "ZenvoraFCM"
        const val CHANNEL_ID = "zenvora_notifications_channel"
        const val CHANNEL_NAME = "Zenvora Announcements & Alerts"

        /**
         * Pre-registers the NotificationChannel so Android 8.0+ system tray
         * can deliver heads-up notifications even when app is killed or sleeping.
         */
        fun createNotificationChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Critical document status, updates, and reminders"
                    enableLights(true)
                    enableVibration(true)
                    setShowBadge(true)
                }
                notificationManager?.createNotificationChannel(channel)
            }
        }
    }
}
