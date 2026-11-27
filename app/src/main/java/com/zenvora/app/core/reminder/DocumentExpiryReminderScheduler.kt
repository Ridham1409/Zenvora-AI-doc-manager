package com.zenvora.app.core.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import com.zenvora.app.core.notification.NotificationCenter
import com.zenvora.app.core.telemetry.UserTelemetryManager
import com.zenvora.app.data.local.db.dao.DocumentReminderDao
import com.zenvora.app.data.local.db.entity.DocumentReminderEntity
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Document Expiry Reminder Engine for Zenvora v12.
 * Schedules local Android AlarmManager alerts at 30d (1 month), 15d, 7d (1 week),
 * 3d, 2d, 1d, and expiry day, while syncing lightweight expiry metadata to Firestore
 * for Admin visibility (zero document file bytes leave the device).
 */
object DocumentExpiryReminderScheduler {

    const val ACTION_DOCUMENT_EXPIRY = "com.zenvora.app.ACTION_DOCUMENT_EXPIRY_ALARM"

    const val EXTRA_REMINDER_ID = "extra_reminder_id"
    const val EXTRA_DOCUMENT_ID = "extra_document_id"
    const val EXTRA_DOCUMENT_TITLE = "extra_document_title"
    const val EXTRA_REMINDER_TYPE = "extra_reminder_type"
    const val EXTRA_DAYS_BEFORE = "extra_days_before"

    private const val MS_PER_DAY = 24L * 60L * 60L * 1000L
    private val CHECKPOINT_DAYS = listOf(30, 15, 7, 3, 2, 1, 0)

    data class ScheduledCheckpoint(
        val daysBefore: Int,
        val scheduledAt: Long,
        val scheduledDateStr: String,
        val title: String,
        val body: String,
        val status: String // "scheduled" | "sent" | "skipped_past"
    )

    fun normalizeExpiryTimestamp(expiryTimestamp: Long): Long {
        val cal = java.util.Calendar.getInstance().apply {
            timeInMillis = expiryTimestamp
            if (get(java.util.Calendar.HOUR_OF_DAY) == 0 && get(java.util.Calendar.MINUTE) == 0) {
                set(java.util.Calendar.HOUR_OF_DAY, 9)
                set(java.util.Calendar.MINUTE, 0)
            }
        }
        return cal.timeInMillis
    }

    fun buildScheduledCheckpoints(reminder: DocumentReminderEntity, now: Long = System.currentTimeMillis()): List<ScheduledCheckpoint> {
        val normalizedExpiryMs = normalizeExpiryTimestamp(reminder.expiryTimestamp)
        val sdf = java.text.SimpleDateFormat("dd MMM yyyy, hh:mm a", java.util.Locale.ENGLISH)

        return CHECKPOINT_DAYS.map { daysBefore ->
            val triggerMs = if (daysBefore == 0) {
                if (normalizedExpiryMs <= now && reminder.expiryTimestamp >= now - MS_PER_DAY) now + 10_000L else normalizedExpiryMs
            } else {
                normalizedExpiryMs - (daysBefore.toLong() * MS_PER_DAY)
            }
            val (title, body) = buildNotificationCopy(
                docTitle = reminder.documentTitle,
                reminderType = reminder.reminderType,
                daysBefore = daysBefore
            )
            val alreadyNotified = when (daysBefore) {
                30 -> reminder.isNotified30Days
                15 -> reminder.isNotified15Days
                7 -> reminder.isNotified7Days
                3 -> reminder.isNotified3Days
                2 -> reminder.isNotified2Days
                1 -> reminder.isNotified1Day
                else -> reminder.isNotifiedOnExpiry
            }
            val status = when {
                alreadyNotified -> "sent"
                triggerMs > now -> "scheduled"
                else -> "skipped_past"
            }
            ScheduledCheckpoint(
                daysBefore = daysBefore,
                scheduledAt = triggerMs,
                scheduledDateStr = sdf.format(java.util.Date(triggerMs)),
                title = title,
                body = body,
                status = status
            )
        }
    }

