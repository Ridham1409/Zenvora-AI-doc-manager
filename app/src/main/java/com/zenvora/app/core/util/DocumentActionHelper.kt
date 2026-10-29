package com.zenvora.app.core.util

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.provider.MediaStore
import android.widget.Toast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

/**
 * Universal Action Helper for Documents.
 * Provides Email sending, Printing, Saving to Gallery, and Saving to Downloads Storage.
 */
object DocumentActionHelper {

    /**
     * Resolves local File or copies to a cache file if URI is a content URI.
     */
    fun resolveLocalFile(context: Context, uriString: String, displayName: String): File? {
        val parsed = Uri.parse(uriString)
        if (parsed.scheme == "file" || parsed.scheme == null) {
            val f = File(parsed.path ?: uriString)
            if (f.exists()) return f
        }
        val direct = File(uriString)
        if (direct.exists()) return direct

        if (parsed.scheme == "content") {
            return runCatching {
                val ext = when {
                    displayName.endsWith(".pdf", ignoreCase = true) || uriString.contains("pdf", ignoreCase = true) -> "pdf"
                    displayName.endsWith(".png", ignoreCase = true) || uriString.contains("png", ignoreCase = true) -> "png"
                    else -> "jpg"
                }
                val temp = File(context.cacheDir, "action_${System.currentTimeMillis()}.$ext")
                context.contentResolver.openInputStream(parsed)?.use { input ->
                    temp.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }
                if (temp.exists() && temp.length() > 0) temp else null
            }.getOrNull()
        }
        return null
    }

    /**
     * Sends the document as an attachment using default email client or intent chooser.
     */
    fun sendEmail(context: Context, uriString: String, mimeType: String, displayName: String) {
        try {
            val shareUri = DocumentShareManager.resolveShareableUri(context, uriString)
            val resolvedMime = DocumentShareManager.resolveMimeType(uriString, mimeType)

            val intent = Intent(Intent.ACTION_SEND).apply {
                type = resolvedMime.ifBlank { "application/octet-stream" }
                putExtra(Intent.EXTRA_SUBJECT, displayName)
                putExtra(Intent.EXTRA_TEXT, "Sending document: $displayName (Shared via Zenvora AI)")
                putExtra(Intent.EXTRA_STREAM, shareUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, "Send Email")
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
        } catch (e: Exception) {
            Toast.makeText(context, "Cannot open email client: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * Prints document via Android PrintManager. Supports both PDFs and Images.
     */
    fun printDocument(context: Context, uriString: String, displayName: String) {
        try {
            val file = resolveLocalFile(context, uriString, displayName)
            if (file == null || !file.exists()) {
                Toast.makeText(context, "Document file not accessible for printing", Toast.LENGTH_SHORT).show()
                return
            }

            val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
            if (printManager == null) {
                Toast.makeText(context, "Printing not supported on this device", Toast.LENGTH_SHORT).show()
                return
            }

            val isPdf = file.extension.equals("pdf", ignoreCase = true) || displayName.endsWith(".pdf", ignoreCase = true)

            val printAdapter = object : PrintDocumentAdapter() {
                override fun onLayout(
                    oldAttributes: PrintAttributes?,
                    newAttributes: PrintAttributes?,
                    cancellationSignal: CancellationSignal?,
                    callback: LayoutResultCallback?,
                    extras: Bundle?
                ) {
                    if (cancellationSignal?.isCanceled == true) {
                        callback?.onLayoutCancelled()
                        return
                    }
                    val info = PrintDocumentInfo.Builder(displayName)
                        .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                        .setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
                        .build()
                    callback?.onLayoutFinished(info, true)
                }

                override fun onWrite(
                    pages: Array<out PageRange>?,
                    destination: ParcelFileDescriptor?,
                    cancellationSignal: CancellationSignal?,
                    callback: WriteResultCallback?
                ) {
                    if (destination == null) {
                        callback?.onWriteFailed("Target descriptor is null")
                        return
                    }

                    try {
                        if (isPdf) {
                            FileInputStream(file).use { input ->
                                FileOutputStream(destination.fileDescriptor).use { output ->
                                    input.copyTo(output)
                                }
                            }
                            callback?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                        } else {
                            val bitmap = BitmapFactory.decodeFile(file.absolutePath)
                            if (bitmap == null) {
                                callback?.onWriteFailed("Cannot decode image")
                                return
                            }
                            val pdfDocument = PdfDocument()
                            // Standard ISO A4 dimensions in points: 595 x 842 pt
                            val a4Width = 595
                            val a4Height = 842
                            val isLandscape = bitmap.width > bitmap.height
                            val pageWidth = if (isLandscape) a4Height else a4Width
                            val pageHeight = if (isLandscape) a4Width else a4Height

                            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
                            val page = pdfDocument.startPage(pageInfo)

                            val scale = minOf(pageWidth.toFloat() / bitmap.width, pageHeight.toFloat() / bitmap.height)
                            val scaledW = bitmap.width * scale
                            val scaledH = bitmap.height * scale
                            val dx = (pageWidth - scaledW) / 2f
                            val dy = (pageHeight - scaledH) / 2f

                            val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
                            val matrix = android.graphics.Matrix()
                            matrix.postScale(scale, scale)
                            matrix.postTranslate(dx, dy)
                            page.canvas.drawBitmap(bitmap, matrix, paint)
                            pdfDocument.finishPage(page)
                            FileOutputStream(destination.fileDescriptor).use { out ->
                                pdfDocument.writeTo(out)
                            }
                            pdfDocument.close()
                            bitmap.recycle()
                            callback?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                        }
                    } catch (e: Exception) {
                        callback?.onWriteFailed(e.message)
                    }
                }
            }

            val printJobName = "Zenvora_${displayName.take(25).replace(" ", "_")}"
            val defaultAttributes = PrintAttributes.Builder()
                .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                .setResolution(PrintAttributes.Resolution("zenvora_print", "Zenvora Print", 300, 300))
                .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
                .build()
            printManager.print(printJobName, printAdapter, defaultAttributes)
        } catch (e: Exception) {
            Toast.makeText(context, "Print error: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * Saves document image or rendered PDF preview to MediaStore Gallery (Pictures/Zenvora).
     */
    suspend fun saveToGallery(context: Context, uriString: String, displayName: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val file = resolveLocalFile(context, uriString, displayName)
            if (file == null || !file.exists()) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "Cannot read file to save to gallery", Toast.LENGTH_SHORT).show()
                }
                return@withContext false
            }

            val isPdf = file.extension.equals("pdf", ignoreCase = true) || displayName.endsWith(".pdf", ignoreCase = true)
            val cleanName = displayName.substringBeforeLast(".")

            val targetBitmap: Bitmap? = if (isPdf) {
                try {
                    ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                        PdfRenderer(pfd).use { renderer ->
                            if (renderer.pageCount > 0) {
                                renderer.openPage(0).use { page ->
                                    val bmp = Bitmap.createBitmap(page.width * 2, page.height * 2, Bitmap.Config.ARGB_8888)
                                    page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                    bmp
                                }
                            } else null
                        }
                    }
                } catch (_: Exception) { null }
            } else {
                BitmapFactory.decodeFile(file.absolutePath)
            }

            if (targetBitmap == null) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "Could not render image for gallery", Toast.LENGTH_SHORT).show()
                }
                return@withContext false
            }

            val resolver = context.contentResolver
            val contentValues = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, "${cleanName}_${System.currentTimeMillis()}.jpg")
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Zenvora")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }

