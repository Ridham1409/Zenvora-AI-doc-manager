package com.zenvora.app.core.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Manages persistent storage and resolution of the user's custom profile avatar.
 * Copies user-picked photos into app-managed internal private storage
 * (context.filesDir/profile/profile_avatar.jpg) to guarantee that the avatar
 * survives process termination, reboots, and revoked temporary picker grants.
 */
object ProfilePhotoManager {

    /**
     * Persists a chosen profile photo URI to app-managed internal storage.
     * Returns a persistent `file://` URI string that can be reliably loaded across app sessions.
     */
    suspend fun persistProfilePhoto(
        context: Context,
        sourceUri: Uri
    ): String? = withContext(Dispatchers.IO) {
        try {
            // If already a local private file in profile directory, return it
            if (sourceUri.scheme == "file") {
                val path = sourceUri.path
                if (path != null) {
                    val file = File(path)
                    if (file.exists() && file.canonicalPath.startsWith(context.filesDir.canonicalPath)) {
                        return@withContext Uri.fromFile(file).toString()
                    }
                }
            }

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

            // Copy into private internal storage
            val profileDir = File(context.filesDir, "profile").apply { mkdirs() }
            val avatarFile = File(profileDir, "profile_avatar.jpg")
            val tempFile = File(profileDir, "profile_avatar_tmp_${System.currentTimeMillis()}.jpg")

            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(tempFile).use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext null

            if (tempFile.exists() && tempFile.length() > 0) {
                if (avatarFile.exists()) {
                    avatarFile.delete()
                }
                tempFile.renameTo(avatarFile)
                return@withContext Uri.fromFile(avatarFile).toString()
            }
            null
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Checks if a local profile avatar exists on disk and returns its file URI.
     */
    fun getLocalAvatarUri(context: Context): String? {
        val avatarFile = File(File(context.filesDir, "profile"), "profile_avatar.jpg")
        return if (avatarFile.exists() && avatarFile.length() > 0) {
            Uri.fromFile(avatarFile).toString()
        } else {
            null
        }
    }
}
