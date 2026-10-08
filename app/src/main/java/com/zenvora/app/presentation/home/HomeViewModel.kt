package com.zenvora.app.presentation.home

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zenvora.app.core.util.DispatcherProvider
import com.zenvora.app.data.local.db.dao.CategoryDao
import com.zenvora.app.data.local.db.dao.DocumentDao
import com.zenvora.app.data.local.db.entity.CategoryEntity
import com.zenvora.app.data.local.db.entity.DocumentEntity
import com.zenvora.app.data.local.storage.DocumentImporter
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HomeUiState(
    val recentDocuments: List<DocumentEntity> = emptyList(),
    val favoriteDocuments: List<DocumentEntity> = emptyList(),
    val categories: List<CategoryEntity> = emptyList(),
    val categoryCounts: Map<String, Int> = emptyMap(),
    val totalCount: Int = 0,
    val searchQuery: String = "",
    val searchResults: List<DocumentEntity> = emptyList(),
    val isImporting: Boolean = false,
    val isLoading: Boolean = false
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val documentDao: DocumentDao,
    private val categoryDao: CategoryDao,
    private val documentImporter: DocumentImporter,
    private val dispatchers: DispatcherProvider
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    private val _isImporting = MutableStateFlow(false)

    val uiState: StateFlow<HomeUiState> = combine(
        documentDao.getAllDocuments(),
        categoryDao.getAllCategories(),
        _searchQuery,
        _isImporting
    ) { documents, categories, query, isImporting ->
        val favorites = documents.filter { it.isFavorite }
        val searchResults = if (query.isNotBlank()) {
            documents.filter {
                it.displayName.contains(query, ignoreCase = true) ||
                it.originalName.contains(query, ignoreCase = true) ||
                (it.extractedText?.contains(query, ignoreCase = true) == true)
            }
        } else {
            emptyList()
        }

        val counts = documents.groupBy { it.categoryId.lowercase() }.mapValues { it.value.size }

        HomeUiState(
            recentDocuments = documents.take(6),
            favoriteDocuments = favorites.take(6),
            categories = categories,
            categoryCounts = counts,
            totalCount = documents.size,
            searchQuery = query,
            searchResults = searchResults,
            isImporting = isImporting,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HomeUiState(isLoading = true)
    )

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
    }

    fun toggleFavorite(documentId: String, currentFavorite: Boolean) {
        viewModelScope.launch(dispatchers.io) {
            documentDao.setFavorite(documentId, !currentFavorite)
        }
    }

    fun importDocument(context: Context, uri: Uri) {
        viewModelScope.launch(dispatchers.io) {
            _isImporting.value = true
            try {
                documentImporter.importFromUri(context, uri)
            } finally {
                _isImporting.value = false
            }
        }
    }
}
