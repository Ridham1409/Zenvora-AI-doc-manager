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

    val outputsDir: File by lazy {
        File(context.filesDir, "outputs").apply { mkdirs() }
    }

    val derivedDir: File by lazy {
        outputsDir
    }

    val renderCacheDir: File by lazy {
        File(context.cacheDir, "pdf_renders").apply { mkdirs() }
    }

    fun getToolOutputDir(toolName: String): File {
        val sanitized = toolName.lowercase().replace(Regex("[^a-z0-9_]"), "_")
        return File(outputsDir, sanitized).apply { mkdirs() }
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

    /**
     * Checks if a given URI or path points to an app-private internal file.
     */
    fun isInternalAppFile(uriString: String?): Boolean {
        if (uriString.isNullOrBlank()) return false
        val filesDirPath = context.filesDir.absolutePath
        val cacheDirPath = context.cacheDir.absolutePath
        val uri = android.net.Uri.parse(uriString)
        val path = when (uri.scheme) {
            "file" -> uri.path
            "content" -> if (uri.authority == "${context.packageName}.fileprovider") uri.path else null
            else -> uriString
        } ?: return false
        return path.startsWith(filesDirPath) || path.startsWith(cacheDirPath)
    }

    /**
     * Cleans up any cached thumbnails or render pages associated with a document ID.
     */
    fun deleteAssociatedCache(documentId: String) {
        try {
            File(thumbnailDir, "thumb_$documentId.jpg").takeIf { it.exists() }?.delete()
            File(thumbnailDir, "$documentId.png").takeIf { it.exists() }?.delete()
        } catch (_: Exception) {
            // Best-effort cleanup
        }
    }

    /**
     * Safely deletes physical file.
     * When [onlyInternal] is true (default), external user files referenced via SAF content://
     * are preserved intact, preventing accidental loss of user's original documents.
     */
    fun deleteFile(uriString: String?, onlyInternal: Boolean = true): Boolean {
        if (uriString.isNullOrBlank()) return false
        return try {
            val uri = android.net.Uri.parse(uriString)
            val isInternal = isInternalAppFile(uriString)

            if (onlyInternal && !isInternal) {
                // External file is preserved by design (DEC-009)
                return true
            }

            when (uri.scheme) {
                "file" -> {
                    val path = uri.path ?: return false
                    val file = File(path)
                    if (file.exists()) file.delete() else false
                }
                "content" -> {
                    if (uri.authority == "${context.packageName}.fileprovider" || !onlyInternal) {
                        try {
                            context.contentResolver.delete(uri, null, null) > 0
                        } catch (_: Exception) {
                            false
                        }
                    } else {
                        true
                    }
                }
                else -> {
                    val file = File(uriString)
                    if (file.exists()) file.delete() else false
                }
            }
        } catch (_: Exception) {
            false
        }
    }
}