            val insertedUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
            if (insertedUri != null) {
                resolver.openOutputStream(insertedUri)?.use { out ->
                    targetBitmap.compress(Bitmap.CompressFormat.JPEG, 95, out)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    contentValues.clear()
                    contentValues.put(MediaStore.Images.Media.IS_PENDING, 0)
                    resolver.update(insertedUri, contentValues, null, null)
                }
                targetBitmap.recycle()
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "Saved to Gallery (Pictures/Zenvora)", Toast.LENGTH_SHORT).show()
                }
                true
            } else {
                targetBitmap.recycle()
                false
            }
        } catch (e: Exception) {
            withContext(Dispatchers.Main) {
                Toast.makeText(context, "Failed to save to Gallery: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
            }
            false
        }
    }

    /**
     * Saves/Exports document to Downloads folder (Downloads/Zenvora).
     */
    suspend fun saveToStorage(context: Context, uriString: String, displayName: String, mimeType: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val file = resolveLocalFile(context, uriString, displayName)
            if (file == null || !file.exists()) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "Cannot read file to export", Toast.LENGTH_SHORT).show()
                }
                return@withContext false
            }

            val resolver = context.contentResolver
            val resolvedMime = DocumentShareManager.resolveMimeType(uriString, mimeType)

            val uri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val contentValues = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, displayName)
                    put(MediaStore.Downloads.MIME_TYPE, resolvedMime)
                    put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/Zenvora")
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val insertedUri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)
                if (insertedUri != null) {
                    resolver.openOutputStream(insertedUri)?.use { out ->
                        FileInputStream(file).use { input ->
                            input.copyTo(out)
                        }
                    }
                    contentValues.clear()
                    contentValues.put(MediaStore.Downloads.IS_PENDING, 0)
                    resolver.update(insertedUri, contentValues, null, null)
                }
                insertedUri
            } else {
                @Suppress("DEPRECATION")
                val downloadsDir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "Zenvora")
                if (!downloadsDir.exists()) downloadsDir.mkdirs()
                val destFile = File(downloadsDir, displayName)
                FileInputStream(file).use { input ->
                    FileOutputStream(destFile).use { output ->
                        input.copyTo(output)
                    }
                }
                Uri.fromFile(destFile)
            }

            if (uri != null) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "Saved to Downloads/Zenvora", Toast.LENGTH_SHORT).show()
                }
                true
            } else {
                false
            }
        } catch (e: Exception) {
            withContext(Dispatchers.Main) {
                Toast.makeText(context, "Failed to save: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
            }
            false
        }
    }
}
