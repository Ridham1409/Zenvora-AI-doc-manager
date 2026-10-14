package com.zenvora.app.presentation.detail

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zenvora.app.core.util.DispatcherProvider
import com.zenvora.app.core.util.OcrEngine
import com.zenvora.app.data.local.db.dao.CategoryDao
import com.zenvora.app.data.local.db.dao.DocumentDao
import com.zenvora.app.data.local.db.entity.CategoryEntity
import com.zenvora.app.data.local.db.entity.DocumentEntity
import com.zenvora.app.data.local.storage.FileStorageManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DocumentDetailUiState(
    val document: DocumentEntity? = null,
    val categories: List<CategoryEntity> = emptyList(),
    val isLoading: Boolean = true,
    val isOcrRunning: Boolean = false,
    val ocrErrorMessage: String? = null
)

@HiltViewModel
class DocumentDetailViewModel @Inject constructor(
    private val documentDao: DocumentDao,
    private val categoryDao: CategoryDao,
    private val fileStorageManager: FileStorageManager,
    private val storageManager: com.zenvora.app.data.local.storage.DocumentStorageManager,
    private val ocrEngine: OcrEngine,
    private val dispatchers: DispatcherProvider,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    val documentId: String = checkNotNull(savedStateHandle["documentId"])

    private val _isOcrRunning = MutableStateFlow(false)
    private val _ocrErrorMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<DocumentDetailUiState> = combine(
        documentDao.observeDocumentById(documentId),
        categoryDao.getAllCategories(),
        _isOcrRunning,
        _ocrErrorMessage
    ) { doc, categories, isOcrRunning, ocrErrorMessage ->
        DocumentDetailUiState(
            document = doc,
            categories = categories,
            isLoading = false,
            isOcrRunning = isOcrRunning,
            ocrErrorMessage = ocrErrorMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DocumentDetailUiState(isLoading = true)
    )

    fun toggleFavorite() {
        val current = uiState.value.document ?: return
        viewModelScope.launch(dispatchers.io) {
            documentDao.setFavorite(current.id, !current.isFavorite)
        }
    }

    fun renameTitle(newTitle: String) {
        val current = uiState.value.document ?: return
        if (newTitle.isBlank() || newTitle == current.displayName) return
        viewModelScope.launch(dispatchers.io) {
            documentDao.updateTitle(current.id, newTitle.trim(), System.currentTimeMillis())
        }
    }

    fun updateCategory(newCategoryId: String) {
        val current = uiState.value.document ?: return
        viewModelScope.launch(dispatchers.io) {
            documentDao.updateCategory(current.id, newCategoryId)
        }
    }

    fun deleteDocument(onDeleted: () -> Unit) {
        val current = uiState.value.document ?: return
        viewModelScope.launch(dispatchers.io) {
            storageManager.deleteDocumentStorage(current)
            fileStorageManager.deleteFile(current.uriString)
            documentDao.deleteDocument(current)
            launch(dispatchers.main) {
                onDeleted()
            }
        }
    }

    fun extractOcr() {
        val current = uiState.value.document ?: return
        if (_isOcrRunning.value) return

        viewModelScope.launch(dispatchers.io) {
            _isOcrRunning.value = true
            _ocrErrorMessage.value = null
            try {
                val resolution = storageManager.resolveDocumentFile(current)
                val uri = when (resolution) {
                    is com.zenvora.app.data.local.storage.DocumentFileResolution.Success -> Uri.fromFile(resolution.file)
                    else -> Uri.parse(current.uriString)
                }
                val result = ocrEngine.analyzeDocument(uri).getOrNull()
                if (result != null && result.extractedText.isNotBlank()) {
                    val updated = current.copy(
                        extractedText = result.extractedText,
                        confidenceScore = result.confidenceScore,
                        modifiedAt = System.currentTimeMillis()
                    )
                    documentDao.updateDocument(updated)
                } else {
                    _ocrErrorMessage.value = "No readable text found in this document."
                }
            } catch (e: Exception) {
                _ocrErrorMessage.value = "OCR processing failed: ${e.message}"
            } finally {
                _isOcrRunning.value = false
            }
        }
    }

    fun clearOcrError() {
        _ocrErrorMessage.value = null
    }
}
