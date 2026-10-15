package com.zenvora.app.presentation.pdfviewer

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.graphics.image.LosslessFactory
import com.zenvora.app.core.designsystem.theme.PrimaryAccent
import com.zenvora.app.core.util.PdfToolHelpers
import com.zenvora.app.data.local.pdf.PdfPageEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

enum class StampStyle(val label: String) {
    RECTANGLE("Box"),
    ROUNDED("Rounded"),
    OVAL("Oval")
}

data class StampColorChoice(val label: String, val color: Color, val argb: Int)

val STAMP_COLORS = listOf(
    StampColorChoice("Crimson Red", Color(0xFFDC2626), 0xFFDC2626.toInt()),
    StampColorChoice("Emerald Green", Color(0xFF16A34A), 0xFF16A34A.toInt()),
    StampColorChoice("Royal Blue", Color(0xFF2563EB), 0xFF2563EB.toInt()),
    StampColorChoice("Charcoal", Color(0xFF1F2937), 0xFF1F2937.toInt()),
    StampColorChoice("Deep Amber", Color(0xFFD97706), 0xFFD97706.toInt()),
    StampColorChoice("Purple", Color(0xFF9333EA), 0xFF9333EA.toInt())
)

val PREDEFINED_STAMPS = listOf(
    "APPROVED",
    "REJECTED",
    "PAID",
    "UNPAID",
    "CONFIDENTIAL",
    "TOP SECRET",
    "DRAFT",
    "COPY",
    "REVIEWED",
    "VOID",
    "RECEIVED"
)

