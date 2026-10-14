package com.zenvora.app.presentation.collage

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CropFree
import androidx.compose.material.icons.filled.FitScreen
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.zenvora.app.core.designsystem.theme.PrimaryAccent
import com.zenvora.app.core.designsystem.theme.ShapePill
import com.zenvora.app.core.designsystem.theme.ZenvoraTheme
import com.zenvora.app.core.util.CollageFitMode
import com.zenvora.app.core.util.CollageLayout
import com.zenvora.app.core.util.CollageProcessor
import com.zenvora.app.core.util.DocumentThumbnailHelper
import com.zenvora.app.data.local.db.entity.DocumentEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CollageEditorSheet(
    documents: List<DocumentEntity>,
    onDismiss: () -> Unit,
    onSaveSuccess: (File, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = ZenvoraTheme.colors
    val scope = rememberCoroutineScope()

    var selectedLayout by remember { mutableStateOf(CollageLayout.ID_CARD) }
    var scalePercent by remember { mutableFloatStateOf(95f) }
    var fitMode by remember { mutableStateOf(CollageFitMode.FIT) }
    var backgroundColor by remember { mutableIntStateOf(android.graphics.Color.WHITE) }

    var loadedBitmaps by remember { mutableStateOf<List<Bitmap>>(emptyList()) }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isLoadingBitmaps by remember { mutableStateOf(true) }
    var isRenderingPreview by remember { mutableStateOf(false) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }

    // Load source document bitmaps
    LaunchedEffect(documents) {
        isLoadingBitmaps = true
        val bitmaps = withContext(Dispatchers.IO) {
            documents.mapNotNull { doc ->
                DocumentThumbnailHelper.getThumbnail(
                    context = context,
                    uriString = doc.uriString,
                    mimeType = doc.mimeType,
                    targetWidth = 1000
                )
            }
        }
        loadedBitmaps = bitmaps
        isLoadingBitmaps = false
    }

    // Re-render preview whenever layout, scale, fitMode, background, or bitmaps change
    LaunchedEffect(loadedBitmaps, selectedLayout, scalePercent, fitMode, backgroundColor) {
        if (loadedBitmaps.isEmpty()) return@LaunchedEffect
        isRenderingPreview = true
        val preview = CollageProcessor.renderCollage(
            bitmaps = loadedBitmaps,
            layout = selectedLayout,
            scalePercent = scalePercent.toInt(),
            fitMode = fitMode,
            backgroundColor = backgroundColor,
            drawBadges = true,
            targetWidth = 1000,
            targetHeight = 1414
        )
        previewBitmap = preview
        isRenderingPreview = false
    }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black),
        color = Color.Black
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // 1. TOP HEADER (Back arrow, "Markup" title, checkmark save)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White
                    )
                }

                Text(
                    text = "Markup",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp
                    ),
                    color = Color.White
                )

                IconButton(
                    onClick = {
                        if (loadedBitmaps.isNotEmpty()) {
                            showSaveDialog = true
                        }
                    },
                    enabled = !isLoadingBitmaps && loadedBitmaps.isNotEmpty()
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Save Collage",
                        tint = if (loadedBitmaps.isNotEmpty()) Color.White else Color.Gray
                    )
                }
            }

            // 2. MAIN PREVIEW CANVAS
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                if (isLoadingBitmaps) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator(
                            color = Color(0xFF00897B),
                            modifier = Modifier.size(36.dp),
                            strokeWidth = 3.dp
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Loading document pages…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                    }
                } else if (previewBitmap != null) {
                    Box(
                        modifier = Modifier
                            .aspectRatio(1f / 1.414f)
                            .shadow(12.dp, RoundedCornerShape(8.dp))
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(backgroundColor))
                            .border(1.dp, Color(0xFF334155), RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            bitmap = previewBitmap!!.asImageBitmap(),
                            contentDescription = "Collage preview",
                            modifier = Modifier.fillMaxSize()
                        )

                        if (isRenderingPreview) {
                            CircularProgressIndicator(
                                color = Color(0xFF00897B),
                                modifier = Modifier.size(28.dp),
                                strokeWidth = 2.5.dp
                            )
                        }
                    }
                }
            }

            // 3. FIT / CROP TOGGLE & LIVE SPACING / SCALE SLIDER ("95%")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Fit / Crop toggle button
                IconButton(
                    onClick = {
                        fitMode = if (fitMode == CollageFitMode.FIT) CollageFitMode.FILL else CollageFitMode.FIT
                    },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = if (fitMode == CollageFitMode.FIT) Icons.Default.FitScreen else Icons.Default.CropFree,
                        contentDescription = "Toggle Fit / Fill Crop",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                // Spacing / Scale Slider with live track
                Slider(
                    value = scalePercent,
                    onValueChange = { scalePercent = it },
                    valueRange = 50f..100f,
                    colors = SliderDefaults.colors(
                        thumbColor = Color(0xFF00897B),
                        activeTrackColor = Color(0xFF00897B),
                        inactiveTrackColor = Color(0xFF334155)
                    ),
                    modifier = Modifier.weight(1f)
                )

                Spacer(modifier = Modifier.width(8.dp))

                // Percentage Label
                Text(
                    text = "${scalePercent.toInt()}%",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    ),
                    color = Color.White,
                    modifier = Modifier.width(42.dp)
                )
            }

            // 4. VISUAL COLLAGE LAYOUT PICKER & "DONE" ACTION ROW
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF121212))
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Horizontally scrollable visual layout cards
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CollageLayout.entries.forEach { layout ->
                        VisualCollageLayoutCard(
                            layout = layout,
                            isSelected = selectedLayout == layout,
                            onClick = { selectedLayout = layout }
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Vertical Divider Line
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(46.dp)
                        .background(Color(0xFF374151))
                )

                Spacer(modifier = Modifier.width(8.dp))

                // Prominent "DONE" button
                TextButton(
                    onClick = {
                        if (loadedBitmaps.isNotEmpty()) {
                            showSaveDialog = true
                        }
                    },
                    enabled = !isLoadingBitmaps && loadedBitmaps.isNotEmpty(),
                    modifier = Modifier.padding(horizontal = 4.dp)
                ) {
                    Text(
                        text = "DONE",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        ),
                        color = Color.White
                    )
                }
            }
        }
    }

    // SAVE / EXPORT DIALOG
    if (showSaveDialog) {
        val timeStamp = remember {
            SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        }
        var filename by remember { mutableStateOf("Collage_$timeStamp") }
        var exportFormat by remember { mutableStateOf("PDF") } // "PDF", "JPEG", "PNG"

        Dialog(onDismissRequest = { if (!isSaving) showSaveDialog = false }) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = colors.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Save Collage",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    OutlinedTextField(
                        value = filename,
                        onValueChange = { filename = it },
                        label = { Text("Filename") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Format Picker (PDF, JPEG, PNG)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("PDF", "JPEG", "PNG").forEach { format ->
                            val isSelected = exportFormat == format
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isSelected) PrimaryAccent else colors.surfaceVariant)
                                    .clickable { exportFormat = format }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = format,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (isSelected) Color.White else colors.textPrimary
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    if (isSaving) {
                        CircularProgressIndicator(
                            color = PrimaryAccent,
                            modifier = Modifier.size(32.dp)
                        )
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(onClick = { showSaveDialog = false }) {
                                Text("Cancel", color = colors.textSecondary)
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .clip(ShapePill)
                                    .background(PrimaryAccent)
                                    .clickable {
                                        isSaving = true
                                        scope.launch {
                                            try {
                                                // Generate final high-res clean collage bitmap (without badges)
                                                val finalBitmap = CollageProcessor.renderCollage(
                                                    bitmaps = loadedBitmaps,
                                                    layout = selectedLayout,
                                                    scalePercent = scalePercent.toInt(),
                                                    fitMode = fitMode,
                                                    backgroundColor = backgroundColor,
                                                    drawBadges = false,
                                                    targetWidth = 1400,
                                                    targetHeight = 1980
                                                )

                                                val safeName = filename.trim().ifBlank { "Collage_$timeStamp" }
                                                val extension = when (exportFormat) {
                                                    "PDF" -> ".pdf"
                                                    "PNG" -> ".png"
                                                    else -> ".jpg"
                                                }
                                                val exportFile = File(context.filesDir, "documents/$safeName$extension")
                                                exportFile.parentFile?.mkdirs()

                                                when (exportFormat) {
                                                    "PDF" -> {
                                                        CollageProcessor.exportCollageToPdf(finalBitmap, exportFile)
                                                    }
                                                    "PNG" -> {
                                                        CollageProcessor.exportCollageToImage(finalBitmap, exportFile, isPng = true)
                                                    }
                                                    else -> {
                                                        CollageProcessor.exportCollageToImage(finalBitmap, exportFile, isPng = false)
                                                    }
                                                }

                                                val mime = when (exportFormat) {
                                                    "PDF" -> "application/pdf"
                                                    "PNG" -> "image/png"
                                                    else -> "image/jpeg"
                                                }
                                                onSaveSuccess(exportFile, mime)
                                                showSaveDialog = false
                                                onDismiss()
                                            } catch (_: Exception) {
                                                isSaving = false
                                            }
                                        }
                                    }
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Save",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Visual Layout Card displaying miniature rectangular placeholder boxes
 * that accurately reflect the grid columns and rows of the collage layout.
 */
@Composable
fun VisualCollageLayoutCard(
    layout: CollageLayout,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedBg = Color(0xFF00897B) // Exact teal from reference screenshot
    val unselectedBg = Color(0xFF1E293B) // Dark slate container

    Column(
        modifier = modifier
            .width(64.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (isSelected) selectedBg else unselectedBg)
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Miniature Visual Diagram showing the exact boxes!
        Box(
            modifier = Modifier
                .size(30.dp, 26.dp)
                .padding(2.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val boxStroke = 1.5.dp.toPx()
                val strokeColor = if (isSelected) Color.White else Color(0xFF94A3B8)
                val fillColor = if (isSelected) Color.White.copy(alpha = 0.25f) else Color.Transparent

                val totalW = size.width
                val totalH = size.height
                val cols = layout.cols
                val rows = layout.rows
                val gap = 2.dp.toPx()

                val cellW = (totalW - (cols - 1) * gap) / cols
                val cellH = (totalH - (rows - 1) * gap) / rows

                for (r in 0 until rows) {
                    for (c in 0 until cols) {
                        val left = c * (cellW + gap)
                        val top = r * (cellH + gap)
                        if (isSelected) {
                            drawRect(
                                color = fillColor,
                                topLeft = androidx.compose.ui.geometry.Offset(left, top),
                                size = androidx.compose.ui.geometry.Size(cellW, cellH)
                            )
                        }
                        drawRect(
                            color = strokeColor,
                            topLeft = androidx.compose.ui.geometry.Offset(left, top),
                            size = androidx.compose.ui.geometry.Size(cellW, cellH),
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = boxStroke)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Label (e.g. "ID Card", "1 × 2", "2 × 1", "2 × 2", etc.)
        Text(
            text = layout.label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                fontSize = 11.sp
            ),
            color = if (isSelected) Color.White else Color(0xFFCBD5E1),
            maxLines = 1
        )
    }
}
