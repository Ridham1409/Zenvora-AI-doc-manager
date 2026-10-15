package com.zenvora.app.presentation.scan

import android.graphics.RectF
import androidx.compose.ui.geometry.Offset
import com.zenvora.app.presentation.scan.scanner.AutoCaptureController
import com.zenvora.app.presentation.scan.scanner.DetectedBoundary
import com.zenvora.app.presentation.scan.scanner.ScanMode
import com.zenvora.app.presentation.scan.scanner.ScannerState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests verifying Smart Auto Scanner logic:
 * - DetectedBoundary geometry and area calculations
 * - Multi-frame stability gate (5 frames, drift < 3.5%, area variance < 8%, sharpness >= 14)
 * - AutoCaptureController state machine transitions and cooldown gating
 * - Manual vs Auto mode switching
 */
class SmartScannerLogicTest {

    private fun createBoundary(
        left: Float = 0.1f,
        top: Float = 0.1f,
        right: Float = 0.9f,
        bottom: Float = 0.9f,
        isDetected: Boolean = true,
        isSharp: Boolean = true,
        isAdequateLight: Boolean = true,
        confidence: Float = 0.9f,
        sharpnessScore: Float = 25f
    ): DetectedBoundary {
        return DetectedBoundary(
            corners = listOf(
                Offset(left, top),
                Offset(right, top),
                Offset(right, bottom),
                Offset(left, bottom)
            ),
            boundingBox = RectF(left, top, right, bottom),
            isDetected = isDetected,
            isSharp = isSharp,
            isAdequateLight = isAdequateLight,
            confidence = confidence,
            luminance = 120f,
            sharpnessScore = sharpnessScore
        )
    }

    @Test
    fun `detectedBoundary area and center calculate accurately`() {
        val boundary = createBoundary(
            left = 0.1f,
            top = 0.2f,
            right = 0.9f,
            bottom = 0.8f
        )
        // width = 0.8, height = 0.6 -> area = 0.48
        assertEquals(0.48f, boundary.area, 0.01f)
        assertEquals(0.5f, boundary.center.x, 0.01f)
        assertEquals(0.5f, boundary.center.y, 0.01f)
    }

    @Test
    fun `autoCaptureController initial state is SEARCHING`() {
        val controller = AutoCaptureController()
        assertEquals(ScannerState.SEARCHING, controller.state)
        assertEquals(ScanMode.AUTO, controller.mode)
        assertEquals(0f, controller.stabilityProgress, 0.001f)
    }

    @Test
    fun `manual mode ignores stability and never auto-captures`() {
        var autoCaptureTriggered = false
        val controller = AutoCaptureController()
        controller.setScanMode(ScanMode.MANUAL)

        val boundary = createBoundary()

        // Feed 10 consecutive perfect frames
        repeat(10) {
            controller.processFrame(boundary) {
                autoCaptureTriggered = true
            }
        }

        assertFalse(autoCaptureTriggered)
        assertEquals(ScannerState.HOLD_STEADY, controller.state)
        assertEquals(1f, controller.stabilityProgress, 0.001f)
    }

    @Test
    fun `blurry frame fails sharpness gate and does not advance stability`() {
        var autoCaptureTriggered = false
        val controller = AutoCaptureController()

        // Sharpness is false
        val blurryBoundary = createBoundary(isSharp = false, sharpnessScore = 8f)

        repeat(5) {
            controller.processFrame(blurryBoundary) {
                autoCaptureTriggered = true
            }
        }

        assertFalse(autoCaptureTriggered)
        assertEquals(ScannerState.DETECTED, controller.state)
        assertEquals(0f, controller.stabilityProgress, 0.001f)
    }

    @Test
    fun `drift gate prevents trigger when object is shaking excessively`() {
        var autoCaptureTriggered = false
        val controller = AutoCaptureController(
            requiredStableFrames = 5,
            maxCornerDrift = 0.035f
        )

        // Frame 1 at center (0.3, 0.3)
        val b1 = createBoundary(left = 0.1f, top = 0.1f, right = 0.5f, bottom = 0.5f)
        controller.processFrame(b1) { autoCaptureTriggered = true }

        // Frame 2 shifted heavily to center (0.7, 0.7) -> drift > 3.5%
        val b2 = createBoundary(left = 0.5f, top = 0.5f, right = 0.9f, bottom = 0.9f)
        controller.processFrame(b2) { autoCaptureTriggered = true }

        // Progress should remain low
        assertTrue(controller.stabilityProgress < 0.5f)
        assertFalse(autoCaptureTriggered)
    }

