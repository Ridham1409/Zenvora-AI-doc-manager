package com.zenvora.app.core.util

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.min

/**
 * Image sizing mode within individual collage cells.
 */
enum class CollageFitMode(val label: String) {
    FIT("Fit"),
    FILL("Fill / Crop")
}

/**
 * Grid layout configuration for collage arranging.
 * Dimensions strictly represent columns (cols) and rows (rows).
 */
enum class CollageLayout(
    val label: String,
    val cols: Int,
    val rows: Int,
    val description: String,
    val isIdCard: Boolean = false
) {
    ID_CARD("ID Card", 1, 2, "ID Card front & back", isIdCard = true),
    GRID_1X1("1 × 1", 1, 1, "One large photo"),
    GRID_1X2("1 × 2", 1, 2, "Two photos vertically"),
    GRID_2X1("2 × 1", 2, 1, "Two photos horizontally"),
    GRID_1X3("1 × 3", 1, 3, "Three photos vertically"),
    GRID_3X1("3 × 1", 3, 1, "Three photos horizontally"),
    GRID_2X2("2 × 2", 2, 2, "Four photos in 2×2 grid"),
    GRID_2X3("2 × 3", 2, 3, "Six photos in 2×3 grid"),
    GRID_3X2("3 × 2", 3, 2, "Six photos in 3×2 grid"),
    GRID_2X4("2 × 4", 2, 4, "Eight photos in 2×4 grid"),
    GRID_4X2("4 × 2", 4, 2, "Eight photos in 4×2 grid"),
    GRID_3X3("3 × 3", 3, 3, "Nine photos in 3×3 grid"),
    GRID_3X4("3 × 4", 3, 4, "Twelve photos in 3×4 grid"),
    GRID_4X3("4 × 3", 4, 3, "Twelve photos in 4×3 grid");

    val maxCapacity: Int get() = cols * rows
}

object CollageProcessor {

