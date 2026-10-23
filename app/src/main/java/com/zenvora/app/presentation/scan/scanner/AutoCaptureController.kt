package com.zenvora.app.presentation.scan.scanner

import androidx.compose.ui.geometry.Offset
import kotlin.math.hypot

enum class ScanMode {
    AUTO,
    MANUAL
}

enum class TorchMode {
    OFF,
    ON,
    AUTO
}

/**
 * State machine representing the document capture lifecycle:
 * SEARCHING -> CANDIDATE_FOUND -> STABILIZING -> CAPTURING -> REVIEW_PAGE
 */
enum class ScannerState(val title: String, val subtitle: String) {
    SEARCHING("Searching...", "Align document within the frame"),
    CANDIDATE_FOUND("Document detected", "Keep device still"),
    STABILIZING("Hold steady", "Capturing automatically..."),
    CAPTURING("Capturing...", "Processing high-res image"),
    REVIEW_PAGE("Page captured", "Reviewing page before next action");

    companion object {
        // Backwards compatibility aliases for existing UI and tests
        val DETECTED = CANDIDATE_FOUND
        val HOLD_STEADY = STABILIZING
        val CAPTURE_COMPLETE = REVIEW_PAGE

        // Aliases matching document capture lifecycle
        val CANDIDATE_DETECTED = CANDIDATE_FOUND
        val STABLE_DETECTION = STABILIZING
        val CAPTURED = REVIEW_PAGE
    }
}

/**
 * Controller managing the state machine and stability gate for Smart Auto Scanner.
 * Enforces strict multi-frame stability across all 4 quadrilateral corners,
 * motion damping, sharpness validation, and duplicate capture cooldown.
 *
 * Guarantees that one capture produces one reviewable document page, and that
 * auto-capture is strictly halted during REVIEW_PAGE until the user explicitly
 * chooses to add another page.
 */
