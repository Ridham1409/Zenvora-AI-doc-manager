package com.zenvora.app.presentation.scan

import android.graphics.Rect
import androidx.camera.core.ImageInfo
import androidx.camera.core.ImageProxy
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.impl.TagBundle
import androidx.camera.core.impl.utils.ExifData
import androidx.compose.ui.geometry.Offset
import com.zenvora.app.presentation.scan.scanner.AutoCaptureController
import com.zenvora.app.presentation.scan.scanner.DetectedBoundary
import com.zenvora.app.presentation.scan.scanner.ScanBoundaryDetector
import com.zenvora.app.presentation.scan.scanner.ScanMode
import com.zenvora.app.presentation.scan.scanner.ScannerCoordinateMapper
import com.zenvora.app.presentation.scan.scanner.ScannerState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import kotlin.math.abs

/**
 * Unit test suite verifying dynamic boundary detection, coordinate mapping, and auto-capture gating:
 * 1. Dynamic scaling: Detects documents of varying scale (small, medium, large) rather than fixed-size box.
 * 2. Tilted documents: Quadrilateral corners adapt to orientation/tilt without axis-aligned snapping.
 * 3. Empty/No document: Rejects uniform or empty scenes with isDetected = false and empty corners.
 * 4. Coordinate Mapper: Exact FILL_CENTER aspect ratio conversion and invertibility between preview and image.
 * 5. AutoCaptureController: Single-capture lock prevents duplicate captures during REVIEW_PAGE.
 */
class DynamicBoundaryDetectorTest {

    // --- Synthetic ImageProxy Test Helper ---

    private class FakePlaneProxy(
        private val buffer: ByteBuffer,
        private val rowStride: Int,
        private val pixelStride: Int
    ) : ImageProxy.PlaneProxy {
        override fun getBuffer(): ByteBuffer = buffer
        override fun getRowStride(): Int = rowStride
        override fun getPixelStride(): Int = pixelStride
    }

    private class FakeImageInfo(
        private val rotation: Int
    ) : ImageInfo {
        override fun getTagBundle(): TagBundle = TagBundle.emptyBundle()
        override fun getTimestamp(): Long = System.currentTimeMillis()
        override fun getRotationDegrees(): Int = rotation
        override fun populateExifData(builder: ExifData.Builder) {}
    }

    private class FakeImageProxy(
        private val width: Int,
        private val height: Int,
        private val rotation: Int,
        private val yBuffer: ByteBuffer
    ) : ImageProxy {
        private var isClosed = false

        override fun close() {
            isClosed = true
        }

        override fun getCropRect(): Rect = Rect(0, 0, width, height)
        override fun setCropRect(rect: Rect?) {}
        override fun getFormat(): Int = 35 // ImageFormat.YUV_420_888
        override fun getHeight(): Int = height
        override fun getWidth(): Int = width
        override fun getImageInfo(): ImageInfo = FakeImageInfo(rotation)
        @androidx.annotation.OptIn(ExperimentalGetImage::class)
        override fun getImage(): android.media.Image? = null
        override fun getPlanes(): Array<ImageProxy.PlaneProxy> {
            return arrayOf(FakePlaneProxy(yBuffer, width, 1))
        }
    }

    /**
     * Builds a synthetic camera frame with a brighter rectangular document on a darker background.
     */
    private fun createSyntheticDocumentFrame(
        width: Int = 480,
        height: Int = 640,
        rotation: Int = 0,
        docLeftNorm: Float,
        docTopNorm: Float,
        docRightNorm: Float,
        docBottomNorm: Float,
        bgLuma: Int = 50,
        docLuma: Int = 220
    ): ImageProxy {
        val buffer = ByteBuffer.allocateDirect(width * height)
        val docX1 = (docLeftNorm * width).toInt().coerceIn(0, width - 1)
        val docX2 = (docRightNorm * width).toInt().coerceIn(0, width - 1)
        val docY1 = (docTopNorm * height).toInt().coerceIn(0, height - 1)
        val docY2 = (docBottomNorm * height).toInt().coerceIn(0, height - 1)

        for (y in 0 until height) {
            for (x in 0 until width) {
                val pixel = if (x in docX1..docX2 && y in docY1..docY2) {
                    docLuma.toByte()
                } else {
                    bgLuma.toByte()
                }
                buffer.put(pixel)
            }
        }
        buffer.rewind()
        return FakeImageProxy(width, height, rotation, buffer)
    }

