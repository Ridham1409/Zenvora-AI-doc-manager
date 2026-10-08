package com.zenvora.app.presentation.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zenvora.app.core.util.DispatcherProvider
import com.zenvora.app.data.local.db.dao.CategoryDao
import com.zenvora.app.data.local.db.dao.DocumentDao
import com.zenvora.app.data.local.db.entity.CategoryEntity
import com.zenvora.app.data.local.db.entity.DocumentEntity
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
    val isLoading: Boolean = true
)

@HiltViewModel
class DocumentDetailViewModel @Inject constructor(
    private val documentDao: DocumentDao,
    private val categoryDao: CategoryDao,
    private val dispatchers: DispatcherProvider,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    val documentId: String = checkNotNull(savedStateHandle["documentId"])

    val uiState: StateFlow<DocumentDetailUiState> = combine(
        documentDao.observeDocumentById(documentId),
        categoryDao.getAllCategories()
    ) { doc, categories ->
        DocumentDetailUiState(
            document = doc,
            categories = categories,
            isLoading = false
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
            documentDao.deleteDocument(current)
            launch(dispatchers.main) {
                onDeleted()
            }
        }
    }
}
