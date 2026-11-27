package com.zenvora.app.presentation.gallery

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zenvora.app.core.reminder.DocumentExpiryReminderScheduler
import com.zenvora.app.core.util.DispatcherProvider
import com.zenvora.app.core.util.DocumentShareManager
import com.zenvora.app.data.local.db.dao.DocumentDao
import com.zenvora.app.data.local.db.dao.DocumentReminderDao
import com.zenvora.app.data.local.db.entity.DocumentEntity
import com.zenvora.app.data.local.db.entity.DocumentReminderEntity
import com.zenvora.app.data.local.pdf.PdfPageEngine
import com.zenvora.app.data.local.pdf.PdfPageInfo
import com.zenvora.app.data.local.storage.DocumentFileResolution
import com.zenvora.app.data.local.storage.DocumentStorageManager
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.zenvora.app.data.local.storage.DocumentImporter
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject

enum class ShareFormat {
    PDF,
    JPEG,
    PNG
}

data class PdfPageGalleryUiState(
    val document: DocumentEntity? = null,
    val pages: List<PdfPageInfo> = emptyList(),
    val pageCount: Int = 0,
    val isLoading: Boolean = true,
    val isImageDocument: Boolean = false,
    val isPasswordProtected: Boolean = false,
    val errorMessage: String? = null,
    val selectedPageIndices: Set<Int> = emptySet(),
    val isSelectionMode: Boolean = false,
    val previewPageIndex: Int? = null,
    val isExporting: Boolean = false,
    val exportProgress: String? = null,
    val userFeedbackMessage: String? = null,
    val showShareFormatSheet: Boolean = false,
    val showEditorDialog: Boolean = false,
    val editorSelectedIndices: List<Int> = emptyList(),
    val editorCurrentPageIndex: Int? = null,
    val editedPagesMap: Map<Int, Bitmap> = emptyMap()
)

