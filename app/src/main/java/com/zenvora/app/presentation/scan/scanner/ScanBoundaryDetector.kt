package com.zenvora.app.presentation.scan.scanner

import android.graphics.RectF
import androidx.camera.core.ImageProxy
import androidx.compose.ui.geometry.Offset
import java.nio.ByteBuffer
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Representation of a detected document or object boundary in camera frame coordinates.
 * Normalized coordinates (0.0f..1.0f) relative to frame dimensions.
 */
data class DetectedBoundary(
    val corners: List<Offset>,
    val boundingBox: RectF,
    val isDetected: Boolean,
    val isSharp: Boolean,
    val isAdequateLight: Boolean,
    val confidence: Float,
    val luminance: Float,
    val sharpnessScore: Float,
    val frameWidth: Int = 0,
    val frameHeight: Int = 0
) {
    val center: Offset
        get() = if (corners.size >= 4) {
            Offset(
                (corners[0].x + corners[1].x + corners[2].x + corners[3].x) / 4f,
                (corners[0].y + corners[1].y + corners[2].y + corners[3].y) / 4f
            )
        } else {
            Offset(0.5f, 0.5f)
        }

    val area: Float
        get() = if (corners.size >= 4) {
            val c0 = corners[0]
            val c1 = corners[1]
            val c2 = corners[2]
            val c3 = corners[3]
            0.5f * kotlin.math.abs(
                (c0.x * c1.y - c1.x * c0.y) +
                (c1.x * c2.y - c2.x * c1.y) +
                (c2.x * c3.y - c3.x * c2.y) +
                (c3.x * c0.y - c0.x * c3.y)
            )
        } else {
            0f
        }

    val aspectRatio: Float
        get() = if (corners.size >= 4) {
            val topWidth = hypot((corners[1].x - corners[0].x).toDouble(), (corners[1].y - corners[0].y).toDouble()).toFloat()
            val bottomWidth = hypot((corners[2].x - corners[3].x).toDouble(), (corners[2].y - corners[3].y).toDouble()).toFloat()
            val leftHeight = hypot((corners[3].x - corners[0].x).toDouble(), (corners[3].y - corners[0].y).toDouble()).toFloat()
            val rightHeight = hypot((corners[2].x - corners[1].x).toDouble(), (corners[2].y - corners[1].y).toDouble()).toFloat()
            val avgW = (topWidth + bottomWidth) / 2f
            val avgH = (leftHeight + rightHeight) / 2f
            if (avgH > 0.001f) avgW / avgH else 1.0f
        } else {
            1.0f
        }

    val isValidCandidate: Boolean
        get() {
            if (!isDetected || corners.size < 4) return false

            val c0 = corners[0]
            val c1 = corners[1]
            val c2 = corners[2]
            val c3 = corners[3]

            // 1. Quadrilateral Convexity and Crossed-Corner Check via cross products
            val cp0 = (c1.x - c0.x) * (c2.y - c1.y) - (c1.y - c0.y) * (c2.x - c1.x)
            val cp1 = (c2.x - c1.x) * (c3.y - c2.y) - (c2.y - c1.y) * (c3.x - c2.x)
            val cp2 = (c3.x - c2.x) * (c0.y - c3.y) - (c3.y - c2.y) * (c0.x - c3.x)
            val cp3 = (c0.x - c3.x) * (c1.y - c0.y) - (c0.y - c3.y) * (c1.x - c0.x)

            val allPositive = cp0 > 0.0001f && cp1 > 0.0001f && cp2 > 0.0001f && cp3 > 0.0001f
            val allNegative = cp0 < -0.0001f && cp1 < -0.0001f && cp2 < -0.0001f && cp3 < -0.0001f
            if (!allPositive && !allNegative) return false

            // 2. Shoelace Area bounds (reject thin slivers or full frame noise)
            val polyArea = area
            if (polyArea !in 0.08f..0.96f) return false

            // 3. Edge Lengths & Dimensions (reject narrow slivers / central strips)
            val topWidth = hypot((c1.x - c0.x).toDouble(), (c1.y - c0.y).toDouble()).toFloat()
            val bottomWidth = hypot((c2.x - c3.x).toDouble(), (c2.y - c3.y).toDouble()).toFloat()
            val leftHeight = hypot((c3.x - c0.x).toDouble(), (c3.y - c0.y).toDouble()).toFloat()
            val rightHeight = hypot((c2.x - c1.x).toDouble(), (c2.y - c1.y).toDouble()).toFloat()

            val avgW = (topWidth + bottomWidth) / 2f
            val avgH = (leftHeight + rightHeight) / 2f
            if (avgW < 0.20f || avgH < 0.20f) return false

            val ratio = if (avgH > 0.001f) avgW / avgH else 1.0f
            if (ratio !in 0.35f..2.85f) return false

            // 4. Internal Corner Angles
            fun angleCos(pPrev: Offset, pCurr: Offset, pNext: Offset): Float {
                val v1x = pPrev.x - pCurr.x
                val v1y = pPrev.y - pCurr.y
                val v2x = pNext.x - pCurr.x
                val v2y = pNext.y - pCurr.y
                val l1 = hypot(v1x.toDouble(), v1y.toDouble()).toFloat()
                val l2 = hypot(v2x.toDouble(), v2y.toDouble()).toFloat()
                return if (l1 > 0.001f && l2 > 0.001f) {
                    (v1x * v2x + v1y * v2y) / (l1 * l2)
                } else 0f
            }

            if (kotlin.math.abs(angleCos(c3, c0, c1)) > 0.75f) return false
            if (kotlin.math.abs(angleCos(c0, c1, c2)) > 0.75f) return false
            if (kotlin.math.abs(angleCos(c1, c2, c3)) > 0.75f) return false
            if (kotlin.math.abs(angleCos(c2, c3, c0)) > 0.75f) return false

            return true
        }

    companion object {
        val EMPTY = DetectedBoundary(
            corners = emptyList(),
            boundingBox = RectF(0f, 0f, 0f, 0f),
            isDetected = false,
            isSharp = false,
            isAdequateLight = false,
            confidence = 0f,
            luminance = 0f,
            sharpnessScore = 0f,
            frameWidth = 0,
            frameHeight = 0
        )
    }
}

