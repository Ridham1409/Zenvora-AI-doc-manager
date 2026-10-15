package com.zenvora.app.presentation.pdfviewer

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import com.tom_roush.pdfbox.pdmodel.graphics.image.LosslessFactory
import com.tom_roush.pdfbox.pdmodel.graphics.state.PDExtendedGraphicsState
import com.tom_roush.pdfbox.util.Matrix
import com.zenvora.app.core.designsystem.theme.PrimaryAccent
import com.zenvora.app.core.util.PdfToolHelpers
import com.zenvora.app.data.local.pdf.PdfPageEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

enum class WatermarkType {
    TEXT,
    IMAGE
}

enum class WatermarkScope(val label: String) {
    CURRENT("Current Page"),
    ALL("All Pages"),
    CUSTOM("Custom Range")
}

data class WatermarkColorOption(val label: String, val color: Color, val r: Float, val g: Float, val b: Float)

val WATERMARK_COLORS = listOf(
    WatermarkColorOption("Red", Color(0xFFDC2626), 0.86f, 0.15f, 0.15f),
    WatermarkColorOption("Blue", Color(0xFF2563EB), 0.14f, 0.39f, 0.92f),
    WatermarkColorOption("Gray", Color(0xFF6B7280), 0.42f, 0.45f, 0.50f),
    WatermarkColorOption("Black", Color(0xFF111827), 0.07f, 0.09f, 0.15f),
    WatermarkColorOption("Green", Color(0xFF16A34A), 0.09f, 0.64f, 0.29f),
    WatermarkColorOption("Amber", Color(0xFFD97706), 0.85f, 0.47f, 0.02f)
)

val WATERMARK_PRESETS = listOf("CONFIDENTIAL", "DRAFT", "COPY", "DO NOT COPY", "ORIGINAL", "URGENT")