/**
 * Advanced PDF Stamp Tool Dialog.
 * Supports official pre-configured stamps and custom texts, multiple stamp styles
 * (Box, Rounded, Oval), custom date integration, drag-to-position placement,
 * custom page scope ("1-3, 5"), and PDFBox lossless embedding.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfStampDialog(
    pdfFile: File,
    currentPageIndex: Int,
    pageCount: Int,
    pageEngine: PdfPageEngine,
    onDismissRequest: () -> Unit,
    onStampApplied: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var stampText by remember { mutableStateOf("APPROVED") }
    var stampStyle by remember { mutableStateOf(StampStyle.RECTANGLE) }
    var selectedColor by remember { mutableStateOf(STAMP_COLORS[0]) }
    var stampRotation by remember { mutableFloatStateOf(-12f) }
    var stampOpacity by remember { mutableFloatStateOf(0.85f) }
    var includeDate by remember { mutableStateOf(true) }

    // Normalized placement position on page
    var normX by remember { mutableFloatStateOf(0.35f) }
    var normY by remember { mutableFloatStateOf(0.20f) }
    var stampScale by remember { mutableFloatStateOf(0.40f) }

    var stampScope by remember { mutableStateOf(WatermarkScope.CURRENT) }
    var customRangeText by remember { mutableStateOf("${currentPageIndex + 1}") }

    var previewPageBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isLoadingPreview by remember { mutableStateOf(true) }
    var isApplying by remember { mutableStateOf(false) }

    val currentDateStr = remember {
        SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date())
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

    /**
     * Generates a high-quality ARGB_8888 bitmap of the rubber stamp.
     */
    fun createStampBitmap(width: Int = 480): Bitmap {
        val height = (width * 0.45f).toInt()
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = selectedColor.argb
            style = Paint.Style.STROKE
            strokeWidth = 10f
            alpha = (stampOpacity * 255).toInt()
        }

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = selectedColor.argb
            style = Paint.Style.FILL
            textAlign = Paint.Align.CENTER
            textSize = if (includeDate) width * 0.14f else width * 0.18f
            isFakeBoldText = true
            alpha = (stampOpacity * 255).toInt()
        }

        val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = selectedColor.argb
            style = Paint.Style.FILL
            textAlign = Paint.Align.CENTER
            textSize = width * 0.075f
            isFakeBoldText = true
            alpha = (stampOpacity * 255).toInt()
        }

        val margin = 12f
        val rect = RectF(margin, margin, width - margin, height - margin)

        when (stampStyle) {
            StampStyle.RECTANGLE -> {
                canvas.drawRect(rect, strokePaint)
                // Inner dashed or double line border
                val innerRect = RectF(margin + 6f, margin + 6f, width - margin - 6f, height - margin - 6f)
                val innerPaint = Paint(strokePaint).apply { strokeWidth = 3f }
                canvas.drawRect(innerRect, innerPaint)
            }
            StampStyle.ROUNDED -> {
                val rx = 24f
                canvas.drawRoundRect(rect, rx, rx, strokePaint)
                val innerRect = RectF(margin + 6f, margin + 6f, width - margin - 6f, height - margin - 6f)
                val innerPaint = Paint(strokePaint).apply { strokeWidth = 3f }
                canvas.drawRoundRect(innerRect, rx - 4f, rx - 4f, innerPaint)
            }
            StampStyle.OVAL -> {
                canvas.drawOval(rect, strokePaint)
                val innerRect = RectF(margin + 6f, margin + 6f, width - margin - 6f, height - margin - 6f)
                val innerPaint = Paint(strokePaint).apply { strokeWidth = 3f }
                canvas.drawOval(innerRect, innerPaint)
            }
        }

        val centerX = width / 2f
        val centerY = height / 2f

        if (includeDate) {
            canvas.drawText(stampText, centerX, centerY - (height * 0.05f), textPaint)
            canvas.drawText(currentDateStr, centerX, centerY + (height * 0.28f), datePaint)
        } else {
            canvas.drawText(stampText, centerX, centerY + (height * 0.12f), textPaint)
        }

        return bmp
    }

    fun applyStampToPdf() {
        scope.launch {
            isApplying = true
            val success = withContext(Dispatchers.IO) {
                runCatching {
                    val tempOut = File(context.cacheDir, "stamped_${System.currentTimeMillis()}.pdf")
                    val pdDoc = PDDocument.load(pdfFile)

                    try {
                        val totalPages = pdDoc.numberOfPages
                        val targetPages = when (stampScope) {
                            WatermarkScope.CURRENT -> listOf(currentPageIndex.coerceIn(0, totalPages - 1))
                            WatermarkScope.ALL -> (0 until totalPages).toList()
                            WatermarkScope.CUSTOM -> {
                                val parsed = PdfToolHelpers.parsePageRange(customRangeText, totalPages)
                                if (parsed.isEmpty()) listOf(currentPageIndex) else parsed
                            }
                        }

                        val stampBmp = createStampBitmap(width = 600)
                        // Rotate stamp bitmap if requested
                        val rotatedStampBmp = if (stampRotation != 0f) {
                            val m = android.graphics.Matrix().apply { postRotate(stampRotation) }
                            Bitmap.createBitmap(stampBmp, 0, 0, stampBmp.width, stampBmp.height, m, true)
                        } else {
                            stampBmp
                        }

                        val pdImage = LosslessFactory.createFromImage(pdDoc, rotatedStampBmp)

                        for (pageIdx in targetPages) {
                            if (pageIdx !in 0 until totalPages) continue
                            val page = pdDoc.getPage(pageIdx)
                            val mediaBox = page.mediaBox
                            val pageRot = page.rotation

                            val stampAspect = rotatedStampBmp.width.toFloat() / rotatedStampBmp.height.toFloat()
                            val pageAspect = mediaBox.width / mediaBox.height
                            val normH = (stampScale / stampAspect) * pageAspect

                            val placedRect = PdfToolHelpers.mapScreenToPdfCoordinates(
                                normX = normX,
                                normY = normY,
                                normWidth = stampScale,
                                normHeight = normH,
                                pageRotation = pageRot,
                                mediaBoxWidth = mediaBox.width,
                                mediaBoxHeight = mediaBox.height
                            )

                            val cs = PDPageContentStream(
                                pdDoc,
                                page,
                                PDPageContentStream.AppendMode.APPEND,
                                true,
                                true
                            )
                            cs.drawImage(pdImage, placedRect.x, placedRect.y, placedRect.width, placedRect.height)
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
                Toast.makeText(context, "Stamp applied successfully", Toast.LENGTH_SHORT).show()
                onStampApplied()
                onDismissRequest()
            } else {
                Toast.makeText(context, "Failed to apply stamp", Toast.LENGTH_SHORT).show()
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
                                text = "PDF Stamp",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Drag to position on page ${currentPageIndex + 1}",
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
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                )

                // Main Interactive Placement Area
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(280.dp)
                        .background(Color(0xFF0F172A))
                        .clipToBounds(),
                    contentAlignment = Alignment.Center
                ) {
                    val availableW = maxWidth.value
                    val availableH = maxHeight.value

                    if (isLoadingPreview) {
                        CircularProgressIndicator(color = PrimaryAccent)
                    } else if (previewPageBitmap != null) {
                        val bmp = previewPageBitmap!!
                        val pageAspect = bmp.width.toFloat() / bmp.height.toFloat()

                        val renderW: Float
                        val renderH: Float
                        if (availableW / availableH > pageAspect) {
                            renderH = availableH * 0.90f
                            renderW = renderH * pageAspect
                        } else {
                            renderW = availableW * 0.90f
                            renderH = renderW / pageAspect
                        }

                        Box(
                            modifier = Modifier
                                .size(renderW.dp, renderH.dp)
                                .background(Color.White)
                                .border(1.dp, Color.Gray.copy(alpha = 0.3f))
                        ) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Page Preview",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.FillBounds
                            )

                            // Movable Stamp Overlay
                            val stampAspect = 2.22f
                            val stampBoxW = renderW * stampScale
                            val stampBoxH = stampBoxW / stampAspect
                            val stampX = renderW * normX
                            val stampY = renderH * normY

                            Box(
                                modifier = Modifier
                                    .offset { IntOffset((stampX * density).roundToInt(), (stampY * density).roundToInt()) }
                                    .size(stampBoxW.dp, stampBoxH.dp)
                                    .graphicsLayer { rotationZ = stampRotation }
                                    .border(1.dp, PrimaryAccent.copy(alpha = 0.5f), RoundedCornerShape(4.dp))
                                    .pointerInput(Unit) {
                                        detectDragGestures { change, dragAmount ->
                                            change.consume()
                                            val dNormX = dragAmount.x / (renderW * density)
                                            val dNormY = dragAmount.y / (renderH * density)
                                            normX = (normX + dNormX).coerceIn(0.01f, 1f - stampScale)
                                            normY = (normY + dNormY).coerceIn(0.01f, 0.95f)
                                        }
                                    }
                            ) {
                                val generatedStamp = remember(stampText, stampStyle, selectedColor, stampOpacity, includeDate) {
                                    createStampBitmap(width = 320)
                                }
                                Image(
                                    bitmap = generatedStamp.asImageBitmap(),
                                    contentDescription = "Stamp",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Fit
                                )
                            }
                        }
                    }
                }

                // Controls Section
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // 1. Predefined Stamps Chips
                    Text("Select Stamp Text", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PREDEFINED_STAMPS.forEach { preset ->
                            val isSelected = stampText == preset
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isSelected) PrimaryAccent.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, if (isSelected) PrimaryAccent else Color.Transparent),
                                modifier = Modifier.clickable { stampText = preset }
                            ) {
                                Text(
                                    text = preset,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isSelected) PrimaryAccent else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = stampText,
                        onValueChange = { stampText = it.uppercase() },
                        label = { Text("Custom Stamp Text") },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    // 2. Stamp Styles
                    Text("Stamp Shape", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StampStyle.values().forEach { style ->
                            FilterChip(
                                selected = stampStyle == style,
                                onClick = { stampStyle = style },
                                label = { Text(style.label, fontSize = 12.sp) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // 3. Stamp Color
                    Text("Stamp Ink Color", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        STAMP_COLORS.forEach { col ->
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

                    // 4. Sliders (Size, Rotation, Include Date)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Stamp Size: ${(stampScale * 100).toInt()}%", fontSize = 12.sp)
                    }
                    Slider(
                        value = stampScale,
                        onValueChange = { stampScale = it },
                        valueRange = 0.20f..0.75f,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Rotation Angle: ${stampRotation.toInt()}°", fontSize = 12.sp)
                    }
                    Slider(
                        value = stampRotation,
                        onValueChange = { stampRotation = it },
                        valueRange = -45f..45f,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = includeDate,
                            onCheckedChange = { includeDate = it }
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Include current date ($currentDateStr)", fontSize = 13.sp)
                    }

                    // 5. Page Scope
                    Text("Apply Stamp To", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        WatermarkScope.values().forEach { scopeMode ->
                            FilterChip(
                                selected = stampScope == scopeMode,
                                onClick = { stampScope = scopeMode },
                                label = { Text(scopeMode.label, fontSize = 12.sp) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    if (stampScope == WatermarkScope.CUSTOM) {
                        OutlinedTextField(
                            value = customRangeText,
                            onValueChange = { customRangeText = it },
                            label = { Text("Page Range (e.g. 1-3, 5)") },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // Bottom Action Bar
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
                            onClick = { applyStampToPdf() },
                            enabled = !isApplying && stampText.isNotBlank(),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryAccent),
                            modifier = Modifier.weight(1f)
                        ) {
                            if (isApplying) {
                                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Apply Stamp")
                            }
                        }
                    }
                }
            }
        }
    }
}