    fun scheduleReminder(context: Context, reminder: DocumentReminderEntity) {
        // Sync lightweight reminder metadata + full scheduled message timeline to Firestore for Admin visibility
        UserTelemetryManager.syncReminderMetadata(reminder)

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val now = System.currentTimeMillis()
        val normalizedExpiryMs = normalizeExpiryTimestamp(reminder.expiryTimestamp)

        val checkpoints = CHECKPOINT_DAYS.map { daysBefore ->
            val triggerMs = if (daysBefore == 0) {
                if (normalizedExpiryMs <= now && reminder.expiryTimestamp >= now - MS_PER_DAY) now + 10_000L else normalizedExpiryMs
            } else {
                normalizedExpiryMs - (daysBefore.toLong() * MS_PER_DAY)
            }
            daysBefore to triggerMs
        }

        for ((daysBefore, triggerTimeMs) in checkpoints) {
            if (triggerTimeMs > now) {
                val pendingIntent = createPendingIntent(context, reminder, daysBefore)
                try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        if (alarmManager.canScheduleExactAlarms()) {
                            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerTimeMs, pendingIntent)
                        } else {
                            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerTimeMs, pendingIntent)
                        }
                    } else {
                        alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerTimeMs, pendingIntent)
                    }
                } catch (e: Exception) {
                    try {
                        alarmManager.set(AlarmManager.RTC_WAKEUP, triggerTimeMs, pendingIntent)
                    } catch (_: Exception) {}
                }
            }
        }
    }

    /**
     * Safety net for OEM battery optimizations (e.g. Samsung/Xiaomi Sleeping Apps):
     * verifies any due or upcoming un-notified checkpoints when the app opens.
     */
    fun checkAndFireDueReminders(context: Context) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val entryPoint = EntryPointAccessors.fromApplication(
                    context.applicationContext,
                    DocumentExpiryEntryPoint::class.java
                )
                val dao = entryPoint.reminderDao()
                val now = System.currentTimeMillis()
                val dueReminders = dao.getPendingDueReminders(now + (30L * MS_PER_DAY))
                for (reminder in dueReminders) {
                    val diffMs = reminder.expiryTimestamp - now
                    val daysLeft = (diffMs / MS_PER_DAY).toInt()
                    val shouldNotifyToday = diffMs <= 0L && !reminder.isNotifiedOnExpiry
                    val shouldNotify1Day = daysLeft == 1 && !reminder.isNotified1Day
                    val shouldNotify2Days = daysLeft == 2 && !reminder.isNotified2Days
                    val shouldNotify3Days = daysLeft == 3 && !reminder.isNotified3Days
                    val shouldNotify7Days = daysLeft in 4..7 && !reminder.isNotified7Days
                    val shouldNotify15Days = daysLeft in 8..15 && !reminder.isNotified15Days
                    val shouldNotify30Days = daysLeft in 16..30 && !reminder.isNotified30Days

                    val milestoneDays = when {
                        shouldNotifyToday -> 0
                        shouldNotify1Day -> 1
                        shouldNotify2Days -> 2
                        shouldNotify3Days -> 3
                        shouldNotify7Days -> 7
                        shouldNotify15Days -> 15
                        shouldNotify30Days -> 30
                        else -> null
                    }

                    if (milestoneDays != null) {
                        val (title, msg) = buildNotificationCopy(
                            docTitle = reminder.documentTitle,
                            reminderType = reminder.reminderType,
                            daysBefore = milestoneDays
                        )
                        val docId = reminder.documentId
                        NotificationCenter.initialize(context)
                        NotificationCenter.addNotification(
                            title = title,
                            message = msg,
                            type = "reminder",
                            buttonText = if (!docId.isNullOrBlank()) "View Document" else "View Reminders",
                            targetUrl = if (!docId.isNullOrBlank()) "zenvora://document/$docId" else "zenvora://reminders"
                        )
                        NotificationCenter.showSystemNotification(
                            context = context,
                            title = title,
                            message = msg,
                            targetUrl = if (!docId.isNullOrBlank()) "zenvora://document/$docId" else "zenvora://reminders"
                        )
                        val updated = when (milestoneDays) {
                            0 -> reminder.copy(isNotifiedOnExpiry = true)
                            1 -> reminder.copy(isNotified1Day = true)
                            2 -> reminder.copy(isNotified2Days = true)
                            3 -> reminder.copy(isNotified3Days = true)
                            7 -> reminder.copy(isNotified7Days = true)
                            15 -> reminder.copy(isNotified15Days = true)
                            30 -> reminder.copy(isNotified30Days = true)
                            else -> reminder
                        }
                        dao.update(updated)
                        UserTelemetryManager.syncReminderMetadata(updated)
                    }
                }

                // Automatic 3-day inactivity nudge for incomplete checklists when no docs were added recently
                checkIncompleteChecklistsInactivityNudge(context, entryPoint, now)
            } catch (_: Exception) {}
        }
    }

    private fun checkIncompleteChecklistsInactivityNudge(
        context: Context,
        entryPoint: DocumentExpiryEntryPoint,
        now: Long
    ) {
        try {
            val checklists = entryPoint.savedChecklistManager().savedChecklists.value
            val incomplete = checklists.filter { chk -> chk.items.any { !it.isPresent } }
            if (incomplete.isEmpty()) return

            val lastDocAt = UserTelemetryManager.getLastLocalDocAddedAt(context)
            val nudgePrefs = context.applicationContext.getSharedPreferences("zenvora_checklist_nudge_prefs", Context.MODE_PRIVATE)
            val threeDaysMs = 3L * MS_PER_DAY

            for (chk in incomplete) {
                val checklistAgeMs = now - chk.createdAt
                val noRecentDocActivity = lastDocAt == 0L || (now - lastDocAt) >= threeDaysMs
                val lastNudgeAt = nudgePrefs.getLong("nudge_${chk.id}", 0L)
                if (checklistAgeMs >= threeDaysMs && noRecentDocActivity && (now - lastNudgeAt) >= threeDaysMs) {
                    val remainingCount = chk.items.count { !it.isPresent }
                    val notifTitle = "Complete Your ${chk.title} Checklist"
                    val notifMsg = "You still have $remainingCount document(s) pending and haven't scanned new docs in 3 days. Scan and complete your ${chk.title} docs now!"
                    NotificationCenter.initialize(context)
                    NotificationCenter.addNotification(
                        title = notifTitle,
                        message = notifMsg,
                        type = "reminder",
                        buttonText = "Open Checklists",
                        targetUrl = "zenvora://checklists"
                    )
                    NotificationCenter.showSystemNotification(
                        context = context,
                        title = notifTitle,
                        message = notifMsg,
                        targetUrl = "zenvora://checklists"
                    )
                    nudgePrefs.edit().putLong("nudge_${chk.id}", now).apply()
                    break // At most 1 inactivity nudge per launch
                }
            }
        } catch (_: Exception) {}
    }

    fun cancelReminder(context: Context, reminderId: String) {
        UserTelemetryManager.deleteReminderMetadata(reminderId)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        for (days in CHECKPOINT_DAYS) {
            val intent = Intent(context, DocumentExpiryAlarmReceiver::class.java).apply {
                action = ACTION_DOCUMENT_EXPIRY
            }
            val requestCode = getRequestCode(reminderId, days)
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pendingIntent != null) {
                alarmManager.cancel(pendingIntent)
                pendingIntent.cancel()
            }
        }
    }

    fun buildNotificationCopy(docTitle: String, reminderType: String, daysBefore: Int): Pair<String, String> {
        val cleanType = reminderType.replace("_", " ")
        return when (daysBefore) {
            30 -> "1 Month Reminder: $docTitle" to "Your $cleanType expires in 30 days. Plan your renewal early."
            15 -> "15-Day Reminder: $docTitle" to "Your $cleanType expires in 15 days. Tap to review document."
            7 -> "1-Week Warning: $docTitle" to "Your $cleanType expires in 7 days. Renew soon to avoid penalties."
            3 -> "Urgent (3 Days Left): $docTitle" to "Only 3 days remaining before your $cleanType expires!"
            2 -> "2 Days Left: $docTitle" to "Your $cleanType expires in 2 days. Keep renewal documents ready."
            1 -> "Expires Tomorrow: $docTitle" to "Your $cleanType expires tomorrow! Renew today."
            else -> "Expired Today: $docTitle" to "Your $cleanType has reached its expiry date. Renew immediately."
        }
    }

    private fun createPendingIntent(
        context: Context,
        reminder: DocumentReminderEntity,
        daysBefore: Int
    ): PendingIntent {
        val intent = Intent(context, DocumentExpiryAlarmReceiver::class.java).apply {
            action = ACTION_DOCUMENT_EXPIRY
            putExtra(EXTRA_REMINDER_ID, reminder.id)
            putExtra(EXTRA_DOCUMENT_ID, reminder.documentId ?: "")
            putExtra(EXTRA_DOCUMENT_TITLE, reminder.documentTitle)
            putExtra(EXTRA_REMINDER_TYPE, reminder.reminderType)
            putExtra(EXTRA_DAYS_BEFORE, daysBefore)
        }
        val requestCode = getRequestCode(reminder.id, daysBefore)
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun getRequestCode(reminderId: String, daysBefore: Int): Int {
        return (reminderId.hashCode() and 0x0FFFFFFF) + daysBefore
    }
}

