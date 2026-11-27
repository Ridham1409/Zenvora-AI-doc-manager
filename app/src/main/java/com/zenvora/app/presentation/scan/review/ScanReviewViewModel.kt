package com.zenvora.app.presentation.scan.review

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zenvora.app.core.util.DispatcherProvider
import com.zenvora.app.core.util.DocumentScanProcessor
import com.zenvora.app.core.util.ScanCropPreset
import com.zenvora.app.core.util.ScanFilterMode
import com.zenvora.app.data.local.db.dao.FolderDao
import com.zenvora.app.data.local.db.entity.FolderEntity
import com.zenvora.app.data.local.storage.DocumentImporter
import com.zenvora.app.data.local.storage.ImportResult
import com.zenvora.app.presentation.scan.scanner.ScanSessionRepository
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
import java.util.UUID
import androidx.compose.ui.geometry.Offset
import com.zenvora.app.core.util.ImageOrientationHelper
import javax.inject.Inject

/**
 * An individual review page within the active scanning session.
 */
data class ReviewPage(
    val id: String = UUID.randomUUID().toString(),
    val sourceFile: File,
    val rawOriginalFile: File? = null,
    val detectedCorners: List<Offset>? = null,
    var rotation: Int = 0,
    var filter: ScanFilterMode = ScanFilterMode.DOCUMENT_CLEAN,
    var cropPreset: ScanCropPreset = ScanCropPreset.FULL_FRAME,
    var keepBackground: Boolean = false,
    var baseBitmap: Bitmap? = null,
    var editedBitmap: Bitmap? = null,
    var thumbnailBitmap: Bitmap? = null
)

data class ScanReviewUiState(
    val pages: List<ReviewPage> = emptyList(),
    val activePageIndex: Int = 0,
    val isProcessing: Boolean = false,
    val isSaving: Boolean = false,
    val showSaveSheet: Boolean = false,
    val showCropDialog: Boolean = false,
    val showDiscardConfirm: Boolean = false,
    val availableFolders: List<FolderEntity> = emptyList(),
    val savedDocumentId: String? = null,
    val errorMessage: String? = null
)

