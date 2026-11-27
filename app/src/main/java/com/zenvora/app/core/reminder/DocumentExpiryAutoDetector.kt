package com.zenvora.app.core.reminder

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import com.zenvora.app.core.ai.DocumentIntelligenceEngine
import com.zenvora.app.core.notification.NotificationCenter
import com.zenvora.app.data.local.db.entity.DocumentEntity
import com.zenvora.app.data.local.db.entity.DocumentReminderEntity
import dagger.hilt.android.EntryPointAccessors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

/**
 * Automatically inspects newly imported or OCR-scanned documents for expiry / validity dates
 * and schedules on-device expiry reminders + syncs metadata to Admin Panel.
 */
object DocumentExpiryAutoDetector {

    private const val MS_PER_DAY = 24L * 60L * 60L * 1000L

    /**
     * Analyzes [document]'s extractedText (and filename) for an explicit expiry date.
     * If a valid expiry date is detected and no active reminder exists for this document,
     * automatically inserts a [DocumentReminderEntity] and schedules all 7 alarm checkpoints.
     *
     * Returns the created [DocumentReminderEntity] or null if none detected/already set.
     */
    suspend fun detectAndScheduleIfFound(
        context: Context,
        document: DocumentEntity,
        showToast: Boolean = true
    ): DocumentReminderEntity? {
        val ocrText = document.extractedText?.trim() ?: ""
        if (ocrText.length < 15) return null

        return try {
            val entryPoint = EntryPointAccessors.fromApplication(
                context.applicationContext,
                DocumentExpiryEntryPoint::class.java
            )
            val reminderDao = entryPoint.reminderDao()
            val intelligenceEngine = entryPoint.documentIntelligenceEngine()

            // Skip if document already has an active reminder
            val existing = reminderDao.getRemindersForDocument(document.id)
            if (existing.isNotEmpty()) return null

            // Extract structured fields (uses fast offline parser + cloud AI if configured)
            val structured = intelligenceEngine.extractStructuredData(document, useCloudAiIfAvailable = true)
            val expiryEpoch = DocumentIntelligenceEngine.parseExpiryDateToEpochMs(structured.expiryDate)
                ?: return null

            // Ignore very old historical expiry dates (> 30 days in past) to prevent false alarms on archived scans
            val now = System.currentTimeMillis()
            if (expiryEpoch < now - (30L * MS_PER_DAY)) return null

            val reminderType = DocumentIntelligenceEngine.inferReminderType(
                docType = structured.documentType,
                displayName = document.displayName,
                ocrText = ocrText
            )

            val reminder = DocumentReminderEntity(
                id = UUID.randomUUID().toString(),
                documentId = document.id,
                documentTitle = document.displayName,
                reminderType = reminderType,
                expiryTimestamp = expiryEpoch
            )

            reminderDao.insertOrUpdate(reminder)
            DocumentExpiryReminderScheduler.scheduleReminder(context.applicationContext, reminder)

            reminder
        } catch (_: Exception) {
            null
        }
    }
}
