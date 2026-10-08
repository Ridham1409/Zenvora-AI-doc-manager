package com.zenvora.app.data.local.storage

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import com.zenvora.app.data.local.db.dao.DocumentDao
import com.zenvora.app.data.local.db.entity.DocumentEntity
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Handles persistent import of user documents via SAF URIs.
 * Never modifies or relocates the original user file (DEC-009).
 */
@Singleton
class DocumentImporter @Inject constructor(
    private val documentDao: DocumentDao
) {
    suspend fun importFromUri(context: Context, uri: Uri): DocumentEntity? {
        try {
            val takeFlags = Intent.FLAG_GRANT_READ_URI_PERMISSION
            context.contentResolver.takePersistableUriPermission(uri, takeFlags)
        } catch (_: Exception) {
            // Some content providers (e.g. temporary camera intents) do not support persistable flags
        }

        var displayName = "Document_${System.currentTimeMillis()}"
        var sizeBytes = 0L

        try {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (cursor.moveToFirst()) {
                    if (nameIndex != -1) {
                        cursor.getString(nameIndex)?.let { if (it.isNotBlank()) displayName = it }
                    }
                    if (sizeIndex != -1) {
                        sizeBytes = cursor.getLong(sizeIndex)
                    }
                }
            }
        } catch (_: Exception) {
            // Fallback to default name if query fails
        }

        val mimeType = context.contentResolver.getType(uri) ?: when {
            displayName.endsWith(".pdf", ignoreCase = true) -> "application/pdf"
            displayName.endsWith(".jpg", ignoreCase = true) || displayName.endsWith(".jpeg", ignoreCase = true) -> "image/jpeg"
            displayName.endsWith(".png", ignoreCase = true) -> "image/png"
            displayName.endsWith(".webp", ignoreCase = true) -> "image/webp"
            else -> "application/octet-stream"
        }

        val categoryId = inferCategory(displayName)
        val documentId = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()

        val entity = DocumentEntity(
            id = documentId,
            uriString = uri.toString(),
            displayName = displayName,
            originalName = displayName,
            mimeType = mimeType,
            sizeBytes = sizeBytes,
            categoryId = categoryId,
            isFavorite = false,
            createdAt = now,
            modifiedAt = now,
            processingStatus = "COMPLETED",
            isDerived = false
        )

        documentDao.insertDocument(entity)
        return entity
    }

    private fun inferCategory(name: String): String {
        val lower = name.lowercase()
        return when {
            lower.contains("passport") || lower.contains("id") || lower.contains("license") || lower.contains("aadhaar") || lower.contains("pan") -> "identity"
            lower.contains("invoice") || lower.contains("bill") || lower.contains("statement") || lower.contains("tax") -> "finance"
            lower.contains("receipt") -> "receipt"
            lower.contains("medical") || lower.contains("health") || lower.contains("doctor") || lower.contains("prescription") -> "medical"
            lower.contains("degree") || lower.contains("diploma") || lower.contains("school") || lower.contains("college") || lower.contains("certificate") -> "education"
            lower.contains("contract") || lower.contains("business") || lower.contains("offer") || lower.contains("salary") -> "business"
            lower.contains("gov") || lower.contains("official") || lower.contains("visa") -> "government"
            else -> "other"
        }
    }
}
