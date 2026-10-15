package com.zenvora.app.presentation.editor

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Approval
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.CallSplit
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.Filter
import androidx.compose.material.icons.filled.FilterAlt
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.hilt.navigation.compose.hiltViewModel
import com.zenvora.app.core.util.ScanFilterMode
import com.zenvora.app.presentation.scan.InteractiveCropDialog

/**
 * Advanced PDF Editor conforming to Part C of Zenvora Specification:
 * - Top Area: Document title, back action, editing controls, Save/Export.
 * - Main Area: High-resolution zoomable page preview with interactive drawing, text, signature, and stamp overlays.
 * - Bottom Area: Horizontal page filmstrip with lazy thumbnails, page numbers, directional reordering, and page deletion.
 */
@Composable
fun PdfEditorScreen(
    onNavigateBack: () -> Unit,
    onSaveSuccess: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PdfEditorViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()

    var showCropDialog by remember { mutableStateOf(false) }
    var showDiscardConfirm by remember { mutableStateOf(false) }

    val activePage = uiState.pages.getOrNull(uiState.activePageIndex)

    // Load active high-resolution preview bitmap lazily
    val activeBitmap by produceState<Bitmap?>(initialValue = null, key1 = uiState.activePageIndex, key2 = activePage?.isEdited) {
        value = viewModel.getPagePreviewBitmap(uiState.activePageIndex, targetWidth = 1440)
    }

    // Zoom and pan state
    var zoomScale by remember { mutableFloatStateOf(1.0f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }

    // Current in-progress drawing stroke
    val currentStrokePoints = remember { mutableStateListOf<DrawingPoint>() }

    // Image picker for adding new page
    val addPageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            viewModel.addPageFromImage(context, uri)
        }
    }

    // Handle back button
    BackHandler {
        val hasEdits = uiState.pages.any { it.isEdited }
        if (hasEdits) {
            showDiscardConfirm = true
        } else {
            onNavigateBack()
        }
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // 1. Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = {
                    val hasEdits = uiState.pages.any { it.isEdited }
                    if (hasEdits) showDiscardConfirm = true else onNavigateBack()
                }) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close Editor",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = uiState.document?.displayName ?: "PDF Editor",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (uiState.pages.isNotEmpty()) {
                        Text(
                            text = "Page ${uiState.activePageIndex + 1} of ${uiState.pages.size}",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Button(
                    onClick = { viewModel.setShowSaveDialog(true) },
                    enabled = !uiState.isSaving && uiState.pages.isNotEmpty(),
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    if (uiState.isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text("Save", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }
                }
            }

            // 2. Primary Tool Selector Shelf
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val tools = listOf(
                    EditorTool.BROWSE to Icons.Default.PanTool,
                    EditorTool.PEN to Icons.Default.Draw,
                    EditorTool.TEXT to Icons.Default.TextFields,
                    EditorTool.SIGNATURE to Icons.Default.Brush,
                    EditorTool.STAMP to Icons.Default.Approval,
                    EditorTool.ROTATE to Icons.Default.RotateRight,
                    EditorTool.CROP to Icons.Default.Crop,
                    EditorTool.FILTER to Icons.Default.FilterAlt,
                    EditorTool.SPLIT to Icons.Default.CallSplit
                )

                tools.forEach { (tool, icon) ->
                    val isSelected = uiState.activeTool == tool
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.clickable {
                            if (tool == EditorTool.ROTATE) {
                                viewModel.rotateActivePage()
                            } else if (tool == EditorTool.CROP) {
                                showCropDialog = true
                            } else if (tool == EditorTool.SPLIT) {
                                viewModel.setShowSplitDialog(true)
                            } else {
                                viewModel.selectTool(tool)
                            }
                        }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = tool.label,
                                tint = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = tool.label,
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // 3. Contextual Tool Settings Bar
            AnimatedVisibility(visible = uiState.activeTool != EditorTool.BROWSE) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    when (uiState.activeTool) {
                        EditorTool.PEN -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 16.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text("Color:", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                val penColors = listOf(0xFF000000, 0xFFDC2626, 0xFF2563EB, 0xFF16A34A, 0xFFCA8A04)
                                penColors.forEach { c ->
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(Color(c))
                                            .border(
                                                2.dp,
                                                if (uiState.activePenColor == c) MaterialTheme.colorScheme.primary else Color.White,
                                                CircleShape
                                            )
                                            .clickable { viewModel.setPenColor(c) }
                                    )
                                }

                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Size:", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                val strokeSizes = listOf(2f to "Fine", 5f to "Med", 10f to "Bold")
                                strokeSizes.forEach { (sz, lbl) ->
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (uiState.activePenStrokeWidth == sz) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                        modifier = Modifier.clickable { viewModel.setPenStrokeWidth(sz) }
                                    ) {
                                        Text(
                                            lbl,
                                            fontSize = 11.sp,
                                            color = if (uiState.activePenStrokeWidth == sz) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.weight(1f))
                                IconButton(
                                    onClick = { viewModel.undoDrawingStroke(uiState.activePageIndex) },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Undo,
                                        contentDescription = "Undo Stroke",
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { viewModel.clearDrawingStrokes(uiState.activePageIndex) },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Clear,
                                        contentDescription = "Clear Strokes",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        EditorTool.TEXT -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Tap on page or click Add to type text",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = { viewModel.setShowTextDialog(true) },
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                                ) {
                                    Text("+ Add Text", fontSize = 12.sp)
                                }
                            }
                        }

                        EditorTool.SIGNATURE -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (activePage?.signature != null) "Signature placed (drag to reposition)" else "Draw your signature",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row {
                                    if (activePage?.signature != null) {
                                        TextButton(onClick = { viewModel.clearSignature(uiState.activePageIndex) }) {
                                            Text("Remove", color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                                        }
                                    }
                                    Button(
                                        onClick = { viewModel.setShowSignatureDialog(true) },
                                        shape = RoundedCornerShape(12.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                                    ) {
                                        Text(if (activePage?.signature != null) "Change" else "Draw Signature", fontSize = 12.sp)
                                    }
                                }
                            }
                        }

                        EditorTool.STAMP -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 16.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val stamps = StampPreset.values()
                                stamps.forEach { preset ->
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = Color(preset.colorValue).copy(alpha = 0.2f),
                                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(preset.colorValue)),
                                        modifier = Modifier.clickable {
                                            viewModel.setStamp(uiState.activePageIndex, preset.label, preset.colorValue)
                                        }
                                    ) {
                                        Text(
                                            text = preset.label,
                                            color = Color(preset.colorValue),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                                if (activePage?.stamp != null) {
                                    TextButton(onClick = { viewModel.clearStamp(uiState.activePageIndex) }) {
                                        Text("Remove", color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                                    }
                                }
                            }
                        }

                        EditorTool.FILTER -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 16.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val filters = listOf(
                                    ScanFilterMode.ORIGINAL,
                                    ScanFilterMode.DOCUMENT_CLEAN,
                                    ScanFilterMode.BLACK_AND_WHITE,
                                    ScanFilterMode.GRAYSCALE,
                                    ScanFilterMode.MAGIC_COLOR
                                )
                                filters.forEach { f ->
                                    val isSel = activePage?.filter == f
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                        modifier = Modifier.clickable { viewModel.applyFilter(uiState.activePageIndex, f) }
                                    ) {
                                        Text(
                                            f.label,
                                            fontSize = 11.sp,
                                            color = if (isSel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }
                        }
                        else -> {}
                    }
                }
            }

            // 4. Main Page Canvas Area
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                    .clipToBounds(),
                contentAlignment = Alignment.Center
            ) {
                if (activeBitmap != null) {
                    BoxWithConstraints(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        val canvasW = constraints.maxWidth.toFloat()
                        val canvasH = constraints.maxHeight.toFloat()

                        // Base Page Image
                        Image(
                            bitmap = activeBitmap!!.asImageBitmap(),
                            contentDescription = "Active PDF Page",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    if (uiState.activeTool == EditorTool.BROWSE) {
                                        scaleX = zoomScale
                                        scaleY = zoomScale
                                        translationX = panOffset.x
                                        translationY = panOffset.y
                                    }
                                }
                        )

                        // Interactive Drawing / Overlay Layer
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(uiState.activeTool) {
                                    if (uiState.activeTool == EditorTool.BROWSE) {
                                        detectTransformGestures { _, pan, zoom, _ ->
                                            zoomScale = (zoomScale * zoom).coerceIn(1.0f, 5.0f)
                                            if (zoomScale > 1.0f) {
                                                val maxPanX = (canvasW * (zoomScale - 1f)) / 2f
                                                val maxPanY = (canvasH * (zoomScale - 1f)) / 2f
                                                panOffset = Offset(
                                                    x = (panOffset.x + pan.x).coerceIn(-maxPanX, maxPanX),
                                                    y = (panOffset.y + pan.y).coerceIn(-maxPanY, maxPanY)
                                                )
                                            } else {
                                                panOffset = Offset.Zero
                                            }
                                        }
                                    } else if (uiState.activeTool == EditorTool.PEN) {
                                        detectDragGestures(
                                            onDragStart = { offset ->
                                                currentStrokePoints.clear()
                                                currentStrokePoints.add(
                                                    DrawingPoint(offset.x / canvasW, offset.y / canvasH)
                                                )
                                            },
                                            onDrag = { change, _ ->
                                                change.consume()
                                                currentStrokePoints.add(
                                                    DrawingPoint(change.position.x / canvasW, change.position.y / canvasH)
                                                )
                                            },
                                            onDragEnd = {
                                                if (currentStrokePoints.isNotEmpty()) {
                                                    viewModel.addDrawingStroke(
                                                        uiState.activePageIndex,
                                                        DrawingStroke(
                                                            points = currentStrokePoints.toList(),
                                                            color = uiState.activePenColor,
                                                            strokeWidth = uiState.activePenStrokeWidth
                                                        )
                                                    )
                                                    currentStrokePoints.clear()
                                                }
                                            }
                                        )
                                    }
                                }
                        ) {
                            // Render saved pen strokes
                            activePage?.strokes?.forEach { stroke ->
                                val pts = stroke.points
                                if (pts.size >= 2) {
                                    val path = Path().apply {
                                        moveTo(pts[0].x * canvasW, pts[0].y * canvasH)
                                        for (i in 1 until pts.size) {
                                            lineTo(pts[i].x * canvasW, pts[i].y * canvasH)
                                        }
                                    }
                                    drawPath(
                                        path = path,
                                        color = Color(stroke.color),
                                        style = Stroke(
                                            width = stroke.strokeWidth.dp.toPx(),
                                            cap = StrokeCap.Round,
                                            join = StrokeJoin.Round
                                        )
                                    )
                                }
                            }

                            // Render active in-progress stroke
                            if (currentStrokePoints.size >= 2) {
                                val activePath = Path().apply {
                                    moveTo(currentStrokePoints[0].x * canvasW, currentStrokePoints[0].y * canvasH)
                                    for (i in 1 until currentStrokePoints.size) {
                                        lineTo(currentStrokePoints[i].x * canvasW, currentStrokePoints[i].y * canvasH)
                                    }
                                }
                                drawPath(
                                    path = activePath,
                                    color = Color(uiState.activePenColor),
                                    style = Stroke(
                                        width = uiState.activePenStrokeWidth.dp.toPx(),
                                        cap = StrokeCap.Round,
                                        join = StrokeJoin.Round
                                    )
                                )
                            }
                        }

                        // Draggable Text Annotations
                        activePage?.textAnnotations?.forEach { ann ->
                            var annOffset by remember(ann.id) {
                                mutableStateOf(Offset(ann.position.x * canvasW, ann.position.y * canvasH))
                            }
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .graphicsLayer {
                                        translationX = annOffset.x
                                        translationY = annOffset.y
                                    }
                                    .pointerInput(ann.id) {
                                        detectDragGestures { change, dragAmount ->
                                            change.consume()
                                            annOffset += dragAmount
                                            ann.copy(position = Offset(annOffset.x / canvasW, annOffset.y / canvasH))
                                        }
                                    }
                                    .background(Color.White.copy(alpha = 0.85f), RoundedCornerShape(4.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = ann.text,
                                    color = Color(ann.color),
                                    fontSize = ann.fontSize.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        // Draggable Signature Overlay
                        activePage?.signature?.let { sig ->
                            var sigOffset by remember(sig.id) {
                                mutableStateOf(Offset(sig.position.x * canvasW, sig.position.y * canvasH))
                            }
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .graphicsLayer {
                                        translationX = sigOffset.x
                                        translationY = sigOffset.y
                                    }
                                    .pointerInput(sig.id) {
                                        detectDragGestures { change, dragAmount ->
                                            change.consume()
                                            sigOffset += dragAmount
                                        }
                                    }
                                    .border(1.dp, Color(0xFF2563EB).copy(alpha = 0.6f), RoundedCornerShape(4.dp))
                                    .padding(4.dp)
                            ) {
                                Image(
                                    bitmap = sig.bitmap.asImageBitmap(),
                                    contentDescription = "Signature Overlay",
                                    modifier = Modifier.size(120.dp, 60.dp)
                                )
                            }
                        }

                        // Draggable Stamp Overlay
                        activePage?.stamp?.let { stp ->
                            var stpOffset by remember(stp.id) {
                                mutableStateOf(Offset(stp.position.x * canvasW, stp.position.y * canvasH))
                            }
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .graphicsLayer {
                                        translationX = stpOffset.x
                                        translationY = stpOffset.y
                                    }
                                    .pointerInput(stp.id) {
                                        detectDragGestures { change, dragAmount ->
                                            change.consume()
                                            stpOffset += dragAmount
                                        }
                                    }
                                    .border(3.dp, Color(stp.color), RoundedCornerShape(8.dp))
                                    .background(Color(stp.color).copy(alpha = 0.15f), RoundedCornerShape(8.dp))
                                    .padding(horizontal = 16.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = stp.text,
                                    color = Color(stp.color),
                                    fontWeight = FontWeight.Black,
                                    fontSize = 18.sp,
                                    letterSpacing = 1.sp
                                )
                            }
                        }
                    }
                } else {
                    CircularProgressIndicator(modifier = Modifier.size(36.dp))
                }
            }

            // 5. Bottom Filmstrip
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                itemsIndexed(uiState.pages) { idx, page ->
                    val isSelected = idx == uiState.activePageIndex
                    val thumbBitmap by produceState<Bitmap?>(initialValue = null, key1 = idx, key2 = page.isEdited) {
                        value = viewModel.getThumbnailBitmap(idx)
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = androidx.compose.foundation.BorderStroke(
                                2.dp,
                                if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent
                            ),
                            modifier = Modifier
                                .size(width = 50.dp, height = 66.dp)
                                .clickable { viewModel.selectPage(idx) }
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                if (thumbBitmap != null) {
                                    Image(
                                        bitmap = thumbBitmap!!.asImageBitmap(),
                                        contentDescription = "Page ${idx + 1}",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.PictureAsPdf,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                // Page number label
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .background(Color.Black.copy(alpha = 0.7f), RoundedCornerShape(topStart = 4.dp))
                                        .padding(horizontal = 3.dp, vertical = 1.dp)
                                ) {
                                    Text(
                                        text = "${idx + 1}",
                                        color = Color.White,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        // Reorder controls for selected item
                        if (isSelected && uiState.pages.size > 1) {
                            Row(modifier = Modifier.padding(top = 2.dp)) {
                                if (idx > 0) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Move Left",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier
                                            .size(14.dp)
                                            .clickable { viewModel.movePage(idx, idx - 1) }
                                    )
                                }
                                if (idx < uiState.pages.lastIndex) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = "Move Right",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier
                                            .size(14.dp)
                                            .clickable { viewModel.movePage(idx, idx + 1) }
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Delete Page",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clickable { viewModel.deletePage(idx) }
                                )
                            }
                        }
                    }
                }

                // Add Page card
                item {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .size(width = 50.dp, height = 66.dp)
                            .clickable { addPageLauncher.launch("image/*") }
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Add Page",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text("Add", fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }

    // 6. Interactive 4-Corner Crop Dialog
    val currentActiveBmp = activeBitmap
    if (showCropDialog && currentActiveBmp != null) {
        InteractiveCropDialog(
            bitmap = currentActiveBmp,
            onDismissRequest = { showCropDialog = false },
            onConfirmCrop = { cropped ->
                viewModel.applyCrop(uiState.activePageIndex, cropped)
                showCropDialog = false
            }
        )
    }

    // 7. Split PDF Dialog
    if (uiState.showSplitDialog) {
        var startPageStr by remember { mutableStateOf("1") }
        var endPageStr by remember { mutableStateOf("${uiState.pages.size.coerceAtMost(3)}") }

        AlertDialog(
            onDismissRequest = { viewModel.setShowSplitDialog(false) },
            title = { Text("Split PDF Document") },
            text = {
                Column {
                    Text("Select page range to extract as a new document:")
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = startPageStr,
                            onValueChange = { startPageStr = it },
                            label = { Text("From") },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = endPageStr,
                            onValueChange = { endPageStr = it },
                            label = { Text("To") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val sp = startPageStr.toIntOrNull() ?: 1
                    val ep = endPageStr.toIntOrNull() ?: uiState.pages.size
                    viewModel.splitPdfRange(context, sp, ep) { splitFile ->
                        Toast.makeText(context, "Saved split PDF: ${splitFile.name}", Toast.LENGTH_LONG).show()
                    }
                }) {
                    Text("Extract")
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.setShowSplitDialog(false) }) {
                    Text("Cancel")
                }
            }
        )
    }

    // 8. Text Annotation Dialog
    if (uiState.showTextAnnotationDialog) {
        var textInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { viewModel.setShowTextDialog(false) },
            title = { Text("Add Text Annotation") },
            text = {
                OutlinedTextField(
                    value = textInput,
                    onValueChange = { textInput = it },
                    label = { Text("Enter text") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (textInput.isNotBlank()) {
                        viewModel.addTextAnnotation(
                            uiState.activePageIndex,
                            text = textInput,
                            color = uiState.activePenColor,
                            fontSize = 18f
                        )
                    }
                }) {
                    Text("Add")
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.setShowTextDialog(false) }) {
                    Text("Cancel")
                }
            }
        )
    }

    // 9. Interactive Signature Capture Dialog
    if (uiState.showSignatureCaptureDialog) {
        SignatureCaptureDialog(
            onDismiss = { viewModel.setShowSignatureDialog(false) },
            onConfirmSignature = { bitmap ->
                viewModel.setSignature(uiState.activePageIndex, bitmap)
            }
        )
    }

    // 10. Save and Export Dialog
    if (uiState.showSaveDialog) {
        var saveAsCopy by remember { mutableStateOf(true) }
        var newTitle by remember { mutableStateOf(uiState.document?.displayName?.substringBeforeLast(".") ?: "Edited_Document") }

        AlertDialog(
            onDismissRequest = { viewModel.setShowSaveDialog(false) },
            title = { Text("Save Document Changes") },
            text = {
                Column {
                    OutlinedTextField(
                        value = newTitle,
                        onValueChange = { newTitle = it },
                        label = { Text("Document Title") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = saveAsCopy, onClick = { saveAsCopy = true })
                        Text("Save as Copy (Recommended)", fontSize = 13.sp, modifier = Modifier.clickable { saveAsCopy = true })
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = !saveAsCopy, onClick = { saveAsCopy = false })
                        Text("Replace Original Document", fontSize = 13.sp, modifier = Modifier.clickable { saveAsCopy = false })
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.saveDocument(
                        context = context,
                        saveAsCopy = saveAsCopy,
                        customTitle = newTitle,
                        onSuccess = { savedId ->
                            onSaveSuccess(savedId)
                        }
                    )
                }) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.setShowSaveDialog(false) }) {
                    Text("Cancel")
                }
            }
        )
    }

    // 11. Discard Confirmation Dialog
    if (showDiscardConfirm) {
        AlertDialog(
            onDismissRequest = { showDiscardConfirm = false },
            title = { Text("Discard Unsaved Changes?") },
            text = { Text("You have unsaved edits on this document. Exiting now will lose all annotations, rotations, and changes.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDiscardConfirm = false
                        onNavigateBack()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Discard & Exit")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardConfirm = false }) {
                    Text("Keep Editing")
                }
            }
        )
    }
}