    @Test
    fun `five stable frames in auto mode triggers auto capture`() {
        var autoCaptureTriggered = false
        val controller = AutoCaptureController(
            requiredStableFrames = 5,
            cooldownDurationMs = 1500L
        )

        val boundary = createBoundary()

        // Feed 1 baseline frame + 5 stable frames
        for (i in 1..6) {
            controller.processFrame(boundary) {
                autoCaptureTriggered = true
            }
            if (i in 2..5) {
                assertTrue(controller.state == ScannerState.HOLD_STEADY || controller.state == ScannerState.DETECTED)
            }
        }

        assertTrue("Auto capture should have triggered on required stable frames", autoCaptureTriggered)
        assertEquals(ScannerState.CAPTURING, controller.state)
        assertEquals(1.0f, controller.stabilityProgress, 0.001f)
    }

    @Test
    fun `cooldown timer blocks auto capture immediately after previous capture`() {
        var captureCount = 0
        val controller = AutoCaptureController(
            requiredStableFrames = 3,
            cooldownDurationMs = 1500L
        )

        val boundary = createBoundary()

        // 1 baseline + 3 stable frames -> 1st capture
        repeat(4) {
            controller.processFrame(boundary) { captureCount++ }
        }
        assertEquals(1, captureCount)

        controller.onCaptureCompleted()

        // Immediate subsequent frames during cooldown should be ignored
        repeat(10) {
            controller.processFrame(boundary) { captureCount++ }
        }
        assertEquals("Subsequent captures during cooldown must be blocked", 1, captureCount)
    }

    @Test
    fun `mode switch to manual resets stability progress`() {
        val controller = AutoCaptureController()
        val boundary = createBoundary()

        // 1 baseline + 2 stable frames
        repeat(3) {
            controller.processFrame(boundary) {}
        }
        assertTrue(controller.stabilityProgress > 0f)

        // Switch to Manual
        controller.setScanMode(ScanMode.MANUAL)
        assertEquals(ScanMode.MANUAL, controller.mode)
        assertEquals(0f, controller.stabilityProgress, 0.001f)
        assertEquals(ScannerState.SEARCHING, controller.state)

        // Switch back to Auto
        controller.setScanMode(ScanMode.AUTO)
        assertEquals(ScanMode.AUTO, controller.mode)
        assertEquals(0f, controller.stabilityProgress, 0.001f)
    }

    @Test
    fun `narrow vertical strip is rejected by geometry gate and never triggers auto capture`() {
        var autoCaptureTriggered = false
        val controller = AutoCaptureController()

        // Boundary simulating false detection on interior text: width = 0.10, height = 0.80, area = 0.08
        val narrowStripBoundary = createBoundary(
            left = 0.45f,
            top = 0.10f,
            right = 0.55f,
            bottom = 0.90f
        )

        // Area is 0.08 (< 0.18 minimum), aspect ratio is 0.125 (< 0.45 minimum)
        assertTrue(narrowStripBoundary.area < 0.18f)
        assertTrue(narrowStripBoundary.aspectRatio < 0.45f)

        // Feed 10 consecutive frames
        repeat(10) {
            controller.processFrame(narrowStripBoundary) {
                autoCaptureTriggered = true
            }
        }

        assertFalse("Narrow vertical strip must never trigger auto-capture", autoCaptureTriggered)
        assertEquals(ScannerState.SEARCHING, controller.state)
        assertEquals(0f, controller.stabilityProgress, 0.001f)
    }

    @Test
    fun `single frame drop does not flutter state to SEARCHING due to hysteresis`() {
        val controller = AutoCaptureController(requiredStableFrames = 5)
        val validBoundary = createBoundary(left = 0.1f, top = 0.1f, right = 0.9f, bottom = 0.9f)
        val emptyBoundary = DetectedBoundary.EMPTY

        // Feed 4 valid frames to reach HOLD_STEADY
        repeat(4) {
            controller.processFrame(validBoundary) {}
        }
        assertEquals(ScannerState.HOLD_STEADY, controller.state)

        // Drop 1 single frame (e.g. exposure adjustment or camera frame loss)
        controller.processFrame(emptyBoundary) {}

        // MUST NOT violently flutter to SEARCHING on a single dropped frame
        assertTrue(
            "State must remain DETECTED or HOLD_STEADY on single frame drop instead of flapping to SEARCHING",
            controller.state == ScannerState.HOLD_STEADY || controller.state == ScannerState.DETECTED
        )

        // Drop 2nd consecutive frame
        controller.processFrame(emptyBoundary) {}
        assertTrue(controller.state == ScannerState.DETECTED || controller.state == ScannerState.HOLD_STEADY)

        // Drop 3rd consecutive frame -> exceeds maxLostFramesBeforeReset (3)
        controller.processFrame(emptyBoundary) {}
        assertEquals("State should cleanly return to SEARCHING after 3 consecutive lost frames", ScannerState.SEARCHING, controller.state)
    }

