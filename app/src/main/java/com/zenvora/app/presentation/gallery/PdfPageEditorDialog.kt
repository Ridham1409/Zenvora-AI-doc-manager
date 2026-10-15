package com.zenvora.app.presentation.gallery

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import android.graphics.RectF
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.RotateLeft
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Approval
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.BrandingWatermark
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.zenvora.app.core.designsystem.theme.PrimaryAccent
import com.zenvora.app.core.util.DocumentScanProcessor
import com.zenvora.app.core.util.PdfToolHelpers
import com.zenvora.app.core.util.ScanCropPreset
import com.zenvora.app.core.util.ScanFilterMode
import com.zenvora.app.presentation.pdfviewer.SignatureCaptureDialog
import com.zenvora.app.presentation.scan.InteractiveCropDialog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private val STAMP_PRESETS = listOf(
    "APPROVED", "REJECTED", "PAID", "TOP SECRET", "CONFIDENTIAL", "DRAFT", "COPY", "VOID", "REVIEWED", "RECEIVED"
)

private val STAMP_COLOR_OPTIONS = listOf(
    Pair("Crimson Red", Color(0xFFDC2626)),
    Pair("Emerald Green", Color(0xFF16A34A)),
    Pair("Royal Blue", Color(0xFF2563EB)),
    Pair("Charcoal", Color(0xFF1F2937)),
    Pair("Deep Amber", Color(0xFFD97706)),
    Pair("Purple", Color(0xFF9333EA))
)

private val WATERMARK_PRESETS = listOf(
    "CONFIDENTIAL", "DRAFT", "COPY", "DO NOT COPY", "ORIGINAL", "URGENT"
)

private val WATERMARK_COLOR_OPTIONS = listOf(
    Pair("Red", Color(0xFFDC2626)),
    Pair("Blue", Color(0xFF2563EB)),
    Pair("Gray", Color(0xFF6B7280)),
    Pair("Black", Color(0xFF111827)),
    Pair("Green", Color(0xFF16A34A)),
    Pair("Amber", Color(0xFFD97706))
)