@EntryPoint
@InstallIn(SingletonComponent::class)
interface DocumentExpiryEntryPoint {
    fun reminderDao(): DocumentReminderDao
    fun documentDao(): com.zenvora.app.data.local.db.dao.DocumentDao
    fun folderDao(): com.zenvora.app.data.local.db.dao.FolderDao
    fun recycleBinManager(): com.zenvora.app.data.local.storage.RecycleBinManager
    fun documentIntelligenceEngine(): com.zenvora.app.core.ai.DocumentIntelligenceEngine
    fun checklistEngine(): com.zenvora.app.core.ai.DocumentChecklistEngine
    fun savedChecklistManager(): com.zenvora.app.data.ai.SavedChecklistManager
}

/**
 * BroadcastReceiver triggered by AlarmManager when an offline document reaches
 * 30d, 15d, 7d, 3d, 2d, 1d, or day-of expiry milestones.
 */
class DocumentExpiryAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != DocumentExpiryReminderScheduler.ACTION_DOCUMENT_EXPIRY) return

        val reminderId = intent.getStringExtra(DocumentExpiryReminderScheduler.EXTRA_REMINDER_ID) ?: return
        val docId = intent.getStringExtra(DocumentExpiryReminderScheduler.EXTRA_DOCUMENT_ID) ?: ""
        val title = intent.getStringExtra(DocumentExpiryReminderScheduler.EXTRA_DOCUMENT_TITLE) ?: "Document"
        val reminderType = intent.getStringExtra(DocumentExpiryReminderScheduler.EXTRA_REMINDER_TYPE) ?: "Document"
        val daysBefore = intent.getIntExtra(DocumentExpiryReminderScheduler.EXTRA_DAYS_BEFORE, 0)

        NotificationCenter.initialize(context)

        val (notificationTitle, notificationMessage) = DocumentExpiryReminderScheduler.buildNotificationCopy(
            docTitle = title,
            reminderType = reminderType,
            daysBefore = daysBefore
        )

        // Add to Notification Center inbox with interactive link button
        NotificationCenter.addNotification(
            title = notificationTitle,
            message = notificationMessage,
            type = "reminder",
            buttonText = "View Document",
            targetUrl = if (docId.isNotBlank()) "zenvora://document/$docId" else null
        )

        // Show local system head-up notification
        NotificationCenter.showSystemNotification(
            context = context,
            title = notificationTitle,
            message = notificationMessage,
            targetUrl = if (docId.isNotBlank()) "zenvora://document/$docId" else null
        )

        // Update database notification status in background
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val entryPoint = EntryPointAccessors.fromApplication(
                    context.applicationContext,
                    DocumentExpiryEntryPoint::class.java
                )
                val dao = entryPoint.reminderDao()
                val entity = dao.getReminderById(reminderId)
                if (entity != null) {
                    val updated = when (daysBefore) {
                        30 -> entity.copy(isNotified30Days = true)
                        15 -> entity.copy(isNotified15Days = true)
                        7 -> entity.copy(isNotified7Days = true)
                        3 -> entity.copy(isNotified3Days = true)
                        2 -> entity.copy(isNotified2Days = true)
                        1 -> entity.copy(isNotified1Day = true)
                        else -> entity.copy(isNotifiedOnExpiry = true)
                    }
                    dao.update(updated)
                    UserTelemetryManager.syncReminderMetadata(updated)
                }
            } catch (_: Exception) {
                // Ignore DB update errors
            } finally {
                pendingResult.finish()
            }
        }
    }
}
