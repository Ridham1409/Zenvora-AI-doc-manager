package com.zenvora.app.data.local.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Entity representing an on-device document expiry reminder.
 * Operates 100% locally with zero cloud transfer for PUC, Driving License,
 * Vehicle Insurance, Passports, Visas, and custom certifications.
 */
@Entity(
    tableName = "document_reminders",
    foreignKeys = [
        ForeignKey(
            entity = DocumentEntity::class,
            parentColumns = ["id"],
            childColumns = ["document_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("document_id"),
        Index("expiry_timestamp"),
        Index("is_dismissed")
    ]
)
data class DocumentReminderEntity(
    @PrimaryKey
    val id: String,
    @ColumnInfo(name = "document_id")
    val documentId: String? = null,
    @ColumnInfo(name = "document_title")
    val documentTitle: String,
    @ColumnInfo(name = "reminder_type")
    val reminderType: String, // "PUC", "DRIVING_LICENSE", "INSURANCE", "PASSPORT", "CUSTOM"
    @ColumnInfo(name = "expiry_timestamp")
    val expiryTimestamp: Long, // Epoch ms of expiry
    @ColumnInfo(name = "is_notified_30_days")
    val isNotified30Days: Boolean = false,
    @ColumnInfo(name = "is_notified_15_days")
    val isNotified15Days: Boolean = false,
    @ColumnInfo(name = "is_notified_7_days")
    val isNotified7Days: Boolean = false,
    @ColumnInfo(name = "is_notified_3_days")
    val isNotified3Days: Boolean = false,
    @ColumnInfo(name = "is_notified_2_days")
    val isNotified2Days: Boolean = false,
    @ColumnInfo(name = "is_notified_1_day")
    val isNotified1Day: Boolean = false,
    @ColumnInfo(name = "is_notified_on_expiry")
    val isNotifiedOnExpiry: Boolean = false,
    @ColumnInfo(name = "is_dismissed")
    val isDismissed: Boolean = false,
    @ColumnInfo(name = "is_pinned_to_home")
    val isPinnedToHome: Boolean = false,
    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis()
)
