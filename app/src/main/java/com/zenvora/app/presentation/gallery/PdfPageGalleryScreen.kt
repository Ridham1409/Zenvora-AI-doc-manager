package com.zenvora.app.presentation.gallery

import android.app.Activity
import android.graphics.Bitmap
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Approval
import androidx.compose.material.icons.filled.BrandingWatermark
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Share
import com.zenvora.app.presentation.tools.DocumentResizeBottomSheet
import com.zenvora.app.presentation.pdfviewer.SignatureCaptureDialog
import com.zenvora.app.presentation.pdfviewer.PdfSignaturePlacementDialog
import com.zenvora.app.presentation.pdfviewer.PdfStampDialog
import com.zenvora.app.presentation.pdfviewer.PdfWatermarkDialog
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.zenvora.app.core.designsystem.theme.PrimaryAccent
import com.zenvora.app.core.designsystem.theme.ZenvoraEmerald
import com.zenvora.app.data.local.pdf.PdfPageInfo

/**
 * Zenvora PDF Page Gallery & Selection Screen.
 *
 * Implements:
 * - Two-column aspect-ratio-preserving page thumbnail grid
 * - Theme-consistent styling (Light & Dark theme aware surfaces)
 * - Single Unified Share button opening ShareFormatBottomSheet (PDF, JPEG, PNG)
 * - Multi-page & single-page Image Editing (Crop, 90° Rotate, Reset, Live Preview)
 * - Individual Page Preview with pinch-to-zoom, double-tap zoom, pan, and page turn gestures
 * - Zero cloud uploads, non-destructive editing (source PDF untouched)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfPageGalleryScreen(
    onNavigateBack: () -> Unit,
    onOpenFullViewer: (String) -> Unit,
    onOpenPdfEditor: (String, Int) -> Unit = { _, _ -> },
    onNavigateToSignIn: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: PdfPageGalleryViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    LaunchedEffect(state.userFeedbackMessage) {
        state.userFeedbackMessage?.let { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            viewModel.clearFeedback()
        }
    }

    var showExtractDialog by remember { mutableStateOf(false) }
    var extractDocumentName by remember { mutableStateOf("") }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }
    var showCollageDialog by remember { mutableStateOf(false) }
    var showSignatureCaptureDialog by remember { mutableStateOf(false) }
    var pendingSignatureBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var showSignaturePlacementDialog by remember { mutableStateOf(false) }
    var showStampDialog by remember { mutableStateOf(false) }
    var showWatermarkDialog by remember { mutableStateOf(false) }
    var showResizeBottomSheet by remember { mutableStateOf(false) }
    var showExpiryDialog by remember { mutableStateOf(false) }
    var showExpiryGuestDialog by remember { mutableStateOf(false) }

    // Intercept back button when in single page preview or selection mode
    BackHandler {
        when {
            state.previewPageIndex != null -> viewModel.closePagePreview()
            state.isSelectionMode -> viewModel.toggleSelectionMode()
            else -> onNavigateBack()
        }
    }

    if (showExtractDialog) {
        val count = state.selectedPageIndices.size
        AlertDialog(
            onDismissRequest = { showExtractDialog = false },
            title = {
                Text(
                    text = "Extract as Document",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Extract $count selected page(s) into a separate document in your library.",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = extractDocumentName,
                        onValueChange = { extractDocumentName = it },
                        label = { Text("Document Name") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.extractSelectedPagesAsDocument(context, extractDocumentName)
                        showExtractDialog = false
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryAccent)
                ) {
                    Text("Extract & Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showExtractDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showDeleteConfirmDialog) {
        val count = state.selectedPageIndices.size
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            title = {
                Text(
                    text = "Delete Selected Pages?",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            },
            text = {
                Text(
                    text = "Permanently remove $count selected page(s) from this PDF? The remaining pages will be preserved.",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteSelectedPages(context)
                        showDeleteConfirmDialog = false
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 1. Top App Bar (Theme-Aware)
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                    navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
                    actionIconContentColor = MaterialTheme.colorScheme.onSurface
                ),
                navigationIcon = {
                    IconButton(onClick = {
                        if (state.isSelectionMode) viewModel.toggleSelectionMode() else onNavigateBack()
                    }) {
                        Icon(
                            imageVector = if (state.isSelectionMode) Icons.Default.Close else Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                title = {
                    Column {
                        Text(
                            text = if (state.isSelectionMode) {
                                if (state.selectedPageIndices.isEmpty()) "Select Pages" else "${state.selectedPageIndices.size} Selected"
                            } else {
                                state.document?.displayName ?: "PDF Gallery"
                            },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!state.isSelectionMode && state.pageCount > 0) {
                            Text(
                                text = "${state.pageCount} Pages",
                                style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                            )
                        }
                    }
                },
                actions = {
                    if (state.isSelectionMode) {
                        val selectedCount = state.selectedPageIndices.size
                        if (selectedCount > 0) {
                            // Signature Action in Header
                            IconButton(
                                onClick = { showSignatureCaptureDialog = true }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Draw,
                                    contentDescription = "Sign Selected Pages",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }

                            // Delete Action in Header
                            IconButton(
                                onClick = {
                                    if (selectedCount >= state.pageCount) {
                                        Toast.makeText(context, "Cannot delete all pages. A document must retain at least 1 page.", Toast.LENGTH_SHORT).show()
                                    } else {
                                        showDeleteConfirmDialog = true
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DeleteOutline,
                                    contentDescription = "Delete Selected Pages",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }

                        // Select All / Deselect All Action Button
                        val allSelected = state.selectedPageIndices.size == state.pages.size && state.pages.isNotEmpty()
                        OutlinedButton(
                            onClick = {
                                if (allSelected) viewModel.clearSelection() else viewModel.selectAllPages()
                            },
                            modifier = Modifier.padding(end = 8.dp),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = if (allSelected) "Deselect" else "Select All",
                                style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurface)
                            )
                        }
                    } else {
                        if (state.isImageDocument) {
                            Button(
                                onClick = {
                                    viewModel.convertImageToPdf(context) { newDocId ->
                                        Toast.makeText(context, "Converted to PDF successfully!", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                modifier = Modifier.padding(end = 6.dp),
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryAccent),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PictureAsPdf,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp),
                                    tint = Color.White
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "To PDF",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, color = Color.White)
                                )
                            }
                        }



                        // Toggle Selection Mode
                        OutlinedButton(
                            onClick = { viewModel.toggleSelectionMode() },
                            modifier = Modifier.padding(end = 4.dp),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "Select",
                                style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurface)
                            )
                        }

                        // Set Offline Expiry Alert
                        IconButton(
                            onClick = {
                                val isGuest = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser == null
                                if (isGuest) {
                                    showExpiryGuestDialog = true
                                } else {
                                    showExpiryDialog = true
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Alarm,
                                contentDescription = "Set Expiry Reminder",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        // Open Advanced PDF Editor
                        IconButton(
                            onClick = {
                                val targetDocId = state.document?.id ?: viewModel.documentId
                                onOpenPdfEditor(targetDocId, 0)
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Edit PDF",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            )

            // 2. Main Gallery Grid / State Display
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when {
                    state.isLoading -> {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CircularProgressIndicator(
                                color = PrimaryAccent,
                                modifier = Modifier.size(44.dp)
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = "Preparing page gallery...",
                                style = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                            )
                        }
                    }

                    state.errorMessage != null -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Unable to Display Pages",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    color = MaterialTheme.colorScheme.onBackground,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = state.errorMessage ?: "",
                                style = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(20.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Button(
                                    onClick = { viewModel.loadDocumentAndPages() },
                                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryAccent)
                                ) {
                                    Text("Retry")
                                }
                                OutlinedButton(
                                    onClick = { state.document?.id?.let { onOpenFullViewer(it) } },
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Text("Open in Reader", color = MaterialTheme.colorScheme.onSurface)
                                }
                            }
                        }
                    }

                    state.pages.isEmpty() -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No pages found in this document.",
                                style = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                            )
                        }
                    }

                    else -> {
                        // Two-column fixed grid with aspect-ratio preserving cells
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            contentPadding = PaddingValues(
                                start = 14.dp,
                                end = 14.dp,
                                top = 14.dp,
                                bottom = if (state.isSelectionMode && state.selectedPageIndices.isNotEmpty()) 110.dp else 24.dp
                            ),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(
                                items = state.pages,
                                key = { it.index }
                            ) { page ->
                                val isPageEdited = state.editedPagesMap.containsKey(page.index)
                                PdfPageGridItem(
                                    page = page,
                                    isSelected = state.selectedPageIndices.contains(page.index),
                                    isEdited = isPageEdited,
                                    isSelectionMode = state.isSelectionMode,
                                    onPageClick = {
                                        if (state.isSelectionMode) {
                                            viewModel.togglePageSelection(page.index)
                                        } else {
                                            viewModel.openPagePreview(page.index)
                                        }
                                    },
                                    onPageLongClick = {
                                        viewModel.togglePageSelection(page.index)
                                    },
                                    loadThumbnail = { w -> viewModel.getPageThumbnail(page.index, w) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Unified Bottom Action Bar in Selection Mode
        AnimatedVisibility(
            visible = state.isSelectionMode && state.selectedPageIndices.isNotEmpty(),
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 18.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 10.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val count = state.selectedPageIndices.size
                        Text(
                            text = if (count == 1) "1 page selected" else "$count pages selected",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        TextButton(
                            onClick = { viewModel.clearSelection() },
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier.height(20.dp)
                        ) {
                            Text(
                                text = "Clear selection",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // 1. Collage Action Button
                        FilledTonalButton(
                            onClick = { showCollageDialog = true },
                            enabled = !state.isExporting,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.GridView,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Collage", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        }

                        // 2. Edit Action Button
                        FilledTonalButton(
                            onClick = {
                                val targetDocId = state.document?.id ?: viewModel.documentId
                                val targetPage = state.selectedPageIndices.firstOrNull() ?: 0
                                onOpenPdfEditor(targetDocId, targetPage)
                            },
                            enabled = !state.isExporting,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Edit", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        }

                        // 3. Unified Share Action Button
                        Button(
                            onClick = { viewModel.openShareFormatSheet() },
                            enabled = !state.isExporting,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1.1f),
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryAccent),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Share", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            }
        }

        // 4. Share Format Selection Bottom Sheet
        if (state.showShareFormatSheet) {
            ShareFormatBottomSheet(
                selectedPageCount = state.selectedPageIndices.size,
                documentName = state.document?.displayName ?: "Document",
                onDismissRequest = { viewModel.closeShareFormatSheet() },
                onFormatSelected = { format ->
                    viewModel.exportAndShare(context, format)
                }
            )
        }

        // 4b. Collage Editor Dialog
        if (showCollageDialog) {
            viewModel.getResolvedPdfFile()?.let { file ->
                PdfCollageDialog(
                    pdfFile = file,
                    initialPageIndices = state.selectedPageIndices.sorted(),
                    pageEngine = viewModel.pageEngine,
                    onDismissRequest = { showCollageDialog = false }
                )
            }
        }

        // 4c. Signature Capture & Placement Dialogs
        if (showSignatureCaptureDialog) {
            SignatureCaptureDialog(
                onDismissRequest = { showSignatureCaptureDialog = false },
                onSaveSignature = { bmp ->
                    pendingSignatureBitmap = bmp
                    showSignatureCaptureDialog = false
                    showSignaturePlacementDialog = true
                }
            )
        }

        if (showSignaturePlacementDialog && pendingSignatureBitmap != null) {
            viewModel.getResolvedPdfFile()?.let { file ->
                PdfSignaturePlacementDialog(
                    pdfFile = file,
                    targetPageIndices = state.selectedPageIndices.sorted(),
                    initialSignatureBitmap = pendingSignatureBitmap!!,
                    pageEngine = viewModel.pageEngine,
                    onDismissRequest = {
                        showSignaturePlacementDialog = false
                        pendingSignatureBitmap = null
                    },
                    onSignatureApplied = {
                        showSignaturePlacementDialog = false
                        pendingSignatureBitmap = null
                        viewModel.clearSelection()
                        viewModel.loadDocumentAndPages()
                        Toast.makeText(context, "Signature applied to PDF", Toast.LENGTH_SHORT).show()
                    }
                )
            }
        }

        // 4d. Stamp Dialog
        if (showStampDialog) {
            viewModel.getResolvedPdfFile()?.let { file ->
                val firstSelected = state.selectedPageIndices.minOrNull() ?: 0
                PdfStampDialog(
                    pdfFile = file,
                    currentPageIndex = firstSelected,
                    pageCount = state.pageCount,
                    pageEngine = viewModel.pageEngine,
                    onDismissRequest = { showStampDialog = false },
                    onStampApplied = {
                        showStampDialog = false
                        viewModel.clearSelection()
                        viewModel.loadDocumentAndPages()
                        Toast.makeText(context, "Stamp applied to PDF", Toast.LENGTH_SHORT).show()
                    }
                )
            }
        }

        // 4e. Watermark Dialog
        if (showWatermarkDialog) {
            viewModel.getResolvedPdfFile()?.let { file ->
                val firstSelected = state.selectedPageIndices.minOrNull() ?: 0
                PdfWatermarkDialog(
                    pdfFile = file,
                    currentPageIndex = firstSelected,
                    pageCount = state.pageCount,
                    pageEngine = viewModel.pageEngine,
                    onDismissRequest = { showWatermarkDialog = false },
                    onWatermarkApplied = {
                        showWatermarkDialog = false
                        viewModel.clearSelection()
                        viewModel.loadDocumentAndPages()
                        Toast.makeText(context, "Watermark applied to PDF", Toast.LENGTH_SHORT).show()
                    }
                )
            }
        }

        // 4f. Document Resize / Target Size Compressor Bottom Sheet
        if (showResizeBottomSheet) {
            viewModel.getResolvedPdfFile()?.let { file ->
                DocumentResizeBottomSheet(
                    file = file,
                    displayName = state.document?.displayName ?: file.name,
                    onDismissRequest = { showResizeBottomSheet = false },
                    onSaveToLibrary = { _ ->
                        viewModel.loadDocumentAndPages()
                    }
                )
            }
        }

        if (showExpiryDialog) {
            com.zenvora.app.presentation.detail.ExpiryReminderDialog(
                documentTitle = state.document?.displayName ?: "Document",
                onDismissRequest = { showExpiryDialog = false },
                onScheduleReminder = { type, ts ->
                    viewModel.scheduleExpiryReminder(context, type, ts)
                }
            )
        }

        if (showExpiryGuestDialog) {
            com.zenvora.app.presentation.auth.QuickLoginDialog(
                title = "Unlock Expiry Reminders",
                subtitle = "Sign in free with Google or Phone to schedule automated offline renewal reminders for your important documents.",
                featureIcon = Icons.Default.Alarm,
                onSignInClick = {
                    showExpiryGuestDialog = false
                    onNavigateToSignIn()
                },
                onDismissRequest = { showExpiryGuestDialog = false }
            )
        }

        // 5. Image Editor Dialog (Unified with top-bar PdfEditorScreen)

        // 6. Export Progress Indicator Overlay
        if (state.isExporting) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.65f)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.padding(32.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(color = PrimaryAccent)
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = state.exportProgress ?: "Processing...",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Medium
                            )
                        )
                    }
                }
            }
        }

        // 7. Full Screen Single Page Preview Overlay
        state.previewPageIndex?.let { previewIndex ->
            FullScreenPagePreview(
                pageIndex = previewIndex,
                pageCount = state.pageCount,
                documentName = state.document?.displayName ?: "Document",
                isEdited = state.editedPagesMap.containsKey(previewIndex),
                onClose = { viewModel.closePagePreview() },
                onPrevious = { viewModel.previousPreviewPage() },
                onNext = { viewModel.nextPreviewPage() },
                onEditPage = {
                    val targetDocId = state.document?.id ?: viewModel.documentId
                    viewModel.closePagePreview()
                    onOpenPdfEditor(targetDocId, previewIndex)
                },
                onSharePage = {
                    // Open share format bottom sheet for this single previewed page
                    viewModel.togglePageSelection(previewIndex)
                    viewModel.openShareFormatSheet()
                },
                loadFullPage = { w -> viewModel.getFullPageBitmap(previewIndex, w) }
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PdfPageGridItem(
    page: PdfPageInfo,
    isSelected: Boolean,
    isEdited: Boolean,
    isSelectionMode: Boolean,
    onPageClick: () -> Unit,
    onPageLongClick: () -> Unit,
    loadThumbnail: suspend (Int) -> Bitmap?
) {
    var thumbnailBitmap by remember(page.index, isEdited) { mutableStateOf<Bitmap?>(null) }
    var isLoadingThumbnail by remember(page.index, isEdited) { mutableStateOf(true) }

    LaunchedEffect(page.index, isEdited) {
        isLoadingThumbnail = true
        thumbnailBitmap = loadThumbnail(480)
        isLoadingThumbnail = false
    }

    // Preserve original aspect ratio of each page across tall receipts, A4, and wide ID cards
    val clampedRatio = page.aspectRatio.coerceIn(0.35f, 3.0f)

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(clampedRatio)
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(
                    width = if (isSelected) 2.5.dp else 1.dp,
                    color = if (isSelected) ZenvoraEmerald else MaterialTheme.colorScheme.outlineVariant,
                    shape = RoundedCornerShape(14.dp)
                )
                .combinedClickable(
                    onClick = onPageClick,
                    onLongClick = onPageLongClick
                )
        ) {
            // Rendered Page Thumbnail
            if (thumbnailBitmap != null) {
                Image(
                    bitmap = thumbnailBitmap!!.asImageBitmap(),
                    contentDescription = "Page ${page.pageNumber}",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(4.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
            } else if (isLoadingThumbnail) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        color = PrimaryAccent.copy(alpha = 0.5f),
                        modifier = Modifier.size(24.dp)
                    )
                }
            } else {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Page ${page.pageNumber}",
                        style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                    )
                }
            }

            // Selection Dimming Tint
            if (isSelected) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(ZenvoraEmerald.copy(alpha = 0.12f))
                )
            }

            // Page Number Badge (e.g. "01", "02") - Bottom Left
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(8.dp)
            ) {
                Text(
                    text = page.formattedPageNumber,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }

            // "Edited" Badge indicator - Bottom Right
            if (isEdited) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = PrimaryAccent.copy(alpha = 0.92f),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(10.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "Edited",
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Selection Checkbox / Badge - Top Right
            if (isSelectionMode) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) ZenvoraEmerald else MaterialTheme.colorScheme.surface.copy(alpha = 0.8f))
                        .border(1.5.dp, if (isSelected) Color.White else MaterialTheme.colorScheme.outline, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Selected",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * High-Resolution Individual Page Preview Overlay with Pinch-to-Zoom,
 * Double-Tap Zoom, Pan, Swipe Navigation, and Direct Edit & Share Actions.
 */
