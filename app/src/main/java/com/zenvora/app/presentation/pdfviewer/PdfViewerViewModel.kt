package com.zenvora.app.presentation.pdfviewer

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.util.LruCache
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.encryption.InvalidPasswordException
import com.tom_roush.pdfbox.text.PDFTextStripper
import com.zenvora.app.core.util.DispatcherProvider
import com.zenvora.app.core.util.DocumentShareManager
import com.zenvora.app.data.local.db.dao.DocumentDao
import com.zenvora.app.data.local.db.entity.DocumentEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import javax.inject.Inject

data class PdfViewerUiState(
    val document: DocumentEntity? = null,
    val pageCount: Int = 0,
    val currentPage: Int = 1,
    val isLoading: Boolean = true,
    val isPasswordProtected: Boolean = false,
    val needsPassword: Boolean = false,
    val passwordError: String? = null,
    val operationSuccessMessage: String? = null,
    val errorMessage: String? = null,
    val convertedImages: List<File> = emptyList(),
    val isConvertingImages: Boolean = false,
    val isExtractingOcr: Boolean = false
)

@HiltViewModel
class PdfViewerViewModel @Inject constructor(
    private val documentDao: DocumentDao,
    private val ocrEngine: com.zenvora.app.core.util.OcrEngine,
    private val storageManager: com.zenvora.app.data.local.storage.DocumentStorageManager,
    private val pdfPageEngine: com.zenvora.app.data.local.pdf.PdfPageEngine,
    private val dispatchers: DispatcherProvider,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    var currentDocumentId: String = savedStateHandle.get<String>("documentId")?.let { Uri.decode(it) } ?: ""
        private set

    fun loadDocumentWithId(id: String) {
        val decoded = Uri.decode(id)
        if (decoded.isBlank() || (decoded == currentDocumentId && _uiState.value.document != null)) return
        currentDocumentId = decoded
        loadDocument()
    }

    private val _uiState = MutableStateFlow(PdfViewerUiState())
    val uiState: StateFlow<PdfViewerUiState> = _uiState.asStateFlow()

    private var activeWorkingFile: File? = null
    private var parcelFileDescriptor: ParcelFileDescriptor? = null
    private var pdfRenderer: PdfRenderer? = null
    private val renderMutex = Mutex()

    // Bounded LRU Cache for rendered page bitmaps (up to 16 pages in RAM for smooth scrolling)
    private val pageBitmapCache = object : LruCache<String, Bitmap>(16) {
        override fun entryRemoved(evicted: Boolean, key: String?, oldValue: Bitmap?, newValue: Bitmap?) {
            // Safe eviction without forcing explicit recycle while views might draw
        }
    }

    init {
        if (currentDocumentId.isNotBlank()) {
            loadDocument()
        }
    }

    private fun loadDocument() {
        viewModelScope.launch(dispatchers.io) {
            if (currentDocumentId.isBlank()) return@launch
            var doc = documentDao.getDocumentById(currentDocumentId)
            if (doc == null) {
                doc = documentDao.getDocumentByUri(currentDocumentId)
            }
            if (doc == null) {
                val uri = Uri.parse(currentDocumentId)
                if (uri.scheme == "content" || uri.scheme == "file" || File(currentDocumentId).exists()) {
                    val file = File(uri.path ?: currentDocumentId)
                    val displayName = if (file.exists()) file.name else "Document.pdf"
                    doc = DocumentEntity(
                        id = currentDocumentId,
                        uriString = currentDocumentId,
                        displayName = displayName,
                        originalName = displayName,
                        mimeType = "application/pdf",
                        sizeBytes = if (file.exists()) file.length() else 0L,
                        categoryId = "other",
                        createdAt = System.currentTimeMillis(),
                        modifiedAt = System.currentTimeMillis()
                    )
                }
            }

            if (doc == null) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = "Document not found in library"
                )
                return@launch
            }

            _uiState.value = _uiState.value.copy(document = doc)
        }
    }

    fun initializeRenderer(context: Context) {
        val doc = _uiState.value.document ?: return

        viewModelScope.launch(dispatchers.io) {
            if (currentDocumentId.isBlank()) return@launch
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            closeRendererInternal()

            val resolution = storageManager.resolveDocumentFile(doc)
            val workingFile = when (resolution) {
                is com.zenvora.app.data.local.storage.DocumentFileResolution.Success -> resolution.file
                is com.zenvora.app.data.local.storage.DocumentFileResolution.PermissionRevoked -> {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        isPasswordProtected = false,
                        needsPassword = false,
                        errorMessage = resolution.message
                    )
                    return@launch
                }
                is com.zenvora.app.data.local.storage.DocumentFileResolution.FileNotFound -> {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        isPasswordProtected = false,
                        needsPassword = false,
                        errorMessage = resolution.message
                    )
                    return@launch
                }
                is com.zenvora.app.data.local.storage.DocumentFileResolution.NeedsRelink -> {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        isPasswordProtected = false,
                        needsPassword = false,
                        errorMessage = resolution.message
                    )
                    return@launch
                }
                is com.zenvora.app.data.local.storage.DocumentFileResolution.Error -> {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        isPasswordProtected = false,
                        needsPassword = false,
                        errorMessage = resolution.message
                    )
                    return@launch
                }
            }

            activeWorkingFile = workingFile

            // Step 2: Validate file content size
            if (workingFile.length() < 32L) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    isPasswordProtected = false,
                    needsPassword = false,
                    errorMessage = "Invalid document: File is empty or corrupted (0 bytes)."
                )
                return@launch
            }

            // Step 3: Check for password encryption via PDFBox
            var isEncrypted = false
            try {
                val pdDoc = PDDocument.load(workingFile)
                isEncrypted = pdDoc.isEncrypted
                pdDoc.close()
            } catch (e: InvalidPasswordException) {
                isEncrypted = true
            } catch (_: Exception) {
                // Non-fatal; continue to native renderer check
            }

            if (isEncrypted) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    isPasswordProtected = true,
                    needsPassword = true,
                    errorMessage = null
                )
                return@launch
            }

            // Step 4: Render via native Android PdfRenderer
            try {
                val pfd = ParcelFileDescriptor.open(workingFile, ParcelFileDescriptor.MODE_READ_ONLY)
                parcelFileDescriptor = pfd
                val renderer = PdfRenderer(pfd)
                pdfRenderer = renderer

                _uiState.value = _uiState.value.copy(
                    pageCount = renderer.pageCount,
                    currentPage = 1,
                    isLoading = false,
                    isPasswordProtected = false,
                    needsPassword = false,
                    errorMessage = null
                )
                triggerBackgroundOcrIfNeeded(doc)
            } catch (e: SecurityException) {
                // Native PdfRenderer throws SecurityException if PDF is password-protected
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    isPasswordProtected = true,
                    needsPassword = true,
                    errorMessage = null
                )
            } catch (e: java.io.IOException) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    isPasswordProtected = false,
                    needsPassword = false,
                    errorMessage = "Failed to render PDF: Format is corrupted or unsupported."
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    isPasswordProtected = false,
                    needsPassword = false,
                    errorMessage = "Failed to render PDF: ${e.localizedMessage ?: "Unknown error"}"
                )
            }
        }
    }

    fun unlockWithPassword(context: Context, password: String) {
        val workingFile = activeWorkingFile ?: return

        viewModelScope.launch(dispatchers.io) {
            if (currentDocumentId.isBlank()) return@launch
            _uiState.value = _uiState.value.copy(isLoading = true, passwordError = null)

            try {
                val pdDoc = PDDocument.load(workingFile, password)
                if (pdDoc.isEncrypted) {
                    pdDoc.isAllSecurityToBeRemoved = true
                }
                val decryptedFile = File(context.cacheDir, "decrypted_${workingFile.name}")
                pdDoc.save(decryptedFile)
                pdDoc.close()

                closeRendererInternal()
                activeWorkingFile = decryptedFile

                val pfd = ParcelFileDescriptor.open(decryptedFile, ParcelFileDescriptor.MODE_READ_ONLY)
                parcelFileDescriptor = pfd
                val renderer = PdfRenderer(pfd)
                pdfRenderer = renderer

                _uiState.value = _uiState.value.copy(
                    pageCount = renderer.pageCount,
                    isLoading = false,
                    isPasswordProtected = true,
                    needsPassword = false,
                    passwordError = null,
                    errorMessage = null,
                    operationSuccessMessage = "PDF unlocked successfully"
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    needsPassword = true,
                    passwordError = "Incorrect password. Please verify and try again."
                )
            }
        }
    }

    fun relinkDocument(context: Context, newUri: Uri) {
        val doc = _uiState.value.document ?: return
        viewModelScope.launch(dispatchers.io) {
            if (currentDocumentId.isBlank()) return@launch
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            val result = storageManager.relinkDocument(doc.id, newUri)
            if (result.isSuccess) {
                val updated = result.getOrThrow()
                _uiState.value = _uiState.value.copy(
                    document = updated,
                    errorMessage = null,
                    operationSuccessMessage = "Document permanently relinked and secured"
                )
                initializeRenderer(context)
            } else {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = "Failed to relink document: ${result.exceptionOrNull()?.localizedMessage ?: "Unknown error"}"
                )
            }
        }
    }

    fun exportCurrentDocumentToSaf(context: Context, destUri: Uri) {
        val file = activeWorkingFile ?: return
        viewModelScope.launch(dispatchers.io) {
            if (currentDocumentId.isBlank()) return@launch
            val res = DocumentShareManager.exportToSaf(context, file, destUri)
            if (res.isSuccess) {
                _uiState.value = _uiState.value.copy(operationSuccessMessage = "Document exported successfully")
            } else {
                _uiState.value = _uiState.value.copy(errorMessage = "Export failed: ${res.exceptionOrNull()?.message}")
            }
        }
    }

    fun toggleFavorite() {
        val doc = _uiState.value.document ?: return
        viewModelScope.launch(dispatchers.io) {
            if (currentDocumentId.isBlank()) return@launch
            val newFav = !doc.isFavorite
            documentDao.setFavorite(doc.id, newFav)
            _uiState.value = _uiState.value.copy(document = doc.copy(isFavorite = newFav))
        }
    }

    suspend fun getPageBitmap(pageIndex: Int, targetWidth: Int): Bitmap? {
        val cacheKey = "${pageIndex}_$targetWidth"
        pageBitmapCache.get(cacheKey)?.let { return it }

        return withContext(dispatchers.default) {
            renderMutex.withLock {
                val renderer = pdfRenderer ?: return@withLock null
                if (pageIndex !in 0 until renderer.pageCount) return@withLock null

                try {
                    val page = renderer.openPage(pageIndex)
                    page.use {
                        val pageW = page.width
                        val pageH = page.height

                        val effectiveWidth = (targetWidth * 1.8f).toInt().coerceIn(1080, 2400)
                        val scale = effectiveWidth.toFloat() / pageW.toFloat()
                        val targetHeight = (pageH * scale).toInt().coerceAtLeast(100)

                        val bitmap = Bitmap.createBitmap(effectiveWidth, targetHeight, Bitmap.Config.ARGB_8888)
                        val canvas = Canvas(bitmap)
                        canvas.drawColor(Color.WHITE)

                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)

                        pageBitmapCache.put(cacheKey, bitmap)
                        bitmap
                    }
                } catch (_: Exception) {
                    null
                }
            }
        }
    }

    fun onPageVisible(pageNumber: Int) {
        if (pageNumber in 1.._uiState.value.pageCount) {
            _uiState.value = _uiState.value.copy(currentPage = pageNumber)

            // Prefetch next page into cache for zero-latency scrolling
            val nextPageIndex = pageNumber // 1-indexed pageNumber is the index of pageNumber + 1
            if (nextPageIndex < _uiState.value.pageCount) {
                viewModelScope.launch(dispatchers.default) {
                    val nextKey = "${nextPageIndex}_1080"
                    if (pageBitmapCache.get(nextKey) == null) {
                        getPageBitmap(nextPageIndex, 1080)
                    }
                }
            }
        }
    }

    fun clearSuccessMessage() {
        _uiState.value = _uiState.value.copy(operationSuccessMessage = null)
    }

    fun clearErrorMessage() {
        _uiState.value = _uiState.value.copy(errorMessage = null)
    }

    fun getActiveFile(): File? = activeWorkingFile

    val pageEngine: com.zenvora.app.data.local.pdf.PdfPageEngine
        get() = pdfPageEngine

    fun reloadDocument(context: Context) {
        viewModelScope.launch(dispatchers.io) {
            if (currentDocumentId.isBlank()) return@launch
            pdfPageEngine.evictCache()
            renderMutex.withLock {
                closeRendererInternal()
            }
            withContext(dispatchers.main) {
                initializeRenderer(context)
            }
        }
    }

    fun compressPdf(context: Context) {
        val file = activeWorkingFile ?: return
        viewModelScope.launch(dispatchers.io) {
            if (currentDocumentId.isBlank()) return@launch
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            try {
                val initialSize = file.length()
                val tempCompressed = File(context.cacheDir, "comp_${System.currentTimeMillis()}.pdf")
                renderMutex.withLock {
                    closeRendererInternal()
                    val pdDoc = PDDocument.load(file)
                    try {
                        pdDoc.save(tempCompressed)
                    } finally {
                        pdDoc.close()
                    }
                }
                if (tempCompressed.exists() && tempCompressed.length() > 0) {
                    tempCompressed.copyTo(file, overwrite = true)
                    tempCompressed.delete()
                }
                pdfPageEngine.evictCache()
                withContext(dispatchers.main) {
                    initializeRenderer(context)
                    val newSize = file.length()
                    val savedKb = ((initialSize - newSize) / 1024).coerceAtLeast(0)
                    com.zenvora.app.core.telemetry.UserTelemetryManager.incrementPdfToolsUsed()
                    _uiState.value = _uiState.value.copy(
                        operationSuccessMessage = "PDF optimized successfully" + if (savedKb > 0) " (saved ${savedKb} KB)" else ""
                    )
                }
            } catch (e: Exception) {
                withContext(dispatchers.main) {
                    _uiState.value = _uiState.value.copy(errorMessage = "Compression failed: ${e.message}")
                    initializeRenderer(context)
                }
            }
        }
    }

    private fun closeRendererInternal() {
        try {
            pdfRenderer?.close()
            parcelFileDescriptor?.close()
        } catch (_: Exception) {}
        pdfRenderer = null
        parcelFileDescriptor = null
        pageBitmapCache.evictAll()
    }

    suspend fun convertPdfToImages(context: Context): Result<List<File>> = withContext(dispatchers.io) {
        runCatching {
            val doc = _uiState.value.document ?: throw IllegalStateException("No document loaded")
            val imagesDir = File(context.filesDir, "pdf_images/${doc.id}").apply { mkdirs() }
            imagesDir.listFiles()?.forEach { it.delete() }

            val generatedFiles = mutableListOf<File>()
            renderMutex.withLock {
                val renderer = pdfRenderer ?: throw IllegalStateException("PDF renderer not available")
                val count = renderer.pageCount
                for (pageIdx in 0 until count) {
                    val page = renderer.openPage(pageIdx)
                    page.use {
                        val scale = 2f
                        val width = (page.width * scale).toInt().coerceIn(720, 2400)
                        val height = (page.height * scale).toInt().coerceAtLeast(100)
                        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                        val canvas = Canvas(bitmap)
                        canvas.drawColor(Color.WHITE)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)

                        val outFile = File(imagesDir, "page_${pageIdx + 1}.jpg")
                        FileOutputStream(outFile).use { fos ->
                            bitmap.compress(Bitmap.CompressFormat.JPEG, 92, fos)
                        }
                        bitmap.recycle()
                        generatedFiles.add(outFile)
                    }
                }
            }
            generatedFiles
        }
    }

    fun convertToImages(context: Context) {
        viewModelScope.launch(dispatchers.io) {
            if (currentDocumentId.isBlank()) return@launch
            _uiState.value = _uiState.value.copy(isConvertingImages = true)
            val result = convertPdfToImages(context)
            if (result.isSuccess) {
                val files = result.getOrThrow()
                _uiState.value = _uiState.value.copy(
                    isConvertingImages = false,
                    convertedImages = files,
                    operationSuccessMessage = "Converted ${files.size} pages to images"
                )
            } else {
                _uiState.value = _uiState.value.copy(
                    isConvertingImages = false,
                    errorMessage = "Failed to convert PDF: ${result.exceptionOrNull()?.message}"
                )
            }
        }
    }

    fun dismissConvertedImages() {
        _uiState.value = _uiState.value.copy(convertedImages = emptyList())
    }

    fun extractOcr(context: Context) {
        val doc = _uiState.value.document ?: return
        if (_uiState.value.isExtractingOcr) return

        viewModelScope.launch(dispatchers.io) {
            if (currentDocumentId.isBlank()) return@launch
            _uiState.value = _uiState.value.copy(isExtractingOcr = true, errorMessage = null)
            try {
                val sourceUri = Uri.parse(doc.uriString)
                val result = ocrEngine.analyzeDocument(sourceUri).getOrThrow()
                if (result.extractedText.isNotBlank()) {
                    documentDao.updateExtractedText(doc.id, result.extractedText)
                    val updated = documentDao.getDocumentById(doc.id) ?: doc.copy(extractedText = result.extractedText)
                    _uiState.value = _uiState.value.copy(
                        document = updated,
                        isExtractingOcr = false,
                        operationSuccessMessage = "Extracted text successfully"
                    )
                } else {
                    _uiState.value = _uiState.value.copy(
                        isExtractingOcr = false,
                        operationSuccessMessage = "No readable text found in document"
                    )
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isExtractingOcr = false,
                    errorMessage = "OCR extraction failed: ${e.message}"
                )
            }
        }
    }

    private fun triggerBackgroundOcrIfNeeded(doc: DocumentEntity) {
        if (!doc.extractedText.isNullOrBlank()) return

        viewModelScope.launch(dispatchers.io) {
            try {
                val dbDoc = documentDao.getDocumentById(doc.id)
                if (dbDoc != null && !dbDoc.extractedText.isNullOrBlank()) {
                    _uiState.value = _uiState.value.copy(document = dbDoc)
                    return@launch
                }

                val sourceUri = Uri.parse(doc.uriString)
                val result = ocrEngine.analyzeDocument(sourceUri).getOrNull()
                if (result != null && result.extractedText.isNotBlank()) {
                    documentDao.updateExtractedText(doc.id, result.extractedText)
                    val updated = documentDao.getDocumentById(doc.id) ?: doc.copy(extractedText = result.extractedText)
                    _uiState.value = _uiState.value.copy(document = updated)
                    com.zenvora.app.core.telemetry.UserTelemetryManager.incrementOcrSuccess()
                }
            } catch (_: Exception) {
                // Background OCR runs silently without interrupting view experience
            }
        }
    }

    fun rotatePage(pageIndex: Int, context: Context) {
        viewModelScope.launch(dispatchers.io) {
            if (currentDocumentId.isBlank()) return@launch
            val file = activeWorkingFile ?: return@launch
            try {
                renderMutex.withLock {
                    closeRendererInternal()
                    val pdDoc = PDDocument.load(file)
                    try {
                        if (pageIndex in 0 until pdDoc.numberOfPages) {
                            val page = pdDoc.getPage(pageIndex)
                            page.rotation = (page.rotation + 90) % 360
                            pdDoc.save(file)
                        }
                    } finally {
                        pdDoc.close()
                    }
                }
                withContext(dispatchers.main) {
                    initializeRenderer(context)
                    _uiState.value = _uiState.value.copy(operationSuccessMessage = "Page ${pageIndex + 1} rotated 90°")
                }
            } catch (e: Exception) {
                withContext(dispatchers.main) {
                    _uiState.value = _uiState.value.copy(errorMessage = "Failed to rotate page: ${e.message}")
                    initializeRenderer(context)
                }
            }
        }
    }

    fun addSignatureToPage(pageIndex: Int, signatureBitmap: Bitmap, context: Context) {
        viewModelScope.launch(dispatchers.io) {
            if (currentDocumentId.isBlank()) return@launch
            val file = activeWorkingFile ?: return@launch
            try {
                renderMutex.withLock {
                    closeRendererInternal()
                    val pdDoc = PDDocument.load(file)
                    try {
                        if (pageIndex in 0 until pdDoc.numberOfPages) {
                            val page = pdDoc.getPage(pageIndex)
                            val pdImage = com.tom_roush.pdfbox.pdmodel.graphics.image.LosslessFactory.createFromImage(pdDoc, signatureBitmap)
                            val mediaBox = page.mediaBox

                            // Place signature in lower right quadrant
                            val sigWidth = (mediaBox.width * 0.35f).coerceIn(120f, 320f)
                            val sigHeight = sigWidth * (signatureBitmap.height.toFloat() / signatureBitmap.width.toFloat())
                            val x = (mediaBox.width * 0.58f).coerceAtMost(mediaBox.width - sigWidth - 20f)
                            val y = 40f

                            val cs = com.tom_roush.pdfbox.pdmodel.PDPageContentStream(pdDoc, page, com.tom_roush.pdfbox.pdmodel.PDPageContentStream.AppendMode.APPEND, true, true)
                            cs.drawImage(pdImage, x, y, sigWidth, sigHeight)
                            cs.close()
                            pdDoc.save(file)
                        }
                    } finally {
                        pdDoc.close()
                    }
                }
                withContext(dispatchers.main) {
                    initializeRenderer(context)
                    _uiState.value = _uiState.value.copy(operationSuccessMessage = "Signature placed on page ${pageIndex + 1}")
                }
            } catch (e: Exception) {
                withContext(dispatchers.main) {
                    _uiState.value = _uiState.value.copy(errorMessage = "Failed to add signature: ${e.message}")
                    initializeRenderer(context)
                }
            }
        }
    }

    private val pageTextCache = java.util.concurrent.ConcurrentHashMap<Int, String>()

    suspend fun getPageText(pageIndex: Int): String = withContext(dispatchers.io) {
        pageTextCache[pageIndex]?.let { return@withContext it }

        val file = activeWorkingFile
        var text = ""

        // 1. Digital text extraction via PDFBox
        if (file != null && file.exists()) {
            try {
                val pdDoc = PDDocument.load(file)
                val stripper = PDFTextStripper()
                stripper.startPage = pageIndex + 1
                stripper.endPage = pageIndex + 1
                text = stripper.getText(pdDoc)?.trim() ?: ""
                pdDoc.close()
            } catch (_: Exception) {}
        }

        // 2. If digital text is missing or sparse (< 20 chars), extract using on-device ML Kit OCR
        if (text.length < 20) {
            val bitmap = getPageBitmap(pageIndex, 1400)
            if (bitmap != null) {
                try {
                    val ocrText = ocrEngine.recognizeBitmapText(bitmap).trim()
                    if (ocrText.isNotBlank()) {
                        text = if (text.isNotBlank()) "$text\n$ocrText".trim() else ocrText
                    }
                } catch (_: Exception) {}
            }
        }

        if (text.isNotBlank()) {
            pageTextCache[pageIndex] = text
        }
        text
    }

    fun copyTextToClipboard(context: Context, text: String, label: String = "Zenvora PDF Text") {
        try {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
            val clip = android.content.ClipData.newPlainText(label, text)
            clipboard?.setPrimaryClip(clip)
            _uiState.value = _uiState.value.copy(operationSuccessMessage = "Text copied to clipboard")
        } catch (_: Exception) {}
    }

    override fun onCleared() {
        super.onCleared()
        closeRendererInternal()
    }
}