/**
 * High-performance on-device dynamic document boundary detector for CameraX ImageAnalysis.
 *
 * Implements:
 * 1. Fast sub-sampled Y-plane (luminance) analysis (< 3ms per frame).
 * 2. Laplacian variance sharpness estimation.
 * 3. Inside-Out Radial Contrast-Step Profiling: Scans outward from the document core to its
 *    actual physical perimeter, avoiding background objects like keyboards, desk mats, and laptops.
 * 4. RANSAC straight-line fitting on detected boundary coordinates (rejects outliers and text lines).
 * 5. Analytical 4-corner intersection supporting arbitrary quadrilateral scale, aspect ratio,
 *    perspective keystone, and tilt up to ~29°.
 * 6. Temporal Hysteresis & Tracking: Preserves confident detection across micro-frame drops to
 *    eliminate repeated "Searching..." flickering, with instantaneous tracking when the document moves.
 */
class ScanBoundaryDetector {

    companion object {
        const val MIN_LUMINANCE = 35f
        const val MAX_LUMINANCE = 240f
        const val SHARPNESS_THRESHOLD = 22.0f
        const val MAX_MOTION_DELTA = 5.8f // Hand shake / frame-to-frame motion threshold
        const val SMOOTHING_FACTOR = 0.35f
        const val FAST_SMOOTHING_FACTOR = 0.80f
        const val MAX_TILT = 0.55f // ~29 degrees max rotation tolerance
        const val MAX_HYSTERESIS_FRAMES = 4
    }

    private var smoothedCorners: List<Offset>? = null
    private var smoothedBox: RectF? = null
    private var trackedBoundary: DetectedBoundary? = null
    private var consecutiveMissedFrames: Int = 0

    // Temporal frame motion analysis for anti-blur gating
    private var previousGrid: IntArray? = null
    private var previousGridW: Int = 0
    private var previousGridH: Int = 0

    private data class FittedLine(val slope: Float, val intercept: Float, val inliers: Int)

    /**
     * Fits a vertical-ish straight line x = slope * y + intercept using RANSAC.
     */
    private fun fitVerticalLine(points: List<Pair<Int, Int>>): FittedLine? {
        if (points.size < 4) return null
        var bestLine: FittedLine? = null
        var maxInliers = 0
        val n = points.size
        val iterations = min(20, n * (n - 1) / 2)

        for (iter in 0 until iterations) {
            val i1 = (iter * 7 + 1) % n
            val i2 = (iter * 13 + 3) % n
            if (i1 == i2) continue
            val p1 = points[i1]
            val p2 = points[i2]
            val dy = p2.second - p1.second
            if (abs(dy) < 6) continue

            val slope = (p2.first - p1.first).toFloat() / dy.toFloat()
            if (abs(slope) > MAX_TILT) continue
            val intercept = p1.first.toFloat() - slope * p1.second.toFloat()

            var inliers = 0
            for (p in points) {
                val expectedX = slope * p.second + intercept
                if (abs(p.first - expectedX) <= 2.5f) {
                    inliers++
                }
            }

            if (inliers > maxInliers) {
                maxInliers = inliers
                bestLine = FittedLine(slope, intercept, inliers)
            }
        }

        if (bestLine == null || maxInliers < 4 || maxInliers.toFloat() / n < 0.40f) {
            return null
        }

        // Refine with least-squares on all inliers
        var sumY = 0.0
        var sumX = 0.0
        var sumYY = 0.0
        var sumYX = 0.0
        var count = 0

        for (p in points) {
            val expectedX = bestLine.slope * p.second + bestLine.intercept
            if (abs(p.first - expectedX) <= 2.5f) {
                val x = p.first.toDouble()
                val y = p.second.toDouble()
                sumX += x
                sumY += y
                sumYY += y * y
                sumYX += y * x
                count++
            }
        }

        if (count < 4) return null
        val meanY = sumY / count
        val meanX = sumX / count
        val denom = sumYY - count * meanY * meanY
        if (abs(denom) < 0.001) return null

        val refinedSlope = ((sumYX - count * meanY * meanX) / denom).toFloat()
        if (abs(refinedSlope) > MAX_TILT) return null
        val refinedIntercept = (meanX - refinedSlope * meanY).toFloat()

        return FittedLine(refinedSlope, refinedIntercept, count)
    }