    /**
     * Builds a synthetic tilted document frame.
     */
    private fun createSyntheticTiltedDocumentFrame(
        width: Int = 480,
        height: Int = 640,
        tiltSlope: Float = 0.18f
    ): ImageProxy {
        val buffer = ByteBuffer.allocateDirect(width * height)
        for (y in 0 until height) {
            val yNorm = y.toFloat() / height
            val xStartNorm = 0.20f + tiltSlope * (yNorm - 0.5f)
            val xEndNorm = 0.80f + tiltSlope * (yNorm - 0.5f)
            val x1 = (xStartNorm * width).toInt()
            val x2 = (xEndNorm * width).toInt()

            for (x in 0 until width) {
                val isDoc = (y in (height * 0.20f).toInt()..(height * 0.80f).toInt()) && (x in x1..x2)
                val pixel = if (isDoc) 220.toByte() else 50.toByte()
                buffer.put(pixel)
            }
        }
        buffer.rewind()
        return FakeImageProxy(width, height, 0, buffer)
    }

    /**
     * Builds a synthetic frame with keyboard/desk clutter above a document page.
     */
    private fun createSyntheticFrameWithKeyboardClutter(
        width: Int = 480,
        height: Int = 640,
        docLeftNorm: Float = 0.20f,
        docTopNorm: Float = 0.32f,
        docRightNorm: Float = 0.80f,
        docBottomNorm: Float = 0.85f,
        keyboardTopNorm: Float = 0.05f,
        keyboardBottomNorm: Float = 0.22f
    ): ImageProxy {
        val buffer = ByteBuffer.allocateDirect(width * height)
        val docX1 = (docLeftNorm * width).toInt().coerceIn(0, width - 1)
        val docX2 = (docRightNorm * width).toInt().coerceIn(0, width - 1)
        val docY1 = (docTopNorm * height).toInt().coerceIn(0, height - 1)
        val docY2 = (docBottomNorm * height).toInt().coerceIn(0, height - 1)
        val kbY1 = (keyboardTopNorm * height).toInt().coerceIn(0, height - 1)
        val kbY2 = (keyboardBottomNorm * height).toInt().coerceIn(0, height - 1)

        for (y in 0 until height) {
            for (x in 0 until width) {
                val pixel = when {
                    // Document page (bright white paper)
                    x in docX1..docX2 && y in docY1..docY2 -> 220.toByte()
                    // Keyboard clutter above document: alternating key caps
                    y in kbY1..kbY2 && x in (width * 0.15f).toInt()..(width * 0.85f).toInt() -> {
                        if (((x / 12) + (y / 12)) % 2 == 0) 140.toByte() else 35.toByte()
                    }
                    // Desk background
                    else -> 50.toByte()
                }
                buffer.put(pixel)
            }
        }
        buffer.rewind()
        return FakeImageProxy(width, height, 0, buffer)
    }

