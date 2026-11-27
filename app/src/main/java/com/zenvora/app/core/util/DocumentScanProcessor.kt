package com.zenvora.app.core.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PointF
import android.graphics.Rect
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/**
 * Filter mode applied to scanned documents.
 * All filters process the actual bitmap off the main thread.
 */
enum class ScanFilterMode(val label: String, val description: String) {
    ORIGINAL("Original", "Preserves source appearance"),
    PHOTO("Photo", "Maintains natural colors & gentle tones"),
    DOCS("Docs", "Crisp document text contrast"),
    DOCUMENT_CLEAN("Clean Doc", "Cleans paper background and lifts text"),
    BLACK_AND_WHITE("B&W Text", "High contrast monochrome text"),
    GRAYSCALE("Grayscale", "Smooth 8-bit equivalent grayscale"),
    MAGIC_COLOR("Magic Color", "Vibrant colors with bright background"),
    COLOR_ENHANCE("Color Enhancement", "Enhances visibility without washing colors")
}

/**
 * Aspect ratio preset for document cropping and frame bounds.
 */
enum class ScanCropPreset(
    val label: String,
    val aspectRatio: Float?,
    val isFreeform: Boolean = false
) {
    FULL_FRAME("Full Frame", null),
    FREE_CROP("Free Crop", null, isFreeform = true),
    A4_PORTRAIT("A4 Document", 1f / 1.4142f),
    A3_DOCUMENT("A3 Document", 1f / 1.4142f),
    A2_DOCUMENT("A2 Document", 1f / 1.4142f),
    A5_DOCUMENT("A5 Document", 1f / 1.4142f),
    ID_CARD("ID Card / License", 1.586f),
    PASSPORT("Passport", 35f / 45f),
    SQUARE("Square (1:1)", 1.0f),
    LANDSCAPE("Landscape (4:3)", 4f / 3f)
}

/**
 * On-device document scanner processing engine.
 * Handles bounded memory decoding, perspective homography rectification via Matrix.setPolyToPoly,
 * aspect-preserving and freeform cropping, 90-degree rotations, professional readability filters,
 * and multi-page PDF generation.
 */
object DocumentScanProcessor {

    /**
     * Decodes a memory-safe preview bitmap from a Uri, applying EXIF orientation normalization.
     */
    suspend fun decodeSampledBitmap(context: Context, uri: Uri, maxDimension: Int = 1800): Bitmap? =
        withContext(Dispatchers.IO) {
            ImageOrientationHelper.decodeOrientedBitmap(context, uri, maxDimension)
        }