@HiltViewModel
class ScanReviewViewModel @Inject constructor(
    private val documentImporter: DocumentImporter,
    private val folderDao: FolderDao,
    private val dispatchers: DispatcherProvider
) : ViewModel() {

    private val _uiState = MutableStateFlow(ScanReviewUiState())
    val uiState: StateFlow<ScanReviewUiState> = _uiState.asStateFlow()

    init {
        loadSessionPages()
        loadFolders()
    }

    private fun loadSessionPages() {
        val sessionItems = ScanSessionRepository.pages
        val reviewPages = sessionItems.map { item ->
            ReviewPage(
                sourceFile = item.file,
                rawOriginalFile = item.rawOriginalFile,
                detectedCorners = item.detectedCorners,
                thumbnailBitmap = item.thumbnailBitmap
            )
        }
        val targetIndex = (reviewPages.size - 1).coerceAtLeast(0)
        _uiState.value = _uiState.value.copy(
            pages = reviewPages,
            activePageIndex = targetIndex
        )
        if (reviewPages.isNotEmpty()) {
            processActivePage(targetIndex)
        }
    }

    private fun loadFolders() {
        viewModelScope.launch(dispatchers.io) {
            folderDao.getAllFolders().collect { folders ->
                _uiState.value = _uiState.value.copy(availableFolders = folders)
            }
        }
    }

    fun selectPage(index: Int) {
        if (index in _uiState.value.pages.indices) {
            _uiState.value = _uiState.value.copy(activePageIndex = index)
            processActivePage(index)
        }
    }

    private fun processActivePage(index: Int) {
        val pages = _uiState.value.pages
        if (index !in pages.indices) return
        val page = pages[index]

        viewModelScope.launch(dispatchers.default) {
            _uiState.value = _uiState.value.copy(isProcessing = true)

            // CRITICAL FIX: Always resolve from immutable baseBitmap or sourceFile.
            // Never re-process editedBitmap so filter changes replace cleanly without cumulative degradation.
            val base = page.baseBitmap ?: ImageOrientationHelper.decodeOrientedBitmap(page.sourceFile)
            if (base != null) {
                val processed = DocumentScanProcessor.processDocumentImage(
                    source = base,
                    rotationDegrees = page.rotation,
                    preset = page.cropPreset,
                    filter = page.filter
                )

                val thumbScale = 200f / maxOf(processed.width, processed.height)
                val thumb = Bitmap.createScaledBitmap(
                    processed,
                    (processed.width * thumbScale).toInt().coerceAtLeast(1),
                    (processed.height * thumbScale).toInt().coerceAtLeast(1),
                    true
                )

                val updatedPages = _uiState.value.pages.toMutableList()
                val updatedPage = updatedPages[index].copy(
                    thumbnailBitmap = thumb
                )
                // Retain un-filtered base and cache rendered display preview
                updatedPage.baseBitmap = base
                updatedPage.editedBitmap = processed
                updatedPages[index] = updatedPage

                _uiState.value = _uiState.value.copy(
                    pages = updatedPages,
                    isProcessing = false
                )
            } else {
                _uiState.value = _uiState.value.copy(isProcessing = false)
            }
        }
    }

    fun setFilter(filter: ScanFilterMode) {
        val idx = _uiState.value.activePageIndex
        val pages = _uiState.value.pages.toMutableList()
        if (idx in pages.indices) {
            pages[idx].filter = filter
            _uiState.value = _uiState.value.copy(pages = pages)
            processActivePage(idx)
        }
    }

    fun rotateActivePageLeft() {
        val idx = _uiState.value.activePageIndex
        val pages = _uiState.value.pages.toMutableList()
        if (idx in pages.indices) {
            pages[idx].rotation = (pages[idx].rotation - 90 + 360) % 360
            _uiState.value = _uiState.value.copy(pages = pages)
            processActivePage(idx)
        }
    }

    fun rotateActivePageRight() {
        val idx = _uiState.value.activePageIndex
        val pages = _uiState.value.pages.toMutableList()
        if (idx in pages.indices) {
            pages[idx].rotation = (pages[idx].rotation + 90) % 360
            _uiState.value = _uiState.value.copy(pages = pages)
            processActivePage(idx)
        }
    }

    fun rotateActivePage() {
        rotateActivePageRight()
    }

    fun applyCrop(croppedBitmap: Bitmap) {
        val idx = _uiState.value.activePageIndex
        val pages = _uiState.value.pages.toMutableList()
        if (idx in pages.indices) {
            val targetPage = pages[idx]
            // Cropped bitmap becomes the new immutable base image (rotation already baked in by InteractiveCropDialog)
            targetPage.baseBitmap = croppedBitmap
            targetPage.rotation = 0
            targetPage.cropPreset = ScanCropPreset.FREE_CROP
            _uiState.value = _uiState.value.copy(pages = pages, showCropDialog = false)

            // Persist cropped output cleanly to sourceFile so disk copy matches crop & aspect ratio
            viewModelScope.launch(dispatchers.io) {
                ImageOrientationHelper.saveBitmapNormalized(croppedBitmap, targetPage.sourceFile, quality = 95)
            }
            processActivePage(idx)
        }
    }

    fun resetActivePage() {
        val idx = _uiState.value.activePageIndex
        val pages = _uiState.value.pages.toMutableList()
        if (idx in pages.indices) {
            val page = pages[idx]
            val baseFile = page.rawOriginalFile ?: page.sourceFile
            val baseBmp = ImageOrientationHelper.decodeOrientedBitmap(baseFile)
            pages[idx] = page.copy(
                rotation = 0,
                filter = ScanFilterMode.DOCUMENT_CLEAN,
                cropPreset = ScanCropPreset.FULL_FRAME,
                baseBitmap = baseBmp,
                editedBitmap = null
            )
            _uiState.value = _uiState.value.copy(pages = pages)
            processActivePage(idx)
        }
    }

    fun deleteActivePage() {
        val idx = _uiState.value.activePageIndex
        val pages = _uiState.value.pages.toMutableList()
        if (idx in pages.indices) {
            pages.removeAt(idx)
            ScanSessionRepository.removePage(idx)
            val newIdx = idx.coerceAtMost(maxOf(0, pages.size - 1))
            _uiState.value = _uiState.value.copy(
                pages = pages,
                activePageIndex = newIdx
            )
            if (pages.isNotEmpty()) {
                processActivePage(newIdx)
            }
        }
    }

    fun movePage(fromIndex: Int, toIndex: Int) {
        val pages = _uiState.value.pages.toMutableList()
        if (fromIndex in pages.indices && toIndex in pages.indices && fromIndex != toIndex) {
            val item = pages.removeAt(fromIndex)
            pages.add(toIndex, item)
            ScanSessionRepository.movePage(fromIndex, toIndex)
            _uiState.value = _uiState.value.copy(
                pages = pages,
                activePageIndex = toIndex
            )
        }
    }

    fun toggleKeepBackground() {
        val idx = _uiState.value.activePageIndex
        val pages = _uiState.value.pages.toMutableList()
        if (idx in pages.indices) {
            val page = pages[idx]
            val newKeep = !page.keepBackground
            pages[idx] = page.copy(keepBackground = newKeep)
            val baseFile = if (newKeep && page.rawOriginalFile != null && page.rawOriginalFile.exists()) {
                page.rawOriginalFile
            } else {
                page.sourceFile
            }
            pages[idx].baseBitmap = ImageOrientationHelper.decodeOrientedBitmap(baseFile)
            _uiState.value = _uiState.value.copy(pages = pages)
            processActivePage(idx)
        }
    }

    fun setShowSaveSheet(show: Boolean) {
        _uiState.value = _uiState.value.copy(showSaveSheet = show)
    }

    fun setShowCropDialog(show: Boolean) {
        _uiState.value = _uiState.value.copy(showCropDialog = show)
    }

    fun setShowDiscardConfirm(show: Boolean) {
        _uiState.value = _uiState.value.copy(showDiscardConfirm = show)
    }

    fun discardSession() {
        ScanSessionRepository.clear()
        _uiState.value = _uiState.value.copy(pages = emptyList(), showDiscardConfirm = false)
    }

    /**
     * Synthesizes and saves all scanned pages as a high-fidelity PDF or images.
     */
    fun saveSession(
        context: Context,
        customTitle: String?,
        folderId: String?,
        asImages: Boolean = false,
        onSuccess: (String) -> Unit
    ) {
        val pages = _uiState.value.pages
        if (pages.isEmpty()) return

        _uiState.value = _uiState.value.copy(isSaving = true, errorMessage = null)

        viewModelScope.launch(dispatchers.io) {
            try {
                val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
                val baseTitle = if (!customTitle.isNullOrBlank()) customTitle else "Scan_$timeStamp"

                if (asImages) {
                    // Save as individual images
                    var lastDocId = ""
                    for ((index, page) in pages.withIndex()) {
                        val base = page.baseBitmap ?: ImageOrientationHelper.decodeOrientedBitmap(page.sourceFile)
                        val finalBitmap = if (base != null) {
                            DocumentScanProcessor.processDocumentImage(
                                source = base,
                                rotationDegrees = page.rotation,
                                preset = page.cropPreset,
                                filter = page.filter
                            )
                        } else page.editedBitmap

                        if (finalBitmap != null) {
                            val imgFile = File(context.cacheDir, "${baseTitle}_page_${index + 1}.jpg")
                            ImageOrientationHelper.saveBitmapNormalized(finalBitmap, imgFile)
                            val res = documentImporter.importFromUriResult(
                                context = context,
                                uri = Uri.fromFile(imgFile),
                                customDisplayName = "${baseTitle}_page_${index + 1}.jpg",
                                folderId = folderId
                            )
                            if (res is ImportResult.Success) {
                                lastDocId = res.document.id
                            }
                        }
                    }
                    withContext(dispatchers.main) {
                        _uiState.value = _uiState.value.copy(isSaving = false, savedDocumentId = lastDocId)
                        ScanSessionRepository.clear()
                        onSuccess(lastDocId)
                    }
                } else {
                    // Save as Multi-Page PDF
                    val pdfFile = File(context.cacheDir, "$baseTitle.pdf")
                    val pageSources = mutableListOf<DocumentScanProcessor.ScanPageSource>()
                    val tempFiles = mutableListOf<File>()

                    for ((index, page) in pages.withIndex()) {
                        val base = page.baseBitmap ?: ImageOrientationHelper.decodeOrientedBitmap(page.sourceFile)
                        val finalBitmap = if (base != null) {
                            DocumentScanProcessor.processDocumentImage(
                                source = base,
                                rotationDegrees = page.rotation,
                                preset = page.cropPreset,
                                filter = page.filter
                            )
                        } else page.editedBitmap

                        if (finalBitmap != null) {
                            val tempFile = File(context.cacheDir, "scan_page_${index + 1}_${System.currentTimeMillis()}.jpg")
                            ImageOrientationHelper.saveBitmapNormalized(finalBitmap, tempFile)
                            tempFiles.add(tempFile)
                            pageSources.add(
                                DocumentScanProcessor.ScanPageSource(
                                    sourceUri = Uri.fromFile(tempFile),
                                    rotationDegrees = 0,
                                    preset = ScanCropPreset.FULL_FRAME,
                                    filter = ScanFilterMode.ORIGINAL
                                )
                            )
                        }
                    }

                    val res = DocumentScanProcessor.createMultiPagePdfFromPageSources(
                        context = context,
                        pages = pageSources,
                        outputFile = pdfFile
                    )

                    // Clean up intermediate temp files
                    tempFiles.forEach { try { it.delete() } catch (_: Exception) {} }

                    if (res.isSuccess) {
                        val imported = documentImporter.importFromUriResult(
                            context = context,
                            uri = Uri.fromFile(pdfFile),
                            customDisplayName = "$baseTitle.pdf",
                            folderId = folderId
                        )

                        withContext(dispatchers.main) {
                            _uiState.value = _uiState.value.copy(isSaving = false)
                            if (imported is ImportResult.Success) {
                                ScanSessionRepository.clear()
                                onSuccess(imported.document.id)
                            } else {
                                _uiState.value = _uiState.value.copy(
                                    errorMessage = "Saved PDF, but failed to import into library."
                                )
                            }
                        }
                    } else {
                        withContext(dispatchers.main) {
                            _uiState.value = _uiState.value.copy(
                                isSaving = false,
                                errorMessage = "Failed to generate PDF: ${res.exceptionOrNull()?.message}"
                            )
                        }
                    }
                }
            } catch (e: Exception) {
                withContext(dispatchers.main) {
                    _uiState.value = _uiState.value.copy(
                        isSaving = false,
                        errorMessage = "Save error: ${e.message}"
                    )
                }
            }
        }
    }
}

private fun String?.prematureBlank(): Boolean = this == null || this.trim().isEmpty()
