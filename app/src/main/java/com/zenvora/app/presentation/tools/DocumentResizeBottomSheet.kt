package com.zenvora.app.presentation.tools

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.zenvora.app.core.designsystem.theme.PrimaryAccent
import com.zenvora.app.core.designsystem.theme.SecondaryAccent
import com.zenvora.app.core.designsystem.theme.ZenvoraTheme
import com.zenvora.app.core.util.DocumentResizeEngine
import kotlinx.coroutines.launch
import java.io.File

enum class TargetSizePreset(val label: String, val subtitle: String, val bytes: Long) {
    PRESET_100KB("< 100 KB", "Govt ID / Photo", 100 * 1024L),
    PRESET_200KB("< 200 KB", "Signature / Form", 200 * 1024L),
    PRESET_500KB("< 500 KB", "UPSC / State PSC", 500 * 1024L),
    PRESET_1MB("< 1 MB", "Job / Admission", 1024 * 1024L),
    PRESET_2MB("< 2 MB", "Standard Official", 2 * 1024 * 1024L),
    PRESET_5MB("< 5 MB", "High Resolution", 5 * 1024 * 1024L),
    CUSTOM("Custom", "Set custom KB", 0L)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DocumentResizeBottomSheet(
    file: File,
    displayName: String,
    onDismissRequest: () -> Unit,
    onSaveToLibrary: ((File) -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val colors = ZenvoraTheme.colors
    val isDark = colors.isDark

    var selectedPreset by remember { mutableStateOf(TargetSizePreset.PRESET_500KB) }
    var customKbText by remember { mutableStateOf("300") }

    var isProcessing by remember { mutableStateOf(false) }
    var compressionProgress by remember { mutableFloatStateOf(0f) }
    var result by remember { mutableStateOf<DocumentResizeEngine.CompressResult?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val originalBytes = file.length()
    val originalSizeFormatted = formatBytes(originalBytes)

    val isPdf = file.extension.lowercase() == "pdf"

    fun effectiveTargetBytes(): Long {
        return if (selectedPreset == TargetSizePreset.CUSTOM) {
            val kb = customKbText.toLongOrNull() ?: 500L
            kb * 1024L
        } else {
            selectedPreset.bytes
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = colors.surface,
        tonalElevation = 6.dp,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(vertical = 12.dp)
                    .size(width = 40.dp, height = 4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(colors.textTertiary.copy(alpha = 0.4f))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header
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
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(PrimaryAccent.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AspectRatio,
                            contentDescription = null,
                            tint = PrimaryAccent,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Target Size Compressor",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp
                            ),
                            color = colors.textPrimary
                        )
                        Text(
                            text = "Fit strict government portal limits",
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                            color = colors.textSecondary
                        )
                    }
                }

                IconButton(onClick = onDismissRequest) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = colors.textSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // File Information Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.surfaceVariant.copy(alpha = 0.5f))
                    .border(1.dp, colors.border, RoundedCornerShape(16.dp))
                    .padding(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = if (isPdf) Icons.Default.PictureAsPdf else Icons.Default.Image,
                            contentDescription = null,
                            tint = if (isPdf) Color(0xFFEF4444) else PrimaryAccent,
                            modifier = Modifier.size(28.dp)
                        )
                        Column {
                            Text(
                                text = displayName,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Current Size: $originalSizeFormatted",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(PrimaryAccent.copy(alpha = 0.12f))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (isPdf) "PDF" else "IMAGE",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryAccent
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Result State Display
            if (result != null && result!!.success) {
                val res = result!!
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF10B981).copy(alpha = 0.12f))
                        .border(1.dp, Color(0xFF10B981).copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                        .padding(16.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = Color(0xFF10B981),
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = "Compressed Successfully!",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = Color(0xFF10B981)
                        )
                        Text(
                            text = "${formatBytes(res.originalBytes)}  ➔  ${formatBytes(res.compressedBytes)} (${res.percentReduced}% smaller)",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = colors.textPrimary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            val out = res.outputFile ?: return@Button
                            val shareUri = try {
                                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", out)
                            } catch (_: Exception) {
                                Uri.fromFile(out)
                            }
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = if (isPdf) "application/pdf" else "image/jpeg"
                                putExtra(Intent.EXTRA_STREAM, shareUri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(intent, "Share compressed document"))
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.surfaceVariant)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = null,
                            tint = colors.textPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Share", color = colors.textPrimary, fontWeight = FontWeight.SemiBold)
                    }

                    if (onSaveToLibrary != null) {
                        Button(
                            onClick = {
                                res.outputFile?.let { onSaveToLibrary(it) }
                                onDismissRequest()
                            },
                            modifier = Modifier
                                .weight(1.2f)
                                .height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryAccent)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Save,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Save to Library", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            } else {
                // Preset Selector
                Text(
                    text = "SELECT TARGET SIZE PRESET",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = colors.textTertiary,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                val standardPresets = listOf(
                    TargetSizePreset.PRESET_100KB,
                    TargetSizePreset.PRESET_200KB,
                    TargetSizePreset.PRESET_500KB,
                    TargetSizePreset.PRESET_1MB,
                    TargetSizePreset.PRESET_2MB,
                    TargetSizePreset.PRESET_5MB
                )

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Row 1: 100KB, 200KB, 500KB
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        standardPresets.take(3).forEach { preset ->
                            PresetGridCard(
                                preset = preset,
                                isSelected = selectedPreset == preset,
                                onClick = { selectedPreset = preset },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // Row 2: 1MB, 2MB, 5MB
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        standardPresets.drop(3).take(3).forEach { preset ->
                            PresetGridCard(
                                preset = preset,
                                isSelected = selectedPreset == preset,
                                onClick = { selectedPreset = preset },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // Row 3: Custom Preset Card
                    val isCustomSelected = selectedPreset == TargetSizePreset.CUSTOM
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isCustomSelected) PrimaryAccent.copy(alpha = 0.12f) else colors.surfaceVariant.copy(alpha = 0.5f))
                            .border(
                                1.5.dp,
                                if (isCustomSelected) PrimaryAccent else colors.border,
                                RoundedCornerShape(12.dp)
                            )
                            .clickable { selectedPreset = TargetSizePreset.CUSTOM }
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Tune,
                                    contentDescription = null,
                                    tint = if (isCustomSelected) PrimaryAccent else colors.textSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column {
                                    Text(
                                        text = "Custom Target Size",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = if (isCustomSelected) PrimaryAccent else colors.textPrimary
                                    )
                                    Text(
                                        text = "Enter custom target limit in KB (e.g. 50, 350)",
                                        fontSize = 11.sp,
                                        color = colors.textTertiary
                                    )
                                }
                            }
                            RadioButton(
                                selected = isCustomSelected,
                                onClick = { selectedPreset = TargetSizePreset.CUSTOM },
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = PrimaryAccent,
                                    unselectedColor = colors.textTertiary
                                )
                            )
                        }
                    }
                }

                // Custom KB Field
                if (selectedPreset == TargetSizePreset.CUSTOM) {
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = customKbText,
                        onValueChange = { customKbText = it.filter { char -> char.isDigit() } },
                        label = { Text("Target Maximum Size (KB)") },
                        trailingIcon = { Text("KB", modifier = Modifier.padding(end = 12.dp), color = colors.textTertiary) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                }

                if (errorMessage != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = errorMessage!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Progress Bar while compressing
                if (isProcessing) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LinearProgressIndicator(
                            progress = { compressionProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(50)),
                            color = PrimaryAccent,
                            trackColor = colors.surfaceVariant
                        )
                        Text(
                            text = if (isPdf) "Optimizing PDF pages (${(compressionProgress * 100).toInt()}%)..." else "Optimizing image...",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                }

                // Action Button
                Button(
                    onClick = {
                        val targetBytes = effectiveTargetBytes()
                        if (targetBytes <= 0L) {
                            Toast.makeText(context, "Please enter a valid target size", Toast.LENGTH_SHORT).show()
                            return@Button
                        }

                        isProcessing = true
                        errorMessage = null
                        compressionProgress = 0.05f

                        scope.launch {
                            val tempOut = File(
                                context.cacheDir,
                                "compressed_${System.currentTimeMillis()}.${if (isPdf) "pdf" else "jpg"}"
                            )
                            val compressResult = if (isPdf) {
                                DocumentResizeEngine.compressPdfToTarget(
                                    context = context,
                                    sourceFile = file,
                                    targetFile = tempOut,
                                    targetBytes = targetBytes,
                                    onProgress = { p -> compressionProgress = p }
                                )
                            } else {
                                DocumentResizeEngine.compressImageToTarget(
                                    sourceFile = file,
                                    targetFile = tempOut,
                                    targetBytes = targetBytes
                                )
                            }

                            isProcessing = false
                            if (compressResult.success) {
                                result = compressResult
                            } else {
                                errorMessage = compressResult.errorMessage ?: "Compression failed"
                            }
                        }
                    },
                    enabled = !isProcessing,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryAccent)
                ) {
                    if (isProcessing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = Color.White,
                            strokeWidth = 2.5.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Compress to ${if (selectedPreset == TargetSizePreset.CUSTOM) "< ${customKbText} KB" else selectedPreset.label}",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

private fun formatBytes(bytes: Long): String {
    if (bytes <= 0) return "0 B"
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    return when {
        mb >= 1.0 -> String.format(java.util.Locale.US, "%.1f MB", mb)
        kb >= 1.0 -> String.format(java.util.Locale.US, "%.0f KB", kb)
        else -> "$bytes B"
    }
}

@Composable
private fun PresetGridCard(
    preset: TargetSizePreset,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ZenvoraTheme.colors
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (isSelected) PrimaryAccent else colors.surfaceVariant.copy(alpha = 0.5f))
            .border(
                1.dp,
                if (isSelected) PrimaryAccent else colors.border,
                RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = preset.label,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = if (isSelected) Color.White else colors.textPrimary,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = preset.subtitle,
                fontSize = 9.5.sp,
                color = if (isSelected) Color.White.copy(alpha = 0.85f) else colors.textTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
