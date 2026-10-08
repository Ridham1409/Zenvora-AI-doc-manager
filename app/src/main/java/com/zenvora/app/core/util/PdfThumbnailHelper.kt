package com.zenvora.app.core.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * On-demand helper to render page 1 of any PDF as a real visual thumbnail.
 */
object PdfThumbnailHelper {

    suspend fun getFirstPageThumbnail(context: Context, uriString: String, targetWidth: Int = 800): Bitmap? {
        return withContext(Dispatchers.IO) {
            try {
                val uri = Uri.parse(uriString)
                val pfd = when (uri.scheme) {
                    "content" -> context.contentResolver.openFileDescriptor(uri, "r")
                    "file" -> ParcelFileDescriptor.open(File(uri.path ?: uriString), ParcelFileDescriptor.MODE_READ_ONLY)
                    else -> {
                        val file = File(uriString)
                        if (file.exists()) ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY) else null
                    }
                } ?: return@withContext null

                val renderer = PdfRenderer(pfd)
                if (renderer.pageCount == 0) {
                    renderer.close()
                    pfd.close()
                    return@withContext null
                }

                val page = renderer.openPage(0)
                val scale = targetWidth.toFloat() / page.width.toFloat()
                val targetHeight = (page.height * scale).toInt().coerceAtLeast(100)
                val bitmap = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bitmap)
                canvas.drawColor(Color.WHITE)
                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                page.close()
                renderer.close()
                pfd.close()
                bitmap
            } catch (_: Exception) {
                null
            }
        }
    }
}
