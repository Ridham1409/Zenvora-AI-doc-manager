package com.zenvora.app.core.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import com.zenvora.app.data.local.db.entity.DocumentEntity
import com.zenvora.app.data.local.storage.DocumentImporter
import com.zenvora.app.data.local.storage.ImportResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Universal document format conversion engine.
 * Supports PDF, JPG, and PNG conversions for sharing and permanent saving in the same folder.
 */
enum class DocumentFormat(val extension: String, val mimeType: String, val label: String) {
    PDF("pdf", "application/pdf", "PDF Document (.pdf)"),
    JPG("jpg", "image/jpeg", "JPEG Image (.jpg)"),
    PNG("png", "image/png", "PNG Image (.png)");

    companion object {
        fun fromExtension(ext: String): DocumentFormat {
            return when (ext.lowercase().removePrefix(".")) {
                "pdf" -> PDF
                "png" -> PNG
                else -> JPG
            }
        }

        fun fromFileName(name: String): DocumentFormat {
            val ext = name.substringAfterLast(".", "")
            return fromExtension(ext)
        }

        fun fromDocument(doc: DocumentEntity): DocumentFormat {
            return when {
                doc.mimeType.contains("pdf", ignoreCase = true) || doc.displayName.endsWith(".pdf", ignoreCase = true) -> PDF
                doc.mimeType.contains("png", ignoreCase = true) || doc.displayName.endsWith(".png", ignoreCase = true) -> PNG
                else -> JPG
            }
        }
    }
}

object DocumentFormatConverter {

    /**
     * Resolves the underlying file on disk for a DocumentEntity.
     */
    fun resolveDocumentFile(context: Context, document: DocumentEntity): File? {
        return DocumentActionHelper.resolveLocalFile(context, document.uriString, document.displayName)
    }

