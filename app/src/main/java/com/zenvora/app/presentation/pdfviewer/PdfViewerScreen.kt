package com.zenvora.app.presentation.pdfviewer

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberCoroutineScope
import android.graphics.BitmapFactory
import android.graphics.Matrix
import coil3.compose.AsyncImage
import com.zenvora.app.core.util.DocumentScanProcessor
import com.zenvora.app.core.util.ScanCropPreset
import com.zenvora.app.core.util.ScanFilterMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.zenvora.app.core.designsystem.component.EmptyState
import com.zenvora.app.core.designsystem.component.ZenvoraBackground
import com.zenvora.app.core.designsystem.theme.DocAccentPdf
import com.zenvora.app.core.designsystem.theme.PrimaryAccent
import com.zenvora.app.core.util.DocumentShareManager

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfViewerScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PdfViewerViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current

    val screenWidthPx = with(density) { configuration.screenWidthDp.dp.roundToPx() }

    // SAF Document Export Launcher
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { destinationUri: Uri? ->
        destinationUri?.let { dest ->
            viewModel.exportCurrentDocumentToSaf(context, dest)
        }
    }

    // SAF Document Relink Launcher (for missing or revoked storage URIs)
    val relinkLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { newUri: Uri? ->
        newUri?.let { uri ->
            viewModel.relinkDocument(context, uri)
        }
    }

    LaunchedEffect(state.document) {
        if (state.document != null) {
            viewModel.initializeRenderer(context)
        }
    }

    LaunchedEffect(state.operationSuccessMessage) {
        state.operationSuccessMessage?.let { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            viewModel.clearSuccessMessage()
        }
    }

    val listState = rememberLazyListState()

    // Observe visible page index
    val visiblePageIndex by remember {
        derivedStateOf {
            val firstVisible = listState.firstVisibleItemIndex
            (firstVisible + 1).coerceAtMost(state.pageCount.coerceAtLeast(1))
        }
    }

    LaunchedEffect(visiblePageIndex) {
        viewModel.onPageVisible(visiblePageIndex)
    }

    // OCR Text Sheet State
    var showOcrSheet by remember { mutableStateOf(false) }

    // Password Prompt State
    var enteredPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    ZenvoraBackground {
        Box(modifier = modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Top App Bar
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = state.document?.displayName ?: "PDF Viewer",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            if (state.pageCount > 0) {
                                Text(
                                    text = "Page $visiblePageIndex of ${state.pageCount}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onNavigateBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    },
                    actions = {
                        state.document?.let { doc ->
                            // Favorite Toggle
                            IconButton(onClick = viewModel::toggleFavorite) {
                                Icon(
                                    imageVector = if (doc.isFavorite) Icons.Default.Star else Icons.Outlined.StarOutline,
                                    contentDescription = "Favorite",
                                    tint = if (doc.isFavorite) Color(0xFFF59E0B) else MaterialTheme.colorScheme.onBackground
                                )
                            }

                            // View / Extract OCR Text
                            if (!doc.extractedText.isNullOrBlank()) {
                                IconButton(onClick = { showOcrSheet = true }) {
                                    Icon(
                                        imageVector = Icons.Default.Description,
                                        contentDescription = "View Extracted Text",
                                        tint = PrimaryAccent
                                    )
                                }
                            } else {
                                IconButton(
                                    onClick = { viewModel.extractOcr(context) },
                                    enabled = !state.isExtractingOcr
                                ) {
                                    if (state.isExtractingOcr) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = PrimaryAccent
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.DocumentScanner,
                                            contentDescription = "Extract Text (OCR)",
                                            tint = PrimaryAccent
                                        )
                                    }
                                }
                            }

                            // Convert PDF to Images
                            if (state.pageCount > 0) {
                                IconButton(onClick = { viewModel.convertToImages(context) }) {
                                    Icon(
                                        imageVector = Icons.Default.Image,
                                        contentDescription = "Convert PDF to Images",
                                        tint = MaterialTheme.colorScheme.onBackground
                                    )
                                }
                            }

                            // Export to Device (SAF)
                            IconButton(
                                onClick = {
                                    exportLauncher.launch(doc.displayName)
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Download,
                                    contentDescription = "Export to Device",
                                    tint = MaterialTheme.colorScheme.onBackground
                                )
                            }

                            // Share
                            IconButton(
                                onClick = {
                                    DocumentShareManager.shareDocument(
                                        context = context,
                                        uriString = doc.uriString,
                                        mimeType = doc.mimeType,
                                        displayName = doc.displayName
                                    )
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Share,
                                    contentDescription = "Share PDF",
                                    tint = MaterialTheme.colorScheme.onBackground
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                    )
                )

                // Main PDF Content
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f)
                ) {
                    when {
                        state.isLoading -> {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    CircularProgressIndicator(
                                        color = DocAccentPdf,
                                        strokeWidth = 3.dp,
                                        modifier = Modifier.size(36.dp)
                                    )
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Text(
                                        text = "Rendering PDF pages...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        state.errorMessage != null && !state.needsPassword -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    EmptyState(
                                        icon = Icons.Default.Lock,
                                        title = "Unable to open PDF",
                                        description = state.errorMessage ?: "Unknown error loading document"
                                    )
                                    Spacer(modifier = Modifier.height(20.dp))
                                    Button(
                                        onClick = { relinkLauncher.launch(arrayOf("application/pdf")) },
                                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryAccent),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.FolderOpen,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Relink Document",
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }

                        state.pageCount > 0 -> {
                            LazyColumn(
                                state = listState,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(count = state.pageCount, key = { it }) { pageIdx ->
                                    PdfPageCard(
                                        pageIndex = pageIdx,
                                        targetWidthPx = screenWidthPx,
                                        loadPage = viewModel::getPageBitmap,
                                        pageNumber = pageIdx + 1,
                                        totalPages = state.pageCount
                                    )
                                }
                            }
                        }
                    }

                    // Floating Page Navigation Pill (Center-Bottom)
                    if (state.pageCount > 1 && !state.isLoading) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding()
                                .padding(bottom = 16.dp)
                                .clip(RoundedCornerShape(50))
                                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.92f))
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f), RoundedCornerShape(50))
                                .padding(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "Page $visiblePageIndex of ${state.pageCount}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Password Prompt Dialog for Encrypted PDFs
            if (state.needsPassword) {
                AlertDialog(
                    onDismissRequest = { /* Modal: require password or back navigation */ },
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = null,
                                tint = PrimaryAccent,
                                modifier = Modifier.size(24.dp)
                            )
                            Text(
                                text = "Password Protected PDF",
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp
                            )
                        }
                    },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "This document is encrypted. Enter the password to unlock and view its pages:",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedTextField(
                                value = enteredPassword,
                                onValueChange = { enteredPassword = it },
                                label = { Text("Password") },
                                singleLine = true,
                                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                trailingIcon = {
                                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                        Icon(
                                            imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                            contentDescription = if (passwordVisible) "Hide password" else "Show password"
                                        )
                                    }
                                },
                                isError = state.passwordError != null,
                                supportingText = state.passwordError?.let {
                                    { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp) }
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                viewModel.unlockWithPassword(context, enteredPassword)
                            },
                            enabled = enteredPassword.isNotBlank(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Unlock")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = onNavigateBack) {
                            Text("Cancel")
                        }
                    }
                )
            }

            // Extracted OCR Text Modal Bottom Sheet
            if (showOcrSheet && !state.document?.extractedText.isNullOrBlank()) {
                val ocrText = state.document!!.extractedText!!
                val sheetState = rememberModalBottomSheetState()
                ModalBottomSheet(
                    onDismissRequest = { showOcrSheet = false },
                    sheetState = sheetState
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 10.dp)
                            .navigationBarsPadding()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Extracted OCR Text",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Indexed privately on your device",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(
                                    onClick = { viewModel.extractOcr(context) },
                                    enabled = !state.isExtractingOcr
                                ) {
                                    if (state.isExtractingOcr) {
                                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = PrimaryAccent)
                                    } else {
                                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Re-scan", fontSize = 12.sp)
                                    }
                                }

                                Button(
                                    onClick = {
                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        clipboard.setPrimaryClip(ClipData.newPlainText("Extracted Text", ocrText))
                                        Toast.makeText(context, "Text copied to clipboard", Toast.LENGTH_SHORT).show()
                                    },
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Copy", fontSize = 12.sp)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(320.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                .padding(14.dp)
                                .verticalScroll(rememberScrollState())
                        ) {
                            Text(
                                text = ocrText,
                                fontSize = 13.sp,
                                lineHeight = 18.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Converting to Images Progress Dialog
            if (state.isConvertingImages) {
                AlertDialog(
                    onDismissRequest = { /* Modal processing */ },
                    title = {
                        Text(
                            text = "Converting PDF to Images",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                    },
                    text = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.padding(vertical = 8.dp)
                        ) {
                            CircularProgressIndicator(
                                color = PrimaryAccent,
                                strokeWidth = 3.dp,
                                modifier = Modifier.size(32.dp)
                            )
                            Text(
                                text = "Extracting high-resolution page images...",
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    confirmButton = {}
                )
            }

            // Converted Images Collection Viewer Bottom Sheet
            if (state.convertedImages.isNotEmpty()) {
                val convertedSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                val scope = rememberCoroutineScope()
                var selectedImageIndex by remember { mutableIntStateOf(0) }
                val safeIndex = selectedImageIndex.coerceIn(0, (state.convertedImages.size - 1).coerceAtLeast(0))
                var selectedIndices by remember(state.convertedImages) { mutableStateOf(state.convertedImages.indices.toSet()) }
                var imageVersionKey by remember { mutableIntStateOf(0) }
                var isExportingPdf by remember { mutableStateOf(false) }

                ModalBottomSheet(
                    onDismissRequest = { viewModel.dismissConvertedImages() },
                    sheetState = convertedSheetState
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                            .navigationBarsPadding()
                    ) {
                        // Header
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Converted Images (${state.convertedImages.size})",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${selectedIndices.size} selected · Page ${safeIndex + 1} of ${state.convertedImages.size}",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TextButton(
                                    onClick = {
                                        selectedIndices = if (selectedIndices.size == state.convertedImages.size) {
                                            emptySet()
                                        } else {
                                            state.convertedImages.indices.toSet()
                                        }
                                    }
                                ) {
                                    Text(
                                        text = if (selectedIndices.size == state.convertedImages.size) "Deselect All" else "Select All",
                                        fontSize = 13.sp,
                                        color = PrimaryAccent
                                    )
                                }
                                IconButton(onClick = { viewModel.dismissConvertedImages() }) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Close",
                                        tint = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Large Preview with Rotate / Edit
                        val currentFile = state.convertedImages.getOrNull(safeIndex)
                        if (currentFile != null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(280.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f), RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                key(imageVersionKey) {
                                    AsyncImage(
                                        model = currentFile,
                                        contentDescription = "Page ${safeIndex + 1} Preview",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }

                                IconButton(
                                    onClick = {
                                        try {
                                            val original = BitmapFactory.decodeFile(currentFile.absolutePath)
                                            if (original != null) {
                                                val matrix = Matrix().apply { postRotate(90f) }
                                                val rotated = Bitmap.createBitmap(original, 0, 0, original.width, original.height, matrix, true)
                                                FileOutputStream(currentFile).use { fos ->
                                                    rotated.compress(Bitmap.CompressFormat.JPEG, 92, fos)
                                                }
                                                original.recycle()
                                                rotated.recycle()
                                                imageVersionKey++
                                                Toast.makeText(context, "Page rotated 90°", Toast.LENGTH_SHORT).show()
                                            }
                                        } catch (e: Exception) {
                                            Toast.makeText(context, "Failed to rotate: ${e.message}", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(8.dp)
                                        .background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                                        .size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.RotateRight,
                                        contentDescription = "Rotate 90 degrees",
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Horizontal Thumbnail Strip with Multi-Selection Badges
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            itemsIndexed(state.convertedImages) { index, file ->
                                val isViewing = index == safeIndex
                                val isChecked = selectedIndices.contains(index)
                                Box(
                                    modifier = Modifier
                                        .size(64.dp, 88.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .border(
                                            width = if (isViewing) 2.dp else 1.dp,
                                            color = if (isViewing) PrimaryAccent else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                        .clickable { selectedImageIndex = index }
                                ) {
                                    key(imageVersionKey) {
                                        AsyncImage(
                                            model = file,
                                            contentDescription = "Page ${index + 1}",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }

                                    // Selection Checkbox Badge
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(2.dp)
                                            .size(24.dp)
                                            .clickable {
                                                selectedIndices = if (isChecked) {
                                                    selectedIndices - index
                                                } else {
                                                    selectedIndices + index
                                                }
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (isChecked) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                            contentDescription = if (isChecked) "Selected" else "Not selected",
                                            tint = if (isChecked) PrimaryAccent else Color.White.copy(alpha = 0.8f),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }

                                    // Page Number Badge
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .fillMaxWidth()
                                            .background(Color.Black.copy(alpha = 0.6f))
                                            .padding(vertical = 2.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${index + 1}",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Action Buttons: Share Selected & Export Selected as PDF
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    val selectedFiles = state.convertedImages.filterIndexed { index, _ -> selectedIndices.contains(index) }
                                    if (selectedFiles.isNotEmpty()) {
                                        DocumentShareManager.shareMultipleDocuments(
                                            context = context,
                                            uriStrings = selectedFiles.map { it.absolutePath },
                                            mimeType = "image/jpeg",
                                            title = "Share ${selectedFiles.size} Page(s)"
                                        )
                                    } else {
                                        Toast.makeText(context, "Please select at least one page", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                enabled = selectedIndices.isNotEmpty(),
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Share (${selectedIndices.size})", fontSize = 13.sp)
                            }

                            Button(
                                onClick = {
                                    val selectedFiles = state.convertedImages.filterIndexed { index, _ -> selectedIndices.contains(index) }
                                    if (selectedFiles.isEmpty()) {
                                        Toast.makeText(context, "Please select at least one page", Toast.LENGTH_SHORT).show()
                                        return@Button
                                    }
                                    scope.launch(Dispatchers.IO) {
                                        isExportingPdf = true
                                        try {
                                            val sources = selectedFiles.map {
                                                DocumentScanProcessor.ScanPageSource(
                                                    sourceUri = Uri.fromFile(it),
                                                    preset = ScanCropPreset.FULL_FRAME,
                                                    filter = ScanFilterMode.ORIGINAL
                                                )
                                            }
                                            val targetPdf = File(context.cacheDir, "Export_${System.currentTimeMillis()}.pdf")
                                            val res = DocumentScanProcessor.createMultiPagePdfFromPageSources(context, sources, targetPdf)
                                            if (res.isSuccess) {
                                                withContext(Dispatchers.Main) {
                                                    DocumentShareManager.shareDocument(
                                                        context = context,
                                                        uriString = targetPdf.absolutePath,
                                                        mimeType = "application/pdf",
                                                        displayName = "${state.document?.displayName?.substringBeforeLast(".") ?: "document"}_exported.pdf"
                                                    )
                                                }
                                            } else {
                                                withContext(Dispatchers.Main) {
                                                    Toast.makeText(context, "Export failed: ${res.exceptionOrNull()?.message}", Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                        } catch (e: Exception) {
                                            withContext(Dispatchers.Main) {
                                                Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                                            }
                                        } finally {
                                            isExportingPdf = false
                                        }
                                    }
                                },
                                enabled = selectedIndices.isNotEmpty() && !isExportingPdf,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = PrimaryAccent,
                                    contentColor = Color.White
                                )
                            ) {
                                if (isExportingPdf) {
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (isExportingPdf) "Exporting..." else "Export as PDF", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun PdfPageCard(
    pageIndex: Int,
    targetWidthPx: Int,
    loadPage: suspend (Int, Int) -> Bitmap?,
    pageNumber: Int,
    totalPages: Int,
    modifier: Modifier = Modifier
) {
    val bitmapState = produceState<Bitmap?>(initialValue = null, key1 = pageIndex) {
        value = loadPage(pageIndex, targetWidthPx)
    }

    var pageScale by remember { mutableFloatStateOf(1f) }
    var pageOffsetX by remember { mutableFloatStateOf(0f) }
    var pageOffsetY by remember { mutableFloatStateOf(0f) }

    val bitmap = bitmapState.value
    // Maintain strict aspect ratio consistency between placeholder and rendered page to eliminate layout jumping
    val pageAspectRatio = if (bitmap != null && bitmap.height > 0) {
        bitmap.width.toFloat() / bitmap.height.toFloat()
    } else {
        1f / 1.4142f // Standard ISO 216 / A4 document aspect ratio
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
            // Discrete double-tap zoom gesture (toggle between 1.0x and 2.5x) without consuming vertical drags
            .pointerInput(pageIndex) {
                detectTapGestures(
                    onDoubleTap = {
                        if (pageScale > 1.2f) {
                            pageScale = 1f
                            pageOffsetX = 0f
                            pageOffsetY = 0f
                        } else {
                            pageScale = 2.5f
                        }
                    }
                )
            }
            // Smooth two-finger pinch-to-zoom from 1.0x and single-finger pan when zoomed in.
            // When pageScale <= 1.05f and only 1 finger is down, events are unconsumed so LazyColumn scrolls smoothly!
            .pointerInput(pageIndex) {
                awaitEachGesture {
                    do {
                        val event = awaitPointerEvent()
                        val activePointers = event.changes.filter { it.pressed }
                        val count = activePointers.size

                        if (count >= 2) {
                            // Two-finger pinch-to-zoom
                            val p1 = activePointers[0].position
                            val p2 = activePointers[1].position
                            val prev1 = activePointers[0].previousPosition
                            val prev2 = activePointers[1].previousPosition

                            val currentDist = (p1 - p2).getDistance()
                            val prevDist = (prev1 - prev2).getDistance()

                            if (prevDist > 0f) {
                                val zoom = currentDist / prevDist
                                val newScale = (pageScale * zoom).coerceIn(1f, 4f)
                                pageScale = newScale

                                val centroid = (p1 + p2) / 2f
                                val prevCentroid = (prev1 + prev2) / 2f
                                val pan = centroid - prevCentroid

                                val maxX = (size.width * (pageScale - 1f)) / 2f
                                val maxY = (size.height * (pageScale - 1f)) / 2f
                                pageOffsetX = (pageOffsetX + pan.x).coerceIn(-maxX, maxX)
                                pageOffsetY = (pageOffsetY + pan.y).coerceIn(-maxY, maxY)
                            }
                            event.changes.forEach { it.consume() }
                        } else if (count == 1) {
                            if (pageScale > 1.05f) {
                                val pointer = activePointers[0]
                                val pan = pointer.position - pointer.previousPosition
                                val maxX = (size.width * (pageScale - 1f)) / 2f
                                val maxY = (size.height * (pageScale - 1f)) / 2f
                                pageOffsetX = (pageOffsetX + pan.x).coerceIn(-maxX, maxX)
                                pageOffsetY = (pageOffsetY + pan.y).coerceIn(-maxY, maxY)
                                pointer.consume()
                            }
                        } else if (count == 0) {
                            if (pageScale <= 1.05f) {
                                pageScale = 1f
                                pageOffsetX = 0f
                                pageOffsetY = 0f
                            }
                        }
                    } while (event.changes.any { it.pressed })
                }
            }
            .graphicsLayer(
                scaleX = pageScale,
                scaleY = pageScale,
                translationX = pageOffsetX,
                translationY = pageOffsetY
            ),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "Page $pageNumber of $totalPages",
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(pageAspectRatio)
                    .clip(RoundedCornerShape(12.dp)),
                contentScale = ContentScale.FillWidth
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(pageAspectRatio),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(28.dp),
                        color = MaterialTheme.colorScheme.primary,
                        strokeWidth = 2.5.dp
                    )
                    Text(
                        text = "Page $pageNumber",
                        fontSize = 11.sp,
                        color = Color.Gray
                    )
                }
            }
        }
    }
}
