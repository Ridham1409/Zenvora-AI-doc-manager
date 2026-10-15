package com.zenvora.app.presentation.pdfviewer

import android.content.Context
import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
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
import kotlin.math.roundToInt

/**
 * Reusable Signature Placement Editor dialog for placing, dragging, resizing,
 * and rotating a signature on PDF pages before burning into the document.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfSignaturePlacementDialog(
    pdfFile: File,
    targetPageIndices: List<Int>,
    initialSignatureBitmap: Bitmap,
    pageEngine: PdfPageEngine,
    onDismissRequest: () -> Unit,
    onSignatureApplied: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var activePageListIndex by remember { mutableIntStateOf(0) }
    val currentPageIndex = targetPageIndices.getOrElse(activePageListIndex) { 0 }

    var signatureBitmap by remember { mutableStateOf(initialSignatureBitmap) }
    var pageBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isLoadingPage by remember { mutableStateOf(true) }
    var isApplying by remember { mutableStateOf(false) }

    // Normalized signature position relative to page: [0.0f..1.0f]
    var normX by remember { mutableFloatStateOf(0.55f) }
    var normY by remember { mutableFloatStateOf(0.70f) }
    var normWidth by remember { mutableFloatStateOf(0.32f) }
    var signatureRotation by remember { mutableFloatStateOf(0f) }

    val signatureAspect = if (signatureBitmap.height > 0) {
        signatureBitmap.width.toFloat() / signatureBitmap.height.toFloat()
    } else 2.0f

    // Pinch-to-zoom on the PDF page view
    var pageZoomScale by remember { mutableFloatStateOf(1.0f) }
    var pagePanOffset by remember { mutableStateOf(Offset.Zero) }

    var applyToAllPages by remember { mutableStateOf(targetPageIndices.size > 1) }

    // Load page bitmap whenever active page changes
    LaunchedEffect(currentPageIndex) {
        isLoadingPage = true
        withContext(Dispatchers.IO) {
            val bmp = pageEngine.renderPageBitmap(pdfFile, currentPageIndex, targetWidth = 1080)
            pageBitmap = bmp
            isLoadingPage = false
        }
    }

    fun applySignatureToPdf() {
        scope.launch {
            isApplying = true
            val success = withContext(Dispatchers.IO) {
                runCatching {
                    val tempOut = File(context.cacheDir, "signed_${System.currentTimeMillis()}.pdf")
                    val pdDoc = PDDocument.load(pdfFile)
                    try {
                        val pagesToSign = if (applyToAllPages) targetPageIndices else listOf(currentPageIndex)
                        val totalPages = pdDoc.numberOfPages

                        for (pageIdx in pagesToSign) {
                            if (pageIdx !in 0 until totalPages) continue
                            val page = pdDoc.getPage(pageIdx)
                            val mediaBox = page.mediaBox
                            val pageRot = page.rotation

                            // Map screen coordinate rectangle to PDF coordinates with inverted Y and rotation
                            val pageAspect = if (pageBitmap != null && pageBitmap!!.height > 0) {
                                pageBitmap!!.width.toFloat() / pageBitmap!!.height.toFloat()
                            } else (mediaBox.width / mediaBox.height)

                            val normH = (normWidth / signatureAspect) * pageAspect

                            val placedRect = PdfToolHelpers.mapScreenToPdfCoordinates(
                                normX = normX,
                                normY = normY,
                                normWidth = normWidth,
                                normHeight = normH,
                                pageRotation = pageRot,
                                mediaBoxWidth = mediaBox.width,
                                mediaBoxHeight = mediaBox.height
                            )

                            // Rotate bitmap if signatureRotation is non-zero
                            val finalSigBmp = if (signatureRotation != 0f) {
                                val m = android.graphics.Matrix().apply { postRotate(signatureRotation) }
                                Bitmap.createBitmap(signatureBitmap, 0, 0, signatureBitmap.width, signatureBitmap.height, m, true)
                            } else {
                                signatureBitmap
                            }

                            val pdImage = LosslessFactory.createFromImage(pdDoc, finalSigBmp)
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

                    // Validate generated file before replacing original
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
                Toast.makeText(context, "Signature applied successfully", Toast.LENGTH_SHORT).show()
                onSignatureApplied()
                onDismissRequest()
            } else {
                Toast.makeText(context, "Failed to apply signature to PDF", Toast.LENGTH_SHORT).show()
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
                                text = "Place Signature",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Drag and resize on page ${currentPageIndex + 1}",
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
                        if (targetPageIndices.size > 1) {
                            IconButton(
                                onClick = {
                                    if (activePageListIndex > 0) activePageListIndex--
                                },
                                enabled = activePageListIndex > 0
                            ) {
                                Icon(Icons.Default.ChevronLeft, contentDescription = "Previous Page")
                            }
                            Text(
                                text = "${activePageListIndex + 1}/${targetPageIndices.size}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                            IconButton(
                                onClick = {
                                    if (activePageListIndex < targetPageIndices.size - 1) activePageListIndex++
                                },
                                enabled = activePageListIndex < targetPageIndices.size - 1
                            ) {
                                Icon(Icons.Default.ChevronRight, contentDescription = "Next Page")
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                )

                // Interactive Placement Canvas Area
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(Color(0xFF0F172A))
                        .clipToBounds()
                        .pointerInput(Unit) {
                            // Pinch-to-zoom and pan outside of signature handle
                            detectTransformGestures { _, pan, zoom, _ ->
                                pageZoomScale = (pageZoomScale * zoom).coerceIn(1.0f, 3.5f)
                                pagePanOffset = Offset(
                                    x = pagePanOffset.x + pan.x,
                                    y = pagePanOffset.y + pan.y
                                )
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    val availableW = maxWidth.value
                    val availableH = maxHeight.value

                    if (isLoadingPage) {
                        CircularProgressIndicator(color = PrimaryAccent)
                    } else if (pageBitmap != null) {
                        val bmp = pageBitmap!!
                        val pageAspect = bmp.width.toFloat() / bmp.height.toFloat()

                        // Fit page inside available area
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
                                .graphicsLayer(
                                    scaleX = pageZoomScale,
                                    scaleY = pageZoomScale,
                                    translationX = pagePanOffset.x,
                                    translationY = pagePanOffset.y
                                )
                                .background(Color.White)
                                .border(1.dp, Color.Gray.copy(alpha = 0.3f))
                        ) {
                            // 1. Base PDF Page Rendering
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Page ${currentPageIndex + 1}",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.FillBounds
                            )

                            // 2. Movable & Resizable Signature Overlay
                            val sigBoxW = renderW * normWidth
                            val sigBoxH = (sigBoxW / signatureAspect)
                            val sigX = renderW * normX
                            val sigY = renderH * normY

                            Box(
                                modifier = Modifier
                                    .offset { IntOffset((sigX * density).roundToInt(), (sigY * density).roundToInt()) }
                                    .size(sigBoxW.dp, sigBoxH.dp)
                                    .border(1.5.dp, PrimaryAccent, RoundedCornerShape(4.dp))
                                    .graphicsLayer { rotationZ = signatureRotation }
                                    .pointerInput(Unit) {
                                        detectDragGestures { change, dragAmount ->
                                            change.consume()
                                            val dNormX = dragAmount.x / (renderW * density)
                                            val dNormY = dragAmount.y / (renderH * density)
                                            normX = (normX + dNormX).coerceIn(0.01f, 1f - normWidth)
                                            normY = (normY + dNormY).coerceIn(0.01f, 0.95f)
                                        }
                                    }
                            ) {
                                // Signature Image
                                Image(
                                    bitmap = signatureBitmap.asImageBitmap(),
                                    contentDescription = "Signature",
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(4.dp),
                                    contentScale = ContentScale.Fit
                                )

                                // Bottom-Right Corner Resize Handle
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .align(Alignment.BottomEnd)
                                        .offset(x = 10.dp, y = 10.dp)
                                        .clip(CircleShape)
                                        .background(PrimaryAccent)
                                        .border(2.dp, Color.White, CircleShape)
                                        .pointerInput(Unit) {
                                            detectDragGestures { change, dragAmount ->
                                                change.consume()
                                                val deltaNormW = dragAmount.x / (renderW * density)
                                                normWidth = (normWidth + deltaNormW).coerceIn(0.12f, 0.85f)
                                            }
                                        }
                                )
                            }
                        }
                    }
                }

                // Controls & Rotation Bar
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shadowElevation = 8.dp,
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        // Rotation Control Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.RotateRight, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Rotation: ${signatureRotation.toInt()}°", fontSize = 12.sp)
                            }
                            TextButton(
                                onClick = {
                                    signatureRotation = 0f
                                    pageZoomScale = 1.0f
                                    pagePanOffset = Offset.Zero
                                },
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Text("Reset View", fontSize = 12.sp)
                            }
                        }
                        Slider(
                            value = signatureRotation,
                            onValueChange = { signatureRotation = it },
                            valueRange = -90f..90f,
                            steps = 35,
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Multi-Page Checkbox (if > 1 page selected)
                        if (targetPageIndices.size > 1) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = applyToAllPages,
                                    onCheckedChange = { applyToAllPages = it }
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Apply signature to all ${targetPageIndices.size} selected pages",
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        // Bottom Action Buttons
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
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
                                onClick = { applySignatureToPdf() },
                                enabled = !isApplying && !isLoadingPage,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryAccent),
                                modifier = Modifier.weight(1f)
                            ) {
                                if (isApplying) {
                                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Apply & Save")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
