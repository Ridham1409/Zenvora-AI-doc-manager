package com.zenvora.app.presentation.scan

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.Security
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
import androidx.compose.material3.SheetState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.zenvora.app.core.designsystem.theme.PrimaryAccent
import com.zenvora.app.core.designsystem.theme.RoyalBlue
import com.zenvora.app.core.designsystem.theme.ZenvoraTheme
import com.zenvora.app.core.util.DocumentScanProcessor
import com.zenvora.app.core.util.ScanCropPreset
import com.zenvora.app.core.util.ScanFilterMode
import com.zenvora.app.data.local.db.dao.FolderWithCount
import com.zenvora.app.data.local.storage.DocumentImporter
import com.zenvora.app.data.local.storage.ImportResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

import androidx.activity.compose.BackHandler
import androidx.compose.material3.SheetValue
import androidx.compose.foundation.BorderStroke

/**
 * Representation of an individual page within a multi-page scan session.
 */
data class ScanPage(
    val id: String = UUID.randomUUID().toString(),
    var sourceUri: Uri,
    var rotation: Int = 0,
    var preset: ScanCropPreset = ScanCropPreset.FULL_FRAME,
    var filter: ScanFilterMode = ScanFilterMode.DOCUMENT_CLEAN,
    var processedBitmap: Bitmap? = null
)