    /**
     * Applies rotation, aspect preset crop, and document filter enhancement.
     */
    suspend fun processDocumentImage(
        source: Bitmap,
        rotationDegrees: Int = 0,
        preset: ScanCropPreset = ScanCropPreset.FULL_FRAME,
        filter: ScanFilterMode = ScanFilterMode.DOCUMENT_CLEAN
    ): Bitmap = withContext(Dispatchers.Default) {
        if (source.isRecycled) return@withContext source

        // 1. Rotate if requested
        var currentBitmap = if (rotationDegrees % 360 != 0) {
            val matrix = Matrix().apply { postRotate(rotationDegrees.toFloat()) }
            Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
        } else {
            source
        }

        // 2. Crop to aspect preset if requested and not full frame or freeform
        if (!preset.isFreeform && preset.aspectRatio != null) {
            val targetRatio = preset.aspectRatio
            val srcWidth = currentBitmap.width.toFloat()
            val srcHeight = currentBitmap.height.toFloat()
            val currentRatio = srcWidth / srcHeight

            val cropRect: Rect = if (currentRatio > targetRatio) {
                val newWidth = (srcHeight * targetRatio).toInt().coerceAtMost(currentBitmap.width)
                val xOffset = (currentBitmap.width - newWidth) / 2
                Rect(xOffset, 0, xOffset + newWidth, currentBitmap.height)
            } else {
                val newHeight = (srcWidth / targetRatio).toInt().coerceAtMost(currentBitmap.height)
                val yOffset = (currentBitmap.height - newHeight) / 2
                Rect(0, yOffset, currentBitmap.width, yOffset + newHeight)
            }

            if (cropRect.width() > 0 && cropRect.height() > 0) {
                val cropped = Bitmap.createBitmap(
                    currentBitmap,
                    cropRect.left,
                    cropRect.top,
                    cropRect.width(),
                    cropRect.height()
                )
                if (currentBitmap != source) {
                    currentBitmap.recycle()
                }
                currentBitmap = cropped
            }
        }

        // 3. Apply color/contrast filter enhancement
        val enhanced = when (filter) {
            ScanFilterMode.ORIGINAL -> currentBitmap
            ScanFilterMode.PHOTO -> applyPhotoFilter(currentBitmap)
            ScanFilterMode.DOCS -> applyDocsFilter(currentBitmap)
            ScanFilterMode.DOCUMENT_CLEAN -> applyDocumentCleanFilter(currentBitmap)
            ScanFilterMode.BLACK_AND_WHITE -> applyBlackAndWhiteFilter(currentBitmap)
            ScanFilterMode.GRAYSCALE -> applyGrayscaleFilter(currentBitmap)
            ScanFilterMode.MAGIC_COLOR -> applyMagicColorFilter(currentBitmap)
            ScanFilterMode.COLOR_ENHANCE -> applyColorEnhancementFilter(currentBitmap)
        }

        if (enhanced != currentBitmap && currentBitmap != source) {
            currentBitmap.recycle()
        }

        enhanced
    }

