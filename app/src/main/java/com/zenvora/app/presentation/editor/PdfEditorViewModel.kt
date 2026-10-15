package com.zenvora.app.presentation.editor

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.net.Uri
import androidx.compose.ui.geometry.Offset
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zenvora.app.core.util.DispatcherProvider
import com.zenvora.app.core.util.DocumentScanProcessor
import com.zenvora.app.core.util.ScanCropPreset
import com.zenvora.app.core.util.ScanFilterMode
import com.zenvora.app.data.local.db.dao.DocumentDao
import com.zenvora.app.data.local.db.entity.DocumentEntity
import com.zenvora.app.data.local.pdf.PdfPageEngine
import com.zenvora.app.data.local.pdf.PdfPageInfo
import com.zenvora.app.data.local.storage.DocumentFileResolution
import com.zenvora.app.data.local.storage.DocumentImporter
import com.zenvora.app.data.local.storage.DocumentStorageManager
import com.zenvora.app.data.local.storage.ImportResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject

data class PdfEditorUiState(
    val document: DocumentEntity? = null,
    val pages: List<EditablePage> = emptyList(),
    val activePageIndex: Int = 0,
    val activeTool: EditorTool = EditorTool.BROWSE,
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val saveProgressMessage: String? = null,
    val operationSuccessMessage: String? = null,
    val errorMessage: String? = null,
    val showSaveDialog: Boolean = false,
    val showSplitDialog: Boolean = false,
    val showSignatureCaptureDialog: Boolean = false,
    val showStampPickerDialog: Boolean = false,
    val showTextAnnotationDialog: Boolean = false,
    val activePenColor: Long = 0xFF000000, // Black
    val activePenStrokeWidth: Float = 4f
)

