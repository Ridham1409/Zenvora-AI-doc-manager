package com.zenvora.app.core.util

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.webkit.MimeTypeMap
import android.widget.Toast
import androidx.core.content.FileProvider
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking

/**
 * Android-Safe File Sharing & Opening Helper.
 * Strictly uses content:// URIs via FileProvider or grants read URI permissions.
 * Prevents FileUriExposedException and resolves "No app available to open this file"
 * by granting read flags, resolving exact MIME types, and providing graceful fallbacks.
 */
object DocumentShareManager {

    /**
     * Resolves a content:// Uri that can be safely shared across package boundaries.
     */
    fun resolveShareableUri(context: Context, uriString: String): Uri {
        val parsedUri = Uri.parse(uriString)

        // If file:// or raw disk path, convert to FileProvider content:// URI
        if (parsedUri.scheme == "file" || parsedUri.scheme == null) {
            val filePath = parsedUri.path ?: uriString
            val file = File(filePath)
            if (file.exists()) {
                return try {
                    FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        file
                    )
                } catch (_: Exception) {
                    parsedUri
                }
            }
        }

        // If scheme is content, check if it points to a local file path inside internal storage
        if (parsedUri.scheme == "content") {
            return parsedUri
        }

        // Fallback: check if uriString is a path on disk
        val directFile = File(uriString)
        if (directFile.exists()) {
            return try {
                FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    directFile
                )
            } catch (_: Exception) {
                parsedUri
            }
        }

        return parsedUri
    }

    /**
     * Resolves the most accurate MIME type for a file path/URI.
     */
    fun resolveMimeType(uriString: String, explicitMimeType: String? = null): String {
        if (!explicitMimeType.isNullOrBlank() && explicitMimeType != "*/*") {
            return explicitMimeType
        }
        val extension = MimeTypeMap.getFileExtensionFromUrl(uriString)
            ?.ifBlank { File(uriString).extension }
            ?: ""
        val resolved = if (extension.isNotBlank()) {
            MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension.lowercase())
        } else null

        return resolved ?: when {
            uriString.endsWith(".pdf", ignoreCase = true) -> "application/pdf"
            uriString.endsWith(".jpg", ignoreCase = true) || uriString.endsWith(".jpeg", ignoreCase = true) -> "image/jpeg"
            uriString.endsWith(".png", ignoreCase = true) -> "image/png"
            uriString.endsWith(".txt", ignoreCase = true) -> "text/plain"
            else -> "application/octet-stream"
        }
    }

    fun shareDocument(
        context: Context,
        uriString: String,
        mimeType: String,
        displayName: String
    ): Result<Unit> {
        return runCatching {
            val resolvedMime = resolveMimeType(uriString, mimeType)
            val shareUri: Uri = if (resolvedMime == "application/pdf") {
                try {
                    val brandedFile = runBlocking(Dispatchers.IO) {
                        PdfBrandingManager.createBrandedPdfCopy(context, uriString, displayName)
                    }
                    if (brandedFile != null && brandedFile.exists()) {
                        FileProvider.getUriForFile(
                            context,
                            "${context.packageName}.fileprovider",
                            brandedFile
                        )
                    } else {
                        resolveShareableUri(context, uriString)
                    }
                } catch (_: Exception) {
                    resolveShareableUri(context, uriString)
                }
            } else {
                resolveShareableUri(context, uriString)
            }

            val intent = Intent(Intent.ACTION_SEND).apply {
                type = resolvedMime
                putExtra(Intent.EXTRA_STREAM, shareUri)
                putExtra(Intent.EXTRA_SUBJECT, displayName)
                val uid = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid ?: ""
                val shareCaption = "📄 Shared via Zenvora AI Document Manager\n⚡ Fast, private document reader and AI assistant!\n👉 Download Zenvora: https://play.google.com/store/apps/details?id=com.xpeartz.zenvora"
                putExtra(Intent.EXTRA_TEXT, shareCaption)
                clipData = ClipData.newRawUri(displayName, shareUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            val chooser = Intent.createChooser(intent, "Share $displayName").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        }
    }

    fun shareMultipleDocuments(
        context: Context,
        uriStrings: List<String>,
        mimeType: String = "*/*",
        title: String = "Share Documents"
    ): Result<Unit> {
        return runCatching {
            require(uriStrings.isNotEmpty()) { "No documents selected to share" }
            val shareUris = ArrayList<Uri>()
            var primaryClip: ClipData? = null

            for ((index, uriStr) in uriStrings.withIndex()) {
                val resolvedMime = resolveMimeType(uriStr)
                val targetUri: Uri = if (resolvedMime == "application/pdf") {
                    try {
                        val brandedFile = runBlocking(Dispatchers.IO) {
                            PdfBrandingManager.createBrandedPdfCopy(context, uriStr, "Document_${index + 1}")
                        }
                        if (brandedFile != null && brandedFile.exists()) {
                            FileProvider.getUriForFile(
                                context,
                                "${context.packageName}.fileprovider",
                                brandedFile
                            )
                        } else {
                            resolveShareableUri(context, uriStr)
                        }
                    } catch (_: Exception) {
                        resolveShareableUri(context, uriStr)
                    }
                } else {
                    resolveShareableUri(context, uriStr)
                }

                shareUris.add(targetUri)
                val itemLabel = "Document_${index + 1}"
                if (primaryClip == null) {
                    primaryClip = ClipData.newRawUri(itemLabel, targetUri)
                } else {
                    primaryClip.addItem(ClipData.Item(targetUri))
                }
            }

            val intent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = if (mimeType.isNotBlank()) mimeType else "*/*"
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, shareUris)
                putExtra(Intent.EXTRA_SUBJECT, title)
                clipData = primaryClip
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            val chooser = Intent.createChooser(intent, title).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        }
    }

    fun viewDocument(
        context: Context,
        uriString: String,
        mimeType: String
    ): Result<Unit> {
        return runCatching {
            val resolvedMime = resolveMimeType(uriString, mimeType)
            val viewUri: Uri = if (resolvedMime == "application/pdf") {
                try {
                    val brandedFile = runBlocking(Dispatchers.IO) {
                        PdfBrandingManager.createBrandedPdfCopy(context, uriString, "Document")
                    }
                    if (brandedFile != null && brandedFile.exists()) {
                        FileProvider.getUriForFile(
                            context,
                            "${context.packageName}.fileprovider",
                            brandedFile
                        )
                    } else {
                        resolveShareableUri(context, uriString)
                    }
                } catch (_: Exception) {
                    resolveShareableUri(context, uriString)
                }
            } else {
                resolveShareableUri(context, uriString)
            }

            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(viewUri, resolvedMime)
                clipData = ClipData.newRawUri("Document", viewUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    /**
     * Opens document in external viewer with full error recovery:
     * 1. Try ACTION_VIEW with resolved content:// Uri and correct MIME.
     * 2. If ActivityNotFoundException:
     *    - If in-app fallback callback provided (e.g. open in-app PDF preview), call it.
     *    - Otherwise, automatically open the Share Chooser as a safe fallback so the user can open it in other apps.
     */
    fun openDocumentWithFallback(
        context: Context,
        uriString: String,
        mimeType: String,
        displayName: String,
        onInAppPreviewFallback: (() -> Unit)? = null
    ) {
        val resolvedMime = resolveMimeType(uriString, mimeType)
        val viewResult = viewDocument(context, uriString, resolvedMime)

        if (viewResult.isFailure) {
            val ex = viewResult.exceptionOrNull()
            if (ex is ActivityNotFoundException || ex is SecurityException) {
                if (onInAppPreviewFallback != null) {
                    onInAppPreviewFallback()
                } else {
                    // Fallback to share chooser
                    Toast.makeText(
                        context,
                        "No app available to open this file. Opening share options...",
                        Toast.LENGTH_SHORT
                    ).show()
                    shareDocument(context, uriString, resolvedMime, displayName)
                }
            } else {
                Toast.makeText(
                    context,
                    "Unable to open file: ${ex?.localizedMessage ?: "Unknown error"}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    /**
     * Exports a document file to a user-selected SAF destination URI.
     */
    fun exportToSaf(context: Context, sourceFile: File, destinationSafUri: Uri): Result<Unit> = runCatching {
        require(sourceFile.exists()) { "Source file does not exist: ${sourceFile.absolutePath}" }
        context.contentResolver.openOutputStream(destinationSafUri)?.use { output ->
            java.io.FileInputStream(sourceFile).use { input ->
                input.copyTo(output, bufferSize = 8192)
            }
        } ?: throw IllegalStateException("Could not open output stream for destination: $destinationSafUri")
    }
}

