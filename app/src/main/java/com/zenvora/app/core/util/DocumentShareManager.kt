package com.zenvora.app.core.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File

/**
 * Android-Safe File Sharing Helper.
 * Strictly uses content:// URIs via FileProvider or grants read URI permissions.
 * Prevents FileUriExposedException and provides seamless sharing to WhatsApp, Drive, Gmail, etc.
 */
object DocumentShareManager {

    fun shareDocument(
        context: Context,
        uriString: String,
        mimeType: String,
        displayName: String
    ): Result<Unit> {
        return runCatching {
            val shareUri: Uri = resolveShareableUri(context, uriString)

            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType.ifBlank { "application/octet-stream" }
                putExtra(Intent.EXTRA_STREAM, shareUri)
                putExtra(Intent.EXTRA_SUBJECT, displayName)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            val chooser = Intent.createChooser(intent, "Share $displayName").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        }
    }

    fun resolveShareableUri(context: Context, uriString: String): Uri {
        val parsedUri = Uri.parse(uriString)

        // If file:// or disk path, convert to FileProvider content:// URI
        if (parsedUri.scheme == "file" || parsedUri.scheme == null) {
            val filePath = parsedUri.path ?: uriString
            val file = File(filePath)
            if (file.exists()) {
                return FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    file
                )
            }
        }

        // If content:// check if it points to a local file in app cache or storage
        if (parsedUri.scheme == "content") {
            // Already a valid content URI from SAF or FileProvider
            return parsedUri
        }

        return parsedUri
    }

    fun viewDocument(
        context: Context,
        uriString: String,
        mimeType: String
    ): Result<Unit> {
        return runCatching {
            val viewUri = resolveShareableUri(context, uriString)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(viewUri, mimeType.ifBlank { "application/octet-stream" })
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }
}