/**
 * Complete Multi-Page Document Scanner & Image Enhancement Sheet.
 * Fulfills Section 5 of Zenvora Specification:
 * - Camera capture & Gallery picker inputs
 * - Multi-page scanning with thumbnails, page reordering, page deletion, retake
 * - Cropping presets, 90° rotation, contrast filters (Clean Doc, B&W, Grayscale, Magic Color, Original)
 * - Save workflow: Combined Multi-Page PDF (default) or individual images
 * - Destination folder selection from Room database
 * - 100% on-device local processing, zero cloud data transfer
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompleteScannerSheet(
    onDismissRequest: () -> Unit,
    onDocumentSaved: (Uri) -> Unit,
    availableFolders: List<FolderWithCount> = emptyList(),
    initialFolderId: String? = null,
    documentImporter: DocumentImporter? = null,
    initialUris: List<Uri> = emptyList(),
    autoLaunchCamera: Boolean = false,
    modifier: Modifier = Modifier,
    sheetState: SheetState? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = ZenvoraTheme.colors

    val pages = remember { mutableStateListOf<ScanPage>() }
    var activePageIndex by remember { mutableIntStateOf(0) }

    var isProcessingActivePage by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var showCropDialog by remember { mutableStateOf(false) }
    var cropCandidateBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var showDiscardConfirmDialog by remember { mutableStateOf(false) }

    val effectiveSheetState = sheetState ?: rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { sheetValue ->
            if (sheetValue == SheetValue.Hidden && pages.isNotEmpty()) {
                showDiscardConfirmDialog = true
                false
            } else {
                true
            }
        }
    )

    BackHandler(enabled = pages.isNotEmpty()) {
        showDiscardConfirmDialog = true
    }

    fun reprocessActivePage() {
        if (activePageIndex !in pages.indices) return
        val page = pages[activePageIndex]
        isProcessingActivePage = true
        scope.launch(Dispatchers.IO) {
            val raw = DocumentScanProcessor.decodeSampledBitmap(context, page.sourceUri)
            if (raw != null) {
                val processed = DocumentScanProcessor.processDocumentImage(
                    source = raw,
                    rotationDegrees = page.rotation,
                    preset = page.preset,
                    filter = page.filter
                )
                page.processedBitmap = processed
            }
            withContext(Dispatchers.Main) {
                isProcessingActivePage = false
            }
        }
    }

    // Camera Capture temporary file URI
    var tempCameraUri by remember { mutableStateOf<Uri?>(null) }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = com.zenvora.app.core.util.CameraCaptureContract()
    ) { success ->
        if (success && tempCameraUri != null) {
            val newPage = ScanPage(sourceUri = tempCameraUri!!)
            pages.add(newPage)
            activePageIndex = pages.lastIndex
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            try {
                val tempFile = File(context.cacheDir, "camera_capture_${System.currentTimeMillis()}.jpg")
                tempFile.parentFile?.mkdirs()
                if (!tempFile.exists()) { tempFile.createNewFile() }
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", tempFile)
                tempCameraUri = uri
                cameraLauncher.launch(uri)
            } catch (e: Exception) {
                Toast.makeText(context, "Cannot open camera: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        } else {
            Toast.makeText(
                context,
                "Camera permission is required to scan documents. Please allow camera access in Settings.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    fun launchCamera() {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            try {
                val tempFile = File(context.cacheDir, "camera_capture_${System.currentTimeMillis()}.jpg")
                tempFile.parentFile?.mkdirs()
                if (!tempFile.exists()) { tempFile.createNewFile() }
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", tempFile)
                tempCameraUri = uri
                cameraLauncher.launch(uri)
            } catch (e: Exception) {
                Toast.makeText(context, "Cannot open camera: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetMultipleContents()
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch(Dispatchers.IO) {
                val newPages = mutableListOf<ScanPage>()
                for (uri in uris) {
                    try {
                        val destFile = File(context.cacheDir, "gallery_${UUID.randomUUID()}.jpg")
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            destFile.outputStream().use { output ->
                                input.copyTo(output)
                            }
                        }
                        if (destFile.exists() && destFile.length() > 0) {
                            newPages.add(ScanPage(sourceUri = Uri.fromFile(destFile)))
                        } else {
                            newPages.add(ScanPage(sourceUri = uri))
                        }
                    } catch (e: Exception) {
                        newPages.add(ScanPage(sourceUri = uri))
                    }
                }
                withContext(Dispatchers.Main) {
                    if (newPages.isNotEmpty()) {
                        pages.addAll(newPages)
                        activePageIndex = pages.lastIndex
                        reprocessActivePage()
                    }
                }
            }
        }
    }

    val pdfPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let { pdfUri ->
            scope.launch(Dispatchers.IO) {
                try {
                    context.contentResolver.openFileDescriptor(pdfUri, "r")?.use { pfd ->
                        val pdfRenderer = android.graphics.pdf.PdfRenderer(pfd)
                        val newPages = mutableListOf<ScanPage>()
                        val pageCount = pdfRenderer.pageCount
                        val scansDir = File(context.filesDir, "scans").apply { mkdirs() }

                        for (pageIdx in 0 until pageCount) {
                            val page = pdfRenderer.openPage(pageIdx)
                            val scale = 2f
                            val width = (page.width * scale).toInt()
                            val height = (page.height * scale).toInt()
                            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                            val canvas = android.graphics.Canvas(bitmap)
                            canvas.drawColor(android.graphics.Color.WHITE)
                            page.render(bitmap, null, null, android.graphics.pdf.PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            page.close()

                            val pageFile = File(scansDir, "imported_page_${System.currentTimeMillis()}_$pageIdx.jpg")
                            FileOutputStream(pageFile).use { out ->
                                bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
                            }

                            val scanPage = ScanPage(
                                sourceUri = Uri.fromFile(pageFile),
                                processedBitmap = bitmap
                            )
                            newPages.add(scanPage)
                        }
                        pdfRenderer.close()

                        withContext(Dispatchers.Main) {
                            if (newPages.isNotEmpty()) {
                                val startIndex = pages.size
                                pages.addAll(newPages)
                                activePageIndex = startIndex
                                reprocessActivePage()
                                Toast.makeText(context, "Imported $pageCount pages from PDF", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                } catch (e: Exception) {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(context, "Error importing PDF: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    // Initialize with any provided initial URIs
    LaunchedEffect(initialUris) {
        if (initialUris.isNotEmpty() && pages.isEmpty()) {
            for (uri in initialUris) {
                pages.add(ScanPage(sourceUri = uri))
            }
            activePageIndex = 0
        }
    }

    // Process active page bitmap whenever selection or page properties change
    LaunchedEffect(activePageIndex, pages.size) {
        if (activePageIndex in pages.indices) {
            val page = pages[activePageIndex]
            if (page.processedBitmap == null) {
                isProcessingActivePage = true
                scope.launch(Dispatchers.IO) {
                    val raw = DocumentScanProcessor.decodeSampledBitmap(context, page.sourceUri)
                    if (raw != null) {
                        val processed = DocumentScanProcessor.processDocumentImage(
                            source = raw,
                            rotationDegrees = page.rotation,
                            preset = page.preset,
                            filter = page.filter
                        )
                        page.processedBitmap = processed
                    }
                    withContext(Dispatchers.Main) {
                        isProcessingActivePage = false
                    }
                }
            }
        }
    }

    // Load bitmap asynchronously when crop dialog is requested
    LaunchedEffect(showCropDialog, activePageIndex) {
        if (showCropDialog && activePageIndex in pages.indices) {
            val page = pages[activePageIndex]
            cropCandidateBitmap = page.processedBitmap ?: withContext(Dispatchers.IO) {
                DocumentScanProcessor.decodeSampledBitmap(context, page.sourceUri)
            }
        } else {
            cropCandidateBitmap = null
        }
    }

    val isDark = colors.isDark
    val sheetShape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)

    val sheetGlassBrush = if (isDark) {
        Brush.verticalGradient(
            listOf(
                Color(0xF2121C30),
                Color(0xEB0D1526),
                Color(0xE6090E1B)
            )
        )
    } else {
        Brush.verticalGradient(
            listOf(
                Color(0xF0FFFFFF),
                Color(0xDEF0F7FF),
                Color(0xE6E8F2FC)
            )
        )
    }

    val sheetBorderBrush = if (isDark) {
        Brush.verticalGradient(
            listOf(
                Color(0x33FFFFFF),
                Color(0x14FFFFFF),
                Color.Transparent
            )
        )
    } else {
        Brush.verticalGradient(
            listOf(
                Color(0xE6FFFFFF),
                Color(0x80FFFFFF),
                Color(0x2494A3B8)
            )
        )
    }

    // Auto launch camera if requested and session is fresh
    LaunchedEffect(autoLaunchCamera) {
        if (autoLaunchCamera && pages.isEmpty()) {
            launchCamera()
        }
    }

    ModalBottomSheet(
        onDismissRequest = {
            if (pages.isNotEmpty()) {
                showDiscardConfirmDialog = true
            } else {
                onDismissRequest()
            }
        },
        sheetState = effectiveSheetState,
        containerColor = Color.Transparent,
        scrimColor = Color.Black.copy(alpha = 0.55f),
        dragHandle = null,
        shape = sheetShape,
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(sheetShape)
                .background(sheetGlassBrush)
                .border(
                    width = if (isDark) 0.8.dp else 1.4.dp,
                    brush = sheetBorderBrush,
                    shape = sheetShape
                )
        ) {
            if (!isDark) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clip(sheetShape)
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color.White.copy(alpha = 0.40f),
                                0.25f to Color.Transparent,
                                1.0f to Color.Transparent
                            )
                        )
                )
            }

            Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp)
                .padding(bottom = 20.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(RoyalBlue.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = RoyalBlue,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Smart Document Scanner",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (pages.isNotEmpty()) "Page ${activePageIndex + 1} of ${pages.size}" else "Capture, gallery, or PDF pages",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                IconButton(onClick = {
                    if (pages.isNotEmpty()) {
                        showDiscardConfirmDialog = true
                    } else {
                        onDismissRequest()
                    }
                }) {
                    Icon(Icons.Default.Close, contentDescription = "Close Scanner")
                }
            }

            // Input Sources row when no pages or to add pages
            if (pages.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            text = "Choose input source to scan document",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Button(
                                onClick = { launchCamera() },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryAccent),
                                contentPadding = PaddingValues(horizontal = 4.dp)
                            ) {
                                Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Camera", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }

                            OutlinedButton(
                                onClick = { galleryLauncher.launch("image/*") },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 4.dp)
                            ) {
                                Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Gallery", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }

                            OutlinedButton(
                                onClick = { pdfPickerLauncher.launch(arrayOf("application/pdf")) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 4.dp)
                            ) {
                                Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp), tint = Color(0xFFE11D48))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("PDF", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }
                }
            } else {
                // Page Preview Box
                val activePage = pages.getOrNull(activePageIndex)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(280.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (colors.isDark) Color(0xFF1E2633) else Color(0xFFF1F5F9))
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (isProcessingActivePage) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(32.dp),
                                color = PrimaryAccent,
                                strokeWidth = 2.5.dp
                            )
                            Text(
                                text = "Applying enhancements...",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else if (activePage?.processedBitmap != null) {
                        Image(
                            bitmap = activePage.processedBitmap!!.asImageBitmap(),
                            contentDescription = "Active Page Preview",
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(8.dp),
                            contentScale = ContentScale.Fit
                        )
                    } else {
                        Text("Preview loading...", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }

                    // Floating action buttons on preview
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Crop button
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.88f))
                                .clickable {
                                    showCropDialog = true
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Crop, contentDescription = "Crop", modifier = Modifier.size(20.dp), tint = PrimaryAccent)
                        }

                        // Rotate button
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.88f))
                                .clickable {
                                    activePage?.let { p ->
                                        p.rotation = (p.rotation + 90) % 360
                                        reprocessActivePage()
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.RotateRight, contentDescription = "Rotate", modifier = Modifier.size(20.dp), tint = PrimaryAccent)
                        }

                        // Reset edits button
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.88f))
                                .clickable {
                                    activePage?.let { p ->
                                        p.rotation = 0
                                        p.preset = ScanCropPreset.FULL_FRAME
                                        p.filter = ScanFilterMode.DOCUMENT_CLEAN
                                        reprocessActivePage()
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.RestartAlt, contentDescription = "Reset Edits", modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }

                // Thumbnails strip for multi-page scanning
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Pages (${pages.size})",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            // Move Left
                            IconButton(
                                onClick = {
                                    if (activePageIndex > 0) {
                                        val item = pages.removeAt(activePageIndex)
                                        pages.add(activePageIndex - 1, item)
                                        activePageIndex--
                                    }
                                },
                                enabled = activePageIndex > 0,
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Move Left", modifier = Modifier.size(16.dp))
                            }

                            // Move Right
                            IconButton(
                                onClick = {
                                    if (activePageIndex < pages.lastIndex) {
                                        val item = pages.removeAt(activePageIndex)
                                        pages.add(activePageIndex + 1, item)
                                        activePageIndex++
                                    }
                                },
                                enabled = activePageIndex < pages.lastIndex,
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Move Right", modifier = Modifier.size(16.dp))
                            }

                            // Delete current page
                            IconButton(
                                onClick = {
                                    if (pages.isNotEmpty()) {
                                        pages.removeAt(activePageIndex)
                                        activePageIndex = activePageIndex.coerceAtMost(pages.lastIndex).coerceAtLeast(0)
                                    }
                                },
                                enabled = pages.isNotEmpty(),
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete Page", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                            }
                        }
                    }

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(vertical = 4.dp)
                    ) {
                        itemsIndexed(pages) { index, page ->
                            val isSelected = index == activePageIndex
                            Box(
                                modifier = Modifier
                                    .size(width = 60.dp, height = 75.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (colors.isDark) Color(0xFF263345) else Color(0xFFE2E8F0))
                                    .border(
                                        width = if (isSelected) 2.dp else 0.5.dp,
                                        color = if (isSelected) PrimaryAccent else Color.Transparent,
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                    .clickable { activePageIndex = index },
                                contentAlignment = Alignment.Center
                            ) {
                                if (page.processedBitmap != null) {
                                    Image(
                                        bitmap = page.processedBitmap!!.asImageBitmap(),
                                        contentDescription = "Page ${index + 1}",
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop
                                    )
                                } else {
                                    Text("${index + 1}", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                }

                                // Page Number Badge
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .background(Color.Black.copy(alpha = 0.65f), RoundedCornerShape(topStart = 4.dp))
                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                ) {
                                    Text("${index + 1}", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        // Add Page via Camera Button (+ Add Page)
                        item {
                            Box(
                                modifier = Modifier
                                    .size(width = 68.dp, height = 75.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(PrimaryAccent.copy(alpha = 0.12f))
                                    .border(1.5.dp, PrimaryAccent.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                                    .clickable { launchCamera() },
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                                    Icon(Icons.Default.Add, contentDescription = "Add Page", tint = PrimaryAccent, modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text("+ Add Page", fontSize = 10.sp, color = PrimaryAccent, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        // Add Page via Gallery Button
                        item {
                            Box(
                                modifier = Modifier
                                    .size(width = 60.dp, height = 75.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(RoyalBlue.copy(alpha = 0.08f))
                                    .border(1.dp, RoyalBlue.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
                                    .clickable { galleryLauncher.launch("image/*") },
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(Icons.Default.Image, contentDescription = "Add via Gallery", tint = RoyalBlue, modifier = Modifier.size(18.dp))
                                    Text("Gallery", fontSize = 9.sp, color = RoyalBlue, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }

                        // Add Pages via PDF Button
                        item {
                            Box(
                                modifier = Modifier
                                    .size(width = 60.dp, height = 75.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFFE11D48).copy(alpha = 0.08f))
                                    .border(1.dp, Color(0xFFE11D48).copy(alpha = 0.35f), RoundedCornerShape(8.dp))
                                    .clickable { pdfPickerLauncher.launch(arrayOf("application/pdf")) },
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(Icons.Default.PictureAsPdf, contentDescription = "Import PDF", tint = Color(0xFFE11D48), modifier = Modifier.size(18.dp))
                                    Text("PDF", fontSize = 9.sp, color = Color(0xFFE11D48), fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }

                // Filter Modes
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Enhancement Filter",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ScanFilterMode.entries.forEach { mode ->
                            val isSelected = activePage?.filter == mode
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(if (isSelected) PrimaryAccent else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                                    .clickable {
                                        activePage?.let { p ->
                                            p.filter = mode
                                            reprocessActivePage()
                                        }
                                    }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = mode.label,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                // Crop Presets
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Document Aspect Crop",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ScanCropPreset.entries.forEach { preset ->
                            val isSelected = activePage?.preset == preset
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(if (isSelected) PrimaryAccent else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                                    .clickable {
                                        if (preset.isFreeform) {
                                            showCropDialog = true
                                        } else {
                                            activePage?.let { p ->
                                                p.preset = preset
                                                reprocessActivePage()
                                            }
                                        }
                                    }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = preset.label,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                // Actions: Add Page vs Save Document
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { launchCamera() },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.5.dp, PrimaryAccent)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, tint = PrimaryAccent, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("+ Add Page", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = PrimaryAccent)
                    }

                    Button(
                        onClick = { showSaveDialog = true },
                        enabled = pages.isNotEmpty() && !isSaving,
                        modifier = Modifier
                            .weight(1.3f)
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryAccent)
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                        } else {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Save Document (${pages.size})", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                }
            }
        }
        }
    }

    // Save Workflow Dialog: Rename, Choose Folder, Format Choice (Combined PDF vs Separate Images)
    if (showSaveDialog) {
        val defaultName = remember {
            val dateStr = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            "Scan_$dateStr"
        }
        var docName by remember { mutableStateOf(defaultName) }
        var selectedFolderId by remember { mutableStateOf<String?>(initialFolderId) }
        var exportAsPdf by remember { mutableStateOf(true) }
        var folderDropdownExpanded by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { if (!isSaving) showSaveDialog = false },
            title = {
                Text(text = "Save Scanned Document", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = docName,
                        onValueChange = { docName = it },
                        label = { Text("Document Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Choose Folder dropdown
                    ExposedDropdownMenuBox(
                        expanded = folderDropdownExpanded,
                        onExpandedChange = { folderDropdownExpanded = it }
                    ) {
                        val selectedFolderName = availableFolders.find { it.id == selectedFolderId }?.name ?: "No Folder (Root)"
                        OutlinedTextField(
                            value = selectedFolderName,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Folder") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = folderDropdownExpanded) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(
                            expanded = folderDropdownExpanded,
                            onDismissRequest = { folderDropdownExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("No Folder (Root)") },
                                onClick = {
                                    selectedFolderId = null
                                    folderDropdownExpanded = false
                                }
                            )
                            availableFolders.forEach { folder ->
                                DropdownMenuItem(
                                    text = { Text(folder.name) },
                                    onClick = {
                                        selectedFolderId = folder.id
                                        folderDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    // Format Radio selection
                    Text(
                        text = "Output Format",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { exportAsPdf = true }
                    ) {
                        RadioButton(
                            selected = exportAsPdf,
                            onClick = { exportAsPdf = true },
                            colors = RadioButtonDefaults.colors(selectedColor = PrimaryAccent)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Column {
                            Text("Combined Multi-Page PDF", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            Text("Single document with all ${pages.size} pages", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { exportAsPdf = false }
                    ) {
                        RadioButton(
                            selected = !exportAsPdf,
                            onClick = { exportAsPdf = false },
                            colors = RadioButtonDefaults.colors(selectedColor = PrimaryAccent)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Column {
                            Text("Separate Images", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            Text("Save each page as an individual image", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val finalName = docName.trim().ifBlank { defaultName }
                        isSaving = true
                        showSaveDialog = false

                        scope.launch(Dispatchers.IO) {
                            try {
                                if (pages.isEmpty()) {
                                    withContext(Dispatchers.Main) {
                                        Toast.makeText(context, "No pages to save", Toast.LENGTH_SHORT).show()
                                        isSaving = false
                                    }
                                    return@launch
                                }

                                if (exportAsPdf) {
                                    val scansDir = File(context.filesDir, "scans").apply { mkdirs() }
                                    val pdfFile = File(scansDir, "$finalName.pdf")
                                    val pageSources = pages.map { page ->
                                        DocumentScanProcessor.ScanPageSource(
                                            sourceUri = page.sourceUri,
                                            rotationDegrees = page.rotation,
                                            preset = page.preset,
                                            filter = page.filter
                                        )
                                    }
                                    val result = DocumentScanProcessor.createMultiPagePdfFromPageSources(context, pageSources, pdfFile)

                                    if (result.isSuccess) {
                                        val generatedFile = result.getOrThrow()
                                        val fileUri = Uri.fromFile(generatedFile)
                                        if (documentImporter != null) {
                                            documentImporter.importFromUriResult(
                                                context = context,
                                                uri = fileUri,
                                                customDisplayName = "$finalName.pdf",
                                                folderId = selectedFolderId
                                            )
                                        }
                                        withContext(Dispatchers.Main) {
                                            val folderName = availableFolders.find { it.id == selectedFolderId }?.name ?: "All Documents"
                                            Toast.makeText(context, "\"$finalName.pdf\"\nSaved in: $folderName", Toast.LENGTH_LONG).show()
                                            onDocumentSaved(fileUri)
                                            onDismissRequest()
                                        }
                                    } else {
                                        withContext(Dispatchers.Main) {
                                            Toast.makeText(context, "Failed to create PDF: ${result.exceptionOrNull()?.message}", Toast.LENGTH_LONG).show()
                                        }
                                    }
                                } else {
                                    // Export separate images page-by-page without holding all in RAM
                                    var lastSavedUri: Uri? = null
                                    for ((idx, page) in pages.withIndex()) {
                                        val raw = DocumentScanProcessor.decodeSampledBitmap(context, page.sourceUri) ?: continue
                                        val processed = DocumentScanProcessor.processDocumentImage(
                                            source = raw,
                                            rotationDegrees = page.rotation,
                                            preset = page.preset,
                                            filter = page.filter
                                        )
                                        val imgUri = DocumentScanProcessor.saveProcessedScan(context, processed)
                                        if (processed != raw && !processed.isRecycled) {
                                            processed.recycle()
                                        }
                                        if (!raw.isRecycled) {
                                            raw.recycle()
                                        }
                                        lastSavedUri = imgUri
                                        if (documentImporter != null) {
                                            documentImporter.importFromUriResult(
                                                context = context,
                                                uri = imgUri,
                                                customDisplayName = "${finalName}_page_${idx + 1}.jpg",
                                                folderId = selectedFolderId
                                            )
                                        }
                                    }
                                    withContext(Dispatchers.Main) {
                                        val folderName = availableFolders.find { it.id == selectedFolderId }?.name ?: "All Documents"
                                        Toast.makeText(context, "Saved ${pages.size} image(s)\nSaved in: $folderName", Toast.LENGTH_LONG).show()
                                        if (lastSavedUri != null) onDocumentSaved(lastSavedUri)
                                        onDismissRequest()
                                    }
                                }
                            } catch (e: Exception) {
                                withContext(Dispatchers.Main) {
                                    Toast.makeText(context, "Error saving document: ${e.message}", Toast.LENGTH_LONG).show()
                                }
                            } finally {
                                withContext(Dispatchers.Main) {
                                    isSaving = false
                                }
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryAccent),
                    enabled = !isSaving
                ) {
                    Text("Save", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showSaveDialog = false },
                    enabled = !isSaving
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    // Interactive Crop Dialog
    if (showCropDialog && activePageIndex in pages.indices && cropCandidateBitmap != null) {
        val pageToCrop = pages[activePageIndex]
        val bmpToCrop = cropCandidateBitmap!!
        InteractiveCropDialog(
            bitmap = bmpToCrop,
            onDismissRequest = {
                showCropDialog = false
                cropCandidateBitmap = null
            },
            onConfirmCrop = { cropped ->
                scope.launch(Dispatchers.IO) {
                    try {
                        val cropFile = File(context.cacheDir, "crop_${System.currentTimeMillis()}.jpg")
                        FileOutputStream(cropFile).use { fos ->
                            cropped.compress(Bitmap.CompressFormat.JPEG, 92, fos)
                        }
                        withContext(Dispatchers.Main) {
                            pageToCrop.sourceUri = Uri.fromFile(cropFile)
                            pageToCrop.processedBitmap = cropped
                            showCropDialog = false
                            cropCandidateBitmap = null
                            reprocessActivePage()
                        }
                    } catch (e: Exception) {
                        withContext(Dispatchers.Main) {
                            Toast.makeText(context, "Failed to apply crop: ${e.message}", Toast.LENGTH_SHORT).show()
                            showCropDialog = false
                            cropCandidateBitmap = null
                        }
                    }
                }
            }
        )
    }

    // Discard Confirmation Dialog
    if (showDiscardConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardConfirmDialog = false },
            title = { Text("Unsaved Scans", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "You have ${pages.size} scanned ${if (pages.size == 1) "page" else "pages"}. What would you like to do before closing?",
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            showDiscardConfirmDialog = false
                            showSaveDialog = true
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryAccent)
                    ) {
                        Text("Save Changes", fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = { showDiscardConfirmDialog = false },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Keep Editing")
                    }

                    TextButton(
                        onClick = {
                            showDiscardConfirmDialog = false
                            scope.launch(Dispatchers.IO) {
                                try {
                                    pages.forEach { page ->
                                        val path = page.sourceUri.path
                                        if (path != null && path.contains(context.cacheDir.path)) {
                                            File(path).delete()
                                        }
                                    }
                                } catch (_: Exception) {}
                            }
                            onDismissRequest()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Discard Changes", color = Color(0xFFEF4444), fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = null
        )
    }
}
