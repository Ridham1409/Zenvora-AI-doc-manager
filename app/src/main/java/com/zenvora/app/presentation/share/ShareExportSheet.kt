package com.zenvora.app.presentation.share

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Environment
import android.print.PrintAttributes
import android.print.PrintManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SheetState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.encryption.AccessPermission
import com.tom_roush.pdfbox.pdmodel.encryption.StandardProtectionPolicy
import com.zenvora.app.core.designsystem.theme.PrimaryAccent
import com.zenvora.app.core.designsystem.theme.ShapePill
import com.zenvora.app.core.designsystem.theme.ZenvoraTheme
import com.zenvora.app.core.util.DocumentShareManager
import com.zenvora.app.core.util.DocumentThumbnailHelper
import com.zenvora.app.data.local.db.entity.DocumentEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream

enum class ShareFormat(val extension: String, val label: String, val mimeType: String) {
    PDF(".pdf", ".pdf", "application/pdf"),
    JPG(".jpg", ".jpg", "image/jpeg")
}

enum class FileSizeOption(val label: String, val description: String) {
    ACTUAL("Actual", "Original quality"),
    MEDIUM("Medium", "Balanced for sharing"),
    SMALL("Small", "Compact file size")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShareExportSheet(
    documents: List<DocumentEntity>,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
) {
    val context = LocalContext.current
    val colors = ZenvoraTheme.colors
    val scope = rememberCoroutineScope()

    if (documents.isEmpty()) {
        onDismiss()
        return
    }

    val primaryDoc = documents.first()
    val initialName = remember(primaryDoc) {
        primaryDoc.displayName.substringBeforeLast(".")
    }

    var selectedFormat by remember {
        mutableStateOf(
            if (primaryDoc.mimeType.contains("pdf", ignoreCase = true) || primaryDoc.displayName.endsWith(".pdf", ignoreCase = true)) {
                ShareFormat.PDF
            } else {
                ShareFormat.JPG
            }
        )
    }

    var filename by remember { mutableStateOf(initialName) }
    var selectedSize by remember { mutableStateOf(FileSizeOption.ACTUAL) }
    var enablePassword by remember { mutableStateOf(false) }
    var password by remember { mutableStateOf("") }
    var isProcessing by remember { mutableStateOf(false) }

    // SAF export launcher to save directly to user's desired directory
    val safExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(selectedFormat.mimeType)
    ) { destUri: Uri? ->
        if (destUri != null) {
            scope.launch {
                isProcessing = true
                val preparedFile = prepareExportFile(
                    context = context,
                    sourceDoc = primaryDoc,
                    format = selectedFormat,
                    sizeOption = selectedSize,
                    password = if (enablePassword) password else null
                )
                if (preparedFile != null) {
                    val result = DocumentShareManager.exportToSaf(context, preparedFile, destUri)
                    if (result.isSuccess) {
                        Toast.makeText(context, "Saved successfully!", Toast.LENGTH_SHORT).show()
                        onDismiss()
                    } else {
                        Toast.makeText(context, "Export failed: ${result.exceptionOrNull()?.message}", Toast.LENGTH_SHORT).show()
                    }
                }
                isProcessing = false
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
        dragHandle = null,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp)
        ) {
            // Header Row: "Share", close button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Share",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp
                    ),
                    color = colors.textPrimary
                )

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = colors.textSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 1. SHARE AS (.pdf vs .jpg)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Share as:",
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                    color = colors.textPrimary
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ShareFormat.entries.forEach { format ->
                        val isSelected = selectedFormat == format
                        Box(
                            modifier = Modifier
                                .clip(ShapePill)
                                .background(if (isSelected) PrimaryAccent else colors.surfaceVariant)
                                .clickable { selectedFormat = format }
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = format.label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (isSelected) Color.White else colors.textPrimary
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 2. FILENAME
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Filename:",
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                    color = colors.textPrimary,
                    modifier = Modifier.width(80.dp)
                )

                OutlinedTextField(
                    value = filename,
                    onValueChange = { filename = it },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PrimaryAccent,
                        unfocusedBorderColor = colors.surfaceVariant
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 3. FILE SIZE (Actual, Medium, Small)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "File Size:",
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                    color = colors.textPrimary
                )

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FileSizeOption.entries.forEach { option ->
                        val isSelected = selectedSize == option
                        Box(
                            modifier = Modifier
                                .clip(ShapePill)
                                .background(if (isSelected) PrimaryAccent else colors.surfaceVariant)
                                .clickable { selectedSize = option }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = option.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 12.sp
                                ),
                                color = if (isSelected) Color.White else colors.textPrimary
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 4. PASSWORD ENCRYPTION
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = enablePassword,
                        onCheckedChange = { enablePassword = it },
                        enabled = selectedFormat == ShareFormat.PDF,
                        colors = CheckboxDefaults.colors(checkedColor = PrimaryAccent)
                    )
                    Text(
                        text = "Password:",
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                        color = if (selectedFormat == ShareFormat.PDF) colors.textPrimary else colors.textTertiary
                    )
                }