    /**
     * Builds a synthetic document frame with a strong shadow gradient across the page.
     */
    private fun createSyntheticShadowedDocumentFrame(
        width: Int = 480,
        height: Int = 640,
        docLeftNorm: Float = 0.20f,
        docTopNorm: Float = 0.20f,
        docRightNorm: Float = 0.80f,
        docBottomNorm: Float = 0.80f
    ): ImageProxy {
        val buffer = ByteBuffer.allocateDirect(width * height)
        val docX1 = (docLeftNorm * width).toInt().coerceIn(0, width - 1)
        val docX2 = (docRightNorm * width).toInt().coerceIn(0, width - 1)
        val docY1 = (docTopNorm * height).toInt().coerceIn(0, height - 1)
        val docY2 = (docBottomNorm * height).toInt().coerceIn(0, height - 1)

        for (y in 0 until height) {
            for (x in 0 until width) {
                val pixel = if (x in docX1..docX2 && y in docY1..docY2) {
                    val progress = (x - docX1).toFloat() / (docX2 - docX1)
                    // Shadow from 145 on left to 225 on right
                    (145 + (80 * progress)).toInt().toByte()
                } else {
                    40.toByte()
                }
                buffer.put(pixel)
            }
        }
        buffer.rewind()
        return FakeImageProxy(width, height, 0, buffer)
    }

    // --- Dynamic Scale Tests ---

    @Test
    fun `boundary detector scales dynamically with document size and does not use a fixed-size box`() {
        val detector = ScanBoundaryDetector()

        // 1. Small document (occupying ~30% width, ~30% height)
        val smallFrame = createSyntheticDocumentFrame(
            docLeftNorm = 0.35f,
            docTopNorm = 0.35f,
            docRightNorm = 0.65f,
            docBottomNorm = 0.65f
        )
        val smallResult = detector.analyzeFrame(smallFrame)
        detector.reset()

        // 2. Large document (occupying ~80% width, ~80% height)
        val largeFrame = createSyntheticDocumentFrame(
            docLeftNorm = 0.10f,
            docTopNorm = 0.10f,
            docRightNorm = 0.90f,
            docBottomNorm = 0.90f
        )
        val largeResult = detector.analyzeFrame(largeFrame)

        assertTrue("Small document must be detected", smallResult.isDetected)
        assertTrue("Large document must be detected", largeResult.isDetected)

        val smallWidth = abs(smallResult.corners[1].x - smallResult.corners[0].x)
        val largeWidth = abs(largeResult.corners[1].x - largeResult.corners[0].x)

        assertTrue(
            "Large document width ($largeWidth) must be substantially larger than small document width ($smallWidth)",
            largeWidth > smallWidth + 0.30f
        )
        assertTrue("Small document width should be ~0.30 (got $smallWidth)", smallWidth in 0.22f..0.42f)
        assertTrue("Large document width should be ~0.80 (got $largeWidth)", largeWidth in 0.70f..0.92f)
    }

    @Test
    fun `tilted document produces non-axis-aligned corners reflecting slant`() {
        val detector = ScanBoundaryDetector()
        val tiltedFrame = createSyntheticTiltedDocumentFrame(tiltSlope = 0.20f)
        val result = detector.analyzeFrame(tiltedFrame)

        assertTrue("Tilted document must be detected", result.isDetected)
        assertEquals(4, result.corners.size)

        // For an axis-aligned box, TL.x == BL.x and TR.x == BR.x
        // For a tilted document, the x coordinates of top and bottom corners must differ
        val deltaTopBottomLeftX = abs(result.corners[0].x - result.corners[3].x)
        assertTrue(
            "Tilted document must have non-zero corner slant (delta=$deltaTopBottomLeftX)",
            deltaTopBottomLeftX > 0.03f
        )
    }

    @Test
    fun `uniform empty scene returns isDetected false and never displays phantom box`() {
        val detector = ScanBoundaryDetector()

        // Completely uniform background (e.g. blank surface without edges)
        val buffer = ByteBuffer.allocateDirect(480 * 640)
        for (i in 0 until (480 * 640)) {
            buffer.put(80.toByte())
        }
        buffer.rewind()
        val emptyFrame = FakeImageProxy(480, 640, 0, buffer)

        val result = detector.analyzeFrame(emptyFrame)

        assertFalse("Uniform empty scene must not detect a document", result.isDetected)
        assertTrue("Empty boundary must have empty corners", result.corners.isEmpty())
    }

