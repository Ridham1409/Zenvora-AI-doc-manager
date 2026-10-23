package com.zenvora.app.core.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream

/**
 * High-performance, memory-safe thumbnail generator and cache for Zenvora documents.
 * Generates page-1 previews for PDFs and bounded downscaled previews for images.
 * Employs an in-memory LruCache to prevent redundant I/O and recomposition thrashing.
 * Features a negative cache (failedUriCache) to avoid repeatedly retrying missing or inaccessible files.
 */
object DocumentThumbnailHelper {

    // In-memory cache holding up to 128 rendered thumbnail bitmaps (high-performance fast scroll)
    private val thumbnailCache = object : LruCache<String, Bitmap>(128) {
        override fun entryRemoved(evicted: Boolean, key: String?, oldValue: Bitmap?, newValue: Bitmap?) {
            // Memory is reclaimed safely by GC
        }
    }

    // Negative cache holding up to 128 URIs that failed decoding/reading
    private val failedUriCache = object : LruCache<String, Boolean>(128) {}

    /**
     * Retrieves or generates a bounded thumbnail for a given document URI and MIME type.
     */
    suspend fun getThumbnail(
        context: Context,
        uriString: String,
        mimeType: String,
        targetWidth: Int = 160,
        localCopyPath: String? = null
    ): Bitmap? {
        val cacheKey = "${uriString}_$targetWidth"
        thumbnailCache.get(cacheKey)?.let { return it }

        if (failedUriCache.get(uriString) == true && (localCopyPath == null || failedUriCache.get(localCopyPath) == true)) {
            return null
        }

        return withContext(Dispatchers.IO) {
            try {
                val isPdf = mimeType.contains("pdf", ignoreCase = true) ||
                        uriString.endsWith(".pdf", ignoreCase = true) ||
                        (localCopyPath?.endsWith(".pdf", ignoreCase = true) == true)
                val isImage = mimeType.startsWith("image/", ignoreCase = true) ||
                        uriString.endsWith(".jpg", ignoreCase = true) ||
                        uriString.endsWith(".jpeg", ignoreCase = true) ||
                        uriString.endsWith(".png", ignoreCase = true) ||
                        uriString.endsWith(".webp", ignoreCase = true) ||
                        (localCopyPath?.endsWith(".jpg", ignoreCase = true) == true) ||
                        (localCopyPath?.endsWith(".jpeg", ignoreCase = true) == true) ||
                        (localCopyPath?.endsWith(".png", ignoreCase = true) == true)

                val bitmap = when {
                    isPdf -> renderPdfThumbnail(context, uriString, targetWidth, localCopyPath)
                    isImage -> renderImageThumbnail(context, uriString, targetWidth, localCopyPath)
                    else -> null
                }

                if (bitmap != null) {
                    thumbnailCache.put(cacheKey, bitmap)
                } else {
                    failedUriCache.put(uriString, true)
                    if (!localCopyPath.isNullOrBlank()) failedUriCache.put(localCopyPath, true)
                }
                bitmap
            } catch (_: Exception) {
                failedUriCache.put(uriString, true)
                null
            }
        }
    }

    /**
     * Renders page 1 of a PDF with proper resource cleanup.
     */
    private fun renderPdfThumbnail(
        context: Context,
        uriString: String,
        targetWidth: Int,
        localCopyPath: String? = null
    ): Bitmap? {
        var pfd: ParcelFileDescriptor? = null
        var renderer: PdfRenderer? = null
        var page: PdfRenderer.Page? = null

        fun openPfd(str: String): ParcelFileDescriptor? {
            return try {
                val uri = Uri.parse(str)
                when (uri.scheme) {
                    "content" -> context.contentResolver.openFileDescriptor(uri, "r")
                    "file" -> {
                        val file = File(uri.path ?: str)
                        if (file.exists() && file.canRead()) ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY) else null
                    }
                    else -> {
                        val file = File(str)
                        if (file.exists() && file.canRead()) ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY) else null
                    }
                }
            } catch (_: Exception) {
                null
            }
        }

        return try {
            pfd = openPfd(uriString) ?: (localCopyPath?.let { openPfd(it) }) ?: return null

            renderer = PdfRenderer(pfd)
            if (renderer.pageCount == 0) return null

            page = renderer.openPage(0)
            val scale = targetWidth.toFloat() / page.width.toFloat().coerceAtLeast(1f)
            val targetHeight = (page.height * scale).toInt().coerceAtLeast(60).coerceAtMost(targetWidth * 2)

            val bitmap = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            canvas.drawColor(Color.WHITE)
            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            bitmap
        } catch (_: Exception) {
            null
        } finally {
            try { page?.close() } catch (_: Exception) {}
            try { renderer?.close() } catch (_: Exception) {}
            try { pfd?.close() } catch (_: Exception) {}
        }
    }

    /**
     * Decodes an image using bounded inSampleSize to prevent OutOfMemory errors.
     */
    private fun renderImageThumbnail(
        context: Context,
        uriString: String,
        targetWidth: Int,
        localCopyPath: String? = null
    ): Bitmap? {
        fun openStream(str: String): InputStream? {
            return try {
                val uri = Uri.parse(str)
                when (uri.scheme) {
                    "content" -> context.contentResolver.openInputStream(uri)
                    "file" -> {
                        val file = File(uri.path ?: str)
                        if (file.exists() && file.canRead()) file.inputStream() else null
                    }
                    else -> {
                        val file = File(str)
                        if (file.exists() && file.canRead()) file.inputStream() else null
                    }
                }
            } catch (_: Exception) {
                null
            }
        }

        fun tryStream(): InputStream? = openStream(uriString) ?: (localCopyPath?.let { openStream(it) })

        return try {
            // Pass 1: Decode image dimensions only
            val boundsOptions = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            val stream1 = tryStream() ?: return null
            stream1.use { s ->
                BitmapFactory.decodeStream(s, null, boundsOptions)
            }

            val origWidth = boundsOptions.outWidth
            val origHeight = boundsOptions.outHeight
            if (origWidth <= 0 || origHeight <= 0) return null

            // Compute optimal downsampling factor (power of 2)
            var sampleSize = 1
            while ((origWidth / (sampleSize * 2)) >= targetWidth) {
                sampleSize *= 2
            }

            // Pass 2: Decode downsampled bitmap
            val decodeOptions = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }

            val stream2 = tryStream() ?: return null
            stream2.use { s ->
                BitmapFactory.decodeStream(s, null, decodeOptions)
            }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Invalidates any cached thumbnail for the specified document URI.
     */
    fun invalidate(uriString: String) {
        val prefix = "${uriString}_"
        val keysToRemove = mutableListOf<String>()
        val snapshot = thumbnailCache.snapshot()
        for (key in snapshot.keys) {
            if (key.startsWith(prefix)) {
                keysToRemove.add(key)
            }
        }
        keysToRemove.forEach { thumbnailCache.remove(it) }
        failedUriCache.remove(uriString)
    }
}
