package com.zenvora.app.data.local.storage

import android.content.Context
import android.os.Environment
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 4-Tier File Storage Lifecycle Manager (DEC-009).
 * Guarantees zero-overwrite of original user documents.
 */
@Singleton
class FileStorageManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    val tempDir: File by lazy {
        File(context.cacheDir, "temp").apply { mkdirs() }
    }

    val thumbnailDir: File by lazy {
        File(context.cacheDir, "thumbnails").apply { mkdirs() }
    }

    val derivedDir: File by lazy {
        val documentsFolder = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS)
        File(documentsFolder, "Zenvora").apply { mkdirs() }
    }

    fun getCollisionSafeName(dir: File, baseName: String, extension: String): String {
        val cleanBase = baseName.replace(Regex("[/\\\\:*?\"<>|]"), "_").trim()
        val cleanExt = if (extension.startsWith(".")) extension else ".$extension"
        var candidate = "$cleanBase$cleanExt"
        var counter = 1

        while (File(dir, candidate).exists()) {
            candidate = "$cleanBase ($counter)$cleanExt"
            counter++
        }
        return candidate
    }

    fun clearTempFiles() {
        tempDir.listFiles()?.forEach { file ->
            try {
                file.deleteRecursively()
            } catch (_: Exception) {
                // Best-effort cleanup
            }
        }
    }

    fun clearThumbnailCache() {
        thumbnailDir.listFiles()?.forEach { file ->
            try {
                file.delete()
            } catch (_: Exception) {
                // Best-effort cleanup
            }
        }
    }
}
