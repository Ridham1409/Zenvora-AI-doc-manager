package com.zenvora.app.presentation.scan.scanner

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.AspectRatio
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.core.SurfaceOrientedMeteringPointFactory
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FlashAuto
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil3.compose.AsyncImage
import com.zenvora.app.core.util.DocumentScanProcessor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.Executors

import com.zenvora.app.core.util.ImageOrientationHelper

/**
 * Representation of a scanned page held in the active scanning session.
 */
data class ScannedPageItem(
    val file: File,
    val rawOriginalFile: File? = null,
    val detectedCorners: List<Offset>? = null,
    val timestamp: Long = System.currentTimeMillis(),
    val thumbnailBitmap: Bitmap? = null
)

/**
 * Shared state holder for passing captured pages between the camera scanner and the review screen.
 */
object ScanSessionRepository {
    val pages = mutableStateListOf<ScannedPageItem>()

    fun clear() {
        pages.forEach { item ->
            try { item.file.delete() } catch (_: Exception) {}
            try { item.rawOriginalFile?.delete() } catch (_: Exception) {}
        }
        pages.clear()
    }

    fun addPage(
        file: File,
        bitmap: Bitmap?,
        rawOriginalFile: File? = null,
        detectedCorners: List<Offset>? = null
    ) {
        pages.add(
            ScannedPageItem(
                file = file,
                thumbnailBitmap = bitmap,
                rawOriginalFile = rawOriginalFile,
                detectedCorners = detectedCorners
            )
        )
    }

    fun removePage(index: Int) {
        if (index in pages.indices) {
            val item = pages.removeAt(index)
            try { item.file.delete() } catch (_: Exception) {}
            try { item.rawOriginalFile?.delete() } catch (_: Exception) {}
        }
    }

    fun movePage(fromIndex: Int, toIndex: Int) {
        if (fromIndex in pages.indices && toIndex in pages.indices && fromIndex != toIndex) {
            val item = pages.removeAt(fromIndex)
            pages.add(toIndex, item)
        }
    }

    fun replacePage(
        index: Int,
        newFile: File,
        newBitmap: Bitmap?,
        rawOriginalFile: File? = null,
        detectedCorners: List<Offset>? = null
    ) {
        if (index in pages.indices) {
            val old = pages[index]
            try { old.file.delete() } catch (_: Exception) {}
            try { old.rawOriginalFile?.delete() } catch (_: Exception) {}
            pages[index] = ScannedPageItem(
                file = newFile,
                thumbnailBitmap = newBitmap,
                rawOriginalFile = rawOriginalFile ?: old.rawOriginalFile,
                detectedCorners = detectedCorners ?: old.detectedCorners
            )
        }
    }
}

/**
 * Smart Auto & Manual Document and Object Scanner.
 *
 * Implements:
 * 1. Live CameraX camera preview with torch/flash control.
 * 2. Segmented mode switcher: "Auto" (automatic stability-based capture) vs "Manual" (tactile shutter).
 * 3. Real-time CV boundary detector for rectangular documents, cards, books, and physical objects.
 * 4. Animated glowing outline overlay indicating detected target corners.
 * 5. Multi-frame stability gate (checks center drift, area stability, sharpness, and adequate light).
 * 6. Visible hold-steady countdown ring and state indicators (Searching, Detected, Hold steady, Capturing).
 * 7. Photo gallery import for existing files.
 * 8. Thumbnail badge tracking total pages scanned in session with direct navigation to Scan Review.
 */