    /**
     * Renders a high-resolution collage bitmap according to chosen layout, fit mode,
     * spacing, background color, and badge indicators.
     */
    suspend fun renderCollage(
        bitmaps: List<Bitmap>,
        layout: CollageLayout,
        scalePercent: Int = 95,
        fitMode: CollageFitMode = CollageFitMode.FIT,
        backgroundColor: Int = Color.WHITE,
        outerMarginPercent: Float = 0.04f,
        cellSpacingPercent: Float = 0.02f,
        drawBadges: Boolean = false,
        targetWidth: Int = 1400,
        targetHeight: Int = 1980
    ): Bitmap = withContext(Dispatchers.Default) {
        val output = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        canvas.drawColor(backgroundColor)

        if (bitmaps.isEmpty()) return@withContext output

        val rows = layout.rows
        val cols = layout.cols

        val margin = (targetWidth * outerMarginPercent)
        val availableWidth = targetWidth - (margin * 2)
        val availableHeight = targetHeight - (margin * 2)

        val cellSpacing = (targetWidth * cellSpacingPercent)
        val cellWidth = (availableWidth - (cellSpacing * (cols - 1))) / cols
        val cellHeight = (availableHeight - (cellSpacing * (rows - 1))) / rows

        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF1E88E5.toInt()
            style = Paint.Style.FILL
        }
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = min(cellWidth, cellHeight) * 0.16f
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (backgroundColor == Color.WHITE) 0xFFE2E8F0.toInt() else 0x40FFFFFF.toInt()
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }

        val effectiveScale = (scalePercent.coerceIn(50, 100) / 100f)

        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val index = (r * cols) + c
                val cellLeft = margin + c * (cellWidth + cellSpacing)
                val cellTop = margin + r * (cellHeight + cellSpacing)
                val cellRight = cellLeft + cellWidth
                val cellBottom = cellTop + cellHeight

                // Draw subtle cell boundary outline
                canvas.drawRect(cellLeft, cellTop, cellRight, cellBottom, borderPaint)

                // If no image exists for this cell, skip drawing image content (leave clean empty cell)
                if (index >= bitmaps.size) continue

                val bmp = bitmaps[index]
                if (bmp.isRecycled) continue

                val maxImgWidth = cellWidth * effectiveScale
                val maxImgHeight = cellHeight * effectiveScale

                val imgAspect = bmp.width.toFloat() / bmp.height.toFloat().coerceAtLeast(1f)
                val cellAspect = maxImgWidth / maxImgHeight

                if (fitMode == CollageFitMode.FIT) {
                    // Fit inside cell preserving entire source image
                    val drawW: Float
                    val drawH: Float
                    if (imgAspect > cellAspect) {
                        drawW = maxImgWidth
                        drawH = maxImgWidth / imgAspect
                    } else {
                        drawH = maxImgHeight
                        drawW = maxImgHeight * imgAspect
                    }

                    val drawLeft = cellLeft + (cellWidth - drawW) / 2f
                    val drawTop = cellTop + (cellHeight - drawH) / 2f
                    val destRect = RectF(drawLeft, drawTop, drawLeft + drawW, drawTop + drawH)
                    val srcRect = Rect(0, 0, bmp.width, bmp.height)
                    canvas.drawBitmap(bmp, srcRect, destRect, null)
                } else {
                    // Fill cell completely, cropping overflow
                    val srcRect: Rect
                    if (imgAspect > cellAspect) {
                        // Source is wider than cell: crop sides
                        val srcTargetW = (bmp.height * cellAspect).toInt()
                        val srcXOffset = ((bmp.width - srcTargetW) / 2).coerceAtLeast(0)
                        srcRect = Rect(srcXOffset, 0, srcXOffset + srcTargetW, bmp.height)
                    } else {
                        // Source is taller than cell: crop top/bottom
                        val srcTargetH = (bmp.width / cellAspect).toInt()
                        val srcYOffset = ((bmp.height - srcTargetH) / 2).coerceAtLeast(0)
                        srcRect = Rect(0, srcYOffset, bmp.width, srcYOffset + srcTargetH)
                    }

                    val drawLeft = cellLeft + (cellWidth - maxImgWidth) / 2f
                    val drawTop = cellTop + (cellHeight - maxImgHeight) / 2f
                    val destRect = RectF(drawLeft, drawTop, drawLeft + maxImgWidth, drawTop + maxImgHeight)
                    canvas.drawBitmap(bmp, srcRect, destRect, null)
                }

                // Draw index number badge (1, 2, ...) if requested
                if (drawBadges) {
                    val badgeRadius = min(cellWidth, cellHeight) * 0.12f
                    val badgeX = cellLeft + cellWidth / 2f
                    val badgeY = cellTop + cellHeight / 2f

                    badgePaint.color = 0xAA1E88E5.toInt()
                    canvas.drawCircle(badgeX, badgeY, badgeRadius, badgePaint)

                    val textY = badgeY - ((textPaint.descent() + textPaint.ascent()) / 2)
                    canvas.drawText("${index + 1}", badgeX, textY, textPaint)
                }
            }
        }

        output
    }

    /**
     * Exports a rendered collage bitmap to a single-page PDF document.
     */
    suspend fun exportCollageToPdf(
        collageBitmap: Bitmap,
        outputFile: File
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            val pdfDoc = PdfDocument()
            // Standard A4 dimensions in points (72 DPI) = 595 x 842
            val targetWidth = 595
            val targetHeight = if (collageBitmap.width > 0) {
                (targetWidth * (collageBitmap.height.toFloat() / collageBitmap.width.toFloat())).toInt().coerceAtLeast(842)
            } else 842

            val pageInfo = PdfDocument.PageInfo.Builder(targetWidth, targetHeight, 1).create()
            val page = pdfDoc.startPage(pageInfo)
            val canvas = page.canvas

            val destRect = Rect(0, 0, targetWidth, targetHeight)
            val srcRect = Rect(0, 0, collageBitmap.width, collageBitmap.height)
            canvas.drawBitmap(collageBitmap, srcRect, destRect, null)

            pdfDoc.finishPage(page)

            outputFile.parentFile?.mkdirs()
            FileOutputStream(outputFile).use { fos ->
                pdfDoc.writeTo(fos)
            }
            pdfDoc.close()
            outputFile.exists() && outputFile.length() > 0
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Exports a rendered collage bitmap as a JPEG or PNG image file.
     */
    suspend fun exportCollageToImage(
        collageBitmap: Bitmap,
        outputFile: File,
        isPng: Boolean = false
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            outputFile.parentFile?.mkdirs()
            FileOutputStream(outputFile).use { fos ->
                if (isPng) {
                    collageBitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
                } else {
                    collageBitmap.compress(Bitmap.CompressFormat.JPEG, 94, fos)
                }
            }
            outputFile.exists() && outputFile.length() > 0
        } catch (_: Exception) {
            false
        }
    }
}
