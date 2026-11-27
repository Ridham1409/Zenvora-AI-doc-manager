package com.zenvora.app.presentation.home

import android.Manifest
import android.content.pm.PackageManager
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.core.content.ContextCompat
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.zenvora.app.core.designsystem.component.ZenvoraCard
import com.zenvora.app.core.designsystem.component.ZenvoraElevationLevel
import com.zenvora.app.core.designsystem.theme.PrimaryAccent
import com.zenvora.app.presentation.tools.DocumentResizeBottomSheet
import java.io.File
import com.zenvora.app.core.designsystem.theme.SecondaryAccent
import com.zenvora.app.core.designsystem.theme.ZenvoraTheme
import com.zenvora.app.presentation.scan.CompleteScannerSheet
import java.io.FileOutputStream

/**
 * Pure document acquisition action sheet.
 * Exclusively imports and scans user documents without any PDF or image utility tools.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddDocumentActionSheet(
    onDismissRequest: () -> Unit,
    onImportUri: (Uri) -> Unit,
    onImportMultipleUris: (List<Uri>) -> Unit = { uris -> uris.forEach { onImportUri(it) } },
    onImportFolder: ((Uri) -> Unit)? = null,
    onOpenScanner: (() -> Unit)? = null,
    isGuestMode: Boolean = false,
    onRequireLogin: ((title: String, subtitle: String) -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current

    var tempCameraUri by remember { mutableStateOf<Uri?>(null) }
    var scanReviewUri by remember { mutableStateOf<Uri?>(null) }

    val fullCameraLauncher = rememberLauncherForActivityResult(
        contract = com.zenvora.app.core.util.CameraCaptureContract()
    ) { success: Boolean ->
        if (success && tempCameraUri != null) {
            scanReviewUri = tempCameraUri
        }
    }

    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri: Uri? ->
        if (treeUri != null) {
            onImportFolder?.invoke(treeUri)
            onDismissRequest()
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            try {
                val photoFile = File(context.cacheDir, "raw_scan_${System.currentTimeMillis()}.jpg")
                photoFile.parentFile?.mkdirs()
                if (!photoFile.exists()) { photoFile.createNewFile() }
                val photoUri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    photoFile
                )
                tempCameraUri = photoUri
                fullCameraLauncher.launch(photoUri)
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
                val photoFile = File(context.cacheDir, "raw_scan_${System.currentTimeMillis()}.jpg")
                photoFile.parentFile?.mkdirs()
                if (!photoFile.exists()) { photoFile.createNewFile() }
                val photoUri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    photoFile
                )
                tempCameraUri = photoUri
                fullCameraLauncher.launch(photoUri)
            } catch (e: Exception) {
                Toast.makeText(context, "Cannot open camera: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val pdfPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris: List<Uri>? ->
        if (!uris.isNullOrEmpty()) {
            onImportMultipleUris(uris)
            onDismissRequest()
        }
    }

    val imagesPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetMultipleContents()
    ) { uris: List<Uri>? ->
        if (!uris.isNullOrEmpty()) {
            onImportMultipleUris(uris)
            onDismissRequest()
        }
    }

    val browseFilesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris: List<Uri>? ->
        if (!uris.isNullOrEmpty()) {
            onImportMultipleUris(uris)
            onDismissRequest()
        }
    }

    var resizeTargetFile by remember { mutableStateOf<File?>(null) }
    var resizeTargetName by remember { mutableStateOf("") }

    val resizeFilePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val contentResolver = context.contentResolver
            var name = "Document"
            try {
                contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (cursor.moveToFirst() && nameIndex != -1) {
                        cursor.getString(nameIndex)?.let { name = it }
                    }
                }
            } catch (_: Exception) {}
            val ext = name.substringAfterLast('.', "tmp")
            val tempFile = File(context.cacheDir, "resize_${System.currentTimeMillis()}.$ext")
            try {
                contentResolver.openInputStream(uri)?.use { input ->
                    tempFile.outputStream().use { output -> input.copyTo(output) }
                }
                resizeTargetName = name
                resizeTargetFile = tempFile
            } catch (e: Exception) {
                Toast.makeText(context, "Unable to read file: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val colors = ZenvoraTheme.colors
    val isDark = colors.isDark
    val sheetShape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)

    val sheetGlassBrush = if (isDark) {
        Brush.verticalGradient(
            listOf(
                Color(0xF2121C30), // ~95% deep midnight indigo frost
                Color(0xEB0D1526),
                Color(0xE6090E1B)
            )
        )
    } else {
        Brush.verticalGradient(
            listOf(
                Color(0xF0FFFFFF), // ~94% crystal translucent white
                Color(0xDEF0F7FF), // ~87% luminous periwinkle
                Color(0xE6E8F2FC)  // ~90% smooth frost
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

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = Color.Transparent,
        tonalElevation = 0.dp,
        scrimColor = Color.Black.copy(alpha = if (isDark) 0.55f else 0.35f),
        dragHandle = null,
        shape = sheetShape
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
            // Specular top convex sheen in light mode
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
                    .padding(horizontal = 20.dp)
                    .navigationBarsPadding()
                    .padding(bottom = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Frosted top pill drag handle
                Box(
                    modifier = Modifier
                        .padding(top = 10.dp, bottom = 12.dp)
                        .size(width = 42.dp, height = 4.5.dp)
                        .clip(RoundedCornerShape(50))
                        .background(if (isDark) Color(0x3DFFFFFF) else Color(0x2B0F172A))
                )

                // Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Add Documents",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 22.sp
                            ),
                            color = colors.textPrimary
                        )
                        Text(
                            text = "Scan or import files into your private library",
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                            color = colors.textSecondary
                        )
                    }

                    IconButton(
                        onClick = onDismissRequest,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(if (isDark) Color(0x24FFFFFF) else Color(0x66FFFFFF))
                            .border(1.dp, if (isDark) Color(0x33FFFFFF) else Color(0x80FFFFFF), CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = colors.textPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // 2-Column Hero Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Hero 1: Scan Document (glossy frosted hero)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(126.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(PrimaryAccent, Color(0xFF2552C7), SecondaryAccent)
                                )
                            )
                            .border(
                                width = 1.2.dp,
                                brush = Brush.verticalGradient(
                                    listOf(Color.White.copy(alpha = 0.65f), Color.White.copy(alpha = 0.15f))
                                ),
                                shape = RoundedCornerShape(24.dp)
                            )
                            .clickable {
                                if (onOpenScanner != null) {
                                    onDismissRequest()
                                    onOpenScanner()
                                } else {
                                    launchCamera()
                                }
                            }
                            .padding(16.dp)
                    ) {
                        // Convex glass sheen
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .clip(RoundedCornerShape(24.dp))
                                .background(
                                    Brush.verticalGradient(
                                        0.0f to Color.White.copy(alpha = 0.35f),
                                        0.45f to Color.Transparent
                                    )
                                )
                        )

                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color.White.copy(alpha = 0.22f))
                                        .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(14.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PhotoCamera,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(Color(0xFF83FFC6))
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "Camera",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF005236)
                                    )
                                }
                            }

                            Column {
                                Text(
                                    text = "Scan Document",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Text(
                                    text = "Take photo with camera",
                                    fontSize = 12.sp,
                                    color = Color.White.copy(alpha = 0.85f),
                                    modifier = Modifier.padding(top = 2.dp)
                                )
                            }
                        }
                    }

                    // Hero 2: Import PDF (frosted glass card)
                    ZenvoraCard(
                        modifier = Modifier
                            .weight(1f)
                            .height(126.dp),
                        shape = RoundedCornerShape(24.dp),
                        level = ZenvoraElevationLevel.LEVEL_1,
                        onClick = {
                            pdfPickerLauncher.launch(arrayOf("application/pdf"))
                        }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color(0xFFE11D48).copy(alpha = 0.14f))
                                        .border(1.dp, Color(0xFFE11D48).copy(alpha = 0.25f), RoundedCornerShape(14.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PictureAsPdf,
                                        contentDescription = null,
                                        tint = Color(0xFFE11D48),
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(Color(0xFFE11D48).copy(alpha = 0.12f))
                                        .border(1.dp, Color(0xFFE11D48).copy(alpha = 0.20f), RoundedCornerShape(50))
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "PDF",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFE11D48)
                                    )
                                }
                            }

                            Column {
                                Text(
                                    text = "Import PDF",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textPrimary
                                )
                                Text(
                                    text = "Single or multiple PDFs",
                                    fontSize = 12.sp,
                                    color = colors.textSecondary,
                                    modifier = Modifier.padding(top = 2.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Acquisition Sources Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "ACQUISITION SOURCES",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textMuted
                    )
                    Text(
                        text = "Safe on-device import",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = PrimaryAccent
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Acquisition Sources List
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    // 1. Import from Photos / Gallery
                    AcquisitionSourceRow(
                        title = "Import Photos & Images",
                        subtitle = "Import document photos from gallery",
                        icon = Icons.Default.PhotoLibrary,
                        iconTint = PrimaryAccent,
                        iconBg = PrimaryAccent.copy(alpha = 0.12f),
                        onClick = { imagesPickerLauncher.launch("image/*") }
                    )

                    // 2. Browse System Files
                    AcquisitionSourceRow(
                        title = "Browse All Files",
                        subtitle = "Select documents from device storage",
                        icon = Icons.Default.FolderOpen,
                        iconTint = Color(0xFF006684),
                        iconBg = Color(0xFF006684).copy(alpha = 0.12f),
                        onClick = {
                            if (isGuestMode) {
                                onRequireLogin?.invoke("Unlock Browse All Files", "Access all system documents with a free account.")
                            } else {
                                browseFilesLauncher.launch(arrayOf("*/*"))
                            }
                        }
                    )

                    // 3. Import Entire Folder
                    AcquisitionSourceRow(
                        title = "Import Entire Folder",
                        subtitle = "Recursively import all documents from directory",
                        icon = Icons.Default.FolderOpen,
                        iconTint = Color(0xFFF59E0B),
                        iconBg = Color(0xFFF59E0B).copy(alpha = 0.12f),
                        onClick = {
                            if (isGuestMode) {
                                onRequireLogin?.invoke("Unlock Entire Folder Import", "Recursively importing folders requires a free account.")
                            } else {
                                folderPickerLauncher.launch(null)
                            }
                        }
                    )

                    // 4. Compress to Target Size (Government Portals)
                    AcquisitionSourceRow(
                        title = "Compress to Target Size",
                        subtitle = "Resize PDF or Image (< 100 KB, < 2 MB, etc.) for portals",
                        icon = Icons.Default.AspectRatio,
                        iconTint = Color(0xFF10B981),
                        iconBg = Color(0xFF10B981).copy(alpha = 0.12f),
                        onClick = {
                            if (isGuestMode) {
                                onRequireLogin?.invoke("Unlock Document Compressor", "Precision target-KB compression requires a free account.")
                            } else {
                                resizeFilePickerLauncher.launch(arrayOf("application/pdf", "image/*"))
                            }
                        }
                    )
                }
            }
        }
    }

    if (scanReviewUri != null) {
        CompleteScannerSheet(
            initialUris = listOf(scanReviewUri!!),
            onDismissRequest = {
                scanReviewUri = null
                tempCameraUri = null
            },
            onDocumentSaved = { finalUri ->
                scanReviewUri = null
                tempCameraUri = null
                onImportUri(finalUri)
                onDismissRequest()
            }
        )
    }

    if (resizeTargetFile != null) {
        DocumentResizeBottomSheet(
            file = resizeTargetFile!!,
            displayName = resizeTargetName,
            onDismissRequest = {
                resizeTargetFile?.delete()
                resizeTargetFile = null
            },
            onSaveToLibrary = { compressedFile ->
                onImportUri(Uri.fromFile(compressedFile))
                resizeTargetFile?.delete()
                resizeTargetFile = null
                onDismissRequest()
            }
        )
    }
}

@Composable
private fun AcquisitionSourceRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    onClick: () -> Unit
) {
    val colors = ZenvoraTheme.colors

    ZenvoraCard(
        modifier = Modifier.fillMaxWidth(),
        level = ZenvoraElevationLevel.LEVEL_1,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconBg)
                    .border(1.dp, iconTint.copy(alpha = 0.25f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = iconTint,
                    modifier = Modifier.size(18.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textPrimary
                )
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = colors.textSecondary
                )
            }

            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = colors.textSecondary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