    @Test
    fun `keyboard clutter above document does not pull top boundary into keyboard`() {
        val detector = ScanBoundaryDetector()
        val frame = createSyntheticFrameWithKeyboardClutter(
            docLeftNorm = 0.20f,
            docTopNorm = 0.32f,
            docRightNorm = 0.80f,
            docBottomNorm = 0.85f,
            keyboardTopNorm = 0.05f,
            keyboardBottomNorm = 0.22f
        )

        val result = detector.analyzeFrame(frame)

        assertTrue("Document must be detected despite keyboard above it", result.isDetected)
        assertEquals(4, result.corners.size)

        val topY = (result.corners[0].y + result.corners[1].y) / 2f
        assertTrue(
            "Top boundary ($topY) must be positioned at document edge (~0.32) and not in keyboard (< 0.25)",
            topY in 0.27f..0.38f
        )
    }

    @Test
    fun `shadow gradient across document is detected accurately`() {
        val detector = ScanBoundaryDetector()
        val frame = createSyntheticShadowedDocumentFrame(
            docLeftNorm = 0.20f,
            docTopNorm = 0.20f,
            docRightNorm = 0.80f,
            docBottomNorm = 0.80f
        )

        val result = detector.analyzeFrame(frame)

        assertTrue("Shadowed document must be detected", result.isDetected)
        assertEquals(4, result.corners.size)

        val detectedWidth = abs(result.corners[1].x - result.corners[0].x)
        val detectedHeight = abs(result.corners[3].y - result.corners[0].y)
        assertTrue("Detected width should be ~0.60 (got $detectedWidth)", detectedWidth in 0.50f..0.70f)
        assertTrue("Detected height should be ~0.60 (got $detectedHeight)", detectedHeight in 0.50f..0.70f)
    }

    @Test
    fun `hysteresis maintains detected state across transient frame drops`() {
        val detector = ScanBoundaryDetector()
        val validFrame = createSyntheticDocumentFrame(
            docLeftNorm = 0.20f,
            docTopNorm = 0.20f,
            docRightNorm = 0.80f,
            docBottomNorm = 0.80f
        )

        // Empty frame (uniform background)
        val buffer = ByteBuffer.allocateDirect(480 * 640)
        for (i in 0 until (480 * 640)) buffer.put(80.toByte())
        buffer.rewind()
        val emptyFrame = FakeImageProxy(480, 640, 0, buffer)

        // 1. Initial valid detection
        val initialResult = detector.analyzeFrame(validFrame)
        assertTrue("Initial valid frame must be detected", initialResult.isDetected)
        val initialTL = initialResult.corners[0]

        // 2. Glitch frame 1 (empty) -> hysteresis preserves detection
        val glitch1 = detector.analyzeFrame(emptyFrame)
        assertTrue("Detection must persist through frame glitch 1", glitch1.isDetected)
        assertEquals("Corners should be retained from tracked state", initialTL.x, glitch1.corners[0].x, 0.01f)

        // 3. Glitch frame 2 -> hysteresis still holds
        val glitch2 = detector.analyzeFrame(emptyFrame)
        assertTrue("Detection must persist through frame glitch 2", glitch2.isDetected)

        // 4. Continued absence (> MAX_HYSTERESIS_FRAMES = 4)
        detector.analyzeFrame(emptyFrame) // frame 3
        detector.analyzeFrame(emptyFrame) // frame 4
        val afterTimeout = detector.analyzeFrame(emptyFrame) // frame 5
        assertFalse("Detection must cleanly reset to false after exceeding hysteresis window", afterTimeout.isDetected)
    }

    // --- Coordinate Mapper Tests ---