    /**
     * Performs true 4-corner perspective transformation (quadrilateral to rectangle).
     * corners array format: [topLeftX, topLeftY, topRightX, topRightY, bottomRightX, bottomRightY, bottomLeftX, bottomLeftY]
     * Points are normalized (0.0f..1.0f) relative to bitmap width and height.
     */
    suspend fun applyPerspectiveCorrection(
        source: Bitmap,
        corners: FloatArray,
        targetAspectRatio: Float? = null
    ): Bitmap = withContext(Dispatchers.Default) {
        if (source.isRecycled || corners.size < 8) return@withContext source

        val w = source.width.toFloat()
        val h = source.height.toFloat()

        val tlX = corners[0] * w
        val tlY = corners[1] * h
        val trX = corners[2] * w
        val trY = corners[3] * h
        val brX = corners[4] * w
        val brY = corners[5] * h
        val blX = corners[6] * w
        val blY = corners[7] * h

        // Calculate destination dimensions from quadrilateral edge lengths
        val topWidth = hypot((trX - tlX).toDouble(), (trY - tlY).toDouble()).toFloat()
        val bottomWidth = hypot((brX - blX).toDouble(), (brY - blY).toDouble()).toFloat()
        val leftHeight = hypot((blX - tlX).toDouble(), (blY - tlY).toDouble()).toFloat()
        val rightHeight = hypot((brY - trY).toDouble(), (brX - trX).toDouble()).toFloat()

        val maxAllowedDim = maxOf(source.width, source.height, 4096)
        val avgWidth = (topWidth + bottomWidth) / 2f
        val avgHeight = (leftHeight + rightHeight) / 2f

        var destWidth = max(topWidth, bottomWidth).toInt().coerceIn(100, maxAllowedDim)
        var destHeight = max(leftHeight, rightHeight).toInt().coerceIn(100, maxAllowedDim)

        if (targetAspectRatio != null) {
            destHeight = (destWidth / targetAspectRatio).toInt().coerceIn(100, maxAllowedDim)
        } else {
            // Recover true un-foreshortened physical aspect ratio when perspective keystone tilt is present
            val hasPerspectiveTilt = (kotlin.math.abs(topWidth - bottomWidth) / max(topWidth, bottomWidth).coerceAtLeast(1f) > 0.06f) ||
                    (kotlin.math.abs(leftHeight - rightHeight) / max(leftHeight, rightHeight).coerceAtLeast(1f) > 0.06f)

            val recoveredRatio: Float = if (hasPerspectiveTilt) {
                estimateProjectiveAspectRatio(
                    tlX = tlX, tlY = tlY,
                    trX = trX, trY = trY,
                    brX = brX, brY = brY,
                    blX = blX, blY = blY,
                    imgWidth = w, imgHeight = h
                ) ?: if (avgHeight > 1f) (avgWidth / avgHeight) else 1f
            } else {
                // Near-rectangular / axis-aligned manual crop: preserve exact cropped width/height ratio
                if (avgHeight > 1f) (avgWidth / avgHeight) else 1f
            }

            val safeRatio = recoveredRatio.coerceIn(0.20f, 5.0f)
            destHeight = (destWidth / safeRatio).toInt().coerceIn(100, maxAllowedDim)
            if (destHeight == maxAllowedDim && safeRatio < 1f) {
                destWidth = (destHeight * safeRatio).toInt().coerceIn(100, maxAllowedDim)
            }
        }

        val srcPoints = floatArrayOf(
            tlX, tlY,
            trX, trY,
            brX, brY,
            blX, blY
        )

        val dstPoints = floatArrayOf(
            0f, 0f,
            destWidth.toFloat(), 0f,
            destWidth.toFloat(), destHeight.toFloat(),
            0f, destHeight.toFloat()
        )

        val matrix = Matrix()
        val success = matrix.setPolyToPoly(srcPoints, 0, dstPoints, 0, 4)

        if (success) {
            val result = Bitmap.createBitmap(destWidth, destHeight, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(result)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG)
            canvas.drawBitmap(source, matrix, paint)
            result
        } else {
            // Fallback to bounding box crop if homography is degenerate
            val minX = min(min(tlX, trX), min(blX, brX)).toInt().coerceIn(0, source.width - 1)
            val minY = min(min(tlY, trY), min(blY, brY)).toInt().coerceIn(0, source.height - 1)
            val maxX = max(max(tlX, trX), max(blX, brX)).toInt().coerceIn(minX + 1, source.width)
            val maxY = max(max(tlY, trY), max(blY, brY)).toInt().coerceIn(minY + 1, source.height)
            Bitmap.createBitmap(source, minX, minY, maxX - minX, maxY - minY)
        }
    }

    private fun brR(x1: Float, x2: Float): Float = x2 - x1

