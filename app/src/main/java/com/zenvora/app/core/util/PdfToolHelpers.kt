package com.zenvora.app.core.util

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import androidx.compose.ui.geometry.Offset
import java.io.File
import kotlin.math.max
import kotlin.math.min

/**
 * Utility functions for PDF tools:
 * - Page range parsing ("1-3, 5, 8-10")
 * - Screen-to-PDF coordinate mapping with rotation handling
 * - Multi-page collage tile placement math
 */
object PdfToolHelpers {

    /**
     * Parses a user-entered page range string into 0-indexed page indices.
     * Examples:
     * - "1-3, 5, 8-10" -> [0, 1, 2, 4, 7, 8, 9]
     * - "all" -> 0 until totalPages
     * - "2, 4, 6" -> [1, 3, 5]
     * Handles out-of-range numbers, whitespace, empty tokens, and inverted ranges (e.g. "5-3").
     */
    fun parsePageRange(rangeString: String, totalPages: Int): List<Int> {
        if (totalPages <= 0) return emptyList()
        val trimmed = rangeString.trim()
        if (trimmed.equals("all", ignoreCase = true) || trimmed.isBlank()) {
            return (0 until totalPages).toList()
        }

        val indices = sortedSetOf<Int>()
        val tokens = trimmed.split(",", ";")

        for (token in tokens) {
            val part = token.trim()
            if (part.isEmpty()) continue

            if (part.contains("-")) {
                val rangeParts = part.split("-")
                if (rangeParts.size == 2) {
                    val start = rangeParts[0].trim().toIntOrNull()
                    val end = rangeParts[1].trim().toIntOrNull()
                    if (start != null && end != null) {
                        val minP = min(start, end).coerceIn(1, totalPages)
                        val maxP = max(start, end).coerceIn(1, totalPages)
                        for (p in minP..maxP) {
                            indices.add(p - 1) // Convert 1-indexed to 0-indexed
                        }
                    }
                }
            } else {
                val singlePage = part.toIntOrNull()
                if (singlePage != null && singlePage in 1..totalPages) {
                    indices.add(singlePage - 1)
                }
            }
        }

        return indices.toList()
    }

    /**
     * Coordinate mapping result representing an object's position and bounding box in PDF space.
     */
    data class PdfPlacedRect(
        val x: Float,
        val y: Float,
        val width: Float,
        val height: Float
    )