@Composable
private fun FullScreenPagePreview(
    pageIndex: Int,
    pageCount: Int,
    documentName: String,
    isEdited: Boolean,
    onClose: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onEditPage: () -> Unit,
    onSharePage: () -> Unit,
    loadFullPage: suspend (Int) -> Bitmap?
) {
    var fullBitmap by remember(pageIndex, isEdited) { mutableStateOf<Bitmap?>(null) }
    var isLoading by remember(pageIndex, isEdited) { mutableStateOf(true) }

    // Zoom & Pan State
    var scale by remember(pageIndex) { mutableFloatStateOf(1f) }
    var offsetX by remember(pageIndex) { mutableFloatStateOf(0f) }
    var offsetY by remember(pageIndex) { mutableFloatStateOf(0f) }
    var dragSwipeOffsetX by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(pageIndex, isEdited) {
        isLoading = true
        fullBitmap = loadFullPage(1440)
        isLoading = false
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Preview Top Bar (Theme-Aware)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onClose) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close Preview",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Page ${pageIndex + 1} of $pageCount",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (isEdited) "$documentName • Edited" else documentName,
                        style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Edit Page Action
                    IconButton(onClick = onEditPage) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit Page Image",
                            tint = PrimaryAccent
                        )
                    }

                    // Share Page Action
                    IconButton(onClick = onSharePage) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Share Page",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Interactive High-Res Rendered Page with Pinch-to-Zoom, Pan, and Page Turning
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(12.dp)
                    // Discrete double-tap zoom gesture (toggles between 1.0x and 2.5x)
                    .pointerInput(pageIndex) {
                        detectTapGestures(
                            onDoubleTap = {
                                if (scale > 1.2f) {
                                    scale = 1f
                                    offsetX = 0f
                                    offsetY = 0f
                                } else {
                                    scale = 2.5f
                                }
                            }
                        )
                    }
                    // Pinch-to-zoom and pan / page turn gesture handler
                    .pointerInput(pageIndex) {
                        awaitEachGesture {
                            do {
                                val event = awaitPointerEvent()
                                val activePointers = event.changes.filter { it.pressed }
                                val count = activePointers.size

                                if (count >= 2) {
                                    // Multi-finger pinch to zoom
                                    val p1 = activePointers[0].position
                                    val p2 = activePointers[1].position
                                    val prev1 = activePointers[0].previousPosition
                                    val prev2 = activePointers[1].previousPosition

                                    val currentDist = (p1 - p2).getDistance()
                                    val prevDist = (prev1 - prev2).getDistance()

                                    if (prevDist > 0f) {
                                        val zoom = currentDist / prevDist
                                        scale = (scale * zoom).coerceIn(1f, 5f)

                                        val centroid = (p1 + p2) / 2f
                                        val prevCentroid = (prev1 + prev2) / 2f
                                        val pan = centroid - prevCentroid

                                        val maxX = (size.width * (scale - 1f)) / 2f
                                        val maxY = (size.height * (scale - 1f)) / 2f
                                        offsetX = (offsetX + pan.x).coerceIn(-maxX, maxX)
                                        offsetY = (offsetY + pan.y).coerceIn(-maxY, maxY)
                                    }
                                    event.changes.forEach { it.consume() }
                                } else if (count == 1) {
                                    if (scale > 1.05f) {
                                        // Pan within zoomed image boundaries
                                        val pointer = activePointers[0]
                                        val pan = pointer.position - pointer.previousPosition
                                        val maxX = (size.width * (scale - 1f)) / 2f
                                        val maxY = (size.height * (scale - 1f)) / 2f
                                        offsetX = (offsetX + pan.x).coerceIn(-maxX, maxX)
                                        offsetY = (offsetY + pan.y).coerceIn(-maxY, maxY)
                                        pointer.consume()
                                    } else {
                                        // Track horizontal page-swipe when not zoomed in
                                        val pointer = activePointers[0]
                                        val deltaX = pointer.position.x - pointer.previousPosition.x
                                        dragSwipeOffsetX += deltaX
                                    }
                                } else if (count == 0) {
                                    if (scale <= 1.05f) {
                                        scale = 1f
                                        offsetX = 0f
                                        offsetY = 0f
                                        // Execute page transition on swipe end
                                        if (dragSwipeOffsetX < -80f && pageIndex < pageCount - 1) {
                                            onNext()
                                        } else if (dragSwipeOffsetX > 80f && pageIndex > 0) {
                                            onPrevious()
                                        }
                                        dragSwipeOffsetX = 0f
                                    }
                                }
                            } while (event.changes.any { it.pressed })
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                if (fullBitmap != null) {
                    Image(
                        bitmap = fullBitmap!!.asImageBitmap(),
                        contentDescription = "Page ${pageIndex + 1}",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer(
                                scaleX = scale,
                                scaleY = scale,
                                translationX = offsetX,
                                translationY = offsetY
                            )
                            .clip(RoundedCornerShape(10.dp))
                    )
                } else if (isLoading) {
                    CircularProgressIndicator(
                        color = PrimaryAccent,
                        modifier = Modifier.size(44.dp)
                    )
                } else {
                    Text(
                        text = "Unable to render page ${pageIndex + 1}",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Quick Zoom Controls Overlay Pill
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        IconButton(
                            onClick = {
                                scale = (scale - 0.5f).coerceAtLeast(1f)
                                if (scale <= 1.05f) {
                                    scale = 1f
                                    offsetX = 0f
                                    offsetY = 0f
                                }
                            },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(Icons.Default.Remove, contentDescription = "Zoom Out", modifier = Modifier.size(16.dp))
                        }

                        Text(
                            text = "${(scale * 100).toInt()}%",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 6.dp)
                        )

                        IconButton(
                            onClick = {
                                scale = (scale + 0.5f).coerceAtMost(5f)
                            },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Zoom In", modifier = Modifier.size(16.dp))
                        }

                        if (scale > 1.05f) {
                            IconButton(
                                onClick = {
                                    scale = 1f
                                    offsetX = 0f
                                    offsetY = 0f
                                },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(Icons.Default.RestartAlt, contentDescription = "Reset Zoom", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }

            // Bottom Navigation Footer
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onPrevious,
                    enabled = pageIndex > 0,
                    modifier = Modifier
                        .size(44.dp)
                        .background(
                            if (pageIndex > 0) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent,
                            CircleShape
                        )
                ) {
                    Icon(
                        imageVector = Icons.Default.ChevronLeft,
                        contentDescription = "Previous Page",
                        tint = if (pageIndex > 0) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline
                    )
                }

                Text(
                    text = if (scale > 1.05f) "Pan with 1 finger • Double-tap to reset" else "Swipe left / right to turn pages",
                    style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                )

                IconButton(
                    onClick = onNext,
                    enabled = pageIndex < pageCount - 1,
                    modifier = Modifier
                        .size(44.dp)
                        .background(
                            if (pageIndex < pageCount - 1) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent,
                            CircleShape
                        )
                ) {
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = "Next Page",
                        tint = if (pageIndex < pageCount - 1) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline
                    )
                }
            }
        }
    }
}
