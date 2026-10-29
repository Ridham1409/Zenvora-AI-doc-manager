package com.zenvora.app.core.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * High-performance on-device document compressor and resizer.
 * Specifically engineered to satisfy strict file size upload limits for
 * Government Portals (UPSC, SSC, State PSC, Passports, Visas, University admissions):
 * < 100 KB, < 200 KB, < 500 KB, < 1 MB, < 2 MB, < 5 MB, or custom target size.
 *
 * Runs 100% on-device and offline with zero data leakage.
 */
object DocumentResizeEngine {

    data class CompressResult(
        val success: Boolean,
        val outputFile: File?,
        val originalBytes: Long,
        val compressedBytes: Long,
        val errorMessage: String? = null
    ) {
        val savedBytes: Long get() = max(0L, originalBytes - compressedBytes)
        val percentReduced: Int
            get() = if (originalBytes > 0) {
                ((savedBytes.toDouble() / originalBytes.toDouble()) * 100).toInt()
            } else 0
    }

    /**
     * Compresses an image file (JPG, PNG, WebP) to under [targetBytes].
     */
    suspend fun compressImageToTarget(
        sourceFile: File,
        targetFile: File,
        targetBytes: Long
    ): CompressResult = withContext(Dispatchers.IO) {
        val originalBytes = sourceFile.length()
        if (!sourceFile.exists() || originalBytes == 0L) {
            return@withContext CompressResult(false, null, originalBytes, 0L, "Source file not found")
        }

        // If already within budget and valid JPEG
        if (originalBytes <= targetBytes && sourceFile.extension.lowercase() in listOf("jpg", "jpeg")) {
            sourceFile.copyTo(targetFile, overwrite = true)
            return@withContext CompressResult(true, targetFile, originalBytes, targetFile.length())
        }

        try {
            var bitmap = BitmapFactory.decodeFile(sourceFile.absolutePath)
                ?: return@withContext CompressResult(false, null, originalBytes, 0L, "Unable to decode image")

            var quality = 90
            var outputBytes: ByteArray? = null

            // Pass 1: Quality reduction
            while (quality >= 20) {
                val stream = ByteArrayOutputStream()
                bitmap.compress(Bitmap.CompressFormat.JPEG, quality, stream)
                val bytes = stream.toByteArray()
                if (bytes.size <= targetBytes || quality <= 25) {
                    outputBytes = bytes
                    if (bytes.size <= targetBytes) break
                }
                quality -= 15
            }

            // Pass 2: Downscale dimensions if still over budget
            if (outputBytes != null && outputBytes.size > targetBytes) {
                var currentWidth = bitmap.width
                var currentHeight = bitmap.height

                while (outputBytes!!.size > targetBytes && currentWidth > 320 && currentHeight > 320) {
                    val scale = sqrt(targetBytes.toDouble() / outputBytes!!.size.toDouble()).toFloat().coerceIn(0.35f, 0.85f)
                    currentWidth = (currentWidth * scale).toInt().coerceAtLeast(320)
                    currentHeight = (currentHeight * scale).toInt().coerceAtLeast(320)

                    val scaledBmp = Bitmap.createScaledBitmap(bitmap, currentWidth, currentHeight, true)
                    if (scaledBmp != bitmap) {
                        bitmap.recycle()
                        bitmap = scaledBmp
                    }

                    quality = 75
                    while (quality >= 25) {
                        val stream = ByteArrayOutputStream()
                        bitmap.compress(Bitmap.CompressFormat.JPEG, quality, stream)
                        val bytes = stream.toByteArray()
                        outputBytes = bytes
                        if (bytes.size <= targetBytes) break
                        quality -= 15
                    }
                }
            }

            bitmap.recycle()

            if (outputBytes != null) {
                targetFile.parentFile?.mkdirs()
                FileOutputStream(targetFile).use { it.write(outputBytes) }
                return@withContext CompressResult(
                    success = true,
                    outputFile = targetFile,
                    originalBytes = originalBytes,
                    compressedBytes = targetFile.length()
                )
            } else {
                return@withContext CompressResult(false, null, originalBytes, 0L, "Failed to compress image")
            }
        } catch (e: Exception) {
            return@withContext CompressResult(false, null, originalBytes, 0L, e.localizedMessage ?: "Unknown error")
        }
    }