    @Test
    fun `mapImagePointToPreview accurately calculates FILL_CENTER cropping`() {
        // Upright frame: 720 x 1280 (9:16 aspect ratio = 0.5625)
        // PreviewView: 1080 x 2400 (9:20 aspect ratio = 0.45)
        // With FILL_CENTER, scale = max(1080/720=1.5, 2400/1280=1.875) = 1.875
        // scaledW = 720 * 1.875 = 1350, viewW = 1080, dx = (1080 - 1350) / 2 = -135 (cropped horizontally)
        // scaledH = 1280 * 1.875 = 2400, viewH = 2400, dy = 0

        val centerFramePoint = Offset(0.5f, 0.5f)
        val previewPoint = ScannerCoordinateMapper.mapImagePointToPreview(
            imagePoint = centerFramePoint,
            viewWidth = 1080f,
            viewHeight = 2400f,
            imageWidth = 720f,
            imageHeight = 1280f
        )

        // Center must map to center
        assertEquals(0.5f, previewPoint.x, 0.001f)
        assertEquals(0.5f, previewPoint.y, 0.001f)

        // Point at x=0.1 in frame:
        // imgX = 72, screenX = 72 * 1.875 - 135 = 135 - 135 = 0 -> normScreenX = 0.0
        val leftPoint = Offset(0.1f, 0.5f)
        val mappedLeft = ScannerCoordinateMapper.mapImagePointToPreview(
            imagePoint = leftPoint,
            viewWidth = 1080f,
            viewHeight = 2400f,
            imageWidth = 720f,
            imageHeight = 1280f
        )
        assertEquals(0.0f, mappedLeft.x, 0.001f)
    }

    @Test
    fun `preview and image coordinate mapping is invertible`() {
        val testPoints = listOf(
            Offset(0.25f, 0.25f),
            Offset(0.50f, 0.50f),
            Offset(0.75f, 0.75f),
            Offset(0.30f, 0.70f)
        )

        val viewW = 1080f
        val viewH = 2400f
        val imgW = 720f
        val imgH = 1280f

        for (pt in testPoints) {
            val previewPt = ScannerCoordinateMapper.mapImagePointToPreview(pt, viewW, viewH, imgW, imgH)
            val roundTripPt = ScannerCoordinateMapper.mapPreviewPointToImage(previewPt, viewW, viewH, imgW, imgH)

            assertEquals("X must match after round trip", pt.x, roundTripPt.x, 0.01f)
            assertEquals("Y must match after round trip", pt.y, roundTripPt.y, 0.01f)
        }
    }

    // --- AutoCaptureController Duplicate Prevention Test ---

    @Test
    fun `autoCaptureController locks strictly on REVIEW_PAGE and never captures second page until prepareForNextPage`() {
        var captureCount = 0
        val controller = AutoCaptureController(requiredStableFrames = 3)

        val boundary = DetectedBoundary(
            corners = listOf(
                Offset(0.2f, 0.2f),
                Offset(0.8f, 0.2f),
                Offset(0.8f, 0.8f),
                Offset(0.2f, 0.8f)
            ),
            boundingBox = android.graphics.RectF(0.2f, 0.2f, 0.8f, 0.8f),
            isDetected = true,
            isSharp = true,
            isAdequateLight = true,
            confidence = 0.95f,
            luminance = 120f,
            sharpnessScore = 25f
        )

        // 1 baseline + 3 stable frames -> 1st capture
        repeat(4) {
            controller.processFrame(boundary) { captureCount++ }
        }
        assertEquals(1, captureCount)
        assertEquals(ScannerState.CAPTURING, controller.state)

        controller.onCaptureCompleted()
        assertEquals(ScannerState.REVIEW_PAGE, controller.state)

        // Feed 50 consecutive frames with document still in view
        repeat(50) {
            controller.processFrame(boundary) { captureCount++ }
        }

        assertEquals("Must remain locked to 1 capture during REVIEW_PAGE", 1, captureCount)
        assertEquals(ScannerState.REVIEW_PAGE, controller.state)

        // Return from review / tap Add Page
        controller.prepareForNextPage()
        assertEquals(ScannerState.SEARCHING, controller.state)

        // Now feed 4 stable frames for Page 2
        repeat(4) {
            controller.processFrame(boundary) { captureCount++ }
        }
        assertEquals("Second page captures cleanly after prepareForNextPage", 2, captureCount)
    }
}
