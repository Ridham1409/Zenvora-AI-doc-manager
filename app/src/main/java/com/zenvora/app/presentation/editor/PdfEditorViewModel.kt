package com.zenvora.app.presentation.editor

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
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
    val showCustomStampDialog: Boolean = false,
    val showTextAnnotationDialog: Boolean = false,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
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
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val documentId: String = Uri.decode(checkNotNull(savedStateHandle["documentId"]))

    private val _uiState = MutableStateFlow(PdfEditorUiState())
    val uiState: StateFlow<PdfEditorUiState> = _uiState.asStateFlow()

    fun getSourceFile(): File? = sourceFile
    fun reloadDocument() { loadDocument() }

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

                val initPageArg = (savedStateHandle.get<Int>("initialPage")
                    ?: savedStateHandle.get<String>("initialPage")?.toIntOrNull()
                    ?: 0)

                val isImageDoc = doc.mimeType.startsWith("image/") ||
                        file.extension.lowercase() in listOf("jpg", "jpeg", "png", "webp")

                if (isImageDoc) {
                    val editablePages = listOf(
                        EditablePage(
                            originalPageIndex = 0,
                            pageNumber = 1
                        )
                    )
                    _uiState.value = _uiState.value.copy(
                        document = doc,
                        pages = editablePages,
                        activePageIndex = 0,
                        isLoading = false
                    )
                    return@launch
                }

                // Inspect PDF structure
                val overviewResult = pdfPageEngine.loadDocumentOverview(file)
                if (overviewResult.isFailure) {
                    // Check if it's an image fallback
                    val opt = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeFile(file.absolutePath, opt)
                    if (opt.outWidth > 0 && opt.outHeight > 0) {
                        val editablePages = listOf(
                            EditablePage(
                                originalPageIndex = 0,
                                pageNumber = 1
                            )
                        )
                        _uiState.value = _uiState.value.copy(
                            document = doc,
                            pages = editablePages,
                            activePageIndex = 0,
                            isLoading = false
                        )
                        return@launch
                    }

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

                val activeIdx = initPageArg.coerceIn(0, (editablePages.size - 1).coerceAtLeast(0))

                _uiState.value = _uiState.value.copy(
                    document = doc,
                    pages = editablePages,
                    activePageIndex = activeIdx,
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

        val isImage = _uiState.value.document?.mimeType?.startsWith("image/") == true ||
                file.extension.lowercase() in listOf("jpg", "jpeg", "png", "webp")

        if (isImage) {
            return withContext(dispatchers.io) {
                try {
                    val opts = BitmapFactory.Options().apply {
                        inJustDecodeBounds = true
                    }
                    BitmapFactory.decodeFile(file.absolutePath, opts)
                    val sample = if (opts.outWidth > 0 && targetWidth > 0) {
                        (opts.outWidth / targetWidth).coerceAtLeast(1)
                    } else 1
                    val decodeOpts = BitmapFactory.Options().apply {
                        inSampleSize = sample
                        inPreferredConfig = Bitmap.Config.ARGB_8888
                    }
                    com.zenvora.app.core.util.ImageOrientationHelper.decodeOrientedBitmap(file, targetWidth)
                        ?: BitmapFactory.decodeFile(file.absolutePath, decodeOpts)
                } catch (_: Exception) {
                    null
                }
            }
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

    // --- Undo / Redo Stacks ---
    private val undoHistory = ArrayDeque<List<EditablePage>>()
    private val redoHistory = ArrayDeque<List<EditablePage>>()

    private fun pushUndoSnapshot() {
        val current = _uiState.value.pages.map { it.deepCopy() }
        undoHistory.addLast(current)
        if (undoHistory.size > 25) undoHistory.removeFirst()
        redoHistory.clear()
        updateUndoRedoState()
    }

    private fun updateUndoRedoState() {
        _uiState.value = _uiState.value.copy(
            canUndo = undoHistory.isNotEmpty(),
            canRedo = redoHistory.isNotEmpty()
        )
    }

    fun undo() {
        if (undoHistory.isNotEmpty()) {
            val current = _uiState.value.pages.map { it.deepCopy() }
            redoHistory.addLast(current)
            val prev = undoHistory.removeLast()
            _uiState.value = _uiState.value.copy(
                pages = prev,
                canUndo = undoHistory.isNotEmpty(),
                canRedo = true
            )
        }
    }

    fun redo() {
        if (redoHistory.isNotEmpty()) {
            val current = _uiState.value.pages.map { it.deepCopy() }
            undoHistory.addLast(current)
            val next = redoHistory.removeLast()
            _uiState.value = _uiState.value.copy(
                pages = next,
                canUndo = true,
                canRedo = redoHistory.isNotEmpty()
            )
        }
    }

    // --- Page Manipulations ---

    fun rotateActivePage() {
        val idx = _uiState.value.activePageIndex
        val pages = _uiState.value.pages.toMutableList()
        if (idx in pages.indices) {
            pushUndoSnapshot()
            val page = pages[idx].deepCopy()
            page.rotation = (page.rotation + 90) % 360
            pages[idx] = page
            _uiState.value = _uiState.value.copy(pages = pages)
            updateUndoRedoState()
        }
    }

    fun applyCrop(pageIndex: Int, croppedBitmap: Bitmap) {
        val pages = _uiState.value.pages.toMutableList()
        if (pageIndex in pages.indices) {
            pushUndoSnapshot()
            val page = pages[pageIndex].deepCopy()
            page.editedBitmap = croppedBitmap
            page.cropPreset = ScanCropPreset.FREE_CROP
            pages[pageIndex] = page
            _uiState.value = _uiState.value.copy(pages = pages)
            updateUndoRedoState()
        }
    }

    fun applyFilter(pageIndex: Int, filter: ScanFilterMode) {
        val pages = _uiState.value.pages.toMutableList()
        if (pageIndex in pages.indices) {
            pushUndoSnapshot()
            val page = pages[pageIndex].deepCopy()
            page.filter = filter
            pages[pageIndex] = page
            _uiState.value = _uiState.value.copy(pages = pages)
            updateUndoRedoState()
        }
    }

    fun addDrawingStroke(pageIndex: Int, stroke: DrawingStroke) {
        val pages = _uiState.value.pages.toMutableList()
        if (pageIndex in pages.indices) {
            pushUndoSnapshot()
            val page = pages[pageIndex].deepCopy()
            page.strokes.add(stroke)
            pages[pageIndex] = page
            _uiState.value = _uiState.value.copy(pages = pages)
            updateUndoRedoState()
        }
    }

    fun undoDrawingStroke(pageIndex: Int) {
        undo()
    }

    fun clearDrawingStrokes(pageIndex: Int) {
        val pages = _uiState.value.pages.toMutableList()
        if (pageIndex in pages.indices && pages[pageIndex].strokes.isNotEmpty()) {
            pushUndoSnapshot()
            val page = pages[pageIndex].deepCopy()
            page.strokes.clear()
            pages[pageIndex] = page
            _uiState.value = _uiState.value.copy(pages = pages)
            updateUndoRedoState()
        }
    }

    fun addTextAnnotation(
        pageIndex: Int,
        text: String,
        color: Long,
        fontSize: Float,
        rotation: Float = 0f,
        background: TextBackground = TextBackground.NONE,
        fontFamily: TextFontFamily = TextFontFamily.DEFAULT,
        position: Offset = Offset(0.5f, 0.5f)
    ) {
        val pages = _uiState.value.pages.toMutableList()
        if (pageIndex in pages.indices && text.isNotBlank()) {
            pushUndoSnapshot()
            val page = pages[pageIndex].deepCopy()
            page.textAnnotations.add(
                TextAnnotation(
                    text = text,
                    position = position,
                    color = color,
                    fontSize = fontSize,
                    rotation = rotation,
                    background = background,
                    fontFamily = fontFamily
                )
            )
            pages[pageIndex] = page
            _uiState.value = _uiState.value.copy(pages = pages, showTextAnnotationDialog = false)
            updateUndoRedoState()
        }
    }

    fun updateTextTransform(
        pageIndex: Int,
        id: String,
        newPosition: Offset,
        newRotation: Float = 0f,
        newFontSize: Float? = null,
        newColor: Long? = null,
        newFontFamily: TextFontFamily? = null
    ) {
        val pages = _uiState.value.pages.toMutableList()
        if (pageIndex in pages.indices) {
            val page = pages[pageIndex].deepCopy()
            val annIdx = page.textAnnotations.indexOfFirst { it.id == id }
            if (annIdx != -1) {
                val oldAnn = page.textAnnotations[annIdx]
                page.textAnnotations[annIdx] = oldAnn.copy(
                    position = newPosition,
                    rotation = newRotation,
                    fontSize = newFontSize ?: oldAnn.fontSize,
                    color = newColor ?: oldAnn.color,
                    fontFamily = newFontFamily ?: oldAnn.fontFamily
                )
                pages[pageIndex] = page
                _uiState.value = _uiState.value.copy(pages = pages)
            }
        }
    }

    fun removeTextAnnotation(pageIndex: Int, id: String) {
        val pages = _uiState.value.pages.toMutableList()
        if (pageIndex in pages.indices) {
            pushUndoSnapshot()
            val page = pages[pageIndex].deepCopy()
            page.textAnnotations.removeAll { it.id == id }
            pages[pageIndex] = page
            _uiState.value = _uiState.value.copy(pages = pages)
            updateUndoRedoState()
        }
    }

    fun setSignature(
        pageIndex: Int,
        bitmap: Bitmap,
        position: Offset = Offset(0.5f, 0.75f),
        scale: Float = 1.0f,
        rotation: Float = 0f
    ) {
        val pages = _uiState.value.pages.toMutableList()
        if (pageIndex in pages.indices) {
            pushUndoSnapshot()
            val page = pages[pageIndex].deepCopy()
            page.signature = SignatureOverlay(
                bitmap = bitmap,
                position = position,
                scale = scale,
                rotation = rotation
            )
            pages[pageIndex] = page
            _uiState.value = _uiState.value.copy(pages = pages, showSignatureCaptureDialog = false)
            updateUndoRedoState()
        }
    }

    fun updateSignatureTransform(
        pageIndex: Int,
        newPosition: Offset,
        newScale: Float = 1.0f,
        newRotation: Float = 0f
    ) {
        val pages = _uiState.value.pages.toMutableList()
        if (pageIndex in pages.indices) {
            val page = pages[pageIndex].deepCopy()
            page.signature?.let { sig ->
                page.signature = sig.copy(
                    position = newPosition,
                    scale = newScale,
                    rotation = newRotation
                )
                pages[pageIndex] = page
                _uiState.value = _uiState.value.copy(pages = pages)
            }
        }
    }

    fun clearSignature(pageIndex: Int) {
        val pages = _uiState.value.pages.toMutableList()
        if (pageIndex in pages.indices && pages[pageIndex].signature != null) {
            pushUndoSnapshot()
            val page = pages[pageIndex].deepCopy()
            page.signature = null
            pages[pageIndex] = page
            _uiState.value = _uiState.value.copy(pages = pages)
            updateUndoRedoState()
        }
    }

    fun setStamp(
        pageIndex: Int,
        text: String,
        color: Long,
        position: Offset = Offset(0.5f, 0.20f),
        scale: Float = 1.0f,
        rotation: Float = 0f,
        shape: StampShape = StampShape.RECTANGLE,
        customLogo: Bitmap? = null
    ) {
        val pages = _uiState.value.pages.toMutableList()
        if (pageIndex in pages.indices && (text.isNotBlank() || customLogo != null)) {
            pushUndoSnapshot()
            val page = pages[pageIndex].deepCopy()
            page.stamp = StampOverlay(
                text = text,
                color = color,
                position = position,
                scale = scale,
                rotation = rotation,
                shape = shape,
                customLogo = customLogo
            )
            pages[pageIndex] = page
            _uiState.value = _uiState.value.copy(
                pages = pages,
                showStampPickerDialog = false,
                showCustomStampDialog = false
            )
            updateUndoRedoState()
        }
    }

    fun updateStampTransform(
        pageIndex: Int,
        newPosition: Offset,
        newScale: Float = 1.0f,
        newRotation: Float = 0f
    ) {
        val pages = _uiState.value.pages.toMutableList()
        if (pageIndex in pages.indices) {
            val page = pages[pageIndex].deepCopy()
            page.stamp?.let { stp ->
                page.stamp = stp.copy(
                    position = newPosition,
                    scale = newScale,
                    rotation = newRotation
                )
                pages[pageIndex] = page
                _uiState.value = _uiState.value.copy(pages = pages)
            }
        }
    }

    fun clearStamp(pageIndex: Int) {
        val pages = _uiState.value.pages.toMutableList()
        if (pageIndex in pages.indices && pages[pageIndex].stamp != null) {
            pushUndoSnapshot()
            val page = pages[pageIndex].deepCopy()
            page.stamp = null
            pages[pageIndex] = page
            _uiState.value = _uiState.value.copy(pages = pages)
            updateUndoRedoState()
        }
    }

    fun movePage(fromIndex: Int, toIndex: Int) {
        val pages = _uiState.value.pages.toMutableList()
        if (fromIndex in pages.indices && toIndex in pages.indices && fromIndex != toIndex) {
            pushUndoSnapshot()
            val item = pages.removeAt(fromIndex)
            pages.add(toIndex, item)
            _uiState.value = _uiState.value.copy(pages = pages, activePageIndex = toIndex)
            updateUndoRedoState()
        }
    }

    fun deletePage(index: Int) {
        val pages = _uiState.value.pages.toMutableList()
        if (index in pages.indices && pages.size > 1) {
            pushUndoSnapshot()
            pages.removeAt(index)
            val newActive = index.coerceAtMost(pages.size - 1)
            _uiState.value = _uiState.value.copy(pages = pages, activePageIndex = newActive)
            updateUndoRedoState()
        }
    }

    fun addPageFromImage(context: Context, uri: Uri) {
        viewModelScope.launch(dispatchers.io) {
            val bitmap = DocumentScanProcessor.decodeSampledBitmap(context, uri, maxDimension = 2400) ?: return@launch
            val pages = _uiState.value.pages.toMutableList()
            pushUndoSnapshot()
            val newPage = EditablePage(
                originalPageIndex = -1,
                pageNumber = pages.size + 1,
                editedBitmap = bitmap
            )
            pages.add(newPage)
            withContext(dispatchers.main) {
                _uiState.value = _uiState.value.copy(pages = pages, activePageIndex = pages.lastIndex)
                updateUndoRedoState()
            }
        }
    }

    // Dialog toggles
    fun setShowSaveDialog(show: Boolean) { _uiState.value = _uiState.value.copy(showSaveDialog = show) }
    fun setShowSplitDialog(show: Boolean) { _uiState.value = _uiState.value.copy(showSplitDialog = show) }
    fun setShowSignatureDialog(show: Boolean) { _uiState.value = _uiState.value.copy(showSignatureCaptureDialog = show) }
    fun setShowStampDialog(show: Boolean) { _uiState.value = _uiState.value.copy(showStampPickerDialog = show) }
    fun setShowCustomStampDialog(show: Boolean) { _uiState.value = _uiState.value.copy(showCustomStampDialog = show) }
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
                    com.zenvora.app.core.telemetry.UserTelemetryManager.incrementPdfToolsUsed()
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
                    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG)
                    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.FILL
                    }
                    for (textAnn in page.textAnnotations) {
                        textPaint.color = textAnn.color.toInt()
                        textPaint.textSize = textAnn.fontSize * (bw / 400f).coerceAtLeast(1f)
                        textPaint.typeface = when (textAnn.fontFamily) {
                            TextFontFamily.SERIF -> Typeface.SERIF
                            TextFontFamily.MONOSPACE -> Typeface.MONOSPACE
                            TextFontFamily.SANS_SERIF -> Typeface.SANS_SERIF
                            TextFontFamily.DEFAULT -> Typeface.DEFAULT_BOLD
                        }

                        val textWidth = textPaint.measureText(textAnn.text)
                        val fontMetrics = textPaint.fontMetrics
                        val padding = 8f * (bw / 400f)

                        canvas.save()
                        val posX = textAnn.position.x * bw
                        val posY = textAnn.position.y * bh
                        canvas.translate(posX, posY)
                        canvas.rotate(textAnn.rotation)

                        if (textAnn.background == TextBackground.WHITE) {
                            bgPaint.color = Color.WHITE
                            val bgRect = android.graphics.RectF(
                                -padding,
                                fontMetrics.top - padding,
                                textWidth + padding,
                                fontMetrics.bottom + padding
                            )
                            canvas.drawRoundRect(bgRect, 4f, 4f, bgPaint)
                        } else if (textAnn.background == TextBackground.BLACK) {
                            bgPaint.color = Color.BLACK
                            val bgRect = android.graphics.RectF(
                                -padding,
                                fontMetrics.top - padding,
                                textWidth + padding,
                                fontMetrics.bottom + padding
                            )
                            canvas.drawRoundRect(bgRect, 4f, 4f, bgPaint)
                        }

                        canvas.drawText(textAnn.text, 0f, 0f, textPaint)
                        canvas.restore()
                    }

                    // 3. Draw signature overlay
                    page.signature?.let { sig ->
                        val sigW = (bw * 0.35f * sig.scale).toInt()
                        val sigH = (sigW * (sig.bitmap.height.toFloat() / sig.bitmap.width.toFloat())).toInt()
                        val sigX = sig.position.x * bw
                        val sigY = sig.position.y * bh

                        canvas.save()
                        canvas.translate(sigX, sigY)
                        canvas.rotate(sig.rotation)
                        val dstRect = Rect(-sigW / 2, -sigH / 2, sigW / 2, sigH / 2)
                        canvas.drawBitmap(sig.bitmap, null, dstRect, null)
                        canvas.restore()
                    }

                    // 4. Draw stamp overlay
                    page.stamp?.let { stp ->
                        val stampScale = stp.scale.coerceIn(0.4f, 3.0f)
                        val stampColor = stp.color.toInt()
                        val stampPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = stampColor
                            style = Paint.Style.STROKE
                            strokeWidth = 5f * (bw / 500f) * stampScale
                        }
                        val stampFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = Color.argb(35, Color.red(stampColor), Color.green(stampColor), Color.blue(stampColor))
                            style = Paint.Style.FILL
                        }
                        val stampTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = stampColor
                            typeface = Typeface.DEFAULT_BOLD
                            textSize = 28f * (bw / 500f) * stampScale
                            textAlign = Paint.Align.CENTER
                        }

                        val stX = stp.position.x * bw
                        val stY = stp.position.y * bh

                        canvas.save()
                        canvas.translate(stX, stY)
                        canvas.rotate(stp.rotation)

                        if (stp.shape == StampShape.ROUND) {
                            val radius = 90f * (bw / 500f) * stampScale
                            canvas.drawCircle(0f, 0f, radius, stampFill)
                            canvas.drawCircle(0f, 0f, radius, stampPaint)

                            val innerPaint = Paint(stampPaint).apply { strokeWidth = 2f * (bw / 500f) * stampScale }
                            canvas.drawCircle(0f, 0f, radius - 8f * stampScale, innerPaint)

                            if (stp.customLogo != null) {
                                val logoSize = (radius * 0.8f).toInt()
                                val logoRect = Rect(-logoSize / 2, (-logoSize * 0.8f).toInt(), logoSize / 2, (logoSize * 0.2f).toInt())
                                canvas.drawBitmap(stp.customLogo, null, logoRect, null)
                                if (stp.text.isNotBlank()) {
                                    stampTextPaint.textSize = 20f * (bw / 500f) * stampScale
                                    canvas.drawText(stp.text, 0f, radius * 0.45f, stampTextPaint)
                                }
                            } else {
                                canvas.drawText(stp.text, 0f, stampTextPaint.textSize * 0.35f, stampTextPaint)
                            }
                        } else {
                            val boxW = 280f * (bw / 500f) * stampScale
                            val boxH = 84f * (bw / 500f) * stampScale
                            val rectF = android.graphics.RectF(-boxW / 2, -boxH / 2, boxW / 2, boxH / 2)
                            canvas.drawRoundRect(rectF, 12f * stampScale, 12f * stampScale, stampFill)
                            canvas.drawRoundRect(rectF, 12f * stampScale, 12f * stampScale, stampPaint)

                            if (stp.customLogo != null) {
                                val logoSize = (boxH * 0.6f).toInt()
                                val logoRect = Rect((-boxW * 0.38f).toInt(), -logoSize / 2, (-boxW * 0.38f).toInt() + logoSize, logoSize / 2)
                                canvas.drawBitmap(stp.customLogo, null, logoRect, null)
                                if (stp.text.isNotBlank()) {
                                    canvas.drawText(stp.text, boxW * 0.08f, stampTextPaint.textSize * 0.35f, stampTextPaint)
                                }
                            } else {
                                canvas.drawText(stp.text, 0f, stampTextPaint.textSize * 0.35f, stampTextPaint)
                            }
                        }

                        canvas.restore()
                    }

                    if ((doc.mimeType.startsWith("image/") || file.extension.lowercase() in listOf("jpg", "jpeg", "png", "webp")) && !saveAsCopy && pages.size == 1) {
                        FileOutputStream(file).use { outStream ->
                            mutableBitmap.compress(Bitmap.CompressFormat.JPEG, 95, outStream)
                        }
                        mutableBitmap.recycle()
                        pdfDocument.close()
                        val updatedDoc = doc.copy(
                            sizeBytes = file.length(),
                            modifiedAt = System.currentTimeMillis()
                        )
                        documentDao.updateDocument(updatedDoc)
                        withContext(dispatchers.main) {
                            _uiState.value = _uiState.value.copy(
                                isSaving = false,
                                showSaveDialog = false,
                                operationSuccessMessage = "Image saved successfully"
                            )
                            onSuccess(doc.id)
                        }
                        return@launch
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