    /**
     * Converts a source file to the target format and returns the generated File in cache.
     */
    suspend fun convertFile(
        context: Context,
        sourceFile: File,
        targetFormat: DocumentFormat,
        outputBaseName: String = "converted_${System.currentTimeMillis()}"
    ): File = withContext(Dispatchers.IO) {
        val sourceExt = sourceFile.extension.lowercase()
        val isSourcePdf = sourceExt == "pdf"

        val outputDir = File(context.cacheDir, "doc_conversions").apply { mkdirs() }
        val targetFile = File(outputDir, "${outputBaseName}.${targetFormat.extension}")

        if (targetFile.exists()) {
            targetFile.delete()
        }

        when (targetFormat) {
            DocumentFormat.PDF -> {
                if (isSourcePdf) {
                    sourceFile.copyTo(targetFile, overwrite = true)
                } else {
                    // Convert Image (JPG/PNG) -> PDF
                    val bitmap = BitmapFactory.decodeFile(sourceFile.absolutePath)
                        ?: throw IllegalStateException("Failed to decode source image")
                    try {
                        val pdfDocument = PdfDocument()
                        val pageInfo = PdfDocument.PageInfo.Builder(bitmap.width, bitmap.height, 1).create()
                        val page = pdfDocument.startPage(pageInfo)
                        page.canvas.drawBitmap(bitmap, 0f, 0f, Paint(Paint.FILTER_BITMAP_FLAG))
                        pdfDocument.finishPage(page)

                        FileOutputStream(targetFile).use { out ->
                            pdfDocument.writeTo(out)
                        }
                        pdfDocument.close()
                    } finally {
                        bitmap.recycle()
                    }
                }
            }

            DocumentFormat.JPG -> {
                if (isSourcePdf) {
                    // Convert PDF -> JPG (Page 0 rendered in high fidelity)
                    ParcelFileDescriptor.open(sourceFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                        PdfRenderer(pfd).use { renderer ->
                            if (renderer.pageCount <= 0) {
                                throw IllegalStateException("PDF has no pages")
                            }
                            renderer.openPage(0).use { page ->
                                val scale = 2.0f
                                val width = (page.width * scale).toInt().coerceAtLeast(1)
                                val height = (page.height * scale).toInt().coerceAtLeast(1)
                                val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                                
                                // Render on solid white background
                                val canvas = Canvas(bmp)
                                canvas.drawColor(Color.WHITE)
                                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)

                                FileOutputStream(targetFile).use { out ->
                                    bmp.compress(Bitmap.CompressFormat.JPEG, 92, out)
                                }
                                bmp.recycle()
                            }
                        }
                    }
                } else if (sourceExt == "jpg" || sourceExt == "jpeg") {
                    sourceFile.copyTo(targetFile, overwrite = true)
                } else {
                    // Convert PNG -> JPG with white background
                    val bitmap = BitmapFactory.decodeFile(sourceFile.absolutePath)
                        ?: throw IllegalStateException("Failed to decode PNG image")
                    try {
                        val jpgBmp = Bitmap.createBitmap(bitmap.width, bitmap.height, Bitmap.Config.ARGB_8888)
                        val canvas = Canvas(jpgBmp)
                        canvas.drawColor(Color.WHITE)
                        canvas.drawBitmap(bitmap, 0f, 0f, Paint(Paint.FILTER_BITMAP_FLAG))

                        FileOutputStream(targetFile).use { out ->
                            jpgBmp.compress(Bitmap.CompressFormat.JPEG, 92, out)
                        }
                        jpgBmp.recycle()
                    } finally {
                        bitmap.recycle()
                    }
                }
            }

            DocumentFormat.PNG -> {
                if (isSourcePdf) {
                    // Convert PDF -> PNG (Page 0 rendered in high fidelity)
                    ParcelFileDescriptor.open(sourceFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                        PdfRenderer(pfd).use { renderer ->
                            if (renderer.pageCount <= 0) {
                                throw IllegalStateException("PDF has no pages")
                            }
                            renderer.openPage(0).use { page ->
                                val scale = 2.0f
                                val width = (page.width * scale).toInt().coerceAtLeast(1)
                                val height = (page.height * scale).toInt().coerceAtLeast(1)
                                val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)

                                FileOutputStream(targetFile).use { out ->
                                    bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
                                }
                                bmp.recycle()
                            }
                        }
                    }
                } else if (sourceExt == "png") {
                    sourceFile.copyTo(targetFile, overwrite = true)
                } else {
                    // Convert JPG -> PNG
                    val bitmap = BitmapFactory.decodeFile(sourceFile.absolutePath)
                        ?: throw IllegalStateException("Failed to decode JPG image")
                    try {
                        FileOutputStream(targetFile).use { out ->
                            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                        }
                    } finally {
                        bitmap.recycle()
                    }
                }
            }
        }

        targetFile
    }

    /**
     * Prepares a shareable file for the given DocumentEntity in the requested format.
     * If the document is already in the requested format, the original file is returned directly.
     */
    suspend fun prepareShareFile(
        context: Context,
        document: DocumentEntity,
        targetFormat: DocumentFormat
    ): File? = withContext(Dispatchers.IO) {
        val sourceFile = resolveDocumentFile(context, document) ?: return@withContext null
        val currentFormat = DocumentFormat.fromDocument(document)

        if (currentFormat == targetFormat) {
            return@withContext sourceFile
        }

        val baseName = document.displayName.substringBeforeLast(".")
        val shareName = "${baseName}_share"
        try {
            convertFile(context, sourceFile, targetFormat, outputBaseName = shareName)
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Permanently converts a document and saves it in the EXACT SAME FOLDER as the source document.
     * Inserts the new document entity into Room DB via DocumentImporter so it appears immediately next to the original.
     */
    suspend fun convertAndSaveInSameFolder(
        context: Context,
        document: DocumentEntity,
        targetFormat: DocumentFormat,
        documentImporter: DocumentImporter
    ): ImportResult? = withContext(Dispatchers.IO) {
        val sourceFile = resolveDocumentFile(context, document) ?: return@withContext null
        val baseName = document.displayName.substringBeforeLast(".")
        val targetDisplayName = "${baseName}_converted.${targetFormat.extension}"

        try {
            val convertedCacheFile = convertFile(
                context = context,
                sourceFile = sourceFile,
                targetFormat = targetFormat,
                outputBaseName = "${baseName}_${System.currentTimeMillis()}"
            )

            // Import into the exact same folderId as original document
            documentImporter.importFromUriResult(
                context = context,
                uri = Uri.fromFile(convertedCacheFile),
                customDisplayName = targetDisplayName,
                folderId = document.folderId
            )
        } catch (e: Exception) {
            ImportResult.Error("Conversion failed: ${e.localizedMessage}")
        }
    }
}