    /**
     * Maps normalized screen coordinates [0.0f..1.0f] to PDF page coordinates.
     * Note: In PDF coordinate systems:
     * - The origin (0, 0) is at the BOTTOM-LEFT of the page.
     * - The Y axis increases UPWARDS towards the top of the page.
     * - Screen coordinates have origin (0, 0) at TOP-LEFT with Y increasing DOWNWARDS.
     *
     * @param normX Normalized horizontal position [0..1] of top-left corner
     * @param normY Normalized vertical position [0..1] of top-left corner
     * @param normWidth Normalized width [0..1]
     * @param normHeight Normalized height [0..1]
     * @param pageRotation Page rotation degrees (0, 90, 180, 270)
     * @param mediaBoxWidth Width of the PDF page media box (in points)
     * @param mediaBoxHeight Height of the PDF page media box (in points)
     */
    fun mapScreenToPdfCoordinates(
        normX: Float,
        normY: Float,
        normWidth: Float,
        normHeight: Float,
        pageRotation: Int = 0,
        mediaBoxWidth: Float,
        mediaBoxHeight: Float
    ): PdfPlacedRect {
        val safeNormX = normX.coerceIn(0f, 1f)
        val safeNormY = normY.coerceIn(0f, 1f)
        val safeNormW = normWidth.coerceIn(0.01f, 1f - safeNormX)
        val safeNormH = normHeight.coerceIn(0.01f, 1f - safeNormY)

        val normRot = ((pageRotation % 360) + 360) % 360

        return when (normRot) {
            0 -> {
                val w = safeNormW * mediaBoxWidth
                val h = safeNormH * mediaBoxHeight
                val x = safeNormX * mediaBoxWidth
                // Invert Y: bottom = mediaBoxHeight - (normY + normHeight) * mediaBoxHeight
                val y = mediaBoxHeight - (safeNormY + safeNormH) * mediaBoxHeight
                PdfPlacedRect(x, y, w, h)
            }
            90 -> {
                // Rotated 90° clockwise: width and height are transposed
                val w = safeNormH * mediaBoxWidth
                val h = safeNormW * mediaBoxHeight
                val x = safeNormY * mediaBoxWidth
                val y = safeNormX * mediaBoxHeight
                PdfPlacedRect(x, y, w, h)
            }
            180 -> {
                val w = safeNormW * mediaBoxWidth
                val h = safeNormH * mediaBoxHeight
                val x = mediaBoxWidth - (safeNormX + safeNormW) * mediaBoxWidth
                val y = safeNormY * mediaBoxHeight
                PdfPlacedRect(x, y, w, h)
            }
            270 -> {
                val w = safeNormH * mediaBoxWidth
                val h = safeNormW * mediaBoxHeight
                val x = mediaBoxWidth - (safeNormY + safeNormH) * mediaBoxWidth
                val y = mediaBoxHeight - (safeNormX + safeNormW) * mediaBoxHeight
                PdfPlacedRect(x, y, w, h)
            }
            else -> {
                val w = safeNormW * mediaBoxWidth
                val h = safeNormH * mediaBoxHeight
                val x = safeNormX * mediaBoxWidth
                val y = mediaBoxHeight - (safeNormY + safeNormH) * mediaBoxHeight
                PdfPlacedRect(x, y, w, h)
            }
        }
    }

    /**
     * Collage layout modes for multi-page PDF collage rendering.
     */
    enum class CollageLayoutMode(val label: String, val columns: Int) {
        GRID_2_COL("2 Columns", 2),
        GRID_2_X_2("2x2 Grid", 2),
        VERTICAL_STACK("Vertical Stack", 1),
        HORIZONTAL_STRIP("Horizontal Strip", 3)
    }

    /**
     * Bounding box of a single page in a collage layout. Pure Kotlin without android.graphics dependencies.
     */
    data class CollageTile(
        val left: Float,
        val top: Float,
        val right: Float,
        val bottom: Float
    ) {
        val width: Float get() = right - left
        val height: Float get() = bottom - top
        val aspectRatio: Float get() = if (height > 0) width / height else 1f
    }

    /**
     * Computes the bounding tile for each page in a collage canvas, preserving each page's aspect ratio.
     * Returns a list of [CollageTile] bounding rectangles for each page within a canvas of [canvasWidth].
     */
    fun computeCollageTiles(
        pageAspectRatios: List<Float>,
        layoutMode: CollageLayoutMode,
        canvasWidth: Int,
        spacingPx: Float,
        outerPaddingPx: Float
    ): Pair<Int, List<CollageTile>> {
        if (pageAspectRatios.isEmpty() || canvasWidth <= 0) return Pair(0, emptyList())

        val cols = when (layoutMode) {
            CollageLayoutMode.VERTICAL_STACK -> 1
            CollageLayoutMode.GRID_2_COL -> 2
            CollageLayoutMode.GRID_2_X_2 -> 2
            CollageLayoutMode.HORIZONTAL_STRIP -> pageAspectRatios.size.coerceAtMost(4).coerceAtLeast(1)
        }

        val availableWidth = canvasWidth - (2 * outerPaddingPx) - ((cols - 1) * spacingPx)
        val cellWidth = max(50f, availableWidth / cols.toFloat())

        val tiles = mutableListOf<CollageTile>()
        val columnY = FloatArray(cols) { outerPaddingPx }

        for (i in pageAspectRatios.indices) {
            val col = when (layoutMode) {
                CollageLayoutMode.VERTICAL_STACK -> 0
                CollageLayoutMode.HORIZONTAL_STRIP -> i % cols
                else -> {
                    if (layoutMode == CollageLayoutMode.GRID_2_X_2) {
                        i % cols
                    } else {
                        var minCol = 0
                        for (c in 1 until cols) {
                            if (columnY[c] < columnY[minCol]) minCol = c
                        }
                        minCol
                    }
                }
            }

            val ratio = pageAspectRatios[i].coerceIn(0.2f, 5.0f)
            val tileHeight = cellWidth / ratio

            val tileX = outerPaddingPx + (col * (cellWidth + spacingPx))
            val tileY = columnY[col]

            tiles.add(CollageTile(tileX, tileY, tileX + cellWidth, tileY + tileHeight))
            columnY[col] = tileY + tileHeight + spacingPx
        }

        val totalHeight = (columnY.maxOrNull() ?: outerPaddingPx) - spacingPx + outerPaddingPx
        val finalCanvasHeight = max(100, totalHeight.toInt())

        return Pair(finalCanvasHeight, tiles)
    }