/**
 * Full-Featured, Theme-Aware Page Editor for Selected PDF Pages.
 *
 * Implements all 10 standard tools via a horizontally scrollable bottom toolbar:
 * 1. Crop (Interactive 4-corner perspective & crop)
 * 2. Rotate Left (-90°)
 * 3. Rotate Right (+90°)
 * 4. Reset (Restores original unedited page)
 * 5. Annotate (Freehand drawing with color/stroke options)
 * 6. Signature (Draw new signature + interactive draggable/resizable placement)
 * 7. Stamp (Presets, custom text, box/rounded/oval styles, interactive placement)
 * 8. Watermark (Presets, custom text, diagonal/horizontal/tiled layouts, opacity)
 * 9. Filter (Clean Doc, B&W Text, Grayscale, Magic Color, Original)
 * 10. Adjust (Brightness & Contrast sliders)
 *
 * Non-destructive: Original PDF is never modified; changes are returned via [onApplyEdits].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfPageEditorDialog(
    pageIndices: List<Int>,
    initialPageIndex: Int,
    loadPageBitmap: suspend (Int, Int) -> Bitmap?,
    initialEditedBitmaps: Map<Int, Bitmap>,
    onDismiss: () -> Unit,
    onApplyEdits: (Map<Int, Bitmap>) -> Unit
) {
    val scope = rememberCoroutineScope()

    // Working copy of edits per page index
    val workingEdits = remember {
        mutableStateMapOf<Int, Bitmap>().apply {
            putAll(initialEditedBitmaps)
        }
    }

    // Cache of original unedited bitmaps
    val originalBitmaps = remember { mutableStateMapOf<Int, Bitmap>() }

    // Undo history per page index
    val pageHistory = remember { mutableStateMapOf<Int, MutableList<Bitmap>>() }

    var currentSelectedIndex by remember {
        mutableIntStateOf(
            if (pageIndices.contains(initialPageIndex)) initialPageIndex else pageIndices.firstOrNull() ?: 0
        )
    }

    var currentBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isLoadingCurrent by remember { mutableStateOf(true) }

    // Tool Dialog States
    var showCropDialog by remember { mutableStateOf(false) }
    var showAnnotateDialog by remember { mutableStateOf(false) }
    var showSignatureCaptureDialog by remember { mutableStateOf(false) }
    var showSignaturePlacementDialog by remember { mutableStateOf(false) }
    var pendingSignatureBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var showStampDialog by remember { mutableStateOf(false) }
    var showWatermarkDialog by remember { mutableStateOf(false) }
    var showFilterDialog by remember { mutableStateOf(false) }
    var showAdjustDialog by remember { mutableStateOf(false) }

    fun pushHistory(oldBmp: Bitmap?) {
        if (oldBmp != null) {
            val history = pageHistory.getOrPut(currentSelectedIndex) { mutableListOf() }
            if (history.size >= 10) history.removeAt(0)
            history.add(oldBmp)
        }
    }

    fun applyBitmapEdit(newBmp: Bitmap) {
        pushHistory(currentBitmap)
        currentBitmap = newBmp
        workingEdits[currentSelectedIndex] = newBmp
    }

    fun undoLastEdit() {
        val history = pageHistory[currentSelectedIndex]
        if (!history.isNullOrEmpty()) {
            val previous = history.removeAt(history.lastIndex)
            currentBitmap = previous
            workingEdits[currentSelectedIndex] = previous
        }
    }

    // Load active page bitmap
    LaunchedEffect(currentSelectedIndex) {
        isLoadingCurrent = true
        if (workingEdits.containsKey(currentSelectedIndex)) {
            currentBitmap = workingEdits[currentSelectedIndex]
        } else {
            val fresh = loadPageBitmap(currentSelectedIndex, 1440)
            if (fresh != null) {
                originalBitmaps[currentSelectedIndex] = fresh
                currentBitmap = fresh
            }
        }
        isLoadingCurrent = false
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnClickOutside = false
        )
    ) {
        BackHandler(enabled = true) {
            onDismiss()
        }

        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                // 1. Top Header Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Cancel",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        val currentPosition = pageIndices.indexOf(currentSelectedIndex) + 1
                        Text(
                            text = if (pageIndices.size > 1) {
                                "Edit Page $currentPosition of ${pageIndices.size} (Page ${currentSelectedIndex + 1})"
                            } else {
                                "Edit Page ${currentSelectedIndex + 1}"
                            },
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Original PDF remains safe",
                            style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val hasUndo = (pageHistory[currentSelectedIndex]?.isNotEmpty() == true)
                        IconButton(
                            onClick = { undoLastEdit() },
                            enabled = hasUndo
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Undo,
                                contentDescription = "Undo",
                                tint = if (hasUndo) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outlineVariant
                            )
                        }

                        Spacer(modifier = Modifier.width(4.dp))

                        Button(
                            onClick = { onApplyEdits(workingEdits.toMap()) },
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryAccent),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Apply", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // 2. Main Interactive Image Canvas
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        isLoadingCurrent -> {
                            CircularProgressIndicator(
                                color = PrimaryAccent,
                                modifier = Modifier.size(44.dp)
                            )
                        }
                        currentBitmap != null -> {
                            Image(
                                bitmap = currentBitmap!!.asImageBitmap(),
                                contentDescription = "Page ${currentSelectedIndex + 1} Preview",
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(12.dp))
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp)),
                                contentScale = ContentScale.Fit
                            )
                        }
                        else -> {
                            Text(
                                text = "Unable to load page bitmap",
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // 3. Multi-page Navigation Bar (if more than 1 page selected)
                if (pageIndices.size > 1) {
                    val currentIndexInSelection = pageIndices.indexOf(currentSelectedIndex)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                if (currentIndexInSelection > 0) {
                                    currentSelectedIndex = pageIndices[currentIndexInSelection - 1]
                                }
                            },
                            enabled = currentIndexInSelection > 0,
                            modifier = Modifier
                                .size(34.dp)
                                .background(
                                    if (currentIndexInSelection > 0) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent,
                                    CircleShape
                                )
                        ) {
                            Icon(
                                imageVector = Icons.Default.ChevronLeft,
                                contentDescription = "Previous Page",
                                tint = if (currentIndexInSelection > 0) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline
                            )
                        }

                        Text(
                            text = "Page ${currentIndexInSelection + 1} of ${pageIndices.size}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        IconButton(
                            onClick = {
                                if (currentIndexInSelection < pageIndices.size - 1) {
                                    currentSelectedIndex = pageIndices[currentIndexInSelection + 1]
                                }
                            },
                            enabled = currentIndexInSelection < pageIndices.size - 1,
                            modifier = Modifier
                                .size(34.dp)
                                .background(
                                    if (currentIndexInSelection < pageIndices.size - 1) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent,
                                    CircleShape
                                )
                        ) {
                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = "Next Page",
                                tint = if (currentIndexInSelection < pageIndices.size - 1) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline
                            )
                        }
                    }
                }

                // 4. Complete Horizontally Scrollable Toolbar (All 10 Tools)
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 6.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // 1. Crop
                        EditorActionButton(
                            icon = Icons.Default.Crop,
                            label = "Crop",
                            onClick = {
                                if (currentBitmap != null) {
                                    showCropDialog = true
                                }
                            }
                        )

                        // 2. Rotate Left (-90°)
                        EditorActionButton(
                            icon = Icons.AutoMirrored.Filled.RotateLeft,
                            label = "Rotate Left",
                            onClick = {
                                currentBitmap?.let { bmp ->
                                    scope.launch(Dispatchers.Default) {
                                        val matrix = Matrix().apply { postRotate(-90f) }
                                        val rotated = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, matrix, true)
                                        withContext(Dispatchers.Main) {
                                            applyBitmapEdit(rotated)
                                        }
                                    }
                                }
                            }
                        )

                        // 3. Rotate Right (+90°)
                        EditorActionButton(
                            icon = Icons.AutoMirrored.Filled.RotateRight,
                            label = "Rotate Right",
                            onClick = {
                                currentBitmap?.let { bmp ->
                                    scope.launch(Dispatchers.Default) {
                                        val matrix = Matrix().apply { postRotate(90f) }
                                        val rotated = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, matrix, true)
                                        withContext(Dispatchers.Main) {
                                            applyBitmapEdit(rotated)
                                        }
                                    }
                                }
                            }
                        )

                        // 4. Reset
                        EditorActionButton(
                            icon = Icons.Default.RestartAlt,
                            label = "Reset",
                            onClick = {
                                scope.launch {
                                    val orig = originalBitmaps[currentSelectedIndex]
                                        ?: loadPageBitmap(currentSelectedIndex, 1440)
                                    if (orig != null) {
                                        originalBitmaps[currentSelectedIndex] = orig
                                        pushHistory(currentBitmap)
                                        currentBitmap = orig
                                        workingEdits.remove(currentSelectedIndex)
                                    }
                                }
                            }
                        )

                        // 5. Annotate
                        EditorActionButton(
                            icon = Icons.Default.Brush,
                            label = "Annotate",
                            onClick = {
                                if (currentBitmap != null) {
                                    showAnnotateDialog = true
                                }
                            }
                        )

                        // 6. Signature
                        EditorActionButton(
                            icon = Icons.Default.Draw,
                            label = "Signature",
                            onClick = {
                                showSignatureCaptureDialog = true
                            }
                        )

                        // 7. Stamp
                        EditorActionButton(
                            icon = Icons.Default.Approval,
                            label = "Stamp",
                            onClick = {
                                if (currentBitmap != null) {
                                    showStampDialog = true
                                }
                            }
                        )

                        // 8. Watermark
                        EditorActionButton(
                            icon = Icons.Default.BrandingWatermark,
                            label = "Watermark",
                            onClick = {
                                if (currentBitmap != null) {
                                    showWatermarkDialog = true
                                }
                            }
                        )

                        // 9. Filter
                        EditorActionButton(
                            icon = Icons.Default.AutoFixHigh,
                            label = "Filter",
                            onClick = {
                                if (currentBitmap != null) {
                                    showFilterDialog = true
                                }
                            }
                        )

                        // 10. Adjust
                        EditorActionButton(
                            icon = Icons.Default.Tune,
                            label = "Adjust",
                            onClick = {
                                if (currentBitmap != null) {
                                    showAdjustDialog = true
                                }
                            }
                        )
                    }
                }
            }
        }

        // Sub-dialog 1: Interactive 4-Corner Crop & Perspective Rectification
        if (showCropDialog && currentBitmap != null) {
            InteractiveCropDialog(
                bitmap = currentBitmap!!,
                initialPreset = ScanCropPreset.FREE_CROP,
                onDismissRequest = { showCropDialog = false },
                onConfirmCrop = { cropped ->
                    showCropDialog = false
                    applyBitmapEdit(cropped)
                }
            )
        }

        // Sub-dialog 2: Freehand Annotation Dialog
        if (showAnnotateDialog && currentBitmap != null) {
            PageAnnotationDialog(
                bitmap = currentBitmap!!,
                onDismiss = { showAnnotateDialog = false },
                onApply = { annotated ->
                    showAnnotateDialog = false
                    applyBitmapEdit(annotated)
                }
            )
        }

        // Sub-dialog 3a: Signature Capture Dialog
        if (showSignatureCaptureDialog) {
            SignatureCaptureDialog(
                onDismissRequest = { showSignatureCaptureDialog = false },
                onSaveSignature = { sigBmp ->
                    pendingSignatureBitmap = sigBmp
                    showSignatureCaptureDialog = false
                    showSignaturePlacementDialog = true
                }
            )
        }

        // Sub-dialog 3b: Interactive Signature Placement on Page
        if (showSignaturePlacementDialog && pendingSignatureBitmap != null && currentBitmap != null) {
            PageSignaturePlacementDialog(
                pageBitmap = currentBitmap!!,
                signatureBitmap = pendingSignatureBitmap!!,
                onDismiss = {
                    showSignaturePlacementDialog = false
                    pendingSignatureBitmap = null
                },
                onApply = { placedBitmap ->
                    showSignaturePlacementDialog = false
                    pendingSignatureBitmap = null
                    applyBitmapEdit(placedBitmap)
                }
            )
        }

        // Sub-dialog 4: Stamp Editor Dialog
        if (showStampDialog && currentBitmap != null) {
            PageStampEditorDialog(
                pageBitmap = currentBitmap!!,
                onDismiss = { showStampDialog = false },
                onApply = { stampedBitmap ->
                    showStampDialog = false
                    applyBitmapEdit(stampedBitmap)
                }
            )
        }

        // Sub-dialog 5: Watermark Editor Dialog
        if (showWatermarkDialog && currentBitmap != null) {
            PageWatermarkEditorDialog(
                pageBitmap = currentBitmap!!,
                onDismiss = { showWatermarkDialog = false },
                onApply = { watermarkedBitmap ->
                    showWatermarkDialog = false
                    applyBitmapEdit(watermarkedBitmap)
                }
            )
        }

        // Sub-dialog 6: Filter Selector Dialog
        if (showFilterDialog && currentBitmap != null) {
            PageFilterDialog(
                baseBitmap = originalBitmaps[currentSelectedIndex] ?: currentBitmap!!,
                onDismiss = { showFilterDialog = false },
                onApply = { filteredBitmap ->
                    showFilterDialog = false
                    applyBitmapEdit(filteredBitmap)
                }
            )
        }

        // Sub-dialog 7: Adjust Dialog
        if (showAdjustDialog && currentBitmap != null) {
            PageAdjustDialog(
                baseBitmap = originalBitmaps[currentSelectedIndex] ?: currentBitmap!!,
                onDismiss = { showAdjustDialog = false },
                onApply = { adjustedBitmap ->
                    showAdjustDialog = false
                    applyBitmapEdit(adjustedBitmap)
                }
            )
        }
    }
}

@Composable
private fun EditorActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .clickable(onClick = onClick)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
    }
}

/**
 * Fullscreen Interactive Annotation Editor.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PageAnnotationDialog(
    bitmap: Bitmap,
    onDismiss: () -> Unit,
    onApply: (Bitmap) -> Unit
) {
    val colors = listOf(
        Pair("Black", Color(0xFF111827)),
        Pair("Red", Color(0xFFDC2626)),
        Pair("Blue", Color(0xFF2563EB)),
        Pair("Green", Color(0xFF16A34A)),
        Pair("Amber", Color(0xFFD97706)),
        Pair("Yellow", Color(0xFFFACC15)),
        Pair("White", Color(0xFFFFFFFF))
    )

    var selectedColor by remember { mutableStateOf(colors[0].second) }
    var strokeWidth by remember { mutableFloatStateOf(6f) }
    var isHighlighter by remember { mutableStateOf(false) }

    data class AnnotationStroke(
        val points: List<Offset>,
        val color: Color,
        val width: Float,
        val isHighlighter: Boolean
    )

    val strokes = remember { mutableStateListOf<AnnotationStroke>() }
    var currentPoints by remember { mutableStateOf<List<Offset>>(emptyList()) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                // Top Action Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Cancel")
                    }

                    Text(
                        text = "Annotate Page",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )

                    Row {
                        IconButton(
                            onClick = { if (strokes.isNotEmpty()) strokes.removeAt(strokes.lastIndex) },
                            enabled = strokes.isNotEmpty()
                        ) {
                            Icon(imageVector = Icons.AutoMirrored.Filled.Undo, contentDescription = "Undo")
                        }

                        IconButton(
                            onClick = { strokes.clear() },
                            enabled = strokes.isNotEmpty()
                        ) {
                            Icon(imageVector = Icons.Default.Clear, contentDescription = "Clear")
                        }

                        Button(
                            onClick = {
                                val result = bitmap.copy(Bitmap.Config.ARGB_8888, true)
                                val canvas = Canvas(result)
                                for (stroke in strokes) {
                                    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                        color = stroke.color.toArgb()
                                        this.strokeWidth = stroke.width
                                        style = Paint.Style.STROKE
                                        strokeCap = Paint.Cap.ROUND
                                        strokeJoin = Paint.Join.ROUND
                                        if (stroke.isHighlighter) {
                                            alpha = 110
                                        }
                                    }
                                    if (stroke.points.size > 1) {
                                        val p = AndroidPath()
                                        p.moveTo(stroke.points[0].x, stroke.points[0].y)
                                        for (i in 1 until stroke.points.size) {
                                            p.lineTo(stroke.points[i].x, stroke.points[i].y)
                                        }
                                        canvas.drawPath(p, paint)
                                    }
                                }
                                onApply(result)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryAccent),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Done", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Canvas Area
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val density = androidx.compose.ui.platform.LocalDensity.current
                    val maxW = constraints.maxWidth.toFloat()
                    val maxH = constraints.maxHeight.toFloat()
                    val bmpAspect = bitmap.width.toFloat() / bitmap.height.toFloat()
                    val (fitW, fitH) = if (maxW / maxH > bmpAspect) {
                        Pair(maxH * bmpAspect, maxH)
                    } else {
                        Pair(maxW, maxW / bmpAspect)
                    }
                    val fitWDp = with(density) { fitW.toDp() }
                    val fitHDp = with(density) { fitH.toDp() }

                    Box(
                        modifier = Modifier
                            .size(fitWDp, fitHDp)
                            .clip(RoundedCornerShape(8.dp))
                    ) {
                        Image(
                            bitmap = bitmap.asImageBitmap(),
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Fit
                        )

                        androidx.compose.foundation.Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(Unit) {
                                    detectDragGestures(
                                        onDragStart = { offset ->
                                            val scaleX = bitmap.width.toFloat() / size.width.toFloat()
                                            val scaleY = bitmap.height.toFloat() / size.height.toFloat()
                                            currentPoints = listOf(Offset(offset.x * scaleX, offset.y * scaleY))
                                        },
                                        onDrag = { change, _ ->
                                            change.consume()
                                            val scaleX = bitmap.width.toFloat() / size.width.toFloat()
                                            val scaleY = bitmap.height.toFloat() / size.height.toFloat()
                                            currentPoints = currentPoints + Offset(change.position.x * scaleX, change.position.y * scaleY)
                                        },
                                        onDragEnd = {
                                            if (currentPoints.isNotEmpty()) {
                                                strokes.add(
                                                    AnnotationStroke(
                                                        points = currentPoints,
                                                        color = selectedColor,
                                                        width = strokeWidth * (bitmap.width.toFloat() / 720f).coerceAtLeast(1f),
                                                        isHighlighter = isHighlighter
                                                    )
                                                )
                                                currentPoints = emptyList()
                                            }
                                        },
                                        onDragCancel = { currentPoints = emptyList() }
                                    )
                                }
                        ) {
                            val invScaleX = size.width.toFloat() / bitmap.width.toFloat()
                            val invScaleY = size.height.toFloat() / bitmap.height.toFloat()

                            for (stroke in strokes) {
                                if (stroke.points.size > 1) {
                                    val path = androidx.compose.ui.graphics.Path()
                                    path.moveTo(stroke.points[0].x * invScaleX, stroke.points[0].y * invScaleY)
                                    for (i in 1 until stroke.points.size) {
                                        path.lineTo(stroke.points[i].x * invScaleX, stroke.points[i].y * invScaleY)
                                    }
                                    drawPath(
                                        path = path,
                                        color = stroke.color.copy(alpha = if (stroke.isHighlighter) 0.45f else 1.0f),
                                        style = androidx.compose.ui.graphics.drawscope.Stroke(
                                            width = stroke.width * invScaleX,
                                            cap = androidx.compose.ui.graphics.StrokeCap.Round,
                                            join = androidx.compose.ui.graphics.StrokeJoin.Round
                                        )
                                    )
                                }
                            }

                            if (currentPoints.size > 1) {
                                val path = androidx.compose.ui.graphics.Path()
                                path.moveTo(currentPoints[0].x * invScaleX, currentPoints[0].y * invScaleY)
                                for (i in 1 until currentPoints.size) {
                                    path.lineTo(currentPoints[i].x * invScaleX, currentPoints[i].y * invScaleY)
                                }
                                drawPath(
                                    path = path,
                                    color = selectedColor.copy(alpha = if (isHighlighter) 0.45f else 1.0f),
                                    style = androidx.compose.ui.graphics.drawscope.Stroke(
                                        width = strokeWidth * (bitmap.width.toFloat() / 720f).coerceAtLeast(1f) * invScaleX,
                                        cap = androidx.compose.ui.graphics.StrokeCap.Round,
                                        join = androidx.compose.ui.graphics.StrokeJoin.Round
                                    )
                                )
                            }
                        }
                    }
                }

                // Controls Footer: Color picker & stroke widths
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 4.dp,
                    modifier = Modifier.padding(12.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            colors.forEach { (name, col) ->
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(col)
                                        .border(
                                            width = if (selectedColor == col) 3.dp else 1.dp,
                                            color = if (selectedColor == col) PrimaryAccent else Color.Gray.copy(alpha = 0.5f),
                                            shape = CircleShape
                                        )
                                        .clickable { selectedColor = col }
                                )
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            FilterChip(
                                selected = isHighlighter,
                                onClick = { isHighlighter = !isHighlighter },
                                label = { Text("Highlight", fontSize = 11.sp) }
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Stroke:", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            listOf(Pair("Fine", 3f), Pair("Medium", 6f), Pair("Thick", 14f)).forEach { (lbl, w) ->
                                FilterChip(
                                    selected = strokeWidth == w,
                                    onClick = { strokeWidth = w },
                                    label = { Text(lbl, fontSize = 11.sp) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Interactive Signature Placement Dialog directly within Page Editor.
 */
