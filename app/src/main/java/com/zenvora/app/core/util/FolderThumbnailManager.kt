package com.zenvora.app.core.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Manages persistent storage and resolution of folder thumbnail/cover images.
 * Copies user-picked images into app-managed internal storage to guarantee that
 * cover thumbnails survive process termination, reboots, and revoked temporary picker grants.
 */
object FolderThumbnailManager {

    /**
     * Persists a chosen folder cover URI to app-managed internal storage.
     * Returns a persistent `file://` URI string that can be safely loaded across app sessions.
     */
    suspend fun persistFolderCover(
        context: Context,
        sourceUri: Uri,
        folderId: String
    ): String? = withContext(Dispatchers.IO) {
        try {
            // Attempt persistable SAF permission if supported by the provider
            if (sourceUri.scheme == "content") {
                try {
                    context.contentResolver.takePersistableUriPermission(
                        sourceUri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                } catch (_: Exception) {
                    try {
                        context.contentResolver.takePersistableUriPermission(
                            sourceUri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                        )
                    } catch (_: Exception) {}
                }
            }

            // Always copy into app internal storage to guarantee persistence across app restarts
            val coversDir = File(context.filesDir, "folder_covers").apply { mkdirs() }
            val coverFile = File(coversDir, "cover_${folderId}_${System.currentTimeMillis()}.jpg")

            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(coverFile).use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext null

            if (coverFile.exists() && coverFile.length() > 0) {
                // Remove older cover images for this folder
                coversDir.listFiles { _, name ->
                    name.startsWith("cover_${folderId}_") && name != coverFile.name
                }?.forEach { it.delete() }

                Uri.fromFile(coverFile).toString()
            } else {
                null
            }
        } catch (_: Exception) {
            // Fallback to original URI if copy fails
            sourceUri.toString()
        }
    }
}