                if (selectedFormat != ShareFormat.PDF) {
                    Text(
                        text = "(PDF only)",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textTertiary
                    )
                }
            }

            AnimatedVisibility(visible = enablePassword && selectedFormat == ShareFormat.PDF) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                ) {
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Set document password") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = PrimaryAccent,
                            unfocusedBorderColor = colors.surfaceVariant
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 5. QUICK TARGETS & ACTIONS (Save to Device, Print)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Save to Device / Downloads
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surfaceVariant)
                        .clickable(enabled = !isProcessing) {
                            val safeName = filename.trim().ifBlank { "Document" }
                            safExportLauncher.launch("$safeName${selectedFormat.extension}")
                        }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Download,
                            contentDescription = null,
                            tint = colors.textPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Save to files",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textPrimary
                        )
                    }
                }

                // Direct Android System Sharesheet
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(PrimaryAccent)
                        .clickable(enabled = !isProcessing) {
                            scope.launch {
                                isProcessing = true
                                val preparedFile = prepareExportFile(
                                    context = context,
                                    sourceDoc = primaryDoc,
                                    format = selectedFormat,
                                    sizeOption = selectedSize,
                                    password = if (enablePassword) password else null
                                )
                                if (preparedFile != null) {
                                    val safeName = filename.trim().ifBlank { "Document" }
                                    DocumentShareManager.shareDocument(
                                        context = context,
                                        uriString = preparedFile.absolutePath,
                                        mimeType = selectedFormat.mimeType,
                                        displayName = "$safeName${selectedFormat.extension}"
                                    )
                                    onDismiss()
                                } else {
                                    Toast.makeText(context, "Failed to prepare document for sharing", Toast.LENGTH_SHORT).show()
                                }
                                isProcessing = false
                            }
                        }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (isProcessing) {
                        CircularProgressIndicator(
                            color = Color.White,
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Share",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Prepares the output file according to format, size/compression, and optional PDF encryption.
 */
private suspend fun prepareExportFile(
    context: Context,
    sourceDoc: DocumentEntity,
    format: ShareFormat,
    sizeOption: FileSizeOption,
    password: String?
): File? = withContext(Dispatchers.IO) {
    try {
        val shareDir = File(context.cacheDir, "shared_exports").apply { mkdirs() }
        try {
            val now = System.currentTimeMillis()
            shareDir.listFiles()?.forEach { file ->
                if (now - file.lastModified() > 1800_000L || file.name.startsWith("temp_")) {
                    file.delete()
                }
            }
        } catch (_: Exception) {}
        val outputName = "export_${System.currentTimeMillis()}${format.extension}"
        val outputFile = File(shareDir, outputName)

        val srcUri = Uri.parse(sourceDoc.uriString)
        val isSourcePdf = sourceDoc.mimeType.contains("pdf", ignoreCase = true) ||
                sourceDoc.uriString.endsWith(".pdf", ignoreCase = true)

        if (format == ShareFormat.PDF) {
            if (isSourcePdf) {
                // If source is already PDF, copy to temp and encrypt if password requested
                val tempPdf = File(shareDir, "temp_${System.currentTimeMillis()}.pdf")
                openInputStream(context, srcUri)?.use { input ->
                    FileOutputStream(tempPdf).use { output ->
                        input.copyTo(output)
                    }
                } ?: return@withContext null

                if (!password.isNullOrBlank()) {
                    val pdDoc = PDDocument.load(tempPdf)
                    val ap = AccessPermission()
                    val spp = StandardProtectionPolicy(password, password, ap).apply {
                        encryptionKeyLength = 128
                    }
                    pdDoc.protect(spp)
                    pdDoc.save(outputFile)
                    pdDoc.close()
                    tempPdf.delete()
                } else {
                    // Apply Zenvora branding footer for clean shared PDF copy
                    val branded = com.zenvora.app.core.util.PdfBrandingManager.createBrandedPdfCopy(
                        context = context,
                        sourceUriString = tempPdf.absolutePath,
                        displayName = sourceDoc.displayName
                    )
                    if (branded != null && branded.exists()) {
                        branded.copyTo(outputFile, overwrite = true)
                        branded.delete()
                        tempPdf.delete()
                    } else {
                        tempPdf.renameTo(outputFile)
                    }
                }
            } else {
                // Image to PDF conversion with sizing
                val bmp = DocumentThumbnailHelper.getThumbnail(
                    context = context,
                    uriString = sourceDoc.uriString,
                    mimeType = sourceDoc.mimeType,
                    targetWidth = when (sizeOption) {
                        FileSizeOption.ACTUAL -> 1600
                        FileSizeOption.MEDIUM -> 1200
                        FileSizeOption.SMALL -> 800
                    }
                ) ?: return@withContext null

                val pdfDoc = android.graphics.pdf.PdfDocument()
                val pageInfo = android.graphics.pdf.PdfDocument.PageInfo.Builder(bmp.width, bmp.height, 1).create()
                val page = pdfDoc.startPage(pageInfo)
                page.canvas.drawBitmap(bmp, 0f, 0f, null)
                pdfDoc.finishPage(page)

                val tempPdf = File(shareDir, "temp_img_${System.currentTimeMillis()}.pdf")
                FileOutputStream(tempPdf).use { fos -> pdfDoc.writeTo(fos) }
                pdfDoc.close()

                if (!password.isNullOrBlank()) {
                    val pdDoc = PDDocument.load(tempPdf)
                    val ap = AccessPermission()
                    val spp = StandardProtectionPolicy(password, password, ap).apply {
                        encryptionKeyLength = 128
                    }
                    pdDoc.protect(spp)
                    pdDoc.save(outputFile)
                    pdDoc.close()
                    tempPdf.delete()
                } else {
                    // Apply Zenvora branding footer for clean shared PDF copy
                    val branded = com.zenvora.app.core.util.PdfBrandingManager.createBrandedPdfCopy(
                        context = context,
                        sourceUriString = tempPdf.absolutePath,
                        displayName = sourceDoc.displayName
                    )
                    if (branded != null && branded.exists()) {
                        branded.copyTo(outputFile, overwrite = true)
                        branded.delete()
                        tempPdf.delete()
                    } else {
                        tempPdf.renameTo(outputFile)
                    }
                }
            }
        } else {
            // Share as JPEG
            val targetWidth = when (sizeOption) {
                FileSizeOption.ACTUAL -> 1600
                FileSizeOption.MEDIUM -> 1200
                FileSizeOption.SMALL -> 800
            }
            val quality = when (sizeOption) {
                FileSizeOption.ACTUAL -> 95
                FileSizeOption.MEDIUM -> 75
                FileSizeOption.SMALL -> 55
            }

            val bmp = DocumentThumbnailHelper.getThumbnail(
                context = context,
                uriString = sourceDoc.uriString,
                mimeType = sourceDoc.mimeType,
                targetWidth = targetWidth
            ) ?: return@withContext null

            FileOutputStream(outputFile).use { fos ->
                bmp.compress(Bitmap.CompressFormat.JPEG, quality, fos)
            }
        }

        if (outputFile.exists() && outputFile.length() > 0) outputFile else null
    } catch (_: Exception) {
        null
    }
}

private fun openInputStream(context: Context, uri: Uri): InputStream? {
    return when (uri.scheme) {
        "content" -> context.contentResolver.openInputStream(uri)
        "file" -> File(uri.path ?: "").inputStream()
        else -> {
            val file = File(uri.toString())
            if (file.exists()) file.inputStream() else null
        }
    }
}