/**
 * Advanced PDF Watermark Tool Dialog.
 * Supports Text and Image watermarks, customizable opacity, rotation, colors, font sizing,
 * page-range scoping ("1-3, 5, 8-10"), live preview, and vector/raster PDFBox embedding.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfWatermarkDialog(
    pdfFile: File,
    currentPageIndex: Int,
    pageCount: Int,
    pageEngine: PdfPageEngine,
    onDismissRequest: () -> Unit,
    onWatermarkApplied: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var watermarkType by remember { mutableStateOf(WatermarkType.TEXT) }
    var watermarkScope by remember { mutableStateOf(WatermarkScope.CURRENT) }
    var customRangeText by remember { mutableStateOf("${currentPageIndex + 1}") }

    // Text Watermark Settings
    var watermarkText by remember { mutableStateOf("CONFIDENTIAL") }
    var fontSize by remember { mutableFloatStateOf(44f) }
    var textOpacity by remember { mutableFloatStateOf(0.35f) }
    var rotationAngle by remember { mutableFloatStateOf(-45f) }
    var selectedColor by remember { mutableStateOf(WATERMARK_COLORS[0]) }
    var isTiled by remember { mutableStateOf(false) }

    // Image Watermark Settings
    var watermarkImageUri by remember { mutableStateOf<Uri?>(null) }
    var imageBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var imageOpacity by remember { mutableFloatStateOf(0.40f) }
    var imageScale by remember { mutableFloatStateOf(0.50f) }

    var previewPageBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isLoadingPreview by remember { mutableStateOf(true) }
    var isApplying by remember { mutableStateOf(false) }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            watermarkImageUri = uri
            try {
                val bmp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val src = ImageDecoder.createSource(context.contentResolver, uri)
                    ImageDecoder.decodeBitmap(src) { decoder, _, _ ->
                        decoder.isMutableRequired = true
                    }
                } else {
                    @Suppress("DEPRECATION")
                    MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                }
                imageBitmap = bmp
            } catch (_: Exception) {}
        }
    }

    // Load preview of current page
    LaunchedEffect(currentPageIndex) {
        isLoadingPreview = true
        withContext(Dispatchers.IO) {
            val bmp = pageEngine.renderPageBitmap(pdfFile, currentPageIndex, targetWidth = 720)
            previewPageBitmap = bmp
            isLoadingPreview = false
        }
    }

    fun applyWatermarkToPdf() {
        scope.launch {
            isApplying = true
            val success = withContext(Dispatchers.IO) {
                runCatching {
                    val tempOut = File(context.cacheDir, "watermarked_${System.currentTimeMillis()}.pdf")
                    val pdDoc = PDDocument.load(pdfFile)

                    try {
                        val totalPages = pdDoc.numberOfPages
                        val targetPages = when (watermarkScope) {
                            WatermarkScope.CURRENT -> listOf(currentPageIndex.coerceIn(0, totalPages - 1))
                            WatermarkScope.ALL -> (0 until totalPages).toList()
                            WatermarkScope.CUSTOM -> {
                                val parsed = PdfToolHelpers.parsePageRange(customRangeText, totalPages)
                                if (parsed.isEmpty()) listOf(currentPageIndex) else parsed
                            }
                        }

                        for (pageIdx in targetPages) {
                            if (pageIdx !in 0 until totalPages) continue
                            val page = pdDoc.getPage(pageIdx)
                            val mediaBox = page.mediaBox
                            val pageW = mediaBox.width
                            val pageH = mediaBox.height

                            val cs = PDPageContentStream(
                                pdDoc,
                                page,
                                PDPageContentStream.AppendMode.APPEND,
                                true,
                                true
                            )

                            // Set transparency via PDExtendedGraphicsState
                            val extGState = PDExtendedGraphicsState().apply {
                                nonStrokingAlphaConstant = if (watermarkType == WatermarkType.TEXT) textOpacity else imageOpacity
                            }
                            cs.setGraphicsStateParameters(extGState)

                            if (watermarkType == WatermarkType.TEXT) {
                                cs.setNonStrokingColor(selectedColor.r, selectedColor.g, selectedColor.b)
                                val font = PDType1Font.HELVETICA_BOLD
                                val textLen = font.getStringWidth(watermarkText) / 1000f * fontSize

                                if (isTiled) {
                                    // Draw repeated diagonal pattern across 3x3 grid
                                    val stepX = pageW / 3f
                                    val stepY = pageH / 3f
                                    for (col in 0..2) {
                                        for (row in 0..2) {
                                            val cx = (col + 0.5f) * stepX
                                            val cy = (row + 0.5f) * stepY
                                            cs.saveGraphicsState()
                                            cs.transform(Matrix.getRotateInstance(Math.toRadians(rotationAngle.toDouble()), cx, cy))
                                            cs.beginText()
                                            cs.setFont(font, fontSize * 0.7f)
                                            cs.newLineAtOffset(cx - (textLen * 0.35f), cy)
                                            cs.showText(watermarkText)
                                            cs.endText()
                                            cs.restoreGraphicsState()
                                        }
                                    }
                                } else {
                                    // Single centered watermark with diagonal tilt
                                    val cx = pageW / 2f
                                    val cy = pageH / 2f
                                    cs.saveGraphicsState()
                                    cs.transform(Matrix.getRotateInstance(Math.toRadians(rotationAngle.toDouble()), cx, cy))
                                    cs.beginText()
                                    cs.setFont(font, fontSize)
                                    cs.newLineAtOffset(cx - (textLen / 2f), cy - (fontSize / 3f))
                                    cs.showText(watermarkText)
                                    cs.endText()
                                    cs.restoreGraphicsState()
                                }
                            } else {
                                // Image watermark
                                val bmp = imageBitmap
                                if (bmp != null) {
                                    val pdImage = LosslessFactory.createFromImage(pdDoc, bmp)
                                    val imgW = (pageW * imageScale).coerceIn(100f, pageW)
                                    val imgH = imgW * (bmp.height.toFloat() / bmp.width.toFloat())
                                    val cx = pageW / 2f
                                    val cy = pageH / 2f

                                    cs.saveGraphicsState()
                                    cs.transform(Matrix.getRotateInstance(Math.toRadians(rotationAngle.toDouble()), cx, cy))
                                    cs.drawImage(pdImage, cx - (imgW / 2f), cy - (imgH / 2f), imgW, imgH)
                                    cs.restoreGraphicsState()
                                }
                            }

                            cs.close()
                        }

                        pdDoc.save(tempOut)
                    } finally {
                        pdDoc.close()
                    }

                    if (tempOut.exists() && tempOut.length() > 32L) {
                        tempOut.copyTo(pdfFile, overwrite = true)
                        tempOut.delete()
                        pageEngine.evictCache()
                        true
                    } else {
                        false
                    }
                }.getOrDefault(false)
            }

            isApplying = false
            if (success) {
                Toast.makeText(context, "Watermark applied to document", Toast.LENGTH_SHORT).show()
                onWatermarkApplied()
                onDismissRequest()
            } else {
                Toast.makeText(context, "Failed to apply watermark", Toast.LENGTH_SHORT).show()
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
                                text = "PDF Watermark",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Page ${currentPageIndex + 1} of $pageCount",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onDismissRequest) {
                            Icon(Icons.Default.Close, contentDescription = "Cancel")
                        }
                    },
                    actions = {
                        // Text vs Image Watermark Mode Switcher
                        Row(modifier = Modifier.padding(end = 8.dp)) {
                            FilterChip(
                                selected = watermarkType == WatermarkType.TEXT,
                                onClick = { watermarkType = WatermarkType.TEXT },
                                leadingIcon = { Icon(Icons.Default.TextFields, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                label = { Text("Text", fontSize = 11.sp) },
                                modifier = Modifier.height(30.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            FilterChip(
                                selected = watermarkType == WatermarkType.IMAGE,
                                onClick = { watermarkType = WatermarkType.IMAGE },
                                leadingIcon = { Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                label = { Text("Image", fontSize = 11.sp) },
                                modifier = Modifier.height(30.dp)
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                )

                // Scrollable Body
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // 1. Watermark Live Preview Box
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(260.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF0F172A))
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isLoadingPreview) {
                            CircularProgressIndicator(color = PrimaryAccent, modifier = Modifier.size(32.dp))
                        } else if (previewPageBitmap != null) {
                            Box(
                                modifier = Modifier
                                    .padding(8.dp)
                                    .fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    bitmap = previewPageBitmap!!.asImageBitmap(),
                                    contentDescription = "Page Preview",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Fit
                                )

                                // Watermark visual simulation overlay
                                if (watermarkType == WatermarkType.TEXT && watermarkText.isNotBlank()) {
                                    if (isTiled) {
                                        Column(
                                            modifier = Modifier.fillMaxSize(),
                                            verticalArrangement = Arrangement.SpaceEvenly,
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            repeat(3) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceEvenly
                                                ) {
                                                    repeat(3) {
                                                        Text(
                                                            text = watermarkText,
                                                            fontSize = 11.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = selectedColor.color.copy(alpha = textOpacity),
                                                            modifier = Modifier.rotate(rotationAngle)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    } else {
                                        Text(
                                            text = watermarkText,
                                            fontSize = (fontSize * 0.45f).sp,
                                            fontWeight = FontWeight.Bold,
                                            color = selectedColor.color.copy(alpha = textOpacity),
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier
                                                .rotate(rotationAngle)
                                                .padding(horizontal = 24.dp)
                                        )
                                    }
                                } else if (watermarkType == WatermarkType.IMAGE && imageBitmap != null) {
                                    Image(
                                        bitmap = imageBitmap!!.asImageBitmap(),
                                        contentDescription = "Image Watermark",
                                        modifier = Modifier
                                            .size((160 * imageScale).dp)
                                            .rotate(rotationAngle),
                                        alpha = imageOpacity,
                                        contentScale = ContentScale.Fit
                                    )
                                }
                            }
                        }
                    }

                    // 2. Page Scope Selector
                    Text(
                        text = "Apply Watermark To",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        WatermarkScope.values().forEach { scopeMode ->
                            val isSelected = watermarkScope == scopeMode
                            FilterChip(
                                selected = isSelected,
                                onClick = { watermarkScope = scopeMode },
                                label = { Text(scopeMode.label, fontSize = 12.sp) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    if (watermarkScope == WatermarkScope.CUSTOM) {
                        OutlinedTextField(
                            value = customRangeText,
                            onValueChange = { customRangeText = it },
                            label = { Text("Page Range (e.g. 1-3, 5, 8-10)") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // 3. Settings based on Type
                    if (watermarkType == WatermarkType.TEXT) {
                        OutlinedTextField(
                            value = watermarkText,
                            onValueChange = { watermarkText = it },
                            label = { Text("Watermark Text") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Presets Row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            WATERMARK_PRESETS.forEach { preset ->
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (watermarkText == preset) PrimaryAccent.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(1.dp, if (watermarkText == preset) PrimaryAccent else Color.Transparent),
                                    modifier = Modifier.clickable { watermarkText = preset }
                                ) {
                                    Text(
                                        text = preset,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (watermarkText == preset) PrimaryAccent else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        // Colors Palette
                        Text("Color & Opacity", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            WATERMARK_COLORS.forEach { col ->
                                val isSelected = selectedColor == col
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = col.color,
                                    border = BorderStroke(2.dp, if (isSelected) Color.White else Color.Transparent),
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clickable { selectedColor = col }
                                ) {}
                            }
                        }

                        Text("Opacity: ${(textOpacity * 100).toInt()}%", fontSize = 12.sp)
                        Slider(
                            value = textOpacity,
                            onValueChange = { textOpacity = it },
                            valueRange = 0.10f..0.90f,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Text("Rotation Angle: ${rotationAngle.toInt()}°", fontSize = 12.sp)
                        Slider(
                            value = rotationAngle,
                            onValueChange = { rotationAngle = it },
                            valueRange = -90f..90f,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Repeat / Tile across page", fontSize = 13.sp)
                            FilterChip(
                                selected = isTiled,
                                onClick = { isTiled = !isTiled },
                                label = { Text(if (isTiled) "Tiled (3x3)" else "Single", fontSize = 11.sp) }
                            )
                        }
                    } else {
                        // Image Watermark Settings
                        Button(
                            onClick = { imagePickerLauncher.launch("image/*") },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Image, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (imageBitmap != null) "Change Image" else "Select Image from Device")
                        }

                        Text("Image Opacity: ${(imageOpacity * 100).toInt()}%", fontSize = 12.sp)
                        Slider(
                            value = imageOpacity,
                            onValueChange = { imageOpacity = it },
                            valueRange = 0.10f..0.90f,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Text("Image Size: ${(imageScale * 100).toInt()}%", fontSize = 12.sp)
                        Slider(
                            value = imageScale,
                            onValueChange = { imageScale = it },
                            valueRange = 0.20f..1.00f,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Text("Rotation Angle: ${rotationAngle.toInt()}°", fontSize = 12.sp)
                        Slider(
                            value = rotationAngle,
                            onValueChange = { rotationAngle = it },
                            valueRange = -90f..90f,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // Bottom Actions
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shadowElevation = 8.dp,
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = onDismissRequest,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Cancel")
                        }

                        Button(
                            onClick = { applyWatermarkToPdf() },
                            enabled = !isApplying && (watermarkType == WatermarkType.TEXT || imageBitmap != null),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryAccent),
                            modifier = Modifier.weight(1f)
                        ) {
                            if (isApplying) {
                                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Apply Watermark")
                            }
                        }
                    }
                }
            }
        }
    }
}
