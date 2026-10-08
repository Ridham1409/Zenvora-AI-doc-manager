package com.zenvora.app.presentation.documents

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

enum class SortOption(val label: String) {
    DATE_DESC("Newest first"),
    DATE_ASC("Oldest first"),
    NAME_ASC("Name (A-Z)"),
    SIZE_DESC("Size (Largest)")
}

data class DocumentsUiState(
    val documents: List<DocumentEntity> = emptyList(),
    val categories: List<CategoryEntity> = emptyList(),
    val selectedCategoryId: String? = null,
    val searchQuery: String = "",
    val showOnlyFavorites: Boolean = false,
    val sortOption: SortOption = SortOption.DATE_DESC,
    val isGridView: Boolean = false,
    val isImporting: Boolean = false,
    val isLoading: Boolean = false
)

@HiltViewModel
class DocumentsViewModel @Inject constructor(
    private val documentDao: DocumentDao,
    private val categoryDao: CategoryDao,
    private val documentImporter: DocumentImporter,
    private val dispatchers: DispatcherProvider
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    private val _selectedCategoryId = MutableStateFlow<String?>(null)
    private val _showOnlyFavorites = MutableStateFlow(false)
    private val _sortOption = MutableStateFlow(SortOption.DATE_DESC)
    private val _isGridView = MutableStateFlow(false)
    private val _isImporting = MutableStateFlow(false)

    val uiState: StateFlow<DocumentsUiState> = combine(
        documentDao.getAllDocuments(),
        categoryDao.getAllCategories(),
        _searchQuery,
        _selectedCategoryId,
        _showOnlyFavorites,
        _sortOption,
        _isGridView,
        _isImporting
    ) { args: Array<Any?> ->
        @Suppress("UNCHECKED_CAST")
        val allDocs = args[0] as List<DocumentEntity>
        @Suppress("UNCHECKED_CAST")
        val categories = args[1] as List<CategoryEntity>
        val query = args[2] as String
        val categoryId = args[3] as String?
        val onlyFavorites = args[4] as Boolean
        val sort = args[5] as SortOption
        val isGrid = args[6] as Boolean
        val isImporting = args[7] as Boolean

        var filtered = allDocs

        // Category filter
        if (categoryId != null) {
            filtered = filtered.filter { it.categoryId.equals(categoryId, ignoreCase = true) }
        }

        // Favorites filter
        if (onlyFavorites) {
            filtered = filtered.filter { it.isFavorite }
        }

        // Search query filter
        if (query.isNotBlank()) {
            filtered = filtered.filter {
                it.displayName.contains(query, ignoreCase = true) ||
                it.originalName.contains(query, ignoreCase = true) ||
                (it.extractedText?.contains(query, ignoreCase = true) == true)
            }
        }

        // Sort
        filtered = when (sort) {
            SortOption.DATE_DESC -> filtered.sortedByDescending { it.createdAt }
            SortOption.DATE_ASC -> filtered.sortedBy { it.createdAt }
            SortOption.NAME_ASC -> filtered.sortedBy { it.displayName.lowercase() }
            SortOption.SIZE_DESC -> filtered.sortedByDescending { it.sizeBytes }
        }

        DocumentsUiState(
            documents = filtered,
            categories = categories,
            selectedCategoryId = categoryId,
            searchQuery = query,
            showOnlyFavorites = onlyFavorites,
            sortOption = sort,
            isGridView = isGrid,
            isImporting = isImporting,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DocumentsUiState(isLoading = true)
    )

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
    }

    fun onSelectCategory(categoryId: String?) {
        _selectedCategoryId.value = categoryId
    }

    fun onToggleFavoritesOnly() {
        _showOnlyFavorites.value = !_showOnlyFavorites.value
    }

    fun onSetSortOption(option: SortOption) {
        _sortOption.value = option
    }

    fun onToggleViewMode() {
        _isGridView.value = !_isGridView.value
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