/**
 * Finger / Stylus signature drawing canvas modal.
 */
@Composable
fun SignatureCaptureDialog(
    onDismiss: () -> Unit,
    onConfirmSignature: (Bitmap) -> Unit
) {
    val strokePoints = remember { mutableStateListOf<Offset>() }
    val path = remember { Path() }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Draw Your Signature",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
                Spacer(modifier = Modifier.height(12.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White)
                        .border(1.dp, Color.LightGray, RoundedCornerShape(10.dp))
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(Unit) {
                                detectDragGestures(
                                    onDragStart = { offset ->
                                        strokePoints.add(offset)
                                    },
                                    onDrag = { change, _ ->
                                        change.consume()
                                        strokePoints.add(change.position)
                                    }
                                )
                            }
                    ) {
                        if (strokePoints.size >= 2) {
                            val drawPath = Path().apply {
                                moveTo(strokePoints[0].x, strokePoints[0].y)
                                for (i in 1 until strokePoints.size) {
                                    lineTo(strokePoints[i].x, strokePoints[i].y)
                                }
                            }
                            drawPath(
                                path = drawPath,
                                color = Color.Black,
                                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(onClick = { strokePoints.clear() }) {
                        Text("Clear")
                    }

                    Row {
                        TextButton(onClick = onDismiss) {
                            Text("Cancel")
                        }
                        Button(
                            onClick = {
                                if (strokePoints.size >= 2) {
                                    // Render signature bitmap
                                    val bitmap = Bitmap.createBitmap(400, 200, Bitmap.Config.ARGB_8888)
                                    val canvas = android.graphics.Canvas(bitmap)
                                    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                                        color = android.graphics.Color.BLACK
                                        style = android.graphics.Paint.Style.STROKE
                                        strokeWidth = 6f
                                        strokeCap = android.graphics.Paint.Cap.ROUND
                                        strokeJoin = android.graphics.Paint.Join.ROUND
                                    }
                                    for (i in 0 until strokePoints.size - 1) {
                                        canvas.drawLine(
                                            strokePoints[i].x, strokePoints[i].y,
                                            strokePoints[i + 1].x, strokePoints[i + 1].y,
                                            paint
                                        )
                                    }
                                    onConfirmSignature(bitmap)
                                } else {
                                    onDismiss()
                                }
                            }
                        ) {
                            Text("Apply")
                        }
                    }
                }
            }
        }
    }
}