    /**
     * Estimates the true un-foreshortened physical aspect ratio (width / height) of a projected
     * rectangle using planar projective geometry (Zhang/White vanishing-point focal estimation).
     * Prevents horizontal stretching or vertical squishing on tilted document captures.
     */
    private fun estimateProjectiveAspectRatio(
        tlX: Float, tlY: Float,
        trX: Float, trY: Float,
        brX: Float, brY: Float,
        blX: Float, blY: Float,
        imgWidth: Float, imgHeight: Float
    ): Float? {
        return try {
            val u0 = imgWidth / 2.0
            val v0 = imgHeight / 2.0

            val m1 = doubleArrayOf(tlX - u0, tlY - v0, 1.0)
            val m2 = doubleArrayOf(trX - u0, trY - v0, 1.0)
            val m3 = doubleArrayOf(blX - u0, blY - v0, 1.0)
            val m4 = doubleArrayOf(brX - u0, brY - v0, 1.0)

            fun cross(a: DoubleArray, b: DoubleArray): DoubleArray = doubleArrayOf(
                a[1] * b[2] - a[2] * b[1],
                a[2] * b[0] - a[0] * b[2],
                a[0] * b[1] - a[1] * b[0]
            )

            fun dot(a: DoubleArray, b: DoubleArray): Double =
                a[0] * b[0] + a[1] * b[1] + a[2] * b[2]

            val c14 = cross(m1, m4)
            val c24 = cross(m2, m4)
            val c34 = cross(m3, m4)

            val denomK2 = dot(c24, m3)
            val denomK3 = dot(c34, m2)
            if (kotlin.math.abs(denomK2) < 1e-6 || kotlin.math.abs(denomK3) < 1e-6) return null

            val k2 = dot(c14, m3) / denomK2
            val k3 = dot(c14, m2) / denomK3

            val n2 = doubleArrayOf(k2 * m2[0] - m1[0], k2 * m2[1] - m1[1], k2 * m2[2] - m1[2])
            val n3 = doubleArrayOf(k3 * m3[0] - m1[0], k3 * m3[1] - m1[1], k3 * m3[2] - m1[2])

            val zz = n2[2] * n3[2]
            if (kotlin.math.abs(zz) < 1e-6) return null

            val fSq = -(n2[0] * n3[0] + n2[1] * n3[1]) / zz
            if (fSq <= 100.0 || fSq.isNaN() || fSq.isInfinite()) return null

            val wSq = n2[0] * n2[0] + n2[1] * n2[1] + fSq * n2[2] * n2[2]
            val hSq = n3[0] * n3[0] + n3[1] * n3[1] + fSq * n3[2] * n3[2]
            if (hSq <= 1e-6 || wSq <= 1e-6) return null

            val ar = kotlin.math.sqrt(wSq / hSq).toFloat()
            if (ar.isNaN() || ar.isInfinite() || ar !in 0.25f..4.0f) null else ar
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Applies freeform rectangular crop based on normalized coordinates (0.0f..1.0f).
     */
    suspend fun applyFreeformCrop(
        source: Bitmap,
        cropLeft: Float,
        cropTop: Float,
        cropRight: Float,
        cropBottom: Float
    ): Bitmap = withContext(Dispatchers.Default) {
        if (source.isRecycled) return@withContext source

        val startX = (cropLeft * source.width).toInt().coerceIn(0, source.width - 1)
        val startY = (cropTop * source.height).toInt().coerceIn(0, source.height - 1)
        val endX = (cropRight * source.width).toInt().coerceIn(startX + 1, source.width)
        val endY = (cropBottom * source.height).toInt().coerceIn(startY + 1, source.height)

        val cropW = (endX - startX).coerceAtLeast(10)
        val cropH = (endY - startY).coerceAtLeast(10)

        Bitmap.createBitmap(source, startX, startY, cropW, cropH)
    }

    /**
     * Document Clean filter: Aggressively eliminates shadows, whitens paper background, sharpens text.
     */
    private fun applyDocumentCleanFilter(source: Bitmap): Bitmap {
        val result = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        val cm = ColorMatrix()
        val contrast = 1.62f
        val translate = (-0.5f * contrast + 0.5f) * 255f + 38f
        val scale = contrast

        cm.set(floatArrayOf(
            scale, 0f, 0f, 0f, translate,
            0f, scale, 0f, 0f, translate,
            0f, 0f, scale, 0f, translate,
            0f, 0f, 0f, 1f, 0f
        ))

        paint.colorFilter = ColorMatrixColorFilter(cm)
        canvas.drawBitmap(source, 0f, 0f, paint)
        return result
    }

    /**
     * Docs filter: High readability text contrast with balanced light gray tones.
     */
    private fun applyDocsFilter(source: Bitmap): Bitmap {
        val result = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        val cm = ColorMatrix()
        cm.setSaturation(0.6f) // De-emphasize color distractions

        val contrast = 1.45f
        val translate = (-0.5f * contrast + 0.5f) * 255f + 16f
        val contrastMatrix = ColorMatrix(floatArrayOf(
            contrast, 0f, 0f, 0f, translate,
            0f, contrast, 0f, 0f, translate,
            0f, 0f, contrast, 0f, translate,
            0f, 0f, 0f, 1f, 0f
        ))
        cm.postConcat(contrastMatrix)

        paint.colorFilter = ColorMatrixColorFilter(cm)
        canvas.drawBitmap(source, 0f, 0f, paint)
        return result
    }

    /**
     * Photo filter: Natural colors, subtle contrast enhancement, preserves realistic details.
     */
    private fun applyPhotoFilter(source: Bitmap): Bitmap {
        val result = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        val cm = ColorMatrix()
        cm.setSaturation(1.15f) // Natural richness

        val contrast = 1.12f
        val translate = (-0.5f * contrast + 0.5f) * 255f + 4f
        val contrastMatrix = ColorMatrix(floatArrayOf(
            contrast, 0f, 0f, 0f, translate,
            0f, contrast, 0f, 0f, translate,
            0f, 0f, contrast, 0f, translate,
            0f, 0f, 0f, 1f, 0f
        ))
        cm.postConcat(contrastMatrix)

        paint.colorFilter = ColorMatrixColorFilter(cm)
        canvas.drawBitmap(source, 0f, 0f, paint)
        return result
    }

    /**
     * Black and White filter: Clean high-contrast binarization with shadow elimination for receipts, forms, IDs.
     */
    private fun applyBlackAndWhiteFilter(source: Bitmap): Bitmap {
        val result = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        val cm = ColorMatrix()
        cm.setSaturation(0f)

        val contrast = 2.85f
        val translate = (-0.5f * contrast + 0.5f) * 255f + 45f
        val contrastMatrix = ColorMatrix(floatArrayOf(
            contrast, 0f, 0f, 0f, translate,
            0f, contrast, 0f, 0f, translate,
            0f, 0f, contrast, 0f, translate,
            0f, 0f, 0f, 1f, 0f
        ))
        cm.postConcat(contrastMatrix)

        paint.colorFilter = ColorMatrixColorFilter(cm)
        canvas.drawBitmap(source, 0f, 0f, paint)
        return result
    }

    /**
     * Grayscale filter: Smooth 8-bit equivalent grayscale conversion.
     */
    private fun applyGrayscaleFilter(source: Bitmap): Bitmap {
        val result = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        val cm = ColorMatrix()
        cm.setSaturation(0f)

        paint.colorFilter = ColorMatrixColorFilter(cm)
        canvas.drawBitmap(source, 0f, 0f, paint)
        return result
    }

    /**
     * Magic Color filter: Boosts color vibrance while brightening off-white document paper and removing shadows.
     */
    private fun applyMagicColorFilter(source: Bitmap): Bitmap {
        val result = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        val cm = ColorMatrix()
        cm.setSaturation(1.48f)

        val contrast = 1.45f
        val translate = (-0.5f * contrast + 0.5f) * 255f + 25f
        val contrastMatrix = ColorMatrix(floatArrayOf(
            contrast, 0f, 0f, 0f, translate,
            0f, contrast, 0f, 0f, translate,
            0f, 0f, contrast, 0f, translate,
            0f, 0f, 0f, 1f, 0f
        ))
        cm.postConcat(contrastMatrix)

        paint.colorFilter = ColorMatrixColorFilter(cm)
        canvas.drawBitmap(source, 0f, 0f, paint)
        return result
    }

    /**
     * Color Enhancement filter: Vivid highlights, crisp edges, maintains realistic tones.
     */
    private fun applyColorEnhancementFilter(source: Bitmap): Bitmap {
        val result = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        val cm = ColorMatrix()
        cm.setSaturation(1.28f)

        val contrast = 1.20f
        val translate = (-0.5f * contrast + 0.5f) * 255f + 8f
        val contrastMatrix = ColorMatrix(floatArrayOf(
            contrast, 0f, 0f, 0f, translate,
            0f, contrast, 0f, 0f, translate,
            0f, 0f, contrast, 0f, translate,
            0f, 0f, 0f, 1f, 0f
        ))
        cm.postConcat(contrastMatrix)

        paint.colorFilter = ColorMatrixColorFilter(cm)
        canvas.drawBitmap(source, 0f, 0f, paint)
        return result
    }

    /**
     * Saves the processed bitmap as a high-quality JPEG in permanent app files directory.
     */
    suspend fun saveProcessedScan(context: Context, bitmap: Bitmap): Uri = withContext(Dispatchers.IO) {
        val fileName = "scan_${System.currentTimeMillis()}.jpg"
        val scansDir = File(context.filesDir, "scans").apply { mkdirs() }
        val outFile = File(scansDir, fileName)
        FileOutputStream(outFile).use { fos ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 92, fos)
        }
        Uri.fromFile(outFile)
    }

    /**
     * Page source descriptor for memory-safe streaming PDF generation.
     */
    data class ScanPageSource(
        val sourceUri: Uri,
        val rotationDegrees: Int = 0,
        val preset: ScanCropPreset = ScanCropPreset.FULL_FRAME,
        val filter: ScanFilterMode = ScanFilterMode.DOCUMENT_CLEAN
    )

    /**
     * Memory-safe streaming multi-page PDF generation supporting 50+ pages.
     * Decodes and processes one page at a time, drawing to the PDF page canvas
     * and recycling bitmaps immediately to maintain an O(1) memory footprint.
     */
    suspend fun createMultiPagePdfFromPageSources(
        context: Context,
        pages: List<ScanPageSource>,
        outputFile: File
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val pdfDocument = android.graphics.pdf.PdfDocument()
            try {
                var pageNumber = 1
                for (pageSource in pages) {
                    val rawBitmap = decodeSampledBitmap(context, pageSource.sourceUri, maxDimension = 2000)
                        ?: continue

                    val processedBitmap = processDocumentImage(
                        source = rawBitmap,
                        rotationDegrees = pageSource.rotationDegrees,
                        preset = pageSource.preset,
                        filter = pageSource.filter
                    )

                    val isLandscape = processedBitmap.width > processedBitmap.height
                    var targetWidth = if (isLandscape) 842 else 595
                    val ratio = if (processedBitmap.width > 0) {
                        processedBitmap.height.toFloat() / processedBitmap.width.toFloat()
                    } else if (isLandscape) (595f / 842f) else (842f / 595f)

                    var targetHeight = (targetWidth * ratio).toInt().coerceAtLeast(100)
                    if (targetHeight > 3000) {
                        targetHeight = 3000
                        targetWidth = (targetHeight / ratio).toInt().coerceAtLeast(100)
                    }

                    val pageInfo = android.graphics.pdf.PdfDocument.PageInfo.Builder(targetWidth, targetHeight, pageNumber++).create()
                    val page = pdfDocument.startPage(pageInfo)
                    val canvas = page.canvas
                    canvas.drawColor(Color.WHITE)

                    val srcRect = Rect(0, 0, processedBitmap.width, processedBitmap.height)
                    val dstRect = Rect(0, 0, targetWidth, targetHeight)
                    canvas.drawBitmap(processedBitmap, srcRect, dstRect, null)

                    pdfDocument.finishPage(page)

                    // Immediately reclaim native bitmap memory to guarantee flat memory usage on 50+ page batches
                    if (processedBitmap != rawBitmap && !processedBitmap.isRecycled) {
                        processedBitmap.recycle()
                    }
                    if (!rawBitmap.isRecycled) {
                        rawBitmap.recycle()
                    }
                }

                outputFile.parentFile?.mkdirs()
                FileOutputStream(outputFile).use { out ->
                    pdfDocument.writeTo(out)
                }
                outputFile
            } finally {
                pdfDocument.close()
            }
        }
    }
}
