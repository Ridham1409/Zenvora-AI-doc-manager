package com.zenvora.app.core.util

import android.content.Context
import android.graphics.Bitmap

/**
 * On-demand helper to render page 1 of any PDF as a real visual thumbnail.
 * Delegates to [DocumentThumbnailHelper] with memory-safe LRU caching.
 */
object PdfThumbnailHelper {

    suspend fun getFirstPageThumbnail(context: Context, uriString: String, targetWidth: Int = 800): Bitmap? {
        return DocumentThumbnailHelper.getThumbnail(
            context = context,
            uriString = uriString,
            mimeType = "application/pdf",
            targetWidth = targetWidth
        )
    }
}
