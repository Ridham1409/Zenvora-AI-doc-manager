package com.zenvora.app.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.zenvora.app.data.local.db.entity.DocumentReminderEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DocumentReminderDao {
    @Query("SELECT * FROM document_reminders WHERE is_dismissed = 0 ORDER BY expiry_timestamp ASC")
    fun getActiveReminders(): Flow<List<DocumentReminderEntity>>

    @Query("SELECT * FROM document_reminders WHERE is_dismissed = 0 ORDER BY expiry_timestamp ASC")
    suspend fun getActiveRemindersSync(): List<DocumentReminderEntity>

    @Query("SELECT * FROM document_reminders WHERE is_dismissed = 0 AND is_pinned_to_home = 1 ORDER BY expiry_timestamp ASC")
    fun getPinnedReminders(): Flow<List<DocumentReminderEntity>>

    @Query("UPDATE document_reminders SET is_pinned_to_home = :pinned WHERE id = :id")
    suspend fun setPinnedToHome(id: String, pinned: Boolean)

    @Query("SELECT * FROM document_reminders WHERE document_id = :docId AND is_dismissed = 0")
    suspend fun getRemindersForDocument(docId: String): List<DocumentReminderEntity>

    @Query("SELECT * FROM document_reminders WHERE id = :id")
    suspend fun getReminderById(id: String): DocumentReminderEntity?

    @Query("SELECT * FROM document_reminders WHERE is_dismissed = 0 AND expiry_timestamp <= :upcomingThreshold")
    suspend fun getPendingDueReminders(upcomingThreshold: Long): List<DocumentReminderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(reminder: DocumentReminderEntity)

    @Update
    suspend fun update(reminder: DocumentReminderEntity)

    @Query("UPDATE document_reminders SET is_dismissed = 1 WHERE id = :id")
    suspend fun dismissReminder(id: String)

    @Query("DELETE FROM document_reminders WHERE id = :id")
    suspend fun deleteReminder(id: String)
}
