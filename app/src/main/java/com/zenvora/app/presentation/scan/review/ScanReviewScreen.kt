package com.zenvora.app.presentation.scan.review

import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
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
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.ui.graphics.graphicsLayer
import com.zenvora.app.core.util.ImageOrientationHelper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.zenvora.app.core.util.ScanFilterMode
import com.zenvora.app.presentation.scan.InteractiveCropDialog

/**
 * Scan Review Screen inspired by high-end scanning apps.
 *
 * Implements:
 * 1. Large zoomable preview of active scanned page.
 * 2. Bottom horizontal thumbnail filmstrip with page numbers and reorder controls.
 * 3. Filter selector bar (Clean Doc, B&W Text, Grayscale, Magic Color, Original).
 * 4. Interactive 4-corner perspective & preset crop dialog.
 * 5. 90° clockwise rotation and reset controls.
 * 6. Save sheet allowing choice between Multi-Page PDF and individual images.
 * 7. Safe discard confirmation preventing accidental data loss.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScanReviewScreen(
    onNavigateBackToScanner: () -> Unit,
    onSaveCompleted: (String) -> Unit,
    onDiscardSession: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ScanReviewViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()

    // Handle system back press
    BackHandler {
        if (uiState.pages.isNotEmpty()) {
            viewModel.setShowDiscardConfirm(true)
        } else {
            onDiscardSession()
        }
    }

    // Active page bitmap resolution
    val activePage = uiState.pages.getOrNull(uiState.activePageIndex)
    val activeBitmap = activePage?.editedBitmap ?: remember(activePage) {
        if (activePage != null && activePage.sourceFile.exists()) {
            ImageOrientationHelper.decodeOrientedBitmap(activePage.sourceFile)
        } else null
    }

    // Pinch-to-zoom state for the large preview
    var zoomScale by remember { mutableFloatStateOf(1.0f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .displayCutoutPadding()
                .navigationBarsPadding()
        ) {
            // 1. Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = {
                    if (uiState.pages.isNotEmpty()) {
                        viewModel.setShowDiscardConfirm(true)
                    } else {
                        onDiscardSession()
                    }
                }) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Discard Session",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Review Scan",
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (uiState.pages.isNotEmpty()) {
                        Text(
                            text = "Page ${uiState.activePageIndex + 1} of ${uiState.pages.size}",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(
                        onClick = onNavigateBackToScanner,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }

                    Spacer(modifier = Modifier.width(4.dp))

                    Button(
                        onClick = { viewModel.setShowSaveSheet(true) },
                        enabled = uiState.pages.isNotEmpty() && !uiState.isSaving,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        ),
                        shape = RoundedCornerShape(20.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        if (uiState.isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text("Save", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        }
                    }
                }
            }

            // 2. Large Main Preview Canvas
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                    .clipToBounds(),
                contentAlignment = Alignment.Center
            ) {
                if (activeBitmap != null) {
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val maxW = constraints.maxWidth.toFloat()
                        val maxH = constraints.maxHeight.toFloat()

                        Image(
                            bitmap = activeBitmap.asImageBitmap(),
                            contentDescription = "Scanned Page Preview",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    scaleX = zoomScale
                                    scaleY = zoomScale
                                    translationX = panOffset.x
                                    translationY = panOffset.y
                                }
                                .pointerInput(Unit) {
                                    detectTransformGestures { _, pan, zoom, _ ->
                                        zoomScale = (zoomScale * zoom).coerceIn(1.0f, 4.0f)
                                        if (zoomScale > 1.0f) {
                                            val maxPanX = (maxW * (zoomScale - 1f)) / 2f
                                            val maxPanY = (maxH * (zoomScale - 1f)) / 2f
                                            panOffset = Offset(
                                                x = (panOffset.x + pan.x).coerceIn(-maxPanX, maxPanX),
                                                y = (panOffset.y + pan.y).coerceIn(-maxPanY, maxPanY)
                                            )
                                        } else {
                                            panOffset = Offset.Zero
                                        }
                                    }
                                }
                        )
                    }
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(modifier = Modifier.size(32.dp))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Loading page...",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Processing Spinner Overlay
                if (uiState.isProcessing) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.25f)),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.primary,
                            strokeWidth = 3.dp
                        )
                    }
                }
            }

            // 3. Quick Filter Chips Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val filters = listOf(
                    ScanFilterMode.DOCUMENT_CLEAN,
                    ScanFilterMode.ORIGINAL,
                    ScanFilterMode.BLACK_AND_WHITE,
                    ScanFilterMode.GRAYSCALE,
                    ScanFilterMode.MAGIC_COLOR,
                    ScanFilterMode.COLOR_ENHANCE
                )

                filters.forEach { filterMode ->
                    val isSelected = activePage?.filter == filterMode
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.clickable {
                            viewModel.setFilter(filterMode)
                        }
                    ) {
                        Text(
                            text = filterMode.label,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // 4. Page Action Toolbar (4 Main Actions: Crop, Retake, Reset, Delete)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                // 1. Crop
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { viewModel.setShowCropDialog(true) }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Crop,
                        contentDescription = "Crop Page",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Crop",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                // 2. Retake (Reopens camera for current page)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            viewModel.deleteActivePage()
                            onNavigateBackToScanner()
                        }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CameraAlt,
                        contentDescription = "Retake Page",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Retake",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                // 3. Reset Edits
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { viewModel.resetActivePage() }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.RestartAlt,
                        contentDescription = "Reset Edits",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Reset",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                // 4. Delete Page
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            if (uiState.pages.size > 1) {
                                viewModel.deleteActivePage()
                            } else {
                                viewModel.setShowDiscardConfirm(true)
                            }
                        }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete Page",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Delete",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            var draggingIndex by remember { mutableStateOf<Int?>(null) }
            var dragOffsetPx by remember { mutableFloatStateOf(0f) }

            // 5. Bottom Thumbnail Filmstrip
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                itemsIndexed(uiState.pages, key = { _, page -> page.id }) { index, page ->
                    val isSelected = index == uiState.activePageIndex
                    val isBeingDragged = draggingIndex == index
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .graphicsLayer {
                                if (isBeingDragged) {
                                    translationX = dragOffsetPx
                                    scaleX = 1.08f
                                    scaleY = 1.08f
                                    shadowElevation = 8.dp.toPx()
                                }
                            }
                            .pointerInput(page.id, uiState.pages.size) {
                                detectDragGesturesAfterLongPress(
                                    onDragStart = {
                                        draggingIndex = index
                                        dragOffsetPx = 0f
                                    },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        dragOffsetPx += dragAmount.x
                                        val currentIdx = draggingIndex ?: return@detectDragGesturesAfterLongPress
                                        val thresholdPx = 66.dp.toPx()
                                        if (dragOffsetPx > thresholdPx && currentIdx < uiState.pages.lastIndex) {
                                            viewModel.movePage(currentIdx, currentIdx + 1)
                                            draggingIndex = currentIdx + 1
                                            dragOffsetPx -= thresholdPx
                                        } else if (dragOffsetPx < -thresholdPx && currentIdx > 0) {
                                            viewModel.movePage(currentIdx, currentIdx - 1)
                                            draggingIndex = currentIdx - 1
                                            dragOffsetPx += thresholdPx
                                        }
                                    },
                                    onDragEnd = {
                                        draggingIndex = null
                                        dragOffsetPx = 0f
                                    },
                                    onDragCancel = {
                                        draggingIndex = null
                                        dragOffsetPx = 0f
                                    }
                                )
                            }
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = androidx.compose.foundation.BorderStroke(
                                2.dp,
                                if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent
                            ),
                            modifier = Modifier
                                .size(width = 54.dp, height = 72.dp)
                                .clickable { viewModel.selectPage(index) }
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                if (page.thumbnailBitmap != null) {
                                    Image(
                                        bitmap = page.thumbnailBitmap!!.asImageBitmap(),
                                        contentDescription = "Page ${index + 1}",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.PictureAsPdf,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                // Page Number badge
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .background(
                                            Color.Black.copy(alpha = 0.70f),
                                            RoundedCornerShape(topStart = 6.dp)
                                        )
                                        .padding(horizontal = 4.dp, vertical = 1.dp)
                                ) {
                                    Text(
                                        text = "${index + 1}",
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        // Reorder Left / Right arrows for selected page with comfortable touch targets
                        if (isSelected && uiState.pages.size > 1) {
                            Row(
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp))
                                    .padding(horizontal = 2.dp, vertical = 1.dp)
                            ) {
                                if (index > 0) {
                                    IconButton(
                                        onClick = { viewModel.movePage(index, index - 1) },
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                            contentDescription = "Move Left",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                if (index < uiState.pages.lastIndex) {
                                    IconButton(
                                        onClick = { viewModel.movePage(index, index + 1) },
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                            contentDescription = "Move Right",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Add Page Button at the end of the filmstrip
                item {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .size(width = 54.dp, height = 72.dp)
                            .clickable { onNavigateBackToScanner() }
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
                                modifier = Modifier.size(24.dp)
                            )
                            Text(
                                text = "Add",
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    // 6. Interactive 4-Corner Crop Dialog
    val rawCropBase = activePage?.baseBitmap ?: activeBitmap
    val cropTargetBitmap = remember(rawCropBase, activePage?.rotation, uiState.showCropDialog) {
        if (uiState.showCropDialog && rawCropBase != null) {
            val rot = activePage?.rotation ?: 0
            if (rot % 360 != 0) ImageOrientationHelper.rotateBitmap(rawCropBase, rot.toFloat())
            else rawCropBase
        } else null
    }
    if (uiState.showCropDialog && cropTargetBitmap != null) {
        InteractiveCropDialog(
            bitmap = cropTargetBitmap,
            onDismissRequest = { viewModel.setShowCropDialog(false) },
            onConfirmCrop = { cropped ->
                viewModel.applyCrop(cropped)
            }
        )
    }

    // 7. Discard Confirmation Dialog
    if (uiState.showDiscardConfirm) {
        AlertDialog(
            onDismissRequest = { viewModel.setShowDiscardConfirm(false) },
            title = { Text("Discard Scanning Session?") },
            text = { Text("You have ${uiState.pages.size} scanned page(s). All unsaved pages will be permanently deleted.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.discardSession()
                        onDiscardSession()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Discard All")
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.setShowDiscardConfirm(false) }) {
                    Text("Keep Editing")
                }
            }
        )
    }

    // 8. Save Modal Bottom Sheet
    if (uiState.showSaveSheet) {
        var documentTitle by remember { mutableStateOf("Scan_${System.currentTimeMillis()}") }
        var selectedFolderId by remember { mutableStateOf<String?>(null) }
        var saveAsImages by remember { mutableStateOf(false) }
        var folderExpanded by remember { mutableStateOf(false) }

        ModalBottomSheet(
            onDismissRequest = { viewModel.setShowSaveSheet(false) }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
                    .navigationBarsPadding()
            ) {
                Text(
                    text = "Save Scanned Document",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(14.dp))

                // Title Input
                OutlinedTextField(
                    value = documentTitle,
                    onValueChange = { documentTitle = it },
                    label = { Text("Document Title") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Format Selector (PDF vs Images)
                Text(
                    text = "Export Format",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(
                        selected = !saveAsImages,
                        onClick = { saveAsImages = false }
                    )
                    Text(
                        text = "Multi-Page PDF (${uiState.pages.size} pages combined)",
                        fontSize = 14.sp,
                        modifier = Modifier.clickable { saveAsImages = false }
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(
                        selected = saveAsImages,
                        onClick = { saveAsImages = true }
                    )
                    Text(
                        text = "JPEG Images (${uiState.pages.size} individual files)",
                        fontSize = 14.sp,
                        modifier = Modifier.clickable { saveAsImages = true }
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Folder Selection Dropdown
                if (uiState.availableFolders.isNotEmpty()) {
                    Text(
                        text = "Destination Folder",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))

                    ExposedDropdownMenuBox(
                        expanded = folderExpanded,
                        onExpandedChange = { folderExpanded = !folderExpanded }
                    ) {
                        val currentFolderName = uiState.availableFolders.find { it.id == selectedFolderId }?.name ?: "Home (Root)"
                        OutlinedTextField(
                            value = currentFolderName,
                            onValueChange = {},
                            readOnly = true,
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = folderExpanded) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable),
                            shape = RoundedCornerShape(12.dp)
                        )
                        ExposedDropdownMenu(
                            expanded = folderExpanded,
                            onDismissRequest = { folderExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Home (Root)") },
                                onClick = {
                                    selectedFolderId = null
                                    folderExpanded = false
                                }
                            )
                            uiState.availableFolders.forEach { folder ->
                                DropdownMenuItem(
                                    text = { Text(folder.name) },
                                    onClick = {
                                        selectedFolderId = folder.id
                                        folderExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))
                }

                // Confirm Save Button
                Button(
                    onClick = {
                        viewModel.saveSession(
                            context = context,
                            customTitle = documentTitle,
                            folderId = selectedFolderId,
                            asImages = saveAsImages,
                            onSuccess = { savedId ->
                                viewModel.setShowSaveSheet(false)
                                onSaveCompleted(savedId)
                            }
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text("Save to Zenvora", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            }
        }
    }
}