    /**
     * Creates a high-fidelity rubber stamp bitmap with customizable style, text, color, opacity, and date.
     */
    fun createStampBitmap(
        text: String,
        style: String = "RECTANGLE",
        colorArgb: Int,
        opacity: Float = 0.85f,
        includeDate: Boolean = true,
        dateString: String = "",
        width: Int = 480
    ): Bitmap {
        val height = (width * 0.45f).toInt().coerceAtLeast(100)
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val alphaInt = (opacity * 255).toInt().coerceIn(0, 255)
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorArgb
            this.style = Paint.Style.STROKE
            strokeWidth = 10f
            alpha = alphaInt
        }

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorArgb
            this.style = Paint.Style.FILL
            textAlign = Paint.Align.CENTER
            textSize = if (includeDate && dateString.isNotBlank()) width * 0.14f else width * 0.18f
            isFakeBoldText = true
            alpha = alphaInt
        }

        val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorArgb
            this.style = Paint.Style.FILL
            textAlign = Paint.Align.CENTER
            textSize = width * 0.075f
            isFakeBoldText = true
            alpha = alphaInt
        }

        val margin = 12f
        val rect = RectF(margin, margin, width - margin, height - margin)

        when (style.uppercase()) {
            "ROUNDED" -> {
                val rx = 24f
                canvas.drawRoundRect(rect, rx, rx, strokePaint)
                val innerRect = RectF(margin + 6f, margin + 6f, width - margin - 6f, height - margin - 6f)
                val innerPaint = Paint(strokePaint).apply { strokeWidth = 3f }
                canvas.drawRoundRect(innerRect, rx - 4f, rx - 4f, innerPaint)
            }
            "OVAL" -> {
                canvas.drawOval(rect, strokePaint)
                val innerRect = RectF(margin + 6f, margin + 6f, width - margin - 6f, height - margin - 6f)
                val innerPaint = Paint(strokePaint).apply { strokeWidth = 3f }
                canvas.drawOval(innerRect, innerPaint)
            }
            else -> { // RECTANGLE
                canvas.drawRect(rect, strokePaint)
                val innerRect = RectF(margin + 6f, margin + 6f, width - margin - 6f, height - margin - 6f)
                val innerPaint = Paint(strokePaint).apply { strokeWidth = 3f }
                canvas.drawRect(innerRect, innerPaint)
            }
        }

        val centerX = width / 2f
        val centerY = height / 2f

        if (includeDate && dateString.isNotBlank()) {
            canvas.drawText(text, centerX, centerY - (height * 0.05f), textPaint)
            canvas.drawText(dateString, centerX, centerY + (height * 0.28f), datePaint)
        } else {
            canvas.drawText(text, centerX, centerY + (height * 0.12f), textPaint)
        }

        return bmp
    }

    /**
     * Composites an image overlay (signature, stamp, sticker) onto a base bitmap at normalized coordinates.
     */
    fun compositeOverlayOnBitmap(
        baseBitmap: Bitmap,
        overlay: Bitmap,
        normX: Float,
        normY: Float,
        normWidth: Float,
        rotationDegrees: Float = 0f,
        opacity: Float = 1f
    ): Bitmap {
        val result = baseBitmap.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(result)
        val targetWidth = (baseBitmap.width * normWidth.coerceIn(0.05f, 1.0f)).coerceAtLeast(20f)
        val scale = targetWidth / overlay.width.toFloat()
        val targetHeight = overlay.height * scale

        val posX = normX * baseBitmap.width
        val posY = normY * baseBitmap.height

        canvas.save()
        canvas.translate(posX + targetWidth / 2f, posY + targetHeight / 2f)
        if (rotationDegrees != 0f) {
            canvas.rotate(rotationDegrees)
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            alpha = (opacity * 255).toInt().coerceIn(0, 255)
        }
        val dstRect = RectF(-targetWidth / 2f, -targetHeight / 2f, targetWidth / 2f, targetHeight / 2f)
        canvas.drawBitmap(overlay, null, dstRect, paint)
        canvas.restore()
        return result
    }

    /**
     * Applies a non-destructive diagonal, horizontal, or tiled watermark directly onto a bitmap.
     */
    fun applyWatermarkToBitmap(
        baseBitmap: Bitmap,
        text: String,
        colorArgb: Int,
        opacity: Float,
        rotationDegrees: Float = -45f,
        isTiled: Boolean = false,
        fontSizeRatio: Float = 0.08f
    ): Bitmap {
        val result = baseBitmap.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(result)
        val w = result.width.toFloat()
        val h = result.height.toFloat()
        val textSize = w * fontSizeRatio.coerceIn(0.03f, 0.20f)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorArgb
            alpha = (opacity * 255).toInt().coerceIn(0, 255)
            this.textSize = textSize
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
        }

        if (isTiled) {
            val stepX = (textSize * 4f).coerceAtLeast(100f)
            val stepY = (textSize * 3f).coerceAtLeast(80f)
            var y = 0f
            while (y < h + stepY) {
                var x = 0f
                while (x < w + stepX) {
                    canvas.save()
                    canvas.translate(x, y)
                    canvas.rotate(rotationDegrees)
                    canvas.drawText(text, 0f, 0f, paint)
                    canvas.restore()
                    x += stepX
                }
                y += stepY
            }
        } else {
            canvas.save()
            canvas.translate(w / 2f, h / 2f)
            canvas.rotate(rotationDegrees)
            canvas.drawText(text, 0f, textSize / 3f, paint)
            canvas.restore()
        }
        return result
    }

    /**
     * Applies brightness and contrast adjustment to a bitmap using ColorMatrix.
     */
    fun applyAdjustmentToBitmap(
        baseBitmap: Bitmap,
        brightness: Float, // -100f to +100f
        contrast: Float    // 0.5f to 2.0f
    ): Bitmap {
        val result = Bitmap.createBitmap(baseBitmap.width, baseBitmap.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)
        val cm = android.graphics.ColorMatrix()
        val scale = contrast.coerceIn(0.5f, 2.0f)
        val translate = brightness.coerceIn(-100f, 100f)
        cm.set(floatArrayOf(
            scale, 0f, 0f, 0f, translate,
            0f, scale, 0f, 0f, translate,
            0f, 0f, scale, 0f, translate,
            0f, 0f, 0f, 1f, 0f
        ))
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            colorFilter = android.graphics.ColorMatrixColorFilter(cm)
        }
        canvas.drawBitmap(baseBitmap, 0f, 0f, paint)
        return result
    }
}
