package com.zenvora.app.presentation.review

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zenvora.app.core.util.DispatcherProvider
import com.zenvora.app.data.local.db.dao.DocumentDao
import com.zenvora.app.data.local.db.entity.DocumentEntity
import com.zenvora.app.data.scan.DocCategory
import com.zenvora.app.data.scan.DocumentScanManager
import com.zenvora.app.data.scan.categoryId
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID
import javax.inject.Inject

data class UnclassifiedDocItem(
    val id: String,
    val uriString: String,
    val filePath: String,
    val displayName: String,
    val sizeBytes: Long,
    val extension: String,
    val isFromRoomDb: Boolean = false
)

data class ReviewUiState(
    val items: List<UnclassifiedDocItem> = emptyList(),
    val totalCount: Int = 0,
    val reviewedCount: Int = 0,
    val isCompleted: Boolean = false,
    val isLoading: Boolean = true
)

@HiltViewModel
class ReviewDocumentsViewModel @Inject constructor(
    private val documentDao: DocumentDao,
    private val documentScanManager: DocumentScanManager,
    private val dispatchers: DispatcherProvider
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReviewUiState())
    val uiState: StateFlow<ReviewUiState> = _uiState.asStateFlow()

    init {
        loadUnclassifiedDocuments()
    }

    fun loadUnclassifiedDocuments() {
        viewModelScope.launch(dispatchers.io) {
            val scannedUnclassified = documentScanManager.needsReviewFiles.value.map { scanned ->
                UnclassifiedDocItem(
                    id = UUID.randomUUID().toString(),
                    uriString = Uri.fromFile(File(scanned.path)).toString(),
                    filePath = scanned.path,
                    displayName = scanned.name,
                    sizeBytes = scanned.size,
                    extension = scanned.extension,
                    isFromRoomDb = false
                )
            }

            // Also include documents in Room DB that are categorized as "other"
            val roomOtherDocs = documentDao.getDocumentsByCategory("other").firstOrNull() ?: emptyList()
            val existingRoomItems = roomOtherDocs.map { doc ->
                UnclassifiedDocItem(
                    id = doc.id,
                    uriString = doc.uriString,
                    filePath = Uri.parse(doc.uriString).path ?: doc.uriString,
                    displayName = doc.displayName,
                    sizeBytes = doc.sizeBytes,
                    extension = doc.displayName.substringAfterLast('.', "pdf").lowercase(),
                    isFromRoomDb = true
                )
            }

            // De-duplicate by URI/path
            val combined = (scannedUnclassified + existingRoomItems).distinctBy { it.uriString }
            val count = combined.size

            _uiState.value = ReviewUiState(
                items = combined,
                totalCount = count,
                reviewedCount = 0,
                isCompleted = count == 0,
                isLoading = false
            )
        }
    }

    fun classifyDocument(item: UnclassifiedDocItem, category: DocCategory) {
        viewModelScope.launch(dispatchers.io) {
            if (item.isFromRoomDb) {
                documentDao.updateCategory(item.id, category.categoryId)
            } else {
                val now = System.currentTimeMillis()
                val mimeType = when (item.extension.lowercase()) {
                    "pdf" -> "application/pdf"
                    "jpg", "jpeg" -> "image/jpeg"
                    "png" -> "image/png"
                    "webp" -> "image/webp"
                    else -> "application/octet-stream"
                }
                val entity = DocumentEntity(
                    id = item.id,
                    uriString = item.uriString,
                    displayName = item.displayName,
                    originalName = item.displayName,
                    mimeType = mimeType,
                    sizeBytes = item.sizeBytes,
                    categoryId = category.categoryId,
                    isFavorite = false,
                    createdAt = now,
                    modifiedAt = now,
                    processingStatus = "COMPLETED",
                    isDerived = false,
                    confidenceScore = 1.0f
                )
                try {
                    documentDao.insertDocument(entity)
                    com.zenvora.app.core.telemetry.UserTelemetryManager.recordDocumentAdded(entity.displayName, entity.categoryId)
                } catch (_: Exception) {}
                documentScanManager.removeNeedsReviewFile(item.filePath)
            }

            advanceReview(item.id)
        }
    }

    fun skipDocument(item: UnclassifiedDocItem) {
        viewModelScope.launch(dispatchers.io) {
            if (!item.isFromRoomDb) {
                val now = System.currentTimeMillis()
                val mimeType = when (item.extension.lowercase()) {
                    "pdf" -> "application/pdf"
                    "jpg", "jpeg" -> "image/jpeg"
                    "png" -> "image/png"
                    "webp" -> "image/webp"
                    else -> "application/octet-stream"
                }
                val entity = DocumentEntity(
                    id = item.id,
                    uriString = item.uriString,
                    displayName = item.displayName,
                    originalName = item.displayName,
                    mimeType = mimeType,
                    sizeBytes = item.sizeBytes,
                    categoryId = "other",
                    isFavorite = false,
                    createdAt = now,
                    modifiedAt = now,
                    processingStatus = "COMPLETED",
                    isDerived = false,
                    confidenceScore = 0.5f
                )
                try {
                    documentDao.insertDocument(entity)
                    com.zenvora.app.core.telemetry.UserTelemetryManager.recordDocumentAdded(entity.displayName, entity.categoryId)
                } catch (_: Exception) {}
                documentScanManager.removeNeedsReviewFile(item.filePath)
            }

            advanceReview(item.id)
        }
    }

    private fun advanceReview(itemId: String) {
        val current = _uiState.value
        val updatedItems = current.items.filterNot { it.id == itemId }
        val newReviewed = current.reviewedCount + 1
        val completed = updatedItems.isEmpty()

        _uiState.value = current.copy(
            items = updatedItems,
            reviewedCount = newReviewed,
            isCompleted = completed
        )
    }
}
