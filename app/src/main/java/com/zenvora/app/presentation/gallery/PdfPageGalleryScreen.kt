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
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.zenvora.app.core.designsystem.theme.PrimaryAccent
import com.zenvora.app.core.designsystem.theme.ZenvoraEmerald
import com.zenvora.app.data.local.pdf.PdfPageInfo

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfPageGalleryScreen(
    onNavigateBack: () -> Unit,
    onOpenFullViewer: (String) -> Unit,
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

    // Intercept back button when in single page preview or selection mode
    BackHandler {
        when {
            state.previewPageIndex != null -> viewModel.closePagePreview()
            state.isSelectionMode -> viewModel.toggleSelectionMode()
            else -> onNavigateBack()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0F131D)) // Reference dark gallery background
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top App Bar
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF131824),
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White,
                    actionIconContentColor = Color.White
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
                                style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFF94A3B8))
                            )
                        }
                    }
                },
                actions = {
                    if (state.isSelectionMode) {
                        // Select All / Deselect All
                        val allSelected = state.selectedPageIndices.size == state.pages.size && state.pages.isNotEmpty()
                        OutlinedButton(
                            onClick = {
                                if (allSelected) viewModel.clearSelection() else viewModel.selectAllPages()
                            },
                            modifier = Modifier.padding(end = 8.dp),
                            shape = RoundedCornerShape(8.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF334155)),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = if (allSelected) "Deselect" else "Select All",
                                style = MaterialTheme.typography.labelSmall.copy(color = Color(0xFFE2E8F0))
                            )
                        }
                    } else {
                        // Selection Mode Toggle Button
                        OutlinedButton(
                            onClick = { viewModel.toggleSelectionMode() },
                            modifier = Modifier.padding(end = 4.dp),
                            shape = RoundedCornerShape(8.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF334155)),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "Select",
                                style = MaterialTheme.typography.labelSmall.copy(color = Color(0xFFE2E8F0))
                            )
                        }

                        // Open Full Continuous Document Reader
                        IconButton(
                            onClick = {
                                state.document?.id?.let { onOpenFullViewer(it) }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                contentDescription = "Full Reader",
                                tint = Color(0xFF94A3B8)
                            )
                        }
                    }
                }
            )

            // Gallery Grid / States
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
                                style = MaterialTheme.typography.bodyMedium.copy(color = Color(0xFF94A3B8))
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
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = state.errorMessage ?: "",
                                style = MaterialTheme.typography.bodyMedium.copy(color = Color(0xFFCBD5E1)),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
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
                                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF475569))
                                ) {
                                    Text("Open in Reader", color = Color.White)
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
                                style = MaterialTheme.typography.bodyMedium.copy(color = Color(0xFF94A3B8))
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
                                bottom = if (state.isSelectionMode && state.selectedPageIndices.isNotEmpty()) 100.dp else 24.dp
                            ),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(
                                items = state.pages,
                                key = { it.index }
                            ) { page ->
                                PdfPageGridItem(
                                    page = page,
                                    isSelected = state.selectedPageIndices.contains(page.index),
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

        // Floating Action Dock for Smart Sharing in Selection Mode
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
                shape = RoundedCornerShape(20.dp),
                color = Color(0xFF1E2433).copy(alpha = 0.96f),
                shadowElevation = 12.dp,
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF334155))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "${state.selectedPageIndices.size} page(s)",
                            style = MaterialTheme.typography.titleSmall.copy(
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Text(
                            text = "Export & Share",
                            style = MaterialTheme.typography.labelSmall.copy(color = Color(0xFF94A3B8))
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        // Share as PDF
                        Button(
                            onClick = { viewModel.exportAndSharePdf(context) },
                            enabled = !state.isExporting,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryAccent),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PictureAsPdf,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Share PDF", fontSize = 13.sp)
                        }

                        // Share as Images
                        Button(
                            onClick = { viewModel.exportAndShareImages(context) },
                            enabled = !state.isExporting,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF334155),
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Image,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Share Images", fontSize = 13.sp)
                        }
                    }
                }
            }
        }

        // Export Progress Indicator Overlay
        if (state.isExporting) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.65f)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFF1E2433),
                    modifier = Modifier.padding(32.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(color = PrimaryAccent)
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = state.exportProgress ?: "Processing...",
                            style = MaterialTheme.typography.bodyMedium.copy(color = Color.White)
                        )
                    }
                }
            }
        }

        // Full Screen Single Page Preview Overlay
        state.previewPageIndex?.let { previewIndex ->
            FullScreenPagePreview(
                pageIndex = previewIndex,
                pageCount = state.pageCount,
                documentName = state.document?.displayName ?: "Document",
                onClose = { viewModel.closePagePreview() },
                onPrevious = { viewModel.previousPreviewPage() },
                onNext = { viewModel.nextPreviewPage() },
                onSharePage = {
                    // Export and share only this single page as PDF
                    viewModel.togglePageSelection(previewIndex)
                    viewModel.exportAndSharePdf(context)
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
    isSelectionMode: Boolean,
    onPageClick: () -> Unit,
    onPageLongClick: () -> Unit,
    loadThumbnail: suspend (Int) -> Bitmap?
) {
    var thumbnailBitmap by remember(page.index) { mutableStateOf<Bitmap?>(null) }
    var isLoadingThumbnail by remember(page.index) { mutableStateOf(true) }

    LaunchedEffect(page.index) {
        isLoadingThumbnail = true
        thumbnailBitmap = loadThumbnail(480)
        isLoadingThumbnail = false
    }

    // Preserve original aspect ratio of each page, clamped safely between 0.55 (tall portrait) and 1.8 (landscape)
    val clampedRatio = page.aspectRatio.coerceIn(0.55f, 1.8f)

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(clampedRatio)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF181C26))
                .border(
                    width = if (isSelected) 2.5.dp else 1.dp,
                    color = if (isSelected) ZenvoraEmerald else Color(0xFF2B3242),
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
                        style = MaterialTheme.typography.labelSmall.copy(color = Color(0xFF64748B))
                    )
                }
            }

            // Selection Dimming Tint
            if (isSelected) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(ZenvoraEmerald.copy(alpha = 0.15f))
                )
            }

            // Page Number Badge (e.g. "01", "02") - Bottom Left
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = Color.Black.copy(alpha = 0.75f),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(8.dp)
            ) {
                Text(
                    text = page.formattedPageNumber,
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }

            // Selection Checkbox / Badge - Top Right
            if (isSelectionMode) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) ZenvoraEmerald else Color.Black.copy(alpha = 0.6f))
                        .border(1.5.dp, if (isSelected) Color.White else Color(0xFF94A3B8), CircleShape),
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