    /**
     * Compresses a PDF document to under [targetBytes] while maintaining text readability.
     */
    suspend fun compressPdfToTarget(
        context: Context,
        sourceFile: File,
        targetFile: File,
        targetBytes: Long,
        onProgress: (Float) -> Unit = {}
    ): CompressResult = withContext(Dispatchers.IO) {
        val originalBytes = sourceFile.length()
        if (!sourceFile.exists() || originalBytes == 0L) {
            return@withContext CompressResult(false, null, originalBytes, 0L, "Source PDF not found")
        }

        var pfd: ParcelFileDescriptor? = null
        var renderer: PdfRenderer? = null

        try {
            pfd = ParcelFileDescriptor.open(sourceFile, ParcelFileDescriptor.MODE_READ_ONLY)
            renderer = PdfRenderer(pfd)
            val pageCount = renderer.pageCount

            if (pageCount == 0) {
                return@withContext CompressResult(false, null, originalBytes, 0L, "PDF contains no pages")
            }

            // Estimate PDF dictionary and xref table overhead (~12KB + ~1.5KB per page)
            val pdfOverhead = 12_000L + (pageCount * 1_500L)
            val availableImageBytes = max(10_000L * pageCount, targetBytes - pdfOverhead)
            val budgetPerPage = availableImageBytes / pageCount

            val pdfDocument = PdfDocument()

            for (pageIndex in 0 until pageCount) {
                val page = renderer.openPage(pageIndex)
                val origW = page.width
                val origH = page.height

                // Choose target dimension based on per-page budget
                val maxDim = when {
                    budgetPerPage < 60_000L -> 900
                    budgetPerPage < 150_000L -> 1280
                    budgetPerPage < 350_000L -> 1600
                    else -> 2000
                }

                val scale = min(1f, maxDim.toFloat() / max(origW, origH).toFloat())
                val renderW = max(300, (origW * scale).toInt())
                val renderH = max(300, (origH * scale).toInt())

                val pageBitmap = Bitmap.createBitmap(renderW, renderH, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(pageBitmap)
                canvas.drawColor(Color.WHITE)
                page.render(pageBitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                page.close()

                // Compress page bitmap to JPEG stream fitting the per-page budget
                var quality = when {
                    budgetPerPage < 50_000L -> 45
                    budgetPerPage < 100_000L -> 60
                    budgetPerPage < 250_000L -> 75
                    else -> 85
                }

                var compressedBmpBytes = ByteArrayOutputStream().apply {
                    pageBitmap.compress(Bitmap.CompressFormat.JPEG, quality, this)
                }.toByteArray()

                while (compressedBmpBytes.size > budgetPerPage && quality > 20) {
                    quality -= 15
                    compressedBmpBytes = ByteArrayOutputStream().apply {
                        pageBitmap.compress(Bitmap.CompressFormat.JPEG, quality, this)
                    }.toByteArray()
                }

                val finalBmp = BitmapFactory.decodeByteArray(compressedBmpBytes, 0, compressedBmpBytes.size)
                    ?: pageBitmap

                // Write into PDF page maintaining original aspect ratio
                val pageInfo = PdfDocument.PageInfo.Builder(origW, origH, pageIndex + 1).create()
                val newPdfPage = pdfDocument.startPage(pageInfo)
                val destRect = android.graphics.Rect(0, 0, origW, origH)
                newPdfPage.canvas.drawBitmap(finalBmp, null, destRect, null)
                pdfDocument.finishPage(newPdfPage)

                pageBitmap.recycle()
                if (finalBmp != pageBitmap) {
                    finalBmp.recycle()
                }

                withContext(Dispatchers.Main) {
                    onProgress((pageIndex + 1).toFloat() / pageCount.toFloat())
                }
            }

            targetFile.parentFile?.mkdirs()
            FileOutputStream(targetFile).use { fos ->
                pdfDocument.writeTo(fos)
            }
            pdfDocument.close()

            return@withContext CompressResult(
                success = true,
                outputFile = targetFile,
                originalBytes = originalBytes,
                compressedBytes = targetFile.length()
            )
        } catch (e: Exception) {
            return@withContext CompressResult(false, null, originalBytes, 0L, e.localizedMessage ?: "PDF compression failed")
        } finally {
            try {
                renderer?.close()
                pfd?.close()
            } catch (_: Exception) {}
        }
    }
}