    /**
     * Fits a horizontal-ish straight line y = slope * x + intercept using RANSAC.
     */
    private fun fitHorizontalLine(points: List<Pair<Int, Int>>): FittedLine? {
        if (points.size < 4) return null
        var bestLine: FittedLine? = null
        var maxInliers = 0
        val n = points.size
        val iterations = min(20, n * (n - 1) / 2)

        for (iter in 0 until iterations) {
            val i1 = (iter * 7 + 1) % n
            val i2 = (iter * 13 + 3) % n
            if (i1 == i2) continue
            val p1 = points[i1]
            val p2 = points[i2]
            val dx = p2.first - p1.first
            if (abs(dx) < 6) continue

            val slope = (p2.second - p1.second).toFloat() / dx.toFloat()
            if (abs(slope) > MAX_TILT) continue
            val intercept = p1.second.toFloat() - slope * p1.first.toFloat()

            var inliers = 0
            for (p in points) {
                val expectedY = slope * p.first + intercept
                if (abs(p.second - expectedY) <= 2.5f) {
                    inliers++
                }
            }

            if (inliers > maxInliers) {
                maxInliers = inliers
                bestLine = FittedLine(slope, intercept, inliers)
            }
        }

        if (bestLine == null || maxInliers < 4 || maxInliers.toFloat() / n < 0.40f) {
            return null
        }

        // Refine with least-squares on all inliers
        var sumX = 0.0
        var sumY = 0.0
        var sumXX = 0.0
        var sumXY = 0.0
        var count = 0

        for (p in points) {
            val expectedY = bestLine.slope * p.first + bestLine.intercept
            if (abs(p.second - expectedY) <= 2.5f) {
                val x = p.first.toDouble()
                val y = p.second.toDouble()
                sumX += x
                sumY += y
                sumXX += x * x
                sumXY += x * y
                count++
            }
        }

        if (count < 4) return null
        val meanX = sumX / count
        val meanY = sumY / count
        val denom = sumXX - count * meanX * meanX
        if (abs(denom) < 0.001) return null

        val refinedSlope = ((sumXY - count * meanX * meanY) / denom).toFloat()
        if (abs(refinedSlope) > MAX_TILT) return null
        val refinedIntercept = (meanY - refinedSlope * meanX).toFloat()

        return FittedLine(refinedSlope, refinedIntercept, count)
    }