@Composable
private fun FullScreenPagePreview(
    pageIndex: Int,
    pageCount: Int,
    documentName: String,
    onClose: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSharePage: () -> Unit,
    loadFullPage: suspend (Int) -> Bitmap?
) {
    var fullBitmap by remember(pageIndex) { mutableStateOf<Bitmap?>(null) }
    var isLoading by remember(pageIndex) { mutableStateOf(true) }
    var dragOffsetX by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(pageIndex) {
        isLoading = true
        fullBitmap = loadFullPage(1440)
        isLoading = false
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF090C10)) // Pure dark immersive preview
            .pointerInput(pageIndex) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        if (dragOffsetX < -80f && pageIndex < pageCount - 1) {
                            onNext()
                        } else if (dragOffsetX > 80f && pageIndex > 0) {
                            onPrevious()
                        }
                        dragOffsetX = 0f
                    },
                    onHorizontalDrag = { _, dragAmount ->
                        dragOffsetX += dragAmount
                    }
                )
            }
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Preview Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF131824))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onClose) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close Preview",
                        tint = Color.White
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Page ${pageIndex + 1} of $pageCount",
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Text(
                        text = documentName,
                        style = MaterialTheme.typography.labelSmall.copy(color = Color(0xFF94A3B8)),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(onClick = onSharePage) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = "Share Page",
                        tint = Color.White
                    )
                }
            }

            // High-Res Rendered Page
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                if (fullBitmap != null) {
                    Image(
                        bitmap = fullBitmap!!.asImageBitmap(),
                        contentDescription = "Page ${pageIndex + 1}",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(8.dp))
                    )
                } else if (isLoading) {
                    CircularProgressIndicator(
                        color = PrimaryAccent,
                        modifier = Modifier.size(44.dp)
                    )
                } else {
                    Text(
                        text = "Unable to render page ${pageIndex + 1}",
                        color = Color(0xFF94A3B8)
                    )
                }
            }

            // Bottom Navigation Footer
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onPrevious,
                    enabled = pageIndex > 0,
                    modifier = Modifier
                        .size(48.dp)
                        .background(if (pageIndex > 0) Color(0xFF1E2433) else Color.Transparent, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.ChevronLeft,
                        contentDescription = "Previous Page",
                        tint = if (pageIndex > 0) Color.White else Color(0xFF475569)
                    )
                }

                Text(
                    text = "Swipe left / right to turn pages",
                    style = MaterialTheme.typography.labelSmall.copy(color = Color(0xFF64748B))
                )

                IconButton(
                    onClick = onNext,
                    enabled = pageIndex < pageCount - 1,
                    modifier = Modifier
                        .size(48.dp)
                        .background(if (pageIndex < pageCount - 1) Color(0xFF1E2433) else Color.Transparent, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = "Next Page",
                        tint = if (pageIndex < pageCount - 1) Color.White else Color(0xFF475569)
                    )
                }
            }
        }
    }
}