    @Test
    fun `recovering from single frame drop quickly restores stability without full cold restart`() {
        val controller = AutoCaptureController(requiredStableFrames = 5)
        val validBoundary = createBoundary(left = 0.1f, top = 0.1f, right = 0.9f, bottom = 0.9f)
        val emptyBoundary = DetectedBoundary.EMPTY

        // Establish steady state
        repeat(4) {
            controller.processFrame(validBoundary) {}
        }
        assertEquals(ScannerState.HOLD_STEADY, controller.state)

        // Single frame dropped
        controller.processFrame(emptyBoundary) {}

        // Document reappears immediately
        controller.processFrame(validBoundary) {}

        // State should remain in HOLD_STEADY or DETECTED and stability progress must be > 0
        assertTrue(controller.state == ScannerState.HOLD_STEADY || controller.state == ScannerState.DETECTED)
        assertTrue(controller.stabilityProgress > 0f)
    }

    @Test
    fun `capture transitions to REVIEW_PAGE and never auto-captures while in review`() {
        var captureCount = 0
        val controller = AutoCaptureController(requiredStableFrames = 3)
        val boundary = createBoundary()

        // 1 baseline + 3 stable frames -> triggers capture
        repeat(4) {
            controller.processFrame(boundary) { captureCount++ }
        }
        assertEquals(1, captureCount)
        assertEquals(ScannerState.CAPTURING, controller.state)

        // Complete capture -> transitions to REVIEW_PAGE
        controller.onCaptureCompleted()
        assertEquals(ScannerState.REVIEW_PAGE, controller.state)

        // Feed 20 subsequent frames with document still perfectly in frame
        repeat(20) {
            controller.processFrame(boundary) { captureCount++ }
        }

        // Must remain strictly locked at 1 capture while in REVIEW_PAGE
        assertEquals("Holding frame in view must never trigger duplicate capture while reviewing", 1, captureCount)
        assertEquals(ScannerState.REVIEW_PAGE, controller.state)
    }

    @Test
    fun `prepareForNextPage resets controller to SEARCHING and enables second page capture`() {
        var captureCount = 0
        val controller = AutoCaptureController(requiredStableFrames = 3)
        val boundary = createBoundary()

        // Page 1 capture
        repeat(4) {
            controller.processFrame(boundary) { captureCount++ }
        }
        assertEquals(1, captureCount)
        controller.onCaptureCompleted()
        assertEquals(ScannerState.REVIEW_PAGE, controller.state)

        // User explicitly taps "+ Add Page" in review screen
        controller.prepareForNextPage()
        assertEquals(ScannerState.SEARCHING, controller.state)
        assertEquals(0f, controller.stabilityProgress, 0.001f)

        // Page 2: Feed 1 baseline + 3 stable frames
        repeat(4) {
            controller.processFrame(boundary) { captureCount++ }
        }

        assertEquals("Second page must capture cleanly after prepareForNextPage", 2, captureCount)
        assertEquals(ScannerState.CAPTURING, controller.state)
    }

    @Test
    fun `crossed corners and non-convex quadrilaterals fail isValidCandidate and are rejected`() {
        val crossedCorners = listOf(
            Offset(0.1f, 0.1f), // TL
            Offset(0.9f, 0.9f), // Crossed to BR
            Offset(0.9f, 0.1f), // TR
            Offset(0.1f, 0.9f)  // BL
        )

        val crossedBoundary = DetectedBoundary(
            corners = crossedCorners,
            boundingBox = RectF(0.1f, 0.1f, 0.9f, 0.9f),
            isDetected = true,
            isSharp = true,
            isAdequateLight = true,
            confidence = 0.9f,
            luminance = 120f,
            sharpnessScore = 25f
        )

        assertFalse("Crossed/twisted corners must fail isValidCandidate", crossedBoundary.isValidCandidate)

        val controller = AutoCaptureController()
        var captureTriggered = false
        repeat(10) {
            controller.processFrame(crossedBoundary) { captureTriggered = true }
        }

        assertFalse(captureTriggered)
        assertEquals(ScannerState.SEARCHING, controller.state)
    }

    @Test
    fun `valid convex quadrilateral passes isValidCandidate`() {
        val validBoundary = createBoundary(left = 0.15f, top = 0.15f, right = 0.85f, bottom = 0.85f)
        assertTrue("Convex rectangular quadrilateral must pass isValidCandidate", validBoundary.isValidCandidate)
    }
}