class AutoCaptureController(
    val requiredStableFrames: Int = 5,
    val maxCornerDrift: Float = 0.035f,
    val cooldownDurationMs: Long = 1500L,
    val maxLostFramesBeforeReset: Int = 3
) {
    var mode: ScanMode = ScanMode.AUTO
        private set

    var state: ScannerState = ScannerState.SEARCHING
        private set

    var torchMode: TorchMode = TorchMode.OFF
        private set

    var isPaused: Boolean = false
        private set

    var stabilityProgress: Float = 0f
        private set

    private var previousCorners: List<Offset>? = null
    private var consecutiveStableFrames: Int = 0
    private var consecutiveLostFrames: Int = 0
    private var lastCaptureTimestamp: Long = 0L

    fun setScanMode(newMode: ScanMode) {
        mode = newMode
        resetStability()
    }

    fun toggleTorch(): TorchMode {
        torchMode = when (torchMode) {
            TorchMode.OFF -> TorchMode.ON
            TorchMode.ON -> TorchMode.AUTO
            TorchMode.AUTO -> TorchMode.OFF
        }
        return torchMode
    }

    fun setTorch(newTorch: TorchMode) {
        torchMode = newTorch
    }

    fun togglePause(): Boolean {
        isPaused = !isPaused
        resetStability()
        return isPaused
    }

    fun resume() {
        isPaused = false
        resetStability()
    }

    /**
     * Resets the controller and prepares it for scanning the next page.
     * Must be explicitly called when the user chooses "Add Page" or returns from review.
     * Clears all frame histories to require fresh detection and multi-frame stability.
     */
    fun prepareForNextPage() {
        state = ScannerState.SEARCHING
        previousCorners = null
        consecutiveStableFrames = 0
        consecutiveLostFrames = 0
        stabilityProgress = 0f
        lastCaptureTimestamp = 0L
    }

    /**
     * Evaluates a detected boundary against stability gates.
     * Uses multi-frame hysteresis to prevent fluttering between states on transient frame drops.
     * If all gates pass and mode is AUTO, triggers onAutoCapture.
     */
    fun processFrame(
        boundary: DetectedBoundary,
        onAutoCapture: () -> Unit
    ) {
        // Halt auto-capture during capture execution and while reviewing page
        if (state == ScannerState.CAPTURING || state == ScannerState.REVIEW_PAGE) {
            return
        }

        val now = System.currentTimeMillis()
        if (now - lastCaptureTimestamp < cooldownDurationMs) {
            stabilityProgress = 0f
            return
        }

        if (isPaused) {
            state = ScannerState.SEARCHING
            stabilityProgress = 0f
            return
        }

        // Validate document geometry via robust candidate verification
        val hasValidGeometry = boundary.isDetected &&
                boundary.corners.size >= 4 &&
                boundary.isValidCandidate

        if (!hasValidGeometry) {
            consecutiveLostFrames++
            if (consecutiveLostFrames >= maxLostFramesBeforeReset) {
                state = ScannerState.SEARCHING
                resetStability()
            } else {
                // Soft stability decay during single-frame drop to prevent UI fluttering
                consecutiveStableFrames = maxOf(0, consecutiveStableFrames - 1)
                stabilityProgress = (consecutiveStableFrames.toFloat() / requiredStableFrames).coerceIn(0f, 1f)
            }
            return
        }

        // Reset lost frame counter on valid detection
        consecutiveLostFrames = 0

        // Strict 4-corner Euclidean drift gating
        val currentCorners = boundary.corners
        val prevCorners = previousCorners

        val isPositionStable = if (prevCorners != null && prevCorners.size >= 4) {
            var allCornersStable = true
            for (i in 0 until 4) {
                val drift = hypot(
                    (currentCorners[i].x - prevCorners[i].x).toDouble(),
                    (currentCorners[i].y - prevCorners[i].y).toDouble()
                ).toFloat()
                if (drift > maxCornerDrift) {
                    allCornersStable = false
                    break
                }
            }
            allCornersStable
        } else {
            false
        }

        previousCorners = currentCorners

        val isCandidateReady = isPositionStable &&
                boundary.isSharp &&
                boundary.isAdequateLight &&
                boundary.confidence >= 0.70f

        if (isCandidateReady) {
            consecutiveStableFrames++
            stabilityProgress = (consecutiveStableFrames.toFloat() / requiredStableFrames).coerceIn(0f, 1f)

            if (consecutiveStableFrames >= 2) {
                state = ScannerState.STABILIZING
            } else {
                state = ScannerState.CANDIDATE_FOUND
            }

            if (mode == ScanMode.AUTO && consecutiveStableFrames >= requiredStableFrames) {
                state = ScannerState.CAPTURING
                lastCaptureTimestamp = now
                consecutiveStableFrames = 0
                stabilityProgress = 1f
                onAutoCapture()
            }
        } else {
            // Drop stability counter rapidly on camera shake or blur to prevent firing blurry frames
            consecutiveStableFrames = maxOf(0, consecutiveStableFrames - 2)
            stabilityProgress = (consecutiveStableFrames.toFloat() / requiredStableFrames).coerceIn(0f, 1f)
            if (consecutiveStableFrames >= 2) {
                state = ScannerState.STABILIZING
            } else {
                state = ScannerState.CANDIDATE_FOUND
            }
        }
    }

    fun onManualCaptureInitiated() {
        state = ScannerState.CAPTURING
        lastCaptureTimestamp = System.currentTimeMillis()
        resetStability()
    }

    fun onCaptureCompleted() {
        state = ScannerState.REVIEW_PAGE
        resetStability()
    }

    fun resetStability() {
        previousCorners = null
        consecutiveStableFrames = 0
        consecutiveLostFrames = 0
        stabilityProgress = 0f
        if (state != ScannerState.CAPTURING && state != ScannerState.REVIEW_PAGE) {
            state = ScannerState.SEARCHING
        }
    }
}
