package com.zenvora.app.presentation.scan

import android.graphics.Bitmap
import android.graphics.Matrix
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.RotateLeft
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.activity.compose.BackHandler
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.zenvora.app.core.designsystem.theme.PrimaryAccent
import com.zenvora.app.core.util.DocumentScanProcessor
import com.zenvora.app.core.util.ScanCropPreset
import kotlinx.coroutines.launch
import kotlin.math.hypot

/**
 * Four-corner quadrilateral coordinates for perspective crop undo/redo.
 */
data class QuadCropCorners(val tl: Offset, val tr: Offset, val br: Offset, val bl: Offset)

/**
 * Interactive Full-Screen Document Crop & 4-Corner Perspective Adjustment Dialog.
 *
 * Implements:
 * - 4 independently draggable corner handles (Top-Left, Top-Right, Bottom-Right, Bottom-Left)
 * - Draggable edge handles (Top, Right, Bottom, Left)
 * - Quadrilateral document boundary overlay with semi-transparent exterior scrim
 * - Real perspective rectification via Android Matrix.setPolyToPoly
 * - 90-degree clockwise and counter-clockwise rotation
 * - Full Undo / Redo for corner adjustments and rotations
 * - Unclipped, responsive preview fitting any device form-factor
 * - Reset and Apply actions
 */