    /**
     * Analyzes a CameraX ImageProxy frame and dynamically detects the real document boundary corners.
     */
    fun analyzeFrame(imageProxy: ImageProxy): DetectedBoundary {
        try {
            val planes = imageProxy.planes
            if (planes.isEmpty()) return DetectedBoundary.EMPTY

            val yBuffer: ByteBuffer = planes[0].buffer
            val rawWidth = imageProxy.width
            val rawHeight = imageProxy.height
            val rotation = imageProxy.imageInfo.rotationDegrees
            val rowStride = planes[0].rowStride
            val pixelStride = planes[0].pixelStride

            // 1. Establish upright dimensions matching phone display orientation
            val isRotated = rotation == 90 || rotation == 270
            val dispW = if (isRotated) rawHeight else rawWidth
            val dispH = if (isRotated) rawWidth else rawHeight

            val step = max(3, dispW / 140)
            val gridW = dispW / step
            val gridH = dispH / step
            val grid = IntArray(gridW * gridH)

            yBuffer.rewind()

            var totalLuminance = 0L
            var minLuma = 255
            var maxLuma = 0
            val hist = IntArray(64)
            var sampleCount = 0

            // Fill grid in upright display coordinates by mapping rotation
            for (gy in 0 until gridH) {
                val dispY = gy * step
                for (gx in 0 until gridW) {
                    val dispX = gx * step

                    val sensorX: Int
                    val sensorY: Int
                    when (rotation) {
                        90 -> {
                            sensorX = dispY.coerceIn(0, rawWidth - 1)
                            sensorY = (rawHeight - 1 - dispX).coerceIn(0, rawHeight - 1)
                        }
                        270 -> {
                            sensorX = (rawWidth - 1 - dispY).coerceIn(0, rawWidth - 1)
                            sensorY = dispX.coerceIn(0, rawHeight - 1)
                        }
                        180 -> {
                            sensorX = (rawWidth - 1 - dispX).coerceIn(0, rawWidth - 1)
                            sensorY = (rawHeight - 1 - dispY).coerceIn(0, rawHeight - 1)
                        }
                        else -> {
                            sensorX = dispX.coerceIn(0, rawWidth - 1)
                            sensorY = dispY.coerceIn(0, rawHeight - 1)
                        }
                    }

                    val pixelOffset = sensorY * rowStride + sensorX * pixelStride
                    val pixel = if (pixelOffset < yBuffer.capacity()) {
                        yBuffer.get(pixelOffset).toInt() and 0xFF
                    } else 0

                    grid[gy * gridW + gx] = pixel
                    totalLuminance += pixel
                    if (pixel < minLuma) minLuma = pixel
                    if (pixel > maxLuma) maxLuma = pixel
                    hist[(pixel ushr 2).coerceIn(0, 63)]++
                    sampleCount++
                }
            }

            val avgLuminance = if (sampleCount > 0) totalLuminance.toFloat() / sampleCount else 0f
            val isAdequateLight = avgLuminance in MIN_LUMINANCE..MAX_LUMINANCE

            // Temporal inter-frame motion estimation (checks for camera shake / device movement)
            var motionDelta = 0f
            if (previousGrid != null && previousGridW == gridW && previousGridH == gridH) {
                var diffSum = 0L
                var motionSamples = 0
                val stride = 3 // Sub-sampled for ultra-fast < 0.2ms computation
                for (i in 0 until grid.size step stride) {
                    diffSum += abs(grid[i] - previousGrid!![i])
                    motionSamples++
                }
                motionDelta = if (motionSamples > 0) diffSum.toFloat() / motionSamples else 0f
            }
            previousGrid = grid.clone()
            previousGridW = gridW
            previousGridH = gridH
            val isMotionSteady = motionDelta <= MAX_MOTION_DELTA

            // If the scene is flat/uniform (e.g. blank wall with no document contrast)
            if (maxLuma - minLuma < 25) {
                consecutiveMissedFrames++
                if (consecutiveMissedFrames <= MAX_HYSTERESIS_FRAMES && trackedBoundary != null && trackedBoundary!!.isDetected) {
                    val decayedConf = max(0.60f, trackedBoundary!!.confidence - 0.08f * consecutiveMissedFrames)
                    return trackedBoundary!!.copy(confidence = decayedConf)
                }
                if (consecutiveMissedFrames > MAX_HYSTERESIS_FRAMES) {
                    smoothedCorners = null
                    smoothedBox = null
                    trackedBoundary = null
                }
                return DetectedBoundary.EMPTY.copy(
                    isSharp = false,
                    isAdequateLight = isAdequateLight,
                    luminance = avgLuminance,
                    frameWidth = dispW,
                    frameHeight = dispH
                )
            }

            // 2. Sharpness calculation via Laplacian variance on central region in upright space
            val startGx = (gridW * 0.25f).toInt()
            val endGx = (gridW * 0.75f).toInt()
            val startGy = (gridH * 0.25f).toInt()
            val endGy = (gridH * 0.75f).toInt()

            var laplacianSum = 0.0
            var laplacianSqSum = 0.0
            var laplacianCount = 0

            for (gy in (startGy + 1) until (endGy - 1)) {
                for (gx in (startGx + 1) until (endGx - 1)) {
                    val center = grid[gy * gridW + gx]
                    val top = grid[(gy - 1) * gridW + gx]
                    val bottom = grid[(gy + 1) * gridW + gx]
                    val left = grid[gy * gridW + (gx - 1)]
                    val right = grid[gy * gridW + (gx + 1)]

                    val laplacian = (top + bottom + left + right - 4 * center).toDouble()
                    laplacianSum += laplacian
                    laplacianSqSum += laplacian * laplacian
                    laplacianCount++
                }
            }

            val sharpnessScore = if (laplacianCount > 0) {
                val mean = laplacianSum / laplacianCount
                val variance = (laplacianSqSum / laplacianCount) - (mean * mean)
                sqrt(max(0.0, variance)).toFloat()
            } else 0f

            // Must have both high-frequency edge variance AND be steady (no hand-shake blur)
            val isSharp = sharpnessScore >= SHARPNESS_THRESHOLD && isMotionSteady

            // 3. Otsu Binarization Threshold for Foreground Document vs Background Surface
            var sumB = 0.0
            var wB = 0
            var maximumVariance = 0.0
            var otsuLevel = 32
            var totalSum = 0.0
            for (i in 0 until 64) {
                totalSum += i * hist[i]
            }

            for (t in 0 until 64) {
                wB += hist[t]
                if (wB == 0) continue
                val wF = sampleCount - wB
                if (wF == 0) break

                sumB += t * hist[t]
                val mB = sumB / wB
                val mF = (totalSum - sumB) / wF
                val varianceBetween = wB.toDouble() * wF.toDouble() * (mB - mF) * (mB - mF)

                if (varianceBetween > maximumVariance) {
                    maximumVariance = varianceBetween
                    otsuLevel = t
                }
            }
            val otsuThreshold = (otsuLevel shl 2) + 2

            // 4. Locate Document Core / Centroid
            val priorCenter = trackedBoundary?.center
            var cx = if (priorCenter != null && trackedBoundary?.isDetected == true) {
                (priorCenter.x * gridW).toInt().coerceIn((gridW * 0.25f).toInt(), (gridW * 0.75f).toInt())
            } else {
                gridW / 2
            }
            var cy = if (priorCenter != null && trackedBoundary?.isDetected == true) {
                (priorCenter.y * gridH).toInt().coerceIn((gridH * 0.25f).toInt(), (gridH * 0.75f).toInt())
            } else {
                gridH / 2
            }

            // If no previous tracked center, compute center of mass of bright region
            if (priorCenter == null || trackedBoundary?.isDetected != true) {
                var sumX = 0L
                var sumY = 0L
                var brightCount = 0
                for (gy in (gridH * 0.15f).toInt()..(gridH * 0.85f).toInt()) {
                    for (gx in (gridW * 0.15f).toInt()..(gridW * 0.85f).toInt()) {
                        if (grid[gy * gridW + gx] >= otsuThreshold) {
                            sumX += gx
                            sumY += gy
                            brightCount++
                        }
                    }
                }
                if (brightCount > (gridW * gridH * 0.04f)) {
                    cx = (sumX / brightCount).toInt().coerceIn((gridW * 0.25f).toInt(), (gridW * 0.75f).toInt())
                    cy = (sumY / brightCount).toInt().coerceIn((gridH * 0.25f).toInt(), (gridH * 0.75f).toInt())
                }
            }

            // Estimate document core luminance and background margin luminance
            val coreWindow = 5
            var coreSum = 0
            var coreCount = 0
            for (dy in -coreWindow..coreWindow) {
                for (dx in -coreWindow..coreWindow) {
                    val sampleX = (cx + dx).coerceIn(0, gridW - 1)
                    val sampleY = (cy + dy).coerceIn(0, gridH - 1)
                    coreSum += grid[sampleY * gridW + sampleX]
                    coreCount++
                }
            }
            val docCoreLuma = if (coreCount > 0) coreSum / coreCount else avgLuminance.toInt()

            var bgSum = 0
            var bgCount = 0
            val marginX = (gridW * 0.05f).toInt()
            val marginY = (gridH * 0.05f).toInt()
            for (gx in 0 until gridW step 3) {
                bgSum += grid[marginY * gridW + gx]
                bgSum += grid[(gridH - 1 - marginY) * gridW + gx]
                bgCount += 2
            }
            for (gy in 0 until gridH step 3) {
                bgSum += grid[gy * gridW + marginX]
                bgSum += grid[gy * gridW + (gridW - 1 - marginX)]
                bgCount += 2
            }
            val bgLuma = if (bgCount > 0) bgSum / bgCount else avgLuminance.toInt()

            val contrastDiff = abs(docCoreLuma - bgLuma)
            val isDarkDocOnLightBg = docCoreLuma < bgLuma
            val stepThreshold = max(10, min(24, (contrastDiff * 0.35f).toInt()))
            val edgeContrastThreshold = max(12, min(22, (contrastDiff * 0.40f).toInt()))

            // 5. Directional Boundary Profiling with Sustained Document Edge Validation
            // Scans outward from core towards frame margins. Verifies that transitions are sustained
            // across multiple pixels into the background to completely ignore narrow text lines on the page.
            val numRays = 22
            val leftPoints = mutableListOf<Pair<Int, Int>>()
            val rightPoints = mutableListOf<Pair<Int, Int>>()
            val topPoints = mutableListOf<Pair<Int, Int>>()
            val bottomPoints = mutableListOf<Pair<Int, Int>>()

            val spanX = (gridW * 0.40f).toInt()
            val startRayX = (cx - spanX).coerceAtLeast(3)
            val endRayX = (cx + spanX).coerceAtMost(gridW - 4)
            val raySpacingX = max(1, (endRayX - startRayX) / (numRays - 1))

            val spanY = (gridH * 0.40f).toInt()
            val startRayY = (cy - spanY).coerceAtLeast(3)
            val endRayY = (cy + spanY).coerceAtMost(gridH - 4)
            val raySpacingY = max(1, (endRayY - startRayY) / (numRays - 1))

            // Scan Top & Bottom edges by casting rays from (gx, cy) upward and downward
            for (r in 0 until numRays) {
                val gx = (startRayX + r * raySpacingX).coerceIn(2, gridW - 3)

                // Top Edge: cast upward from cy towards 2
                for (gy in cy downTo 3) {
                    val inLuma = (grid[gy * gridW + gx] + grid[(gy + 1) * gridW + gx]) / 2
                    val outLuma = (grid[(gy - 1) * gridW + gx] + grid[(gy - 2) * gridW + gx]) / 2
                    val step = if (isDarkDocOnLightBg) (outLuma - inLuma) else (inLuma - outLuma)
                    val grad = abs(grid[(gy - 1) * gridW + gx] - grid[gy * gridW + gx])
                    val score = grad * 0.40f + step * 0.60f

                    if (step >= stepThreshold && score >= edgeContrastThreshold) {
                        // Check if transition is sustained into background rather than a narrow printed text line
                        val isSustained = if (gy >= 5) {
                            val farOut = (grid[(gy - 3) * gridW + gx] + grid[(gy - 4) * gridW + gx]) / 2
                            if (isDarkDocOnLightBg) farOut > inLuma - 10 else farOut < inLuma - (stepThreshold / 2)
                        } else true

                        if (isSustained) {
                            topPoints.add(Pair(gx, gy))
                            break
                        }
                    }
                }

                // Bottom Edge: cast downward from cy towards gridH - 3
                for (gy in cy until (gridH - 3)) {
                    val inLuma = (grid[gy * gridW + gx] + grid[(gy - 1) * gridW + gx]) / 2
                    val outLuma = (grid[(gy + 1) * gridW + gx] + grid[(gy + 2) * gridW + gx]) / 2
                    val step = if (isDarkDocOnLightBg) (outLuma - inLuma) else (inLuma - outLuma)
                    val grad = abs(grid[(gy + 1) * gridW + gx] - grid[gy * gridW + gx])
                    val score = grad * 0.40f + step * 0.60f

                    if (step >= stepThreshold && score >= edgeContrastThreshold) {
                        val isSustained = if (gy <= gridH - 6) {
                            val farOut = (grid[(gy + 3) * gridW + gx] + grid[(gy + 4) * gridW + gx]) / 2
                            if (isDarkDocOnLightBg) farOut > inLuma - 10 else farOut < inLuma - (stepThreshold / 2)
                        } else true

                        if (isSustained) {
                            bottomPoints.add(Pair(gx, gy))
                            break
                        }
                    }
                }
            }

            // Scan Left & Right edges by casting rays from (cx, gy) leftward and rightward
            for (r in 0 until numRays) {
                val gy = (startRayY + r * raySpacingY).coerceIn(2, gridH - 3)

                // Left Edge: cast leftward from cx towards 2
                for (gx in cx downTo 3) {
                    val inLuma = (grid[gy * gridW + gx] + grid[gy * gridW + gx + 1]) / 2
                    val outLuma = (grid[gy * gridW + gx - 1] + grid[gy * gridW + gx - 2]) / 2
                    val step = if (isDarkDocOnLightBg) (outLuma - inLuma) else (inLuma - outLuma)
                    val grad = abs(grid[gy * gridW + gx - 1] - grid[gy * gridW + gx])
                    val score = grad * 0.40f + step * 0.60f

                    if (step >= stepThreshold && score >= edgeContrastThreshold) {
                        val isSustained = if (gx >= 5) {
                            val farOut = (grid[gy * gridW + gx - 3] + grid[gy * gridW + gx - 4]) / 2
                            if (isDarkDocOnLightBg) farOut > inLuma - 10 else farOut < inLuma - (stepThreshold / 2)
                        } else true

                        if (isSustained) {
                            leftPoints.add(Pair(gx, gy))
                            break
                        }
                    }
                }

                // Right Edge: cast rightward from cx towards gridW - 3
                for (gx in cx until (gridW - 3)) {
                    val inLuma = (grid[gy * gridW + gx] + grid[gy * gridW + gx - 1]) / 2
                    val outLuma = (grid[gy * gridW + gx + 1] + grid[gy * gridW + gx + 2]) / 2
                    val step = if (isDarkDocOnLightBg) (outLuma - inLuma) else (inLuma - outLuma)
                    val grad = abs(grid[gy * gridW + gx + 1] - grid[gy * gridW + gx])
                    val score = grad * 0.40f + step * 0.60f

                    if (step >= stepThreshold && score >= edgeContrastThreshold) {
                        val isSustained = if (gx <= gridW - 6) {
                            val farOut = (grid[gy * gridW + gx + 3] + grid[gy * gridW + gx + 4]) / 2
                            if (isDarkDocOnLightBg) farOut > inLuma - 10 else farOut < inLuma - (stepThreshold / 2)
                        } else true

                        if (isSustained) {
                            rightPoints.add(Pair(gx, gy))
                            break
                        }
                    }
                }
            }

            // 6. RANSAC Line Fitting on the 4 Boundary Point Sets
            val lineL = fitVerticalLine(leftPoints)
            val lineR = fitVerticalLine(rightPoints)
            val lineT = fitHorizontalLine(topPoints)
            val lineB = fitHorizontalLine(bottomPoints)

            // If line fitting failed on any edge
            if (lineL == null || lineR == null || lineT == null || lineB == null) {
                consecutiveMissedFrames++
                if (consecutiveMissedFrames <= MAX_HYSTERESIS_FRAMES && trackedBoundary != null && trackedBoundary!!.isDetected) {
                    // Soft decay during brief frame glitch to prevent UI flickering back to "Searching..."
                    val decayedConf = max(0.60f, trackedBoundary!!.confidence - 0.08f * consecutiveMissedFrames)
                    return trackedBoundary!!.copy(confidence = decayedConf)
                }
                if (consecutiveMissedFrames > MAX_HYSTERESIS_FRAMES) {
                    smoothedCorners = null
                    smoothedBox = null
                    trackedBoundary = null
                }
                return DetectedBoundary.EMPTY.copy(
                    isSharp = isSharp,
                    isAdequateLight = isAdequateLight,
                    luminance = avgLuminance,
                    sharpnessScore = sharpnessScore,
                    frameWidth = dispW,
                    frameHeight = dispH
                )
            }

            // 7. Analytical 4-Corner Intersection with Physical Extent Clamping
            fun intersect(hLine: FittedLine, vLine: FittedLine): Pair<Float, Float> {
                val det = 1f - hLine.slope * vLine.slope
                val y = (hLine.slope * vLine.intercept + hLine.intercept) / det
                val x = vLine.slope * y + vLine.intercept
                return Pair(x, y)
            }

            val pTL = intersect(lineT, lineL)
            val pTR = intersect(lineT, lineR)
            val pBR = intersect(lineB, lineR)
            val pBL = intersect(lineB, lineL)

            // Clamp intersection points to actual edge data extents to prevent runaway lines
            val minObservedX = min(leftPoints.minOf { it.first }, topPoints.minOf { it.first }).toFloat() - 4f
            val maxObservedX = max(rightPoints.maxOf { it.first }, bottomPoints.maxOf { it.first }).toFloat() + 4f
            val minObservedY = min(topPoints.minOf { it.second }, leftPoints.minOf { it.second }).toFloat() - 4f
            val maxObservedY = max(bottomPoints.maxOf { it.second }, rightPoints.maxOf { it.second }).toFloat() + 4f

            val clampedTL = Offset(
                (pTL.first.coerceIn(minObservedX, maxObservedX)) / gridW.toFloat(),
                (pTL.second.coerceIn(minObservedY, maxObservedY)) / gridH.toFloat()
            )
            val clampedTR = Offset(
                (pTR.first.coerceIn(minObservedX, maxObservedX)) / gridW.toFloat(),
                (pTR.second.coerceIn(minObservedY, maxObservedY)) / gridH.toFloat()
            )
            val clampedBR = Offset(
                (pBR.first.coerceIn(minObservedX, maxObservedX)) / gridW.toFloat(),
                (pBR.second.coerceIn(minObservedY, maxObservedY)) / gridH.toFloat()
            )
            val clampedBL = Offset(
                (pBL.first.coerceIn(minObservedX, maxObservedX)) / gridW.toFloat(),
                (pBL.second.coerceIn(minObservedY, maxObservedY)) / gridH.toFloat()
            )

            val rawCorners = listOf(clampedTL, clampedTR, clampedBR, clampedBL)

            val minX = min(min(clampedTL.x, clampedTR.x), min(clampedBR.x, clampedBL.x))
            val maxX = max(max(clampedTL.x, clampedTR.x), max(clampedBR.x, clampedBL.x))
            val minY = min(min(clampedTL.y, clampedTR.y), min(clampedBR.y, clampedBL.y))
            val maxY = max(max(clampedTL.y, clampedTR.y), max(clampedBR.y, clampedBL.y))
            val rawBox = RectF(minX, minY, maxX, maxY)

            val candidate = DetectedBoundary(
                corners = rawCorners,
                boundingBox = rawBox,
                isDetected = true,
                isSharp = isSharp,
                isAdequateLight = isAdequateLight,
                confidence = 0.92f,
                luminance = avgLuminance,
                sharpnessScore = sharpnessScore,
                frameWidth = dispW,
                frameHeight = dispH
            )

            // Strict geometry and dimension validation
            val isOrderingValid = (clampedTR.x - clampedTL.x >= 0.15f) &&
                    (clampedBR.x - clampedBL.x >= 0.15f) &&
                    (clampedBL.y - clampedTL.y >= 0.15f) &&
                    (clampedBR.y - clampedTR.y >= 0.15f)

            val isWithinBounds = clampedTL.x in -0.04f..1.04f && clampedTL.y in -0.04f..1.04f &&
                    clampedTR.x in -0.04f..1.04f && clampedTR.y in -0.04f..1.04f &&
                    clampedBR.x in -0.04f..1.04f && clampedBR.y in -0.04f..1.04f &&
                    clampedBL.x in -0.04f..1.04f && clampedBL.y in -0.04f..1.04f

            if (!candidate.isValidCandidate || !isOrderingValid || !isWithinBounds) {
                consecutiveMissedFrames++
                if (consecutiveMissedFrames <= MAX_HYSTERESIS_FRAMES && trackedBoundary != null && trackedBoundary!!.isDetected) {
                    val decayedConf = max(0.60f, trackedBoundary!!.confidence - 0.08f * consecutiveMissedFrames)
                    return trackedBoundary!!.copy(confidence = decayedConf)
                }
                if (consecutiveMissedFrames > MAX_HYSTERESIS_FRAMES) {
                    smoothedCorners = null
                    smoothedBox = null
                    trackedBoundary = null
                }
                return DetectedBoundary.EMPTY.copy(
                    isSharp = isSharp,
                    isAdequateLight = isAdequateLight,
                    luminance = avgLuminance,
                    sharpnessScore = sharpnessScore,
                    frameWidth = dispW,
                    frameHeight = dispH
                )
            }

            consecutiveMissedFrames = 0

            // 8. Dynamic Motion-Aware Smoothing
            val smoothed = if (smoothedCorners == null) {
                rawCorners
            } else {
                var maxDrift = 0f
                for (i in 0 until 4) {
                    val d = hypot(
                        (rawCorners[i].x - smoothedCorners!![i].x).toDouble(),
                        (rawCorners[i].y - smoothedCorners!![i].y).toDouble()
                    ).toFloat()
                    if (d > maxDrift) maxDrift = d
                }

                val factor = if (maxDrift > 0.08f) FAST_SMOOTHING_FACTOR else SMOOTHING_FACTOR
                rawCorners.mapIndexed { i, rawPoint ->
                    val prev = smoothedCorners!![i]
                    Offset(
                        x = prev.x + factor * (rawPoint.x - prev.x),
                        y = prev.y + factor * (rawPoint.y - prev.y)
                    )
                }
            }

            smoothedCorners = smoothed
            val sMinX = min(min(smoothed[0].x, smoothed[1].x), min(smoothed[2].x, smoothed[3].x))
            val sMaxX = max(max(smoothed[0].x, smoothed[1].x), max(smoothed[2].x, smoothed[3].x))
            val sMinY = min(min(smoothed[0].y, smoothed[1].y), min(smoothed[2].y, smoothed[3].y))
            val sMaxY = max(max(smoothed[0].y, smoothed[1].y), max(smoothed[2].y, smoothed[3].y))
            val currentSmoothedBox = RectF(sMinX, sMinY, sMaxX, sMaxY)
            smoothedBox = currentSmoothedBox

            val confidence = when {
                !isAdequateLight -> 0.55f
                !isSharp -> 0.70f
                else -> 0.94f
            }

            val finalDetected = DetectedBoundary(
                corners = smoothed,
                boundingBox = currentSmoothedBox,
                isDetected = true,
                isSharp = isSharp,
                isAdequateLight = isAdequateLight,
                confidence = confidence,
                luminance = avgLuminance,
                sharpnessScore = sharpnessScore,
                frameWidth = dispW,
                frameHeight = dispH
            )

            trackedBoundary = finalDetected
            return finalDetected
        } catch (_: Exception) {
            return DetectedBoundary.EMPTY
        }
    }

    /**
     * Resets the temporal smoothing state (e.g. after capture or mode change).
     */
    fun reset() {
        smoothedCorners = null
        smoothedBox = null
        trackedBoundary = null
        consecutiveMissedFrames = 0
        previousGrid = null
        previousGridW = 0
        previousGridH = 0
    }
}