@HiltViewModel
class PdfEditorViewModel @Inject constructor(
    private val documentDao: DocumentDao,
    private val storageManager: DocumentStorageManager,
    private val pdfPageEngine: PdfPageEngine,
    private val documentImporter: DocumentImporter,
    private val dispatchers: DispatcherProvider,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val documentId: String = Uri.decode(checkNotNull(savedStateHandle["documentId"]))

    private val _uiState = MutableStateFlow(PdfEditorUiState())
    val uiState: StateFlow<PdfEditorUiState> = _uiState.asStateFlow()

    private var sourceFile: File? = null

    init {
        loadDocument()
    }

    private fun loadDocument() {
        viewModelScope.launch(dispatchers.io) {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            try {
                var doc = documentDao.getDocumentById(documentId) ?: documentDao.getDocumentByUri(documentId)
                if (doc == null && File(documentId).exists()) {
                    val f = File(documentId)
                    doc = DocumentEntity(
                        id = documentId,
                        uriString = documentId,
                        displayName = f.name,
                        originalName = f.name,
                        mimeType = "application/pdf",
                        sizeBytes = f.length(),
                        categoryId = "other",
                        createdAt = System.currentTimeMillis(),
                        modifiedAt = System.currentTimeMillis()
                    )
                }

                if (doc == null) {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        errorMessage = "Document not found in library"
                    )
                    return@launch
                }

                val resolution = storageManager.resolveDocumentFile(doc)
                val file = when (resolution) {
                    is DocumentFileResolution.Success -> resolution.file
                    is DocumentFileResolution.PermissionRevoked -> {
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            errorMessage = resolution.message
                        )
                        return@launch
                    }
                    is DocumentFileResolution.FileNotFound -> {
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            errorMessage = resolution.message
                        )
                        return@launch
                    }
                    is DocumentFileResolution.NeedsRelink -> {
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            errorMessage = resolution.message
                        )
                        return@launch
                    }
                    is DocumentFileResolution.Error -> {
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            errorMessage = resolution.message
                        )
                        return@launch
                    }
                }

                sourceFile = file

                // Inspect PDF structure
                val overviewResult = pdfPageEngine.loadDocumentOverview(file)
                if (overviewResult.isFailure) {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        errorMessage = "Cannot inspect PDF: ${overviewResult.exceptionOrNull()?.localizedMessage}"
                    )
                    return@launch
                }

                val overview = overviewResult.getOrThrow()
                val editablePages = overview.pages.map { pageInfo: PdfPageInfo ->
                    EditablePage(
                        originalPageIndex = pageInfo.index,
                        pageNumber = pageInfo.pageNumber
                    )
                }

                _uiState.value = _uiState.value.copy(
                    document = doc,
                    pages = editablePages,
                    activePageIndex = 0,
                    isLoading = false
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = "Error loading document: ${e.message}"
                )
            }
        }
    }

    suspend fun getPagePreviewBitmap(pageIndex: Int, targetWidth: Int = 1080): Bitmap? {
        val file = sourceFile ?: return null
        val pages = _uiState.value.pages
        if (pageIndex !in pages.indices) return null
        val page = pages[pageIndex]

        // Return edited bitmap if cropped/filtered
        if (page.editedBitmap != null) {
            return page.editedBitmap
        }

        return pdfPageEngine.renderPageBitmap(file, page.originalPageIndex, targetWidth)
    }

    suspend fun getThumbnailBitmap(pageIndex: Int): Bitmap? {
        return getPagePreviewBitmap(pageIndex, targetWidth = 180)
    }

    fun selectPage(index: Int) {
        if (index in _uiState.value.pages.indices) {
            _uiState.value = _uiState.value.copy(activePageIndex = index)
        }
    }

    fun selectTool(tool: EditorTool) {
        _uiState.value = _uiState.value.copy(activeTool = tool)
    }

    fun setPenColor(color: Long) {
        _uiState.value = _uiState.value.copy(activePenColor = color)
    }

    fun setPenStrokeWidth(width: Float) {
        _uiState.value = _uiState.value.copy(activePenStrokeWidth = width)
    }

    // --- Page Manipulations ---

    fun rotateActivePage() {
        val idx = _uiState.value.activePageIndex
        val pages = _uiState.value.pages.toMutableList()
        if (idx in pages.indices) {
            pages[idx].rotation = (pages[idx].rotation + 90) % 360
            _uiState.value = _uiState.value.copy(pages = pages)
        }
    }

    fun applyCrop(pageIndex: Int, croppedBitmap: Bitmap) {
        val pages = _uiState.value.pages.toMutableList()
        if (pageIndex in pages.indices) {
            pages[pageIndex].editedBitmap = croppedBitmap
            pages[pageIndex].cropPreset = ScanCropPreset.FREE_CROP
            _uiState.value = _uiState.value.copy(pages = pages)
        }
    }

    fun applyFilter(pageIndex: Int, filter: ScanFilterMode) {
        val pages = _uiState.value.pages.toMutableList()
        if (pageIndex in pages.indices) {
            pages[pageIndex].filter = filter
            _uiState.value = _uiState.value.copy(pages = pages)
        }
    }

    fun addDrawingStroke(pageIndex: Int, stroke: DrawingStroke) {
        val pages = _uiState.value.pages.toMutableList()
        if (pageIndex in pages.indices) {
            pages[pageIndex].strokes.add(stroke)
            _uiState.value = _uiState.value.copy(pages = pages)
        }
    }

    fun undoDrawingStroke(pageIndex: Int) {
        val pages = _uiState.value.pages.toMutableList()
        if (pageIndex in pages.indices && pages[pageIndex].strokes.isNotEmpty()) {
            pages[pageIndex].strokes.removeAt(pages[pageIndex].strokes.lastIndex)
            _uiState.value = _uiState.value.copy(pages = pages)
        }
    }

    fun clearDrawingStrokes(pageIndex: Int) {
        val pages = _uiState.value.pages.toMutableList()
        if (pageIndex in pages.indices) {
            pages[pageIndex].strokes.clear()
            _uiState.value = _uiState.value.copy(pages = pages)
        }
    }

    fun addTextAnnotation(pageIndex: Int, text: String, color: Long, fontSize: Float, position: Offset = Offset(0.5f, 0.5f)) {
        val pages = _uiState.value.pages.toMutableList()
        if (pageIndex in pages.indices && text.isNotBlank()) {
            pages[pageIndex].textAnnotations.add(
                TextAnnotation(text = text, position = position, color = color, fontSize = fontSize)
            )
            _uiState.value = _uiState.value.copy(pages = pages, showTextAnnotationDialog = false)
        }
    }

    fun removeTextAnnotation(pageIndex: Int, id: String) {
        val pages = _uiState.value.pages.toMutableList()
        if (pageIndex in pages.indices) {
            pages[pageIndex].textAnnotations.removeAll { it.id == id }
            _uiState.value = _uiState.value.copy(pages = pages)
        }
    }

    fun setSignature(pageIndex: Int, bitmap: Bitmap, position: Offset = Offset(0.5f, 0.75f), scale: Float = 1.0f) {
        val pages = _uiState.value.pages.toMutableList()
        if (pageIndex in pages.indices) {
            pages[pageIndex].signature = SignatureOverlay(bitmap = bitmap, position = position, scale = scale)
            _uiState.value = _uiState.value.copy(pages = pages, showSignatureCaptureDialog = false)
        }
    }

    fun clearSignature(pageIndex: Int) {
        val pages = _uiState.value.pages.toMutableList()
        if (pageIndex in pages.indices) {
            pages[pageIndex].signature = null
            _uiState.value = _uiState.value.copy(pages = pages)
        }
    }

    fun setStamp(pageIndex: Int, text: String, color: Long, position: Offset = Offset(0.5f, 0.20f), scale: Float = 1.0f) {
        val pages = _uiState.value.pages.toMutableList()
        if (pageIndex in pages.indices && text.isNotBlank()) {
            pages[pageIndex].stamp = StampOverlay(text = text, color = color, position = position, scale = scale)
            _uiState.value = _uiState.value.copy(pages = pages, showStampPickerDialog = false)
        }
    }

    fun clearStamp(pageIndex: Int) {
        val pages = _uiState.value.pages.toMutableList()
        if (pageIndex in pages.indices) {
            pages[pageIndex].stamp = null
            _uiState.value = _uiState.value.copy(pages = pages)
        }
    }

    fun movePage(fromIndex: Int, toIndex: Int) {
        val pages = _uiState.value.pages.toMutableList()
        if (fromIndex in pages.indices && toIndex in pages.indices && fromIndex != toIndex) {
            val item = pages.removeAt(fromIndex)
            pages.add(toIndex, item)
            _uiState.value = _uiState.value.copy(pages = pages, activePageIndex = toIndex)
        }
    }

    fun deletePage(index: Int) {
        val pages = _uiState.value.pages.toMutableList()
        if (index in pages.indices && pages.size > 1) {
            pages.removeAt(index)
            val newActive = index.coerceAtMost(pages.size - 1)
            _uiState.value = _uiState.value.copy(pages = pages, activePageIndex = newActive)
        }
    }

    fun addPageFromImage(context: Context, uri: Uri) {
        viewModelScope.launch(dispatchers.io) {
            val bitmap = DocumentScanProcessor.decodeSampledBitmap(context, uri, maxDimension = 2400) ?: return@launch
            val pages = _uiState.value.pages.toMutableList()
            val newPage = EditablePage(
                originalPageIndex = -1,
                pageNumber = pages.size + 1,
                editedBitmap = bitmap
            )
            pages.add(newPage)
            withContext(dispatchers.main) {
                _uiState.value = _uiState.value.copy(pages = pages, activePageIndex = pages.lastIndex)
            }
        }
    }

    // Dialog toggles
    fun setShowSaveDialog(show: Boolean) { _uiState.value = _uiState.value.copy(showSaveDialog = show) }
    fun setShowSplitDialog(show: Boolean) { _uiState.value = _uiState.value.copy(showSplitDialog = show) }
    fun setShowSignatureDialog(show: Boolean) { _uiState.value = _uiState.value.copy(showSignatureCaptureDialog = show) }
    fun setShowStampDialog(show: Boolean) { _uiState.value = _uiState.value.copy(showStampPickerDialog = show) }
    fun setShowTextDialog(show: Boolean) { _uiState.value = _uiState.value.copy(showTextAnnotationDialog = show) }
    fun clearFeedback() { _uiState.value = _uiState.value.copy(operationSuccessMessage = null, errorMessage = null) }

    // --- Split and Merge ---

    fun splitPdfRange(context: Context, startPage: Int, endPage: Int, onComplete: (File) -> Unit) {
        viewModelScope.launch(dispatchers.io) {
            _uiState.value = _uiState.value.copy(isSaving = true, saveProgressMessage = "Splitting PDF...")
            try {
                val file = sourceFile ?: throw IllegalStateException("Source file missing")
                val selectedIndices = (startPage - 1..endPage - 1).filter { it in _uiState.value.pages.indices }
                val outFile = File(context.cacheDir, "split_${System.currentTimeMillis()}.pdf")

                val result = pdfPageEngine.exportSelectedPagesToPdf(
                    sourceFile = file,
                    selectedPageIndices = selectedIndices,
                    outputFile = outFile
                )

                if (result.isSuccess) {
                    val out = result.getOrThrow()
                    withContext(dispatchers.main) {
                        _uiState.value = _uiState.value.copy(
                            isSaving = false,
                            saveProgressMessage = null,
                            showSplitDialog = false,
                            operationSuccessMessage = "Split pages $startPage-$endPage successfully"
                        )
                        onComplete(out)
                    }
                } else {
                    withContext(dispatchers.main) {
                        _uiState.value = _uiState.value.copy(
                            isSaving = false,
                            errorMessage = "Split failed: ${result.exceptionOrNull()?.message}"
                        )
                    }
                }
            } catch (e: Exception) {
                withContext(dispatchers.main) {
                    _uiState.value = _uiState.value.copy(isSaving = false, errorMessage = "Split error: ${e.message}")
                }
            }
        }
    }

    // --- Save and Export ---

    /**
     * Renders all modifications (crops, rotations, filters, drawing, annotations, signatures, stamps)
     * and compiles a new synthesized PDF.
     */
    fun saveDocument(
        context: Context,
        saveAsCopy: Boolean,
        customTitle: String?,
        onSuccess: (String) -> Unit
    ) {
        val file = sourceFile ?: return
        val doc = _uiState.value.document ?: return
        val pages = _uiState.value.pages
        if (pages.isEmpty()) return

        _uiState.value = _uiState.value.copy(
            isSaving = true,
            saveProgressMessage = "Synthesizing PDF with edits..."
        )

        viewModelScope.launch(dispatchers.io) {
            try {
                val timeStamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.getDefault()).format(Date())
                val cleanBase = if (!customTitle.isNullOrBlank()) customTitle else "${doc.displayName.substringBeforeLast(".")}_edited"
                val outFile = File(context.cacheDir, "editor_${System.currentTimeMillis()}.pdf")

                val pdfDocument = android.graphics.pdf.PdfDocument()

                for ((idx, page) in pages.withIndex()) {
                    // Render base page bitmap
                    var pageBitmap = if (page.editedBitmap != null) {
                        page.editedBitmap!!
                    } else if (page.originalPageIndex >= 0) {
                        pdfPageEngine.renderPageBitmap(file, page.originalPageIndex, 1440)
                    } else null

                    if (pageBitmap == null) continue

                    // Apply rotation if any
                    if (page.rotation != 0) {
                        val m = Matrix().apply { postRotate(page.rotation.toFloat()) }
                        pageBitmap = Bitmap.createBitmap(pageBitmap, 0, 0, pageBitmap.width, pageBitmap.height, m, true)
                    }

                    // Apply filter if any
                    if (page.filter != ScanFilterMode.ORIGINAL) {
                        pageBitmap = DocumentScanProcessor.processDocumentImage(
                            source = pageBitmap,
                            rotationDegrees = 0,
                            preset = ScanCropPreset.FULL_FRAME,
                            filter = page.filter
                        )
                    }

                    // Create mutable copy for overlays
                    val mutableBitmap = pageBitmap.copy(Bitmap.Config.ARGB_8888, true)
                    val canvas = Canvas(mutableBitmap)
                    val bw = mutableBitmap.width.toFloat()
                    val bh = mutableBitmap.height.toFloat()

                    // 1. Draw pen strokes
                    val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.STROKE
                        strokeCap = Paint.Cap.ROUND
                        strokeJoin = Paint.Join.ROUND
                    }
                    for (stroke in page.strokes) {
                        strokePaint.color = stroke.color.toInt()
                        strokePaint.strokeWidth = stroke.strokeWidth * (bw / 400f).coerceAtLeast(1f)
                        val pts = stroke.points
                        if (pts.size >= 2) {
                            for (i in 0 until pts.size - 1) {
                                canvas.drawLine(
                                    pts[i].x * bw, pts[i].y * bh,
                                    pts[i + 1].x * bw, pts[i + 1].y * bh,
                                    strokePaint
                                )
                            }
                        }
                    }

                    // 2. Draw text annotations
                    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        typeface = Typeface.DEFAULT_BOLD
                    }
                    for (textAnn in page.textAnnotations) {
                        textPaint.color = textAnn.color.toInt()
                        textPaint.textSize = textAnn.fontSize * (bw / 400f).coerceAtLeast(1f)
                        canvas.drawText(
                            textAnn.text,
                            textAnn.position.x * bw,
                            textAnn.position.y * bh,
                            textPaint
                        )
                    }

                    // 3. Draw signature overlay
                    page.signature?.let { sig ->
                        val sigW = (bw * 0.35f * sig.scale).toInt()
                        val sigH = (sigW * (sig.bitmap.height.toFloat() / sig.bitmap.width.toFloat())).toInt()
                        val sigX = (sig.position.x * bw) - (sigW / 2)
                        val sigY = (sig.position.y * bh) - (sigH / 2)
                        val dstRect = Rect(sigX.toInt(), sigY.toInt(), (sigX + sigW).toInt(), (sigY + sigH).toInt())
                        canvas.drawBitmap(sig.bitmap, null, dstRect, null)
                    }

                    // 4. Draw stamp overlay
                    page.stamp?.let { stp ->
                        val stampPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = stp.color.toInt()
                            style = Paint.Style.STROKE
                            strokeWidth = 6f * (bw / 600f)
                        }
                        val stampFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = Color.argb(40, Color.red(stp.color.toInt()), Color.green(stp.color.toInt()), Color.blue(stp.color.toInt()))
                        }
                        val stampTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = stp.color.toInt()
                            typeface = Typeface.DEFAULT_BOLD
                            textSize = 32f * (bw / 500f)
                            textAlign = Paint.Align.CENTER
                        }

                        val stX = stp.position.x * bw
                        val stY = stp.position.y * bh
                        val boxW = 280f * (bw / 500f)
                        val boxH = 80f * (bw / 500f)
                        val rectF = android.graphics.RectF(stX - boxW / 2, stY - boxH / 2, stX + boxW / 2, stY + boxH / 2)

                        canvas.drawRoundRect(rectF, 12f, 12f, stampFill)
                        canvas.drawRoundRect(rectF, 12f, 12f, stampPaint)
                        canvas.drawText(stp.text, stX, stY + (boxH * 0.20f), stampTextPaint)
                    }

                    // Add to PDF page
                    val targetW = 595
                    val targetH = (targetW * (bh / bw)).toInt().coerceAtLeast(842)
                    val pageInfo = android.graphics.pdf.PdfDocument.PageInfo.Builder(targetW, targetH, idx + 1).create()
                    val pdfPage = pdfDocument.startPage(pageInfo)
                    pdfPage.canvas.drawColor(Color.WHITE)
                    pdfPage.canvas.drawBitmap(mutableBitmap, null, Rect(0, 0, targetW, targetH), null)
                    pdfDocument.finishPage(pdfPage)

                    mutableBitmap.recycle()
                }

                FileOutputStream(outFile).use { out ->
                    pdfDocument.writeTo(out)
                }
                pdfDocument.close()

                if (saveAsCopy) {
                    val importRes = documentImporter.importFromUriResult(
                        context = context,
                        uri = Uri.fromFile(outFile),
                        customDisplayName = "$cleanBase.pdf",
                        folderId = doc.folderId
                    )
                    withContext(dispatchers.main) {
                        _uiState.value = _uiState.value.copy(
                            isSaving = false,
                            showSaveDialog = false,
                            operationSuccessMessage = "Document saved as new copy"
                        )
                        if (importRes is ImportResult.Success) {
                            onSuccess(importRes.document.id)
                        } else {
                            onSuccess(doc.id)
                        }
                    }
                } else {
                    // Replace original document
                    outFile.copyTo(file, overwrite = true)
                    val updatedDoc = doc.copy(
                        sizeBytes = outFile.length(),
                        modifiedAt = System.currentTimeMillis()
                    )
                    documentDao.updateDocument(updatedDoc)
                    withContext(dispatchers.main) {
                        _uiState.value = _uiState.value.copy(
                            isSaving = false,
                            showSaveDialog = false,
                            operationSuccessMessage = "Document updated successfully"
                        )
                        onSuccess(doc.id)
                    }
                }
            } catch (e: Exception) {
                withContext(dispatchers.main) {
                    _uiState.value = _uiState.value.copy(
                        isSaving = false,
                        errorMessage = "Save failed: ${e.message}"
                    )
                }
            }
        }
    }
}