@Composable
fun SmartScannerScreen(
    onNavigateBack: () -> Unit,
    onNavigateToReview: () -> Unit,
    initialFolderId: String? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        if (!granted) {
            Toast.makeText(context, "Camera permission is required to scan documents", Toast.LENGTH_LONG).show()
        }
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    BackHandler {
        onNavigateBack()
    }

    if (!hasCameraPermission) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(24.dp)
            ) {
                Text(
                    text = "Camera Permission Required",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Zenvora needs camera access to detect documents and scan offline.",
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 14.sp
                )
                Spacer(modifier = Modifier.height(20.dp))
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color(0xFF2D5FD8),
                    modifier = Modifier.clickable {
                        permissionLauncher.launch(Manifest.permission.CAMERA)
                    }
                ) {
                    Text(
                        text = "Grant Permission",
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp)
                    )
                }
            }
        }
        return
    }

    val detector = remember { ScanBoundaryDetector() }
    val controller = remember {
        AutoCaptureController(
            requiredStableFrames = 6,
            maxCornerDrift = 0.040f,
            cooldownDurationMs = 1800L
        )
    }

    var scanMode by remember { mutableStateOf(controller.mode) }
    var scannerState by remember { mutableStateOf(controller.state) }
    var stabilityProgress by remember { mutableStateOf(controller.stabilityProgress) }
    var isPaused by remember { mutableStateOf(controller.isPaused) }
    var torchMode by remember { mutableStateOf(controller.torchMode) }

    val haptic = LocalHapticFeedback.current

    var detectedBoundary by remember { mutableStateOf(DetectedBoundary.EMPTY) }
    var isCapturing by remember { mutableStateOf(false) }
    var isShutterFlashing by remember { mutableStateOf(false) }
    var previewWidth by remember { mutableFloatStateOf(0f) }
    var previewHeight by remember { mutableFloatStateOf(0f) }

    // Tap-to-focus state
    var focusTarget by remember { mutableStateOf<Offset?>(null) }
    var focusRingAlpha by remember { mutableFloatStateOf(0f) }

    // CameraX instance references
    var camera by remember { mutableStateOf<Camera?>(null) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }

    DisposableEffect(Unit) {
        onDispose {
            analysisExecutor.shutdown()
        }
    }

    // Auto-fade focus ring after tap
    LaunchedEffect(focusTarget) {
        if (focusTarget != null) {
            focusRingAlpha = 1f
            kotlinx.coroutines.delay(1000)
            focusRingAlpha = 0f
            focusTarget = null
        }
    }

    // Shutter flash reset
    LaunchedEffect(isShutterFlashing) {
        if (isShutterFlashing) {
            kotlinx.coroutines.delay(100)
            isShutterFlashing = false
        }
    }

    // Prepare controller for next page when resuming or returning from Review
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                if (controller.state == ScannerState.REVIEW_PAGE || controller.state == ScannerState.CAPTURING) {
                    controller.prepareForNextPage()
                    scannerState = controller.state
                    stabilityProgress = 0f
                    detectedBoundary = DetectedBoundary.EMPTY
                    detector.reset()
                    isCapturing = false
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Continuous Document Focus Metering when stabilizing
    LaunchedEffect(scannerState) {
        if (scannerState == ScannerState.STABILIZING && camera != null && previewWidth > 0f && previewHeight > 0f) {
            try {
                val center = detectedBoundary.center
                val previewCenter = ScannerCoordinateMapper.mapImagePointToPreview(
                    imagePoint = center,
                    viewWidth = previewWidth,
                    viewHeight = previewHeight,
                    imageWidth = detectedBoundary.frameWidth.toFloat().coerceAtLeast(1f),
                    imageHeight = detectedBoundary.frameHeight.toFloat().coerceAtLeast(1f),
                    isFitCenter = true
                )
                val factory = SurfaceOrientedMeteringPointFactory(previewWidth, previewHeight)
                val point = factory.createPoint(previewCenter.x * previewWidth, previewCenter.y * previewHeight)
                val action = FocusMeteringAction.Builder(point, FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE)
                    .setAutoCancelDuration(2, java.util.concurrent.TimeUnit.SECONDS)
                    .build()
                camera?.cameraControl?.startFocusAndMetering(action)
            } catch (_: Exception) {}
        }
    }

    // Capture execution logic
    fun executeCapture() {
        if (isCapturing || controller.state == ScannerState.REVIEW_PAGE) return
        val capture = imageCapture ?: return

        isCapturing = true
        isShutterFlashing = true
        try {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        } catch (_: Exception) {}

        val snapshotBoundary = detectedBoundary
        val currentViewW = previewWidth
        val currentViewH = previewHeight

        controller.onManualCaptureInitiated()
        scannerState = ScannerState.CAPTURING

        val outputDir = File(context.cacheDir, "scan_captures").apply { mkdirs() }
        val outputFile = File(outputDir, "capture_${System.currentTimeMillis()}.jpg")
        val outputOptions = ImageCapture.OutputFileOptions.Builder(outputFile).build()

        capture.takePicture(
            outputOptions,
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                    scope.launch(Dispatchers.IO) {
                        try {
                            // 1. Decode oriented bitmap using EXIF normalization
                            val orientedBitmap = ImageOrientationHelper.decodeOrientedBitmap(outputFile)
                            if (orientedBitmap != null) {
                                // Keep raw file for manual crop adjustment or Reset
                                val rawOriginalFile = File(outputDir, "raw_${System.currentTimeMillis()}.jpg")
                                outputFile.copyTo(rawOriginalFile, overwrite = true)

                                // 2. Perspective correction if authentic full boundary detected
                                val isSafeToCrop = snapshotBoundary.isDetected &&
                                        snapshotBoundary.corners.size == 4 &&
                                        snapshotBoundary.isValidCandidate

                                val previewCorners = if (isSafeToCrop && snapshotBoundary.frameWidth > 0 && snapshotBoundary.frameHeight > 0 && currentViewW > 0f && currentViewH > 0f) {
                                    ScannerCoordinateMapper.mapImageCornersToPreview(
                                        corners = snapshotBoundary.corners,
                                        viewWidth = currentViewW,
                                        viewHeight = currentViewH,
                                        imageWidth = snapshotBoundary.frameWidth.toFloat(),
                                        imageHeight = snapshotBoundary.frameHeight.toFloat(),
                                        isFitCenter = true
                                    )
                                } else {
                                    snapshotBoundary.corners
                                }

                                val finalBitmap = if (isSafeToCrop) {
                                    // Map normalized corners from ImageAnalysis coordinate space to ImageCapture bitmap space
                                    // in case camera hardware falls back to a different aspect ratio between streams.
                                    val captureCorners = if (snapshotBoundary.frameWidth > 0 && snapshotBoundary.frameHeight > 0) {
                                        val analysisW = snapshotBoundary.frameWidth.toFloat()
                                        val analysisH = snapshotBoundary.frameHeight.toFloat()
                                        val captureW = orientedBitmap.width.toFloat()
                                        val captureH = orientedBitmap.height.toFloat()
                                        if (kotlin.math.abs((analysisW / analysisH) - (captureW / captureH)) > 0.02f) {
                                            ScannerCoordinateMapper.mapImageCornersToPreview(
                                                corners = snapshotBoundary.corners,
                                                viewWidth = captureW,
                                                viewHeight = captureH,
                                                imageWidth = analysisW,
                                                imageHeight = analysisH,
                                                isFitCenter = false
                                            )
                                        } else {
                                            snapshotBoundary.corners
                                        }
                                    } else {
                                        snapshotBoundary.corners
                                    }

                                    // Expand corners slightly (1.5%) from centroid to avoid clipping printed margins.
                                    val polyCenter = Offset(
                                        captureCorners.sumOf { it.x.toDouble() }.toFloat() / 4f,
                                        captureCorners.sumOf { it.y.toDouble() }.toFloat() / 4f
                                    )
                                    val expandedCorners = captureCorners.map { pt ->
                                        val dx = pt.x - polyCenter.x
                                        val dy = pt.y - polyCenter.y
                                        Offset(
                                            x = (polyCenter.x + dx * 1.015f).coerceIn(0f, 1f),
                                            y = (polyCenter.y + dy * 1.015f).coerceIn(0f, 1f)
                                        )
                                    }
                                    val cornerFloats = floatArrayOf(
                                        expandedCorners[0].x, expandedCorners[0].y,
                                        expandedCorners[1].x, expandedCorners[1].y,
                                        expandedCorners[2].x, expandedCorners[2].y,
                                        expandedCorners[3].x, expandedCorners[3].y
                                    )
                                    DocumentScanProcessor.applyPerspectiveCorrection(orientedBitmap, cornerFloats)
                                } else {
                                    orientedBitmap
                                }

                                ImageOrientationHelper.saveBitmapNormalized(finalBitmap, outputFile, quality = 95)

                                val thumbScale = 240f / maxOf(finalBitmap.width, finalBitmap.height)
                                val thumb = Bitmap.createScaledBitmap(
                                    finalBitmap,
                                    (finalBitmap.width * thumbScale).toInt().coerceAtLeast(1),
                                    (finalBitmap.height * thumbScale).toInt().coerceAtLeast(1),
                                    true
                                )

                                if (finalBitmap != orientedBitmap && !orientedBitmap.isRecycled) {
                                    orientedBitmap.recycle()
                                }

                                withContext(Dispatchers.Main) {
                                    ScanSessionRepository.addPage(
                                        file = outputFile,
                                        bitmap = thumb,
                                        rawOriginalFile = rawOriginalFile,
                                        detectedCorners = if (isSafeToCrop) previewCorners else null
                                    )
                                    controller.onCaptureCompleted()
                                    scannerState = ScannerState.REVIEW_PAGE
                                    isCapturing = false
                                    detector.reset()
                                    onNavigateToReview()
                                }
                            } else {
                                withContext(Dispatchers.Main) {
                                    isCapturing = false
                                    controller.resetStability()
                                    scannerState = ScannerState.SEARCHING
                                }
                            }
                        } catch (e: Exception) {
                            withContext(Dispatchers.Main) {
                                isCapturing = false
                                controller.resetStability()
                                scannerState = ScannerState.SEARCHING
                            }
                        }
                    }
                }

                override fun onError(exception: ImageCaptureException) {
                    isCapturing = false
                    controller.resetStability()
                    scannerState = ScannerState.SEARCHING
                    Toast.makeText(context, "Capture failed: ${exception.message}", Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    // Gallery Import Launcher
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetMultipleContents()
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            scope.launch(Dispatchers.IO) {
                uris.forEach { uri ->
                    val raw = ImageOrientationHelper.decodeOrientedBitmap(context, uri, maxDimension = 2400)
                    if (raw != null) {
                        val outputDir = File(context.cacheDir, "scan_captures").apply { mkdirs() }
                        val file = File(outputDir, "import_${System.currentTimeMillis()}_${(0..999).random()}.jpg")
                        ImageOrientationHelper.saveBitmapNormalized(raw, file)
                        val thumbScale = 240f / maxOf(raw.width, raw.height)
                        val thumb = Bitmap.createScaledBitmap(
                            raw,
                            (raw.width * thumbScale).toInt().coerceAtLeast(1),
                            (raw.height * thumbScale).toInt().coerceAtLeast(1),
                            true
                        )
                        withContext(Dispatchers.Main) {
                            ScanSessionRepository.addPage(file, thumb, rawOriginalFile = file)
                        }
                    }
                }
                withContext(Dispatchers.Main) {
                    onNavigateToReview()
                }
            }
        }
    }

    // Torch control
    fun updateTorch(newTorch: TorchMode) {
        val cam = camera ?: return
        if (!cam.cameraInfo.hasFlashUnit()) return

        torchMode = newTorch
        controller.setTorch(newTorch)
        when (newTorch) {
            TorchMode.ON -> cam.cameraControl.enableTorch(true)
            TorchMode.OFF -> cam.cameraControl.enableTorch(false)
            TorchMode.AUTO -> {
                // If auto, turn on only if average luminance is low (< 50)
                val needTorch = detectedBoundary.luminance < 55f
                cam.cameraControl.enableTorch(needTorch)
            }
        }
    }

    // Screen Layout
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // 1. CameraX PreviewView with Pinch-to-Zoom & Tap-to-Focus
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(camera) {
                    detectTransformGestures { _, _, zoom, _ ->
                        if (zoom != 1f) {
                            camera?.let { cam ->
                                val zoomState = cam.cameraInfo.zoomState.value
                                val currentRatio = zoomState?.zoomRatio ?: 1f
                                val minRatio = zoomState?.minZoomRatio ?: 1f
                                val maxRatio = zoomState?.maxZoomRatio ?: 8f
                                val target = (currentRatio * zoom).coerceIn(minRatio, minOf(maxRatio, 6f))
                                cam.cameraControl.setZoomRatio(target)
                            }
                        }
                    }
                }
                .pointerInput(previewWidth, previewHeight) {
                    detectTapGestures { offset ->
                        val cam = camera ?: return@detectTapGestures
                        focusTarget = offset
                        val factory = SurfaceOrientedMeteringPointFactory(
                            if (previewWidth > 0f) previewWidth else 1080f,
                            if (previewHeight > 0f) previewHeight else 1920f
                        )
                        val point = factory.createPoint(offset.x, offset.y)
                        val action = FocusMeteringAction.Builder(point, FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE)
                            .setAutoCancelDuration(3, java.util.concurrent.TimeUnit.SECONDS)
                            .build()
                        cam.cameraControl.startFocusAndMetering(action)
                    }
                }
        ) {
            AndroidView(
                factory = { ctx ->
                    PreviewView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        // FIT_CENTER ensures 100% full sensor FOV with NO center zoom distortion (fixes 10cm vs 15cm bug)
                        scaleType = PreviewView.ScaleType.FIT_CENTER

                        val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                        cameraProviderFuture.addListener({
                            val cameraProvider = cameraProviderFuture.get()

                            val previewResolutionSelector = ResolutionSelector.Builder()
                                .setAspectRatioStrategy(
                                    AspectRatioStrategy(
                                        AspectRatio.RATIO_4_3,
                                        AspectRatioStrategy.FALLBACK_RULE_AUTO
                                    )
                                )
                                .build()

                            val preview = Preview.Builder()
                                .setResolutionSelector(previewResolutionSelector)
                                .build().also {
                                    it.setSurfaceProvider(surfaceProvider)
                                }

                            // Request maximum sensor resolution (12MP/48MP/50MP) with high-quality multi-frame processing
                            val captureResolutionSelector = ResolutionSelector.Builder()
                                .setAspectRatioStrategy(
                                    AspectRatioStrategy(
                                        AspectRatio.RATIO_4_3,
                                        AspectRatioStrategy.FALLBACK_RULE_AUTO
                                    )
                                )
                                .setResolutionStrategy(
                                    ResolutionStrategy.HIGHEST_AVAILABLE_STRATEGY
                                )
                                .build()

                            val capture = ImageCapture.Builder()
                                .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
                                .setResolutionSelector(captureResolutionSelector)
                                .build()
                            imageCapture = capture

                            // Crisp 1280x960 resolution for boundary analysis and motion detection
                            val analysisResolutionSelector = ResolutionSelector.Builder()
                                .setAspectRatioStrategy(
                                    AspectRatioStrategy(
                                        AspectRatio.RATIO_4_3,
                                        AspectRatioStrategy.FALLBACK_RULE_AUTO
                                    )
                                )
                                .setResolutionStrategy(
                                    ResolutionStrategy(
                                        android.util.Size(1280, 960),
                                        ResolutionStrategy.FALLBACK_RULE_CLOSEST_LOWER_THEN_HIGHER
                                    )
                                )
                                .build()

                            val analysis = ImageAnalysis.Builder()
                                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                .setResolutionSelector(analysisResolutionSelector)
                                .build()
                                .also { imageAnalysis ->
                                    imageAnalysis.setAnalyzer(analysisExecutor) { imageProxy ->
                                        try {
                                            if (isCapturing || controller.state == ScannerState.REVIEW_PAGE || controller.state == ScannerState.CAPTURING) {
                                                return@setAnalyzer
                                            }
                                            val boundary = detector.analyzeFrame(imageProxy)

                                            // Post update to Compose state on Main thread
                                            ContextCompat.getMainExecutor(ctx).execute {
                                                if (isCapturing || controller.state == ScannerState.REVIEW_PAGE || controller.state == ScannerState.CAPTURING) {
                                                    return@execute
                                                }
                                                detectedBoundary = boundary
                                                controller.processFrame(boundary) {
                                                    executeCapture()
                                                }
                                                scannerState = controller.state
                                                stabilityProgress = controller.stabilityProgress
                                            }
                                        } finally {
                                            imageProxy.close()
                                        }
                                    }
                                }

                            val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA

                            try {
                                cameraProvider.unbindAll()
                                camera = cameraProvider.bindToLifecycle(
                                    lifecycleOwner,
                                    cameraSelector,
                                    preview,
                                    capture,
                                    analysis
                                )
                            } catch (e: Exception) {
                                Toast.makeText(ctx, "Failed to initialize camera: ${e.message}", Toast.LENGTH_SHORT).show()
                            }
                        }, ContextCompat.getMainExecutor(ctx))
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        // 2. Detection Overlay (Draws glowing outline around detected boundary & tap focus indicator)
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val canvasW = constraints.maxWidth.toFloat()
            val canvasH = constraints.maxHeight.toFloat()
            LaunchedEffect(canvasW, canvasH) {
                previewWidth = canvasW
                previewHeight = canvasH
            }

            val pulseAnim = rememberInfiniteTransition(label = "pulse")
            val pulseGlow by pulseAnim.animateFloat(
                initialValue = 0.6f,
                targetValue = 1.0f,
                animationSpec = infiniteRepeatable(
                    animation = tween(800, easing = LinearEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "pulseGlow"
            )

            Canvas(modifier = Modifier.fillMaxSize()) {
                val corners = detectedBoundary.corners
                if (corners.size == 4 && detectedBoundary.isDetected && !isPaused) {
                    val previewCorners = if (detectedBoundary.frameWidth > 0 && detectedBoundary.frameHeight > 0) {
                        ScannerCoordinateMapper.mapImageCornersToPreview(
                            corners = corners,
                            viewWidth = canvasW,
                            viewHeight = canvasH,
                            imageWidth = detectedBoundary.frameWidth.toFloat(),
                            imageHeight = detectedBoundary.frameHeight.toFloat(),
                            isFitCenter = true
                        )
                    } else {
                        corners
                    }

                    val p0 = Offset(previewCorners[0].x * canvasW, previewCorners[0].y * canvasH)
                    val p1 = Offset(previewCorners[1].x * canvasW, previewCorners[1].y * canvasH)
                    val p2 = Offset(previewCorners[2].x * canvasW, previewCorners[2].y * canvasH)
                    val p3 = Offset(previewCorners[3].x * canvasW, previewCorners[3].y * canvasH)

                    val path = Path().apply {
                        moveTo(p0.x, p0.y)
                        lineTo(p1.x, p1.y)
                        lineTo(p2.x, p2.y)
                        lineTo(p3.x, p3.y)
                        close()
                    }

                    val outlineColor = when (scannerState) {
                        ScannerState.HOLD_STEADY -> Color(0xFF10B981) // Green
                        ScannerState.CAPTURING -> Color(0xFF38BDF8)   // Cyan
                        ScannerState.DETECTED -> Color(0xFF4FC3F0).copy(alpha = pulseGlow) // Blue
                        else -> Color(0xFF94A3B8).copy(alpha = 0.5f)
                    }

                    // Translucent fill
                    drawPath(
                        path = path,
                        color = outlineColor.copy(alpha = 0.12f)
                    )

                    // Bounding stroke
                    drawPath(
                        path = path,
                        color = outlineColor,
                        style = Stroke(
                            width = if (scannerState == ScannerState.HOLD_STEADY) 4.dp.toPx() else 2.5.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )

                    // Corner crosshairs / brackets
                    val bracketLen = 28.dp.toPx()
                    val bracketStroke = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)

                    // Top-Left corner bracket
                    drawLine(outlineColor, p0, p0 + Offset(bracketLen, 0f), bracketStroke.width)
                    drawLine(outlineColor, p0, p0 + Offset(0f, bracketLen), bracketStroke.width)

                    // Top-Right corner bracket
                    drawLine(outlineColor, p1, p1 + Offset(-bracketLen, 0f), bracketStroke.width)
                    drawLine(outlineColor, p1, p1 + Offset(0f, bracketLen), bracketStroke.width)

                    // Bottom-Right corner bracket
                    drawLine(outlineColor, p2, p2 + Offset(-bracketLen, 0f), bracketStroke.width)
                    drawLine(outlineColor, p2, p2 + Offset(0f, -bracketLen), bracketStroke.width)

                    // Bottom-Left corner bracket
                    drawLine(outlineColor, p3, p3 + Offset(bracketLen, 0f), bracketStroke.width)
                    drawLine(outlineColor, p3, p3 + Offset(0f, -bracketLen), bracketStroke.width)

                    // Animated countdown progress border along quadrilateral
                    if (scanMode == ScanMode.AUTO && stabilityProgress > 0.02f) {
                        val d01 = kotlin.math.hypot(p1.x - p0.x, p1.y - p0.y)
                        val d12 = kotlin.math.hypot(p2.x - p1.x, p2.y - p1.y)
                        val d23 = kotlin.math.hypot(p3.x - p2.x, p3.y - p2.y)
                        val d30 = kotlin.math.hypot(p0.x - p3.x, p0.y - p3.y)
                        val totalPerimeter = d01 + d12 + d23 + d30
                        val targetLen = totalPerimeter * stabilityProgress

                        val progressPath = Path().apply {
                            moveTo(p0.x, p0.y)
                            if (targetLen <= d01) {
                                val f = (targetLen / d01).coerceIn(0f, 1f)
                                lineTo(p0.x + (p1.x - p0.x) * f, p0.y + (p1.y - p0.y) * f)
                            } else {
                                lineTo(p1.x, p1.y)
                                val rem1 = targetLen - d01
                                if (rem1 <= d12) {
                                    val f = (rem1 / d12).coerceIn(0f, 1f)
                                    lineTo(p1.x + (p2.x - p1.x) * f, p1.y + (p2.y - p1.y) * f)
                                } else {
                                    lineTo(p2.x, p2.y)
                                    val rem2 = rem1 - d12
                                    if (rem2 <= d23) {
                                        val f = (rem2 / d23).coerceIn(0f, 1f)
                                        lineTo(p2.x + (p3.x - p2.x) * f, p2.y + (p3.y - p2.y) * f)
                                    } else {
                                        lineTo(p3.x, p3.y)
                                        val rem3 = rem2 - d23
                                        val f = (rem3 / d30).coerceIn(0f, 1f)
                                        lineTo(p3.x + (p0.x - p3.x) * f, p3.y + (p0.y - p3.y) * f)
                                    }
                                }
                            }
                        }

                        drawPath(
                            path = progressPath,
                            color = Color(0xFF10B981),
                            style = Stroke(
                                width = 5.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }
                }

                // Tap-to-focus visual bracket indicator
                if (focusTarget != null && focusRingAlpha > 0.05f) {
                    val target = focusTarget!!
                    val boxSize = 56.dp.toPx()
                    drawRoundRect(
                        color = Color(0xFFFBBF24).copy(alpha = focusRingAlpha),
                        topLeft = Offset(target.x - boxSize / 2f, target.y - boxSize / 2f),
                        size = androidx.compose.ui.geometry.Size(boxSize, boxSize),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(8.dp.toPx()),
                        style = Stroke(width = 2.dp.toPx())
                    )
                }
            }
        }

        // Shutter flash animation (tactile visual feedback on photo snap)
        AnimatedVisibility(
            visible = isShutterFlashing,
            enter = fadeIn(tween(30)),
            exit = fadeOut(tween(140))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White)
            )
        }

        // Processing high-res scan overlay
        if (isCapturing) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFF1E293B).copy(alpha = 0.95f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            color = Color(0xFF38BDF8),
                            strokeWidth = 2.5.dp
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Column {
                            Text(
                                text = "Enhancing Scan...",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                            Text(
                                text = "Straightening & high-res output",
                                color = Color.White.copy(alpha = 0.7f),
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }

        // 3. Top Bar (Close, Torch, Mode Pill, Pause)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Close Button
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.55f),
                modifier = Modifier.size(44.dp)
            ) {
                IconButton(onClick = onNavigateBack) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close Scanner",
                        tint = Color.White
                    )
                }
            }

            // Mode Selector Pill (Manual vs Auto)
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color.Black.copy(alpha = 0.65f),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.2f))
            ) {
                Row(
                    modifier = Modifier.padding(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Manual Option
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(
                                if (scanMode == ScanMode.MANUAL) Color(0xFF2D5FD8) else Color.Transparent
                            )
                            .clickable {
                                scanMode = ScanMode.MANUAL
                                controller.setScanMode(ScanMode.MANUAL)
                            }
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "Manual",
                            color = if (scanMode == ScanMode.MANUAL) Color.White else Color.White.copy(alpha = 0.6f),
                            fontWeight = if (scanMode == ScanMode.MANUAL) FontWeight.Bold else FontWeight.Normal,
                            fontSize = 13.sp
                        )
                    }

                    // Auto Option
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(
                                if (scanMode == ScanMode.AUTO) Color(0xFF2D5FD8) else Color.Transparent
                            )
                            .clickable {
                                scanMode = ScanMode.AUTO
                                controller.setScanMode(ScanMode.AUTO)
                            }
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "Auto",
                            color = if (scanMode == ScanMode.AUTO) Color.White else Color.White.copy(alpha = 0.6f),
                            fontWeight = if (scanMode == ScanMode.AUTO) FontWeight.Bold else FontWeight.Normal,
                            fontSize = 13.sp
                        )
                    }
                }
            }

            // Right Actions: Torch + Pause
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Torch Button
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.55f),
                    modifier = Modifier.size(44.dp)
                ) {
                    IconButton(onClick = {
                        val nextTorch = controller.toggleTorch()
                        updateTorch(nextTorch)
                    }) {
                        Icon(
                            imageVector = when (torchMode) {
                                TorchMode.ON -> Icons.Default.FlashOn
                                TorchMode.AUTO -> Icons.Default.FlashAuto
                                TorchMode.OFF -> Icons.Default.FlashOff
                            },
                            contentDescription = "Torch Toggle",
                            tint = if (torchMode == TorchMode.ON) Color(0xFFFBBF24) else Color.White
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Pause / Resume Auto Scan
                if (scanMode == ScanMode.AUTO) {
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.55f),
                        modifier = Modifier.size(44.dp)
                    ) {
                        IconButton(onClick = {
                            isPaused = controller.togglePause()
                        }) {
                            Icon(
                                imageVector = if (isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                                contentDescription = if (isPaused) "Resume Auto Scan" else "Pause Auto Scan",
                                tint = if (isPaused) Color(0xFFFBBF24) else Color.White
                            )
                        }
                    }
                }
            }
        }

        // 4. State Pill Badge (Searching, Object detected, Hold steady, Capturing)
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 68.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = when (scannerState) {
                    ScannerState.STABILIZING -> Color(0xFF065F46).copy(alpha = 0.90f) // Emerald
                    ScannerState.CAPTURING -> Color(0xFF1E3A8A).copy(alpha = 0.90f)   // Navy Blue
                    ScannerState.CANDIDATE_FOUND -> Color(0xFF1E293B).copy(alpha = 0.85f)    // Slate
                    ScannerState.REVIEW_PAGE -> Color(0xFF047857).copy(alpha = 0.90f)
                    ScannerState.SEARCHING -> Color.Black.copy(alpha = 0.65f)
                },
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    when (scannerState) {
                        ScannerState.STABILIZING -> Color(0xFF10B981)
                        ScannerState.CAPTURING -> Color(0xFF38BDF8)
                        ScannerState.REVIEW_PAGE -> Color(0xFF10B981)
                        else -> Color.White.copy(alpha = 0.2f)
                    }
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    when (scannerState) {
                        ScannerState.STABILIZING -> {
                            CircularProgressIndicator(
                                progress = { stabilityProgress },
                                modifier = Modifier.size(16.dp),
                                color = Color(0xFF10B981),
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        ScannerState.CAPTURING -> {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                color = Color(0xFF38BDF8),
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        ScannerState.REVIEW_PAGE -> {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = Color(0xFF10B981),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        else -> {}
                    }

                    Column {
                        Text(
                            text = if (isPaused) {
                                "Auto-Capture Paused"
                            } else if (scanMode == ScanMode.AUTO && scannerState == ScannerState.STABILIZING) {
                                val remaining = (maxOf(0.1f, (1f - stabilityProgress) * 1.3f) * 10).toInt() / 10.0
                                "Holding steady... ${remaining}s"
                            } else {
                                scannerState.title
                            },
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }

        // 5. Bottom Controls (Thumbnail / Counter, Shutter Button, Gallery Import)
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f))
                    )
                )
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Left: Review Thumbnail / Badge
                Box(modifier = Modifier.size(56.dp)) {
                    if (ScanSessionRepository.pages.isNotEmpty()) {
                        val lastThumb = ScanSessionRepository.pages.lastOrNull()?.thumbnailBitmap
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White.copy(alpha = 0.15f),
                            border = androidx.compose.foundation.BorderStroke(2.dp, Color(0xFF2D5FD8)),
                            modifier = Modifier
                                .size(54.dp)
                                .clickable { onNavigateToReview() }
                        ) {
                            if (lastThumb != null) {
                                androidx.compose.foundation.Image(
                                    bitmap = lastThumb.asImageBitmap(),
                                    contentDescription = "Review Scanned Pages",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }

                        // Badge showing page count
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF2D5FD8))
                                .border(1.5.dp, Color.White, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${ScanSessionRepository.pages.size}",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                        }
                    }
                }

                // Center: Shutter Button
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(84.dp)
                ) {
                    // Outer progress ring in AUTO mode during stability countdown
                    if (scanMode == ScanMode.AUTO && stabilityProgress > 0f) {
                        CircularProgressIndicator(
                            progress = { stabilityProgress },
                            modifier = Modifier.size(80.dp),
                            color = Color(0xFF10B981),
                            strokeWidth = 4.dp
                        )
                    }

                    // Shutter button
                    Surface(
                        shape = CircleShape,
                        color = if (isCapturing) Color.LightGray else Color.White,
                        border = androidx.compose.foundation.BorderStroke(
                            4.dp,
                            if (scannerState == ScannerState.STABILIZING) Color(0xFF10B981) else Color(0xFF2D5FD8)
                        ),
                        modifier = Modifier
                            .size(72.dp)
                            .clickable(enabled = !isCapturing) {
                                executeCapture()
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (isCapturing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(32.dp),
                                    color = Color(0xFF2D5FD8),
                                    strokeWidth = 3.dp
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (scanMode == ScanMode.AUTO && scannerState == ScannerState.STABILIZING)
                                                Color(0xFF10B981).copy(alpha = 0.25f)
                                            else Color.Transparent
                                        )
                                )
                            }
                        }
                    }
                }

                // Right: Gallery Import
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.15f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.3f)),
                    modifier = Modifier.size(54.dp)
                ) {
                    IconButton(onClick = {
                        galleryLauncher.launch("image/*")
                    }) {
                        Icon(
                            imageVector = Icons.Default.Image,
                            contentDescription = "Import from Gallery",
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            }
        }
    }
}
