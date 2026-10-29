package com.zenvora.app.presentation.gallery

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.ViewColumn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import com.zenvora.app.core.designsystem.theme.PrimaryAccent
import com.zenvora.app.core.util.PdfToolHelpers
import com.zenvora.app.core.util.PdfToolHelpers.CollageLayoutMode
import com.zenvora.app.data.local.pdf.PdfPageEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

data class CollageBgOption(
    val label: String,
    val color: Color
)

val COLLAGE_BACKGROUNDS = listOf(
    CollageBgOption("White", Color.White),
    CollageBgOption("Slate", Color(0xFF1E293B)),
    CollageBgOption("Cream", Color(0xFFFFFBEB)),
    CollageBgOption("Dark Navy", Color(0xFF0F172A)),
    CollageBgOption("Light Gray", Color(0xFFF1F5F9))
)

/**
 * Dedicated PDF Gallery Page Collage Editor.
 *
 * Implements:
 * - Multi-page tile layouts: 2-Column, 2x2 Grid, Vertical Stack, Horizontal Strip.
 * - Aspect ratio preservation for all pages (zero stretching).
 * - Live interactive preview with spacing, margins, background color, and page reordering.
 * - High-resolution JPEG/PNG export with Save to Device and Share actions.
 * - 100% offline, local-first, memory-safe page rendering.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfCollageDialog(
    pdfFile: File,
    initialPageIndices: List<Int>,
    pageEngine: PdfPageEngine,
    onDismissRequest: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val orderedPages = remember { mutableStateListOf<Int>().apply { addAll(initialPageIndices) } }
    var layoutMode by remember { mutableStateOf(CollageLayoutMode.GRID_2_COL) }
    var tileSpacing by remember { mutableFloatStateOf(12f) }
    var outerMargin by remember { mutableFloatStateOf(16f) }
    var selectedBg by remember { mutableStateOf(COLLAGE_BACKGROUNDS[0]) }

    var isExportFormatPng by remember { mutableStateOf(false) }
    var isGeneratingPreview by remember { mutableStateOf(true) }
    var isExporting by remember { mutableStateOf(false) }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var pageBitmaps by remember { mutableStateOf<Map<Int, Bitmap>>(emptyMap()) }

    // Load page bitmaps once at preview resolution
    LaunchedEffect(pdfFile) {
        withContext(Dispatchers.IO) {
            val bitmaps = mutableMapOf<Int, Bitmap>()
            for (idx in orderedPages) {
                val bmp = pageEngine.renderPageBitmap(pdfFile, idx, targetWidth = 600)
                if (bmp != null) {
                    bitmaps[idx] = bmp
                }
            }
            pageBitmaps = bitmaps
            isGeneratingPreview = false
        }
    }

    // Function to render collage bitmap at specified width
    suspend fun renderCollage(targetWidth: Int): Bitmap? = withContext(Dispatchers.Default) {
        if (orderedPages.isEmpty()) return@withContext null

        val aspectRatios = orderedPages.map { idx ->
            val bmp = pageBitmaps[idx]
            if (bmp != null && bmp.height > 0) {
                bmp.width.toFloat() / bmp.height.toFloat()
            } else 0.707f // A4 fallback
        }

        val scaleFactor = targetWidth.toFloat() / 800f
        val scaledSpacing = tileSpacing * scaleFactor
        val scaledMargin = outerMargin * scaleFactor

        val (canvasHeight, tiles) = PdfToolHelpers.computeCollageTiles(
            pageAspectRatios = aspectRatios,
            layoutMode = layoutMode,
            canvasWidth = targetWidth,
            spacingPx = scaledSpacing,
            outerPaddingPx = scaledMargin
        )

        val output = Bitmap.createBitmap(targetWidth, canvasHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        canvas.drawColor(selectedBg.color.toArgb())

        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        for (i in orderedPages.indices) {
            val pageIdx = orderedPages[i]
            val bmp = pageBitmaps[pageIdx] ?: continue
            val tileRect = tiles.getOrNull(i) ?: continue

            val dst = Rect(
                tileRect.left.toInt(),
                tileRect.top.toInt(),
                tileRect.right.toInt(),
                tileRect.bottom.toInt()
            )
            canvas.drawBitmap(bmp, null, dst, paint)
        }

        output
    }

    // Re-render preview whenever settings change
    LaunchedEffect(layoutMode, tileSpacing, outerMargin, selectedBg, orderedPages.toList(), pageBitmaps) {
        if (pageBitmaps.isNotEmpty()) {
            val preview = renderCollage(targetWidth = 720)
            previewBitmap = preview
        }
    }

    // Save or Share Export Handler
    fun executeExport(action: String) {
        scope.launch {
            isExporting = true
            val fullCollage = withContext(Dispatchers.IO) {
                // High-res rendering: fetch up to 1200px width per page
                val hiResBitmaps = mutableMapOf<Int, Bitmap>()
                for (idx in orderedPages) {
                    val bmp = pageEngine.renderPageBitmap(pdfFile, idx, targetWidth = 1000)
                    if (bmp != null) hiResBitmaps[idx] = bmp
                }

                val aspectRatios = orderedPages.map { idx ->
                    val bmp = hiResBitmaps[idx]
                    if (bmp != null && bmp.height > 0) {
                        bmp.width.toFloat() / bmp.height.toFloat()
                    } else 0.707f
                }

                val targetCanvasW = 1800
                val scaleFactor = targetCanvasW.toFloat() / 800f
                val (canvasHeight, tiles) = PdfToolHelpers.computeCollageTiles(
                    pageAspectRatios = aspectRatios,
                    layoutMode = layoutMode,
                    canvasWidth = targetCanvasW,
                    spacingPx = tileSpacing * scaleFactor,
                    outerPaddingPx = outerMargin * scaleFactor
                )

                val hiResOutput = Bitmap.createBitmap(targetCanvasW, canvasHeight, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(hiResOutput)
                canvas.drawColor(selectedBg.color.toArgb())
                val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

                for (i in orderedPages.indices) {
                    val pageIdx = orderedPages[i]
                    val bmp = hiResBitmaps[pageIdx] ?: continue
                    val tileRect = tiles.getOrNull(i) ?: continue
                    val dst = Rect(
                        tileRect.left.toInt(),
                        tileRect.top.toInt(),
                        tileRect.right.toInt(),
                        tileRect.bottom.toInt()
                    )
                    canvas.drawBitmap(bmp, null, dst, paint)
                }

                val outDir = File(context.cacheDir, "collages").apply { mkdirs() }
                val ext = if (isExportFormatPng) "png" else "jpg"
                val outFile = File(outDir, "collage_${System.currentTimeMillis()}.$ext")
                FileOutputStream(outFile).use { fos ->
                    if (isExportFormatPng) {
                        hiResOutput.compress(Bitmap.CompressFormat.PNG, 100, fos)
                    } else {
                        hiResOutput.compress(Bitmap.CompressFormat.JPEG, 92, fos)
                    }
                }
                outFile
            }

            isExporting = false

            if (fullCollage.exists() && fullCollage.length() > 0L) {
                if (action == "SHARE") {
                    val uri = FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        fullCollage
                    )
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = if (isExportFormatPng) "image/png" else "image/jpeg"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "Share Page Collage"))
                } else {
                    // Copy to Pictures directory for persistence
                    try {
                        val picturesDir = File(context.getExternalFilesDir(null) ?: context.filesDir, "Collages").apply { mkdirs() }
                        val savedFile = File(picturesDir, fullCollage.name)
                        fullCollage.copyTo(savedFile, overwrite = true)
                        Toast.makeText(context, "Collage saved: ${savedFile.name}", Toast.LENGTH_LONG).show()
                    } catch (e: Exception) {
                        Toast.makeText(context, "Collage ready: ${fullCollage.name}", Toast.LENGTH_SHORT).show()
                    }
                }
            } else {
                Toast.makeText(context, "Failed to export collage", Toast.LENGTH_SHORT).show()
            }
        }
    }

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Top App Bar
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = "Page Collage",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${orderedPages.size} pages selected",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onDismissRequest) {
                            Icon(Icons.Default.Close, contentDescription = "Close")
                        }
                    },
                    actions = {
                        // PNG vs JPG format toggle
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(end = 8.dp)
                        ) {
                            FilterChip(
                                selected = !isExportFormatPng,
                                onClick = { isExportFormatPng = false },
                                label = { Text("JPG", fontSize = 11.sp) },
                                modifier = Modifier.height(30.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            FilterChip(
                                selected = isExportFormatPng,
                                onClick = { isExportFormatPng = true },
                                label = { Text("PNG", fontSize = 11.sp) },
                                modifier = Modifier.height(30.dp)
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                )

                // 1. Pinned Live Interactive Collage Preview Canvas (Stays visible at all times - zero scrolling needed!)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp)
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (isGeneratingPreview) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = PrimaryAccent, modifier = Modifier.size(36.dp))
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Rendering collage preview...",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else if (previewBitmap != null) {
                        Image(
                            bitmap = previewBitmap!!.asImageBitmap(),
                            contentDescription = "Collage Preview",
                            modifier = Modifier
                                .padding(8.dp)
                                .fillMaxSize(),
                            contentScale = ContentScale.Fit
                        )
                    } else {
                        Text(
                            text = "Select pages to preview collage",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 13.sp
                        )
                    }
                }

                // 2. Scrollable Controls Body below the pinned preview
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {

                    // 2. Layout Mode Selector
                    Text(
                        text = "Layout Style",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CollageLayoutMode.values().forEach { mode ->
                            val isSelected = layoutMode == mode
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) PrimaryAccent.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) PrimaryAccent else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { layoutMode = mode }
                                    .padding(vertical = 4.dp)
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(vertical = 8.dp)
                                ) {
                                    Icon(
                                        imageVector = when (mode) {
                                            CollageLayoutMode.GRID_2_COL -> Icons.Default.GridView
                                            CollageLayoutMode.GRID_2_X_2 -> Icons.Default.Collections
                                            CollageLayoutMode.VERTICAL_STACK -> Icons.Default.ViewAgenda
                                            CollageLayoutMode.HORIZONTAL_STRIP -> Icons.Default.ViewColumn
                                        },
                                        contentDescription = mode.label,
                                        tint = if (isSelected) PrimaryAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = mode.label,
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isSelected) PrimaryAccent else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    // 3. Tile Spacing & Outer Margins Sliders
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Tile Spacing: ${tileSpacing.toInt()}dp", style = MaterialTheme.typography.bodySmall)
                    }
                    Slider(
                        value = tileSpacing,
                        onValueChange = { tileSpacing = it },
                        valueRange = 0f..32f,
                        steps = 7,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Outer Margin: ${outerMargin.toInt()}dp", style = MaterialTheme.typography.bodySmall)
                    }
                    Slider(
                        value = outerMargin,
                        onValueChange = { outerMargin = it },
                        valueRange = 0f..40f,
                        steps = 7,
                        modifier = Modifier.fillMaxWidth()
                    )

                    // 4. Background Color Palette
                    Text(
                        text = "Canvas Background",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        COLLAGE_BACKGROUNDS.forEach { bg ->
                            val isSelected = selectedBg == bg
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = bg.color,
                                border = BorderStroke(
                                    width = if (isSelected) 2.5.dp else 1.dp,
                                    color = if (isSelected) PrimaryAccent else Color.LightGray
                                ),
                                modifier = Modifier
                                    .size(width = 80.dp, height = 36.dp)
                                    .clickable { selectedBg = bg }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = bg.label,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (bg.color == Color.White || bg.color == Color(0xFFFFFBEB) || bg.color == Color(0xFFF1F5F9)) Color.DarkGray else Color.White
                                    )
                                }
                            }
                        }
                    }

                    // 5. Page Order Management
                    Text(
                        text = "Page Order",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        orderedPages.forEachIndexed { index, pageIdx ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.padding(vertical = 4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = "Page ${pageIdx + 1}",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    if (index > 0) {
                                        IconButton(
                                            onClick = {
                                                val item = orderedPages.removeAt(index)
                                                orderedPages.add(index - 1, item)
                                            },
                                            modifier = Modifier.size(24.dp)
                                        ) {
                                            Icon(Icons.Default.ArrowBack, contentDescription = "Move Left", modifier = Modifier.size(14.dp))
                                        }
                                    }
                                    if (index < orderedPages.size - 1) {
                                        IconButton(
                                            onClick = {
                                                val item = orderedPages.removeAt(index)
                                                orderedPages.add(index + 1, item)
                                            },
                                            modifier = Modifier.size(24.dp)
                                        ) {
                                            Icon(Icons.Default.ArrowDownward, contentDescription = "Move Right", modifier = Modifier.size(14.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Bottom Export Bar
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shadowElevation = 8.dp,
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { executeExport("SAVE") },
                            enabled = !isExporting && previewBitmap != null,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Save Image")
                        }

                        Button(
                            onClick = { executeExport("SHARE") },
                            enabled = !isExporting && previewBitmap != null,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryAccent),
                            modifier = Modifier.weight(1f)
                        ) {
                            if (isExporting) {
                                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Share Collage")
                            }
                        }
                    }
                }
            }
        }
    }
}