@HiltViewModel
class PdfPageGalleryViewModel @Inject constructor(
    private val documentDao: DocumentDao,
    private val documentReminderDao: DocumentReminderDao,
    private val storageManager: DocumentStorageManager,
    private val pdfPageEngine: PdfPageEngine,
    private val dispatchers: DispatcherProvider,
    private val documentImporter: DocumentImporter,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    val documentId: String = Uri.decode(checkNotNull(savedStateHandle["documentId"]))

    private val _uiState = MutableStateFlow(PdfPageGalleryUiState())
    val uiState: StateFlow<PdfPageGalleryUiState> = _uiState.asStateFlow()

    private var resolvedPdfFile: File? = null

    init {
        loadDocumentAndPages()
    }

    fun loadDocumentAndPages() {
        viewModelScope.launch(dispatchers.io) {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)

            // 1. Resolve Document Entity
            var doc = documentDao.getDocumentById(documentId)
            if (doc == null) {
                doc = documentDao.getDocumentByUri(documentId)
            }
            if (doc == null) {
                val directFile = File(documentId)
                if (directFile.exists()) {
                    doc = DocumentEntity(
                        id = documentId,
                        uriString = documentId,
                        displayName = directFile.name,
                        originalName = directFile.name,
                        mimeType = "application/pdf",
                        sizeBytes = directFile.length(),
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

            // 2. Resolve Physical File via DocumentStorageManager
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

            resolvedPdfFile = file

            // 3. Check if document is an image (JPG, PNG, WebP)
            val isImage = doc.mimeType.startsWith("image/") ||
                    file.extension.lowercase() in listOf("jpg", "jpeg", "png", "webp", "bmp")

            if (isImage) {
                val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(file.absolutePath, options)
                val rotation = com.zenvora.app.core.util.ImageOrientationHelper.getExifRotationDegrees(file)
                val rawW = if (options.outWidth > 0) options.outWidth else 1080
                val rawH = if (options.outHeight > 0) options.outHeight else 1920
                val imgW = if (rotation == 90 || rotation == 270) rawH else rawW
                val imgH = if (rotation == 90 || rotation == 270) rawW else rawH
                val aspect = imgW.toFloat() / imgH.toFloat().coerceAtLeast(1f)
                val singlePage = PdfPageInfo(
                    index = 0,
                    pageNumber = 1,
                    width = imgW,
                    height = imgH,
                    aspectRatio = aspect
                )
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    isImageDocument = true,
                    isPasswordProtected = false,
                    pageCount = 1,
                    pages = listOf(singlePage),
                    errorMessage = null
                )
                return@launch
            }

            // 4. Inspect PDF and extract page metadata
            val overviewResult = pdfPageEngine.loadDocumentOverview(file)
            if (overviewResult.isFailure) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = "Unable to read PDF: ${overviewResult.exceptionOrNull()?.localizedMessage ?: "File may be corrupted"}"
                )
                return@launch
            }

            val overview = overviewResult.getOrThrow()
            if (overview.isEncrypted) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    isPasswordProtected = true,
                    pageCount = 0,
                    pages = emptyList(),
                    errorMessage = "This PDF is password protected. Open in reader to unlock."
                )
                return@launch
            }

            _uiState.value = _uiState.value.copy(
                isLoading = false,
                isImageDocument = false,
                isPasswordProtected = false,
                pageCount = overview.pageCount,
                pages = overview.pages,
                errorMessage = null
            )
        }
    }

    fun getResolvedFile(): File? = resolvedPdfFile

    suspend fun getPageThumbnail(pageIndex: Int, targetWidth: Int = 480): Bitmap? {
        _uiState.value.editedPagesMap[pageIndex]?.let { return it }
        val file = resolvedPdfFile ?: return null
        if (_uiState.value.isImageDocument) {
            return decodeImageBitmap(file, targetWidth)
        }
        return pdfPageEngine.renderPageBitmap(file, pageIndex, targetWidth)
    }

    suspend fun getFullPageBitmap(pageIndex: Int, targetWidth: Int = 1200): Bitmap? {
        _uiState.value.editedPagesMap[pageIndex]?.let { return it }
        val file = resolvedPdfFile ?: return null
        if (_uiState.value.isImageDocument) {
            return decodeImageBitmap(file, targetWidth)
        }
        return pdfPageEngine.renderPageBitmap(file, pageIndex, targetWidth)
    }

    private fun decodeImageBitmap(file: File, targetWidth: Int): Bitmap? {
        return com.zenvora.app.core.util.ImageOrientationHelper.decodeOrientedBitmap(file, targetWidth)
    }

    fun convertImageToPdf(context: Context, onComplete: (String) -> Unit) {
        val file = resolvedPdfFile ?: return
        val doc = _uiState.value.document ?: return
        viewModelScope.launch(dispatchers.io) {
            _uiState.value = _uiState.value.copy(isExporting = true, exportProgress = "Converting image to PDF...")
            try {
                val bmp = BitmapFactory.decodeFile(file.absolutePath)
                    ?: throw IllegalStateException("Could not decode image")
                val pdfDoc = android.graphics.pdf.PdfDocument()
                val pageInfo = android.graphics.pdf.PdfDocument.PageInfo.Builder(bmp.width, bmp.height, 1).create()
                val page = pdfDoc.startPage(pageInfo)
                page.canvas.drawBitmap(bmp, 0f, 0f, null)
                pdfDoc.finishPage(page)
                bmp.recycle()

                val baseName = doc.displayName.substringBeforeLast('.')
                val pdfFileName = "$baseName.pdf"
                val tempPdf = File(context.cacheDir, "conv_${System.currentTimeMillis()}.pdf")
                FileOutputStream(tempPdf).use { fos ->
                    pdfDoc.writeTo(fos)
                }
                pdfDoc.close()

                val importResult = documentImporter.importFromUriResult(
                    context = context,
                    uri = Uri.fromFile(tempPdf),
                    customDisplayName = pdfFileName,
                    folderId = doc.categoryId
                )
                tempPdf.delete()

                withContext(dispatchers.main) {
                    _uiState.value = _uiState.value.copy(
                        isExporting = false,
                        exportProgress = null,
                        userFeedbackMessage = "Converted to PDF successfully!"
                    )
                    if (importResult is com.zenvora.app.data.local.storage.ImportResult.Success) {
                        onComplete(importResult.document.id)
                    }
                }
            } catch (e: Exception) {
                withContext(dispatchers.main) {
                    _uiState.value = _uiState.value.copy(
                        isExporting = false,
                        exportProgress = null,
                        errorMessage = "Failed to convert image to PDF: ${e.message}"
                    )
                }
            }
        }
    }

    fun toggleSelectionMode() {
        val current = _uiState.value.isSelectionMode
        _uiState.value = _uiState.value.copy(
            isSelectionMode = !current,
            selectedPageIndices = if (!current) _uiState.value.selectedPageIndices else emptySet()
        )
    }

    fun togglePageSelection(pageIndex: Int) {
        val currentSelected = _uiState.value.selectedPageIndices.toMutableSet()
        if (currentSelected.contains(pageIndex)) {
            currentSelected.remove(pageIndex)
        } else {
            currentSelected.add(pageIndex)
        }

        _uiState.value = _uiState.value.copy(
            isSelectionMode = true,
            selectedPageIndices = currentSelected
        )
    }

    fun selectAllPages() {
        val allIndices = _uiState.value.pages.map { it.index }.toSet()
        _uiState.value = _uiState.value.copy(
            isSelectionMode = true,
            selectedPageIndices = allIndices
        )
    }

    fun clearSelection() {
        _uiState.value = _uiState.value.copy(
            selectedPageIndices = emptySet()
        )
    }

    fun openPagePreview(pageIndex: Int) {
        if (pageIndex in 0 until _uiState.value.pageCount) {
            _uiState.value = _uiState.value.copy(previewPageIndex = pageIndex)
        }
    }

    fun closePagePreview() {
        _uiState.value = _uiState.value.copy(previewPageIndex = null)
    }

    fun nextPreviewPage() {
        val current = _uiState.value.previewPageIndex ?: return
        if (current + 1 < _uiState.value.pageCount) {
            _uiState.value = _uiState.value.copy(previewPageIndex = current + 1)
        }
    }

    fun previousPreviewPage() {
        val current = _uiState.value.previewPageIndex ?: return
        if (current - 1 >= 0) {
            _uiState.value = _uiState.value.copy(previewPageIndex = current - 1)
        }
    }

    fun openShareFormatSheet() {
        if (_uiState.value.selectedPageIndices.isEmpty()) {
            _uiState.value = _uiState.value.copy(userFeedbackMessage = "Please select at least one page to share")
            return
        }
        _uiState.value = _uiState.value.copy(showShareFormatSheet = true)
    }

    fun closeShareFormatSheet() {
        _uiState.value = _uiState.value.copy(showShareFormatSheet = false)
    }

    fun openEditorForSelection() {
        val selected = _uiState.value.selectedPageIndices.sorted()
        if (selected.isEmpty()) {
            _uiState.value = _uiState.value.copy(userFeedbackMessage = "Select pages first to edit")
            return
        }
        _uiState.value = _uiState.value.copy(
            showEditorDialog = true,
            editorSelectedIndices = selected,
            editorCurrentPageIndex = selected.first()
        )
    }

    fun openEditorForSinglePage(pageIndex: Int) {
        if (pageIndex in 0 until _uiState.value.pageCount) {
            _uiState.value = _uiState.value.copy(
                showEditorDialog = true,
                editorSelectedIndices = listOf(pageIndex),
                editorCurrentPageIndex = pageIndex
            )
        }
    }

    fun closeEditor() {
        _uiState.value = _uiState.value.copy(
            showEditorDialog = false,
            editorCurrentPageIndex = null,
            editorSelectedIndices = emptyList()
        )
    }

    fun setEditorCurrentPage(pageIndex: Int) {
        if (pageIndex in _uiState.value.editorSelectedIndices) {
            _uiState.value = _uiState.value.copy(editorCurrentPageIndex = pageIndex)
        }
    }

    fun savePageEdit(pageIndex: Int, editedBitmap: Bitmap) {
        val updatedMap = _uiState.value.editedPagesMap.toMutableMap()
        updatedMap[pageIndex] = editedBitmap
        _uiState.value = _uiState.value.copy(
            editedPagesMap = updatedMap,
            userFeedbackMessage = "Edits saved for Page ${pageIndex + 1}"
        )
    }

    fun resetPageEdit(pageIndex: Int) {
        val updatedMap = _uiState.value.editedPagesMap.toMutableMap()
        updatedMap.remove(pageIndex)
        _uiState.value = _uiState.value.copy(
            editedPagesMap = updatedMap,
            userFeedbackMessage = "Edits reset for Page ${pageIndex + 1}"
        )
    }

    fun resetAllEdits() {
        _uiState.value = _uiState.value.copy(
            editedPagesMap = emptyMap(),
            userFeedbackMessage = "All page edits reset"
        )
    }

    fun exportAndShare(context: Context, format: ShareFormat, specificPageIndices: List<Int>? = null) {
        val file = resolvedPdfFile ?: return
        val doc = _uiState.value.document ?: return
        val selectedIndices = (specificPageIndices ?: _uiState.value.selectedPageIndices.toList()).sorted()
        if (selectedIndices.isEmpty()) {
            _uiState.value = _uiState.value.copy(userFeedbackMessage = "Please select at least one page")
            return
        }

        closeShareFormatSheet()

        viewModelScope.launch(dispatchers.io) {
            when (format) {
                ShareFormat.PDF -> {
                    _uiState.value = _uiState.value.copy(
                        isExporting = true,
                        exportProgress = "Generating PDF (${selectedIndices.size} pages)..."
                    )

                    val exportDir = File(context.cacheDir, "exported_pdfs").apply { mkdirs() }
                    val cleanName = doc.displayName.substringBeforeLast(".")
                        .replace(Regex("[/\\\\:*?\"<>|]"), "_")
                        .ifBlank { "Exported" }
                    val pagesSuffix = if (selectedIndices.size == 1) {
                        "page_${selectedIndices.first() + 1}"
                    } else {
                        "${selectedIndices.size}_pages"
                    }
                    val targetPdf = File(exportDir, "${cleanName}_${pagesSuffix}_${System.currentTimeMillis()}.pdf")

                    val result = pdfPageEngine.exportSelectedPagesToPdf(
                        sourceFile = file,
                        selectedPageIndices = selectedIndices,
                        outputFile = targetPdf,
                        editedBitmaps = _uiState.value.editedPagesMap
                    )
                    if (result.isSuccess) {
                        val exportedFile = result.getOrThrow()
                        withContext(dispatchers.main) {
                            _uiState.value = _uiState.value.copy(
                                isExporting = false,
                                exportProgress = null,
                                userFeedbackMessage = "PDF generated successfully"
                            )
                            DocumentShareManager.shareDocument(
                                context = context,
                                uriString = exportedFile.absolutePath,
                                mimeType = "application/pdf",
                                displayName = targetPdf.name
                            )
                        }
                    } else {
                        _uiState.value = _uiState.value.copy(
                            isExporting = false,
                            exportProgress = null,
                            userFeedbackMessage = "Failed to export PDF: ${result.exceptionOrNull()?.localizedMessage ?: "Unknown error"}"
                        )
                    }
                }

                ShareFormat.JPEG -> {
                    _uiState.value = _uiState.value.copy(
                        isExporting = true,
                        exportProgress = "Rendering ${selectedIndices.size} JPEG image(s)..."
                    )

                    val exportDir = File(context.cacheDir, "exported_images/${System.currentTimeMillis()}").apply { mkdirs() }
                    val result = pdfPageEngine.exportSelectedPagesToImages(
                        sourceFile = file,
                        selectedPageIndices = selectedIndices,
                        outputDir = exportDir,
                        baseName = doc.displayName,
                        format = com.zenvora.app.data.local.pdf.ImageExportFormat.JPEG,
                        editedBitmaps = _uiState.value.editedPagesMap
                    )

                    if (result.isSuccess) {
                        val images = result.getOrThrow()
                        withContext(dispatchers.main) {
                            _uiState.value = _uiState.value.copy(
                                isExporting = false,
                                exportProgress = null,
                                userFeedbackMessage = "${images.size} JPEG image(s) prepared for sharing"
                            )
                            if (images.size == 1) {
                                DocumentShareManager.shareDocument(
                                    context = context,
                                    uriString = images.first().absolutePath,
                                    mimeType = "image/jpeg",
                                    displayName = images.first().name
                                )
                            } else {
                                DocumentShareManager.shareMultipleDocuments(
                                    context = context,
                                    uriStrings = images.map { it.absolutePath },
                                    mimeType = "image/jpeg",
                                    title = "Share ${images.size} Pages from ${doc.displayName}"
                                )
                            }
                        }
                    } else {
                        _uiState.value = _uiState.value.copy(
                            isExporting = false,
                            exportProgress = null,
                            userFeedbackMessage = "Failed to export images: ${result.exceptionOrNull()?.localizedMessage ?: "Unknown error"}"
                        )
                    }
                }

                ShareFormat.PNG -> {
                    _uiState.value = _uiState.value.copy(
                        isExporting = true,
                        exportProgress = "Rendering ${selectedIndices.size} PNG image(s)..."
                    )

                    val exportDir = File(context.cacheDir, "exported_images/${System.currentTimeMillis()}").apply { mkdirs() }
                    val result = pdfPageEngine.exportSelectedPagesToImages(
                        sourceFile = file,
                        selectedPageIndices = selectedIndices,
                        outputDir = exportDir,
                        baseName = doc.displayName,
                        format = com.zenvora.app.data.local.pdf.ImageExportFormat.PNG,
                        editedBitmaps = _uiState.value.editedPagesMap
                    )

                    if (result.isSuccess) {
                        val images = result.getOrThrow()
                        withContext(dispatchers.main) {
                            _uiState.value = _uiState.value.copy(
                                isExporting = false,
                                exportProgress = null,
                                userFeedbackMessage = "${images.size} PNG image(s) prepared for sharing"
                            )
                            if (images.size == 1) {
                                DocumentShareManager.shareDocument(
                                    context = context,
                                    uriString = images.first().absolutePath,
                                    mimeType = "image/png",
                                    displayName = images.first().name
                                )
                            } else {
                                DocumentShareManager.shareMultipleDocuments(
                                    context = context,
                                    uriStrings = images.map { it.absolutePath },
                                    mimeType = "image/png",
                                    title = "Share ${images.size} Pages from ${doc.displayName}"
                                )
                            }
                        }
                    } else {
                        _uiState.value = _uiState.value.copy(
                            isExporting = false,
                            exportProgress = null,
                            userFeedbackMessage = "Failed to export images: ${result.exceptionOrNull()?.localizedMessage ?: "Unknown error"}"
                        )
                    }
                }
            }
        }
    }

    fun extractSelectedPagesAsDocument(context: Context, customName: String? = null) {
        val file = resolvedPdfFile ?: return
        val doc = _uiState.value.document ?: return
        val selectedIndices = _uiState.value.selectedPageIndices.sorted()
        if (selectedIndices.isEmpty()) return

        viewModelScope.launch(dispatchers.io) {
            _uiState.value = _uiState.value.copy(
                isExporting = true,
                exportProgress = "Extracting ${selectedIndices.size} pages to new document..."
            )
            try {
                val exportDir = File(context.filesDir, "documents").apply { mkdirs() }
                val cleanBase = doc.displayName.substringBeforeLast(".")
                    .replace(Regex("[/\\\\:*?\"<>|]"), "_")
                    .ifBlank { "Extracted" }
                val baseName = customName?.takeIf { it.isNotBlank() } ?: "${cleanBase}_extracted"
                val targetPdf = File(exportDir, "${baseName}_${System.currentTimeMillis()}.pdf")

                val result = pdfPageEngine.exportSelectedPagesToPdf(
                    sourceFile = file,
                    selectedPageIndices = selectedIndices,
                    outputFile = targetPdf,
                    editedBitmaps = _uiState.value.editedPagesMap
                )
                if (result.isSuccess) {
                    val newPdf = result.getOrThrow()
                    val importRes = documentImporter.importFromUriResult(
                        context = context,
                        uri = Uri.fromFile(newPdf),
                        customDisplayName = "${baseName}.pdf",
                        folderId = doc.folderId
                    )
                    withContext(dispatchers.main) {
                        _uiState.value = _uiState.value.copy(
                            isExporting = false,
                            exportProgress = null,
                            isSelectionMode = false,
                            selectedPageIndices = emptySet(),
                            userFeedbackMessage = "Saved new document: ${baseName}.pdf"
                        )
                    }
                } else {
                    withContext(dispatchers.main) {
                        _uiState.value = _uiState.value.copy(
                            isExporting = false,
                            exportProgress = null,
                            userFeedbackMessage = "Failed to extract: ${result.exceptionOrNull()?.message ?: "Unknown error"}"
                        )
                    }
                }
            } catch (e: Exception) {
                withContext(dispatchers.main) {
                    _uiState.value = _uiState.value.copy(
                        isExporting = false,
                        exportProgress = null,
                        userFeedbackMessage = "Error: ${e.message}"
                    )
                }
            }
        }
    }

    fun deleteSelectedPages(context: Context) {
        val file = resolvedPdfFile ?: return
        val selectedIndices = _uiState.value.selectedPageIndices.sorted()
        if (selectedIndices.isEmpty()) return
        if (selectedIndices.size >= _uiState.value.pageCount) {
            _uiState.value = _uiState.value.copy(userFeedbackMessage = "Cannot delete all pages. A document must have at least 1 page.")
            return
        }

        viewModelScope.launch(dispatchers.io) {
            _uiState.value = _uiState.value.copy(
                isExporting = true,
                exportProgress = "Deleting ${selectedIndices.size} pages..."
            )
            try {
                val pdDoc = PDDocument.load(file)
                try {
                    // Remove pages from highest index to lowest so remaining indices don't shift
                    for (idx in selectedIndices.reversed()) {
                        if (idx in 0 until pdDoc.numberOfPages) {
                            pdDoc.removePage(idx)
                        }
                    }
                    pdDoc.save(file)
                } finally {
                    pdDoc.close()
                }

                // Invalidate disk and memory cache
                pdfPageEngine.evictCache()

                withContext(dispatchers.main) {
                    _uiState.value = _uiState.value.copy(
                        isExporting = false,
                        exportProgress = null,
                        isSelectionMode = false,
                        selectedPageIndices = emptySet(),
                        userFeedbackMessage = "Deleted ${selectedIndices.size} page(s)"
                    )
                    loadDocumentAndPages()
                }
            } catch (e: Exception) {
                withContext(dispatchers.main) {
                    _uiState.value = _uiState.value.copy(
                        isExporting = false,
                        exportProgress = null,
                        userFeedbackMessage = "Delete failed: ${e.message}"
                    )
                }
            }
        }
    }

    // Backward-compatible delegates
    fun exportAndSharePdf(context: Context) = exportAndShare(context, ShareFormat.PDF)
    fun exportAndShareImages(context: Context) = exportAndShare(context, ShareFormat.JPEG)

    fun getResolvedPdfFile(): File? = resolvedPdfFile

    val pageEngine: PdfPageEngine
        get() = pdfPageEngine

    fun clearFeedback() {
        _uiState.value = _uiState.value.copy(userFeedbackMessage = null)
    }

    fun scheduleExpiryReminder(
        context: Context,
        reminderType: String,
        expiryTimestamp: Long
    ) {
        val doc = _uiState.value.document ?: return
        viewModelScope.launch(dispatchers.io) {
            val reminder = DocumentReminderEntity(
                id = java.util.UUID.randomUUID().toString(),
                documentId = doc.id,
                documentTitle = doc.displayName,
                reminderType = reminderType,
                expiryTimestamp = expiryTimestamp
            )
            documentReminderDao.insertOrUpdate(reminder)
            DocumentExpiryReminderScheduler.scheduleReminder(context, reminder)
            withContext(dispatchers.main) {
                _uiState.value = _uiState.value.copy(userFeedbackMessage = "Offline expiry alert scheduled!")
            }
        }
    }
}
