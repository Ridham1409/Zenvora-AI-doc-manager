package com.zenvora.app.presentation.detail

import android.content.Context
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zenvora.app.core.reminder.DocumentExpiryReminderScheduler
import com.zenvora.app.core.util.DispatcherProvider
import com.zenvora.app.core.util.OcrEngine
import com.zenvora.app.data.local.db.dao.CategoryDao
import com.zenvora.app.data.local.db.dao.DocumentDao
import com.zenvora.app.data.local.db.dao.DocumentReminderDao
import com.zenvora.app.data.local.db.entity.CategoryEntity
import com.zenvora.app.data.local.db.entity.DocumentEntity
import com.zenvora.app.data.local.db.entity.DocumentReminderEntity
import com.zenvora.app.data.local.storage.FileStorageManager
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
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
    val activeReminders: List<DocumentReminderEntity> = emptyList(),
    val isLoading: Boolean = true,
    val isOcrRunning: Boolean = false,
    val ocrErrorMessage: String? = null
)

@HiltViewModel
class DocumentDetailViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val documentDao: DocumentDao,
    private val categoryDao: CategoryDao,
    private val documentReminderDao: DocumentReminderDao,
    private val fileStorageManager: FileStorageManager,
    private val storageManager: com.zenvora.app.data.local.storage.DocumentStorageManager,
    private val recycleBinManager: com.zenvora.app.data.local.storage.RecycleBinManager,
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
        documentReminderDao.getActiveReminders(),
        _isOcrRunning,
        _ocrErrorMessage
    ) { doc, categories, allReminders, isOcrRunning, ocrErrorMessage ->
        val docReminders = allReminders.filter { it.documentId == documentId }
        DocumentDetailUiState(
            document = doc,
            categories = categories,
            activeReminders = docReminders,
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
        recycleBinManager.moveToRecycleBin(current) {
            onDeleted()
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
                    com.zenvora.app.core.telemetry.UserTelemetryManager.incrementOcrSuccess()
                    val updated = current.copy(
                        extractedText = result.extractedText,
                        confidenceScore = result.confidenceScore,
                        modifiedAt = System.currentTimeMillis()
                    )
                    documentDao.updateDocument(updated)
                    com.zenvora.app.core.reminder.DocumentExpiryAutoDetector.detectAndScheduleIfFound(
                        context = appContext,
                        document = updated,
                        showToast = true
                    )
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

    fun scheduleExpiryReminder(
        context: Context,
        reminderType: String,
        expiryTimestamp: Long
    ) {
        val doc = uiState.value.document ?: return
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
        }
    }

    fun cancelExpiryReminder(context: Context, reminderId: String) {
        viewModelScope.launch(dispatchers.io) {
            DocumentExpiryReminderScheduler.cancelReminder(context, reminderId)
            documentReminderDao.deleteReminder(reminderId)
        }
    }
}