@Composable
private fun PageSignaturePlacementDialog(
    pageBitmap: Bitmap,
    signatureBitmap: Bitmap,
    onDismiss: () -> Unit,
    onApply: (Bitmap) -> Unit
) {
    var normX by remember { mutableFloatStateOf(0.55f) }
    var normY by remember { mutableFloatStateOf(0.70f) }
    var normWidth by remember { mutableFloatStateOf(0.35f) }
    var rotation by remember { mutableFloatStateOf(0f) }
    var opacity by remember { mutableFloatStateOf(1.0f) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Cancel")
                    }

                    Text(
                        text = "Position Signature",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )

                    Button(
                        onClick = {
                            val composite = PdfToolHelpers.compositeOverlayOnBitmap(
                                baseBitmap = pageBitmap,
                                overlay = signatureBitmap,
                                normX = normX,
                                normY = normY,
                                normWidth = normWidth,
                                rotationDegrees = rotation,
                                opacity = opacity
                            )
                            onApply(composite)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryAccent),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Apply", fontWeight = FontWeight.Bold)
                    }
                }

                // Interactive Canvas
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val density = androidx.compose.ui.platform.LocalDensity.current
                    val maxW = constraints.maxWidth.toFloat()
                    val maxH = constraints.maxHeight.toFloat()
                    val bmpAspect = pageBitmap.width.toFloat() / pageBitmap.height.toFloat()
                    val (fitW, fitH) = if (maxW / maxH > bmpAspect) {
                        Pair(maxH * bmpAspect, maxH)
                    } else {
                        Pair(maxW, maxW / bmpAspect)
                    }
                    val fitWDp = with(density) { fitW.toDp() }
                    val fitHDp = with(density) { fitH.toDp() }

                    val sigAspect = signatureBitmap.width.toFloat() / signatureBitmap.height.toFloat().coerceAtLeast(1f)
                    val overlayW = fitW * normWidth
                    val overlayH = overlayW / sigAspect
                    val overlayWDp = with(density) { overlayW.toDp() }
                    val overlayHDp = with(density) { overlayH.toDp() }

                    val offsetX = normX * fitW
                    val offsetY = normY * fitH

                    Box(
                        modifier = Modifier
                            .size(fitWDp, fitHDp)
                            .clip(RoundedCornerShape(8.dp))
                    ) {
                        Image(
                            bitmap = pageBitmap.asImageBitmap(),
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Fit
                        )

                        // Draggable signature overlay
                        Box(
                            modifier = Modifier
                                .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
                                .size(overlayWDp, overlayHDp)
                                .graphicsLayer {
                                    rotationZ = rotation
                                    alpha = opacity
                                }
                                .border(1.5.dp, PrimaryAccent, RoundedCornerShape(4.dp))
                                .pointerInput(Unit) {
                                    detectDragGestures { change, dragAmount ->
                                        change.consume()
                                        normX = (normX + dragAmount.x / fitW).coerceIn(0f, 1f - normWidth)
                                        normY = (normY + dragAmount.y / fitH).coerceIn(0f, 0.95f)
                                    }
                                }
                        ) {
                            Image(
                                bitmap = signatureBitmap.asImageBitmap(),
                                contentDescription = "Signature",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Fit
                            )
                        }
                    }
                }

                // Controls Footer
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 4.dp,
                    modifier = Modifier.padding(12.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Size: ${(normWidth * 100).toInt()}%", fontSize = 12.sp)
                            Slider(
                                value = normWidth,
                                onValueChange = { normWidth = it.coerceIn(0.15f, 0.85f) },
                                valueRange = 0.15f..0.85f,
                                modifier = Modifier.weight(1f).padding(horizontal = 12.dp)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Rotate: ${rotation.toInt()}°", fontSize = 12.sp)
                            Slider(
                                value = rotation,
                                onValueChange = { rotation = it },
                                valueRange = -180f..180f,
                                modifier = Modifier.weight(1f).padding(horizontal = 12.dp)
                            )
                            IconButton(onClick = { rotation = ((rotation + 90f) % 360f) }) {
                                Icon(imageVector = Icons.AutoMirrored.Filled.RotateRight, contentDescription = "+90°")
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Stamp Editor Dialog for Page Editor.
 */
@Composable
private fun PageStampEditorDialog(
    pageBitmap: Bitmap,
    onDismiss: () -> Unit,
    onApply: (Bitmap) -> Unit
) {
    var stampText by remember { mutableStateOf("APPROVED") }
    var stampStyle by remember { mutableStateOf("RECTANGLE") }
    var selectedColor by remember { mutableStateOf(STAMP_COLOR_OPTIONS[0]) }
    var includeDate by remember { mutableStateOf(true) }
    var stampOpacity by remember { mutableFloatStateOf(0.85f) }
    var stampScale by remember { mutableFloatStateOf(0.40f) }
    var stampRotation by remember { mutableFloatStateOf(-12f) }

    var normX by remember { mutableFloatStateOf(0.35f) }
    var normY by remember { mutableFloatStateOf(0.20f) }

    val currentDateStr = remember {
        SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date())
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Cancel")
                    }

                    Text(
                        text = "Add Stamp",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )

                    Button(
                        onClick = {
                            val stampBmp = PdfToolHelpers.createStampBitmap(
                                text = stampText,
                                style = stampStyle,
                                colorArgb = selectedColor.second.toArgb(),
                                opacity = stampOpacity,
                                includeDate = includeDate,
                                dateString = currentDateStr
                            )
                            val composite = PdfToolHelpers.compositeOverlayOnBitmap(
                                baseBitmap = pageBitmap,
                                overlay = stampBmp,
                                normX = normX,
                                normY = normY,
                                normWidth = stampScale,
                                rotationDegrees = stampRotation,
                                opacity = stampOpacity
                            )
                            onApply(composite)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryAccent),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Apply", fontWeight = FontWeight.Bold)
                    }
                }

                // Interactive Canvas
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val density = androidx.compose.ui.platform.LocalDensity.current
                    val maxW = constraints.maxWidth.toFloat()
                    val maxH = constraints.maxHeight.toFloat()
                    val bmpAspect = pageBitmap.width.toFloat() / pageBitmap.height.toFloat()
                    val (fitW, fitH) = if (maxW / maxH > bmpAspect) {
                        Pair(maxH * bmpAspect, maxH)
                    } else {
                        Pair(maxW, maxW / bmpAspect)
                    }
                    val fitWDp = with(density) { fitW.toDp() }
                    val fitHDp = with(density) { fitH.toDp() }

                    val stampBmp = remember(stampText, stampStyle, selectedColor, includeDate) {
                        PdfToolHelpers.createStampBitmap(
                            text = stampText,
                            style = stampStyle,
                            colorArgb = selectedColor.second.toArgb(),
                            opacity = stampOpacity,
                            includeDate = includeDate,
                            dateString = currentDateStr
                        )
                    }

                    val stampAspect = stampBmp.width.toFloat() / stampBmp.height.toFloat().coerceAtLeast(1f)
                    val overlayW = fitW * stampScale
                    val overlayH = overlayW / stampAspect
                    val overlayWDp = with(density) { overlayW.toDp() }
                    val overlayHDp = with(density) { overlayH.toDp() }
                    val offsetX = normX * fitW
                    val offsetY = normY * fitH

                    Box(
                        modifier = Modifier
                            .size(fitWDp, fitHDp)
                            .clip(RoundedCornerShape(8.dp))
                    ) {
                        Image(
                            bitmap = pageBitmap.asImageBitmap(),
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Fit
                        )

                        Box(
                            modifier = Modifier
                                .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
                                .size(overlayWDp, overlayHDp)
                                .graphicsLayer {
                                    rotationZ = stampRotation
                                    alpha = stampOpacity
                                }
                                .border(1.dp, PrimaryAccent.copy(alpha = 0.5f), RoundedCornerShape(4.dp))
                                .pointerInput(Unit) {
                                    detectDragGestures { change, dragAmount ->
                                        change.consume()
                                        normX = (normX + dragAmount.x / fitW).coerceIn(0f, 1f - stampScale)
                                        normY = (normY + dragAmount.y / fitH).coerceIn(0f, 0.95f)
                                    }
                                }
                        ) {
                            Image(
                                bitmap = stampBmp.asImageBitmap(),
                                contentDescription = "Stamp",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Fit
                            )
                        }
                    }
                }

                // Stamp Controls
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 4.dp,
                    modifier = Modifier.padding(12.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Presets
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            STAMP_PRESETS.forEach { preset ->
                                FilterChip(
                                    selected = stampText == preset,
                                    onClick = { stampText = preset },
                                    label = { Text(preset, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                                )
                            }
                        }

                        // Styles & Date
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                listOf("RECTANGLE" to "Box", "ROUNDED" to "Round", "OVAL" to "Oval").forEach { (style, lbl) ->
                                    FilterChip(
                                        selected = stampStyle == style,
                                        onClick = { stampStyle = style },
                                        label = { Text(lbl, fontSize = 11.sp) }
                                    )
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = includeDate, onCheckedChange = { includeDate = it })
                                Text("Date", fontSize = 12.sp)
                            }
                        }

                        // Colors
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            STAMP_COLOR_OPTIONS.forEach { opt ->
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(opt.second)
                                        .border(
                                            width = if (selectedColor == opt) 3.dp else 1.dp,
                                            color = if (selectedColor == opt) PrimaryAccent else Color.Gray.copy(alpha = 0.5f),
                                            shape = CircleShape
                                        )
                                        .clickable { selectedColor = opt }
                                )
                            }
                        }

                        // Sliders: Size & Rotation
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Size", fontSize = 12.sp)
                            Slider(
                                value = stampScale,
                                onValueChange = { stampScale = it },
                                valueRange = 0.20f..0.75f,
                                modifier = Modifier.weight(1f)
                            )
                            Text("Angle", fontSize = 12.sp)
                            Slider(
                                value = stampRotation,
                                onValueChange = { stampRotation = it },
                                valueRange = -45f..45f,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Watermark Editor Dialog for Page Editor.
 */
@Composable
private fun PageWatermarkEditorDialog(
    pageBitmap: Bitmap,
    onDismiss: () -> Unit,
    onApply: (Bitmap) -> Unit
) {
    var watermarkText by remember { mutableStateOf("CONFIDENTIAL") }
    var selectedColor by remember { mutableStateOf(WATERMARK_COLOR_OPTIONS[0]) }
    var opacity by remember { mutableFloatStateOf(0.25f) }
    var layoutMode by remember { mutableStateOf("DIAGONAL") } // DIAGONAL, HORIZONTAL, TILED
    var fontSizeRatio by remember { mutableFloatStateOf(0.08f) }

    val rotation = when (layoutMode) {
        "DIAGONAL" -> -45f
        "TILED" -> -30f
        else -> 0f
    }
    val isTiled = layoutMode == "TILED"

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Cancel")
                    }

                    Text(
                        text = "Add Watermark",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )

                    Button(
                        onClick = {
                            val composite = PdfToolHelpers.applyWatermarkToBitmap(
                                baseBitmap = pageBitmap,
                                text = watermarkText,
                                colorArgb = selectedColor.second.toArgb(),
                                opacity = opacity,
                                rotationDegrees = rotation,
                                isTiled = isTiled,
                                fontSizeRatio = fontSizeRatio
                            )
                            onApply(composite)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryAccent),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Apply", fontWeight = FontWeight.Bold)
                    }
                }

                // Live Preview Canvas
                val previewBitmap = remember(watermarkText, selectedColor, opacity, rotation, isTiled, fontSizeRatio) {
                    PdfToolHelpers.applyWatermarkToBitmap(
                        baseBitmap = pageBitmap,
                        text = watermarkText,
                        colorArgb = selectedColor.second.toArgb(),
                        opacity = opacity,
                        rotationDegrees = rotation,
                        isTiled = isTiled,
                        fontSizeRatio = fontSizeRatio
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        bitmap = previewBitmap.asImageBitmap(),
                        contentDescription = "Watermark Preview",
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(8.dp)),
                        contentScale = ContentScale.Fit
                    )
                }

                // Watermark Controls
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 4.dp,
                    modifier = Modifier.padding(12.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Presets
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            WATERMARK_PRESETS.forEach { preset ->
                                FilterChip(
                                    selected = watermarkText == preset,
                                    onClick = { watermarkText = preset },
                                    label = { Text(preset, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                                )
                            }
                        }

                        // Custom Text Input
                        OutlinedTextField(
                            value = watermarkText,
                            onValueChange = { watermarkText = it },
                            label = { Text("Watermark Text") },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Layout options
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            listOf("DIAGONAL" to "Diagonal", "HORIZONTAL" to "Horizontal", "TILED" to "Tiled / Grid").forEach { (mode, lbl) ->
                                FilterChip(
                                    selected = layoutMode == mode,
                                    onClick = { layoutMode = mode },
                                    label = { Text(lbl, fontSize = 11.sp) }
                                )
                            }
                        }

                        // Colors
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            WATERMARK_COLOR_OPTIONS.forEach { opt ->
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(opt.second)
                                        .border(
                                            width = if (selectedColor == opt) 3.dp else 1.dp,
                                            color = if (selectedColor == opt) PrimaryAccent else Color.Gray.copy(alpha = 0.5f),
                                            shape = CircleShape
                                        )
                                        .clickable { selectedColor = opt }
                                )
                            }
                        }

                        // Sliders: Opacity & Size
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Opacity: ${(opacity * 100).toInt()}%", fontSize = 12.sp)
                            Slider(
                                value = opacity,
                                onValueChange = { opacity = it },
                                valueRange = 0.05f..0.75f,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Filter Selector Dialog for Page Editor.
 */
@Composable
private fun PageFilterDialog(
    baseBitmap: Bitmap,
    onDismiss: () -> Unit,
    onApply: (Bitmap) -> Unit
) {
    val filters = listOf(
        Pair(ScanFilterMode.ORIGINAL, "Original"),
        Pair(ScanFilterMode.DOCUMENT_CLEAN, "Clean Doc"),
        Pair(ScanFilterMode.BLACK_AND_WHITE, "B&W Text"),
        Pair(ScanFilterMode.GRAYSCALE, "Grayscale"),
        Pair(ScanFilterMode.MAGIC_COLOR, "Magic Color")
    )

    var selectedFilter by remember { mutableStateOf(ScanFilterMode.DOCUMENT_CLEAN) }
    var filteredBitmap by remember { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(selectedFilter) {
        withContext(Dispatchers.Default) {
            val processed = DocumentScanProcessor.processDocumentImage(
                source = baseBitmap,
                rotationDegrees = 0,
                preset = ScanCropPreset.FULL_FRAME,
                filter = selectedFilter
            )
            filteredBitmap = processed
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Filter & Enhance", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Live preview
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    if (filteredBitmap != null) {
                        Image(
                            bitmap = filteredBitmap!!.asImageBitmap(),
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Fit
                        )
                    } else {
                        CircularProgressIndicator(modifier = Modifier.size(28.dp))
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    filters.forEach { (mode, label) ->
                        FilterChip(
                            selected = selectedFilter == mode,
                            onClick = { selectedFilter = mode },
                            label = { Text(label, fontSize = 12.sp) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    filteredBitmap?.let { onApply(it) }
                },
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryAccent)
            ) {
                Text("Apply")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

/**
 * Adjust (Brightness & Contrast) Dialog for Page Editor.
 */
@Composable
private fun PageAdjustDialog(
    baseBitmap: Bitmap,
    onDismiss: () -> Unit,
    onApply: (Bitmap) -> Unit
) {
    var brightness by remember { mutableFloatStateOf(0f) }
    var contrast by remember { mutableFloatStateOf(1.0f) }

    val previewBitmap = remember(brightness, contrast) {
        PdfToolHelpers.applyAdjustmentToBitmap(baseBitmap, brightness, contrast)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Adjust Image", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        bitmap = previewBitmap.asImageBitmap(),
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit
                    )
                }

                // Brightness slider
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Brightness", fontSize = 12.sp)
                        Text("${brightness.toInt()}", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Slider(
                        value = brightness,
                        onValueChange = { brightness = it },
                        valueRange = -80f..80f
                    )
                }

                // Contrast slider
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Contrast", fontSize = 12.sp)
                        Text(String.format(Locale.US, "%.1fx", contrast), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Slider(
                        value = contrast,
                        onValueChange = { contrast = it },
                        valueRange = 0.5f..1.8f
                    )
                }

                TextButton(
                    onClick = {
                        brightness = 0f
                        contrast = 1.0f
                    },
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text("Reset Adjustments", fontSize = 11.sp)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onApply(previewBitmap) },
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryAccent)
            ) {
                Text("Apply")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