@Composable
fun InteractiveCropDialog(
    bitmap: Bitmap,
    initialPreset: ScanCropPreset = ScanCropPreset.FREE_CROP,
    onDismissRequest: () -> Unit,
    onConfirmCrop: (Bitmap) -> Unit
) {
    val scope = rememberCoroutineScope()
    var currentBitmap by remember(bitmap) { mutableStateOf(bitmap) }
    var isProcessing by remember { mutableStateOf(false) }

    // Normalized coordinates (0.0f..1.0f) for 4 document corners
    var tl by remember { mutableStateOf(Offset(0.04f, 0.04f)) }
    var tr by remember { mutableStateOf(Offset(0.96f, 0.04f)) }
    var br by remember { mutableStateOf(Offset(0.96f, 0.96f)) }
    var bl by remember { mutableStateOf(Offset(0.04f, 0.96f)) }

    // Undo / Redo history stacks
    val undoStack = remember { mutableStateListOf<QuadCropCorners>() }
    val redoStack = remember { mutableStateListOf<QuadCropCorners>() }
    var dragStartCorners by remember { mutableStateOf<QuadCropCorners?>(null) }

    // Active drag target tracking
    var activeHandle by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnClickOutside = false
        )
    ) {
        BackHandler(enabled = true) {
            onDismissRequest()
        }
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Color(0xFF0F172A)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
            ) {
                // 1. Top Header Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onDismissRequest) {
                        Icon(Icons.Default.Close, contentDescription = "Cancel", tint = Color.White)
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Manual Crop & Perspective",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                        Text(
                            text = "Drag corners to fit document edges",
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 11.sp
                        )
                    }

                    Button(
                        onClick = {
                            if (!isProcessing) {
                                isProcessing = true
                                scope.launch {
                                    val corners = floatArrayOf(
                                        tl.x, tl.y,
                                        tr.x, tr.y,
                                        br.x, br.y,
                                        bl.x, bl.y
                                    )
                                    val cropped = DocumentScanProcessor.applyPerspectiveCorrection(
                                        source = currentBitmap,
                                        corners = corners,
                                        targetAspectRatio = null
                                    )
                                    isProcessing = false
                                    onConfirmCrop(cropped)
                                }
                            }
                        },
                        enabled = !isProcessing,
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryAccent),
                        shape = RoundedCornerShape(20.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        if (isProcessing) {
                            CircularProgressIndicator(
                                color = Color.White,
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(Icons.Default.Check, contentDescription = "Apply Crop", tint = Color.White, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Done", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                }

                // 2. Interactive Image Preview Area with Draggable Boundary
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    // Safe container bounds with margin to prevent handle clipping
                    val containerWidth = maxWidth - 24.dp
                    val containerHeight = maxHeight - 24.dp

                    val imgAspect = currentBitmap.width.toFloat() / currentBitmap.height.toFloat().coerceAtLeast(1f)
                    val containerAspect = containerWidth.value / containerHeight.value.coerceAtLeast(1f)

                    val (displayedWidthDp, displayedHeightDp) = if (imgAspect > containerAspect) {
                        val w = containerWidth
                        val h = containerWidth / imgAspect
                        w to h
                    } else {
                        val h = containerHeight
                        val w = containerHeight * imgAspect
                        w to h
                    }

                    Box(
                        modifier = Modifier.size(displayedWidthDp, displayedHeightDp)
                    ) {
                        // Background full-resolution preview image
                        Image(
                            bitmap = currentBitmap.asImageBitmap(),
                            contentDescription = "Document to crop",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Fit
                        )

                        // Canvas: Scrim, Quadrilateral Polygon, Grid lines & Handles
                        Canvas(
                            modifier = Modifier.fillMaxSize()
                        ) {
                            val w = size.width
                            val h = size.height

                            val pTL = Offset(tl.x * w, tl.y * h)
                            val pTR = Offset(tr.x * w, tr.y * h)
                            val pBR = Offset(br.x * w, br.y * h)
                            val pBL = Offset(bl.x * w, bl.y * h)

                            // Document Quadrilateral Path
                            val quadPath = Path().apply {
                                moveTo(pTL.x, pTL.y)
                                lineTo(pTR.x, pTR.y)
                                lineTo(pBR.x, pBR.y)
                                lineTo(pBL.x, pBL.y)
                                close()
                            }

                            // Dark scrim overlay with cutout path
                            val fullPath = Path().apply {
                                addRect(androidx.compose.ui.geometry.Rect(0f, 0f, w, h))
                            }
                            try {
                                val scrimPath = Path.combine(
                                    androidx.compose.ui.graphics.PathOperation.Difference,
                                    fullPath,
                                    quadPath
                                )
                                drawPath(scrimPath, color = Color.Black.copy(alpha = 0.55f))
                            } catch (_: Exception) {
                                // Fallback
                            }

                            // Boundary stroke
                            drawPath(
                                path = quadPath,
                                color = Color.White,
                                style = Stroke(width = 2.dp.toPx())
                            )

                            // Interior Rule-of-Thirds Grid
                            val third1Top = Offset(pTL.x + (pTR.x - pTL.x) / 3f, pTL.y + (pTR.y - pTL.y) / 3f)
                            val third1Bottom = Offset(pBL.x + (pBR.x - pBL.x) / 3f, pBL.y + (pBR.y - pBL.y) / 3f)
                            val third2Top = Offset(pTL.x + 2f * (pTR.x - pTL.x) / 3f, pTL.y + 2f * (pTR.y - pTL.y) / 3f)
                            val third2Bottom = Offset(pBL.x + 2f * (pBR.x - pBL.x) / 3f, pBL.y + 2f * (pBR.y - pBL.y) / 3f)

                            drawLine(Color.White.copy(alpha = 0.35f), third1Top, third1Bottom, 1.dp.toPx())
                            drawLine(Color.White.copy(alpha = 0.35f), third2Top, third2Bottom, 1.dp.toPx())

                            val third1Left = Offset(pTL.x + (pBL.x - pTL.x) / 3f, pTL.y + (pBL.y - pTL.y) / 3f)
                            val third1Right = Offset(pTR.x + (pBR.x - pTR.x) / 3f, pTR.y + (pBR.y - pTR.y) / 3f)
                            val third2Left = Offset(pTL.x + 2f * (pBL.x - pTL.x) / 3f, pTL.y + 2f * (pBL.y - pTL.y) / 3f)
                            val third2Right = Offset(pTR.x + 2f * (pBR.x - pTR.x) / 3f, pTR.y + 2f * (pBR.y - pTR.y) / 3f)

                            drawLine(Color.White.copy(alpha = 0.35f), third1Left, third1Right, 1.dp.toPx())
                            drawLine(Color.White.copy(alpha = 0.35f), third2Left, third2Right, 1.dp.toPx())

                            // 4 Corner Handles (Circles with blue accent center)
                            val handleRadius = 10.dp.toPx()
                            val cornerPoints = listOf(pTL, pTR, pBR, pBL)
                            for (cp in cornerPoints) {
                                drawCircle(Color.White, radius = handleRadius, center = cp)
                                drawCircle(Color(0xFF2563EB), radius = handleRadius - 3.dp.toPx(), center = cp)
                            }

                            // 4 Edge Center Handles
                            val edgeCenters = listOf(
                                (pTL + pTR) / 2f,
                                (pTR + pBR) / 2f,
                                (pBL + pBR) / 2f,
                                (pTL + pBL) / 2f
                            )
                            for (ep in edgeCenters) {
                                drawCircle(Color.White, radius = 8.dp.toPx(), center = ep)
                                drawCircle(Color(0xFF00897B), radius = 5.5.dp.toPx(), center = ep)
                            }
                        }

                        // Touch gestures detector for corners, edges, and panning
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(Unit) {
                                    detectDragGestures(
                                        onDragStart = { offset ->
                                            dragStartCorners = QuadCropCorners(tl, tr, br, bl)
                                            val w = size.width
                                            val h = size.height
                                            val touchNorm = Offset(offset.x / w, offset.y / h)

                                            // Determine closest handle within touch threshold
                                            val dTL = hypot(touchNorm.x - tl.x, touchNorm.y - tl.y)
                                            val dTR = hypot(touchNorm.x - tr.x, touchNorm.y - tr.y)
                                            val dBR = hypot(touchNorm.x - br.x, touchNorm.y - br.y)
                                            val dBL = hypot(touchNorm.x - bl.x, touchNorm.y - bl.y)

                                            val edgeTop = (tl + tr) / 2f
                                            val edgeRight = (tr + br) / 2f
                                            val edgeBottom = (bl + br) / 2f
                                            val edgeLeft = (tl + bl) / 2f

                                            val dTop = hypot(touchNorm.x - edgeTop.x, touchNorm.y - edgeTop.y)
                                            val dRight = hypot(touchNorm.x - edgeRight.x, touchNorm.y - edgeRight.y)
                                            val dBottom = hypot(touchNorm.x - edgeBottom.x, touchNorm.y - edgeBottom.y)
                                            val dLeft = hypot(touchNorm.x - edgeLeft.x, touchNorm.y - edgeLeft.y)

                                            val cornerThreshold = 0.12f
                                            val edgeThreshold = 0.11f
                                            val minCornerDist = minOf(dTL, dTR, dBR, dBL)
                                            val minEdgeDist = minOf(dTop, dRight, dBottom, dLeft)

                                            activeHandle = when {
                                                minCornerDist < cornerThreshold && minCornerDist <= minEdgeDist -> {
                                                    when (minCornerDist) {
                                                        dTL -> "TL"
                                                        dTR -> "TR"
                                                        dBR -> "BR"
                                                        else -> "BL"
                                                    }
                                                }
                                                minEdgeDist < edgeThreshold -> {
                                                    when (minEdgeDist) {
                                                        dTop -> "EDGE_TOP"
                                                        dRight -> "EDGE_RIGHT"
                                                        dBottom -> "EDGE_BOTTOM"
                                                        else -> "EDGE_LEFT"
                                                    }
                                                }
                                                else -> "PAN"
                                            }
                                        },
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            val w = size.width
                                            val h = size.height
                                            val dx = dragAmount.x / w
                                            val dy = dragAmount.y / h

                                            when (activeHandle) {
                                                "TL" -> {
                                                    tl = Offset((tl.x + dx).coerceIn(0f, tr.x - 0.08f), (tl.y + dy).coerceIn(0f, bl.y - 0.08f))
                                                }
                                                "TR" -> {
                                                    tr = Offset((tr.x + dx).coerceIn(tl.x + 0.08f, 1f), (tr.y + dy).coerceIn(0f, br.y - 0.08f))
                                                }
                                                "BR" -> {
                                                    br = Offset((br.x + dx).coerceIn(bl.x + 0.08f, 1f), (br.y + dy).coerceIn(tr.y + 0.08f, 1f))
                                                }
                                                "BL" -> {
                                                    bl = Offset((bl.x + dx).coerceIn(0f, br.x - 0.08f), (bl.y + dy).coerceIn(tl.y + 0.08f, 1f))
                                                }
                                                "EDGE_TOP" -> {
                                                    val safeDy = dy.coerceIn(-minOf(tl.y, tr.y), minOf(bl.y - tl.y, br.y - tr.y) - 0.05f)
                                                    val safeDx = dx.coerceIn(-minOf(tl.x, tr.x), 1f - maxOf(tl.x, tr.x))
                                                    tl = Offset(tl.x + safeDx, tl.y + safeDy)
                                                    tr = Offset(tr.x + safeDx, tr.y + safeDy)
                                                }
                                                "EDGE_BOTTOM" -> {
                                                    val safeDy = dy.coerceIn(-(minOf(bl.y - tl.y, br.y - tr.y) - 0.05f), 1f - maxOf(bl.y, br.y))
                                                    val safeDx = dx.coerceIn(-minOf(bl.x, br.x), 1f - maxOf(bl.x, br.x))
                                                    bl = Offset(bl.x + safeDx, bl.y + safeDy)
                                                    br = Offset(br.x + safeDx, br.y + safeDy)
                                                }
                                                "EDGE_LEFT" -> {
                                                    val safeDx = dx.coerceIn(-minOf(tl.x, bl.x), minOf(tr.x - tl.x, br.x - bl.x) - 0.05f)
                                                    val safeDy = dy.coerceIn(-minOf(tl.y, bl.y), 1f - maxOf(tl.y, bl.y))
                                                    tl = Offset(tl.x + safeDx, tl.y + safeDy)
                                                    bl = Offset(bl.x + safeDx, bl.y + safeDy)
                                                }
                                                "EDGE_RIGHT" -> {
                                                    val safeDx = dx.coerceIn(-(minOf(tr.x - tl.x, br.x - bl.x) - 0.05f), 1f - maxOf(tr.x, br.x))
                                                    val safeDy = dy.coerceIn(-minOf(tr.y, br.y), 1f - maxOf(tr.y, br.y))
                                                    tr = Offset(tr.x + safeDx, tr.y + safeDy)
                                                    br = Offset(br.x + safeDx, br.y + safeDy)
                                                }
                                                "PAN" -> {
                                                    // Move all 4 corners together
                                                    val canMoveX = (tl.x + dx >= 0f) && (bl.x + dx >= 0f) && (tr.x + dx <= 1f) && (br.x + dx <= 1f)
                                                    val canMoveY = (tl.y + dy >= 0f) && (tr.y + dy >= 0f) && (bl.y + dy <= 1f) && (br.y + dy <= 1f)
                                                    if (canMoveX) {
                                                        tl = Offset(tl.x + dx, tl.y)
                                                        tr = Offset(tr.x + dx, tr.y)
                                                        br = Offset(br.x + dx, br.y)
                                                        bl = Offset(bl.x + dx, bl.y)
                                                    }
                                                    if (canMoveY) {
                                                        tl = Offset(tl.x, tl.y + dy)
                                                        tr = Offset(tr.x, tr.y + dy)
                                                        br = Offset(br.x, br.y + dy)
                                                        bl = Offset(bl.x, bl.y + dy)
                                                    }
                                                }
                                            }
                                        },
                                        onDragEnd = {
                                            if (dragStartCorners != null && dragStartCorners != QuadCropCorners(tl, tr, br, bl)) {
                                                undoStack.add(dragStartCorners!!)
                                                redoStack.clear()
                                            }
                                            dragStartCorners = null
                                            activeHandle = null
                                        },
                                        onDragCancel = {
                                            dragStartCorners = null
                                            activeHandle = null
                                        }
                                    )
                                }
                        )
                    }
                }

                // 3. Consolidated Bottom Control Panel (Raised to guarantee full visibility above navigation bar)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(start = 16.dp, end = 16.dp, top = 0.dp, bottom = 48.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Controls Row: Rotate, Undo, Redo, Reset
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Rotate Left (-90°)
                        OutlinedButton(
                            onClick = {
                                undoStack.add(QuadCropCorners(tl, tr, br, bl))
                                redoStack.clear()
                                val matrix = Matrix().apply { postRotate(-90f) }
                                currentBitmap = Bitmap.createBitmap(currentBitmap, 0, 0, currentBitmap.width, currentBitmap.height, matrix, true)
                                val ntl = Offset(tr.y, 1f - tr.x)
                                val ntr = Offset(br.y, 1f - br.x)
                                val nbr = Offset(bl.y, 1f - bl.x)
                                val nbl = Offset(tl.y, 1f - tl.x)
                                tl = ntl; tr = ntr; br = nbr; bl = nbl
                            },
                            shape = RoundedCornerShape(20.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.RotateLeft, contentDescription = "Rotate -90°", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("-90°", fontSize = 11.sp)
                        }

                        // Rotate Right (+90°)
                        OutlinedButton(
                            onClick = {
                                undoStack.add(QuadCropCorners(tl, tr, br, bl))
                                redoStack.clear()
                                val matrix = Matrix().apply { postRotate(90f) }
                                currentBitmap = Bitmap.createBitmap(currentBitmap, 0, 0, currentBitmap.width, currentBitmap.height, matrix, true)
                                val ntl = Offset(1f - bl.y, bl.x)
                                val ntr = Offset(1f - tl.y, tl.x)
                                val nbr = Offset(1f - tr.y, tr.x)
                                val nbl = Offset(1f - br.y, br.x)
                                tl = ntl; tr = ntr; br = nbr; bl = nbl
                            },
                            shape = RoundedCornerShape(20.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Default.RotateRight, contentDescription = "Rotate +90°", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("+90°", fontSize = 11.sp)
                        }

                        // Undo
                        IconButton(
                            onClick = {
                                if (undoStack.isNotEmpty()) {
                                    val prev = undoStack.removeAt(undoStack.lastIndex)
                                    redoStack.add(QuadCropCorners(tl, tr, br, bl))
                                    tl = prev.tl; tr = prev.tr; br = prev.br; bl = prev.bl
                                }
                            },
                            enabled = undoStack.isNotEmpty(),
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Undo,
                                contentDescription = "Undo",
                                tint = if (undoStack.isNotEmpty()) Color.White else Color.White.copy(alpha = 0.3f),
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        // Redo
                        IconButton(
                            onClick = {
                                if (redoStack.isNotEmpty()) {
                                    val next = redoStack.removeAt(redoStack.lastIndex)
                                    undoStack.add(QuadCropCorners(tl, tr, br, bl))
                                    tl = next.tl; tr = next.tr; br = next.br; bl = next.bl
                                }
                            },
                            enabled = redoStack.isNotEmpty(),
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Redo,
                                contentDescription = "Redo",
                                tint = if (redoStack.isNotEmpty()) Color.White else Color.White.copy(alpha = 0.3f),
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        // Reset Bounds
                        TextButton(
                            onClick = {
                                undoStack.add(QuadCropCorners(tl, tr, br, bl))
                                redoStack.clear()
                                tl = Offset(0.04f, 0.04f)
                                tr = Offset(0.96f, 0.04f)
                                br = Offset(0.96f, 0.96f)
                                bl = Offset(0.04f, 0.96f)
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Default.RestartAlt, contentDescription = null, tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(2.dp))
                            Text("Reset", color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
                        }
                    }

                    // Prominent Apply Crop Button
                    Button(
                        onClick = {
                            if (!isProcessing) {
                                isProcessing = true
                                scope.launch {
                                    val corners = floatArrayOf(
                                        tl.x, tl.y,
                                        tr.x, tr.y,
                                        br.x, br.y,
                                        bl.x, bl.y
                                    )
                                    val cropped = DocumentScanProcessor.applyPerspectiveCorrection(
                                        source = currentBitmap,
                                        corners = corners,
                                        targetAspectRatio = null
                                    )
                                    isProcessing = false
                                    onConfirmCrop(cropped)
                                }
                            }
                        },
                        enabled = !isProcessing,
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryAccent),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                    ) {
                        if (isProcessing) {
                            CircularProgressIndicator(
                                color = Color.White,
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Apply Crop", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        }
                    }
                }
            }
        }
    }
}
