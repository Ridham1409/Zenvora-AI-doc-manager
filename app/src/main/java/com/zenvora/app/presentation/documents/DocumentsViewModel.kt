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
    DATE_DESC("Date Modified"),
    DATE_ASC("Oldest first"),
    NAME_ASC("Name (A-Z)"),
    SIZE_DESC("Size (Largest)")
}

enum class DocumentTab {
    ALL,
    FAVORITES,
    RECENT
}

data class DocumentsUiState(
    val documents: List<DocumentEntity> = emptyList(),
    val categories: List<CategoryEntity> = emptyList(),
    val selectedCategoryId: String? = null,
    val searchQuery: String = "",
    val showOnlyFavorites: Boolean = false,
    val selectedTab: DocumentTab = DocumentTab.ALL,
    val sortOption: SortOption = SortOption.DATE_DESC,
    val isGridView: Boolean = false,
    val isImporting: Boolean = false,
    val isLoading: Boolean = false,
    val showAiBanner: Boolean = true,
    val totalCount: Int = 0,
    val favoritesCount: Int = 0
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
    private val _selectedTab = MutableStateFlow(DocumentTab.ALL)
    private val _sortOption = MutableStateFlow(SortOption.DATE_DESC)
    private val _isGridView = MutableStateFlow(false)
    private val _isImporting = MutableStateFlow(false)
    private val _showAiBanner = MutableStateFlow(true)

    val uiState: StateFlow<DocumentsUiState> = combine(
        documentDao.getAllDocuments(),
        categoryDao.getAllCategories(),
        _searchQuery,
        _selectedCategoryId,
        _selectedTab,
        _sortOption,
        _isGridView,
        _isImporting,
        _showAiBanner
    ) { args: Array<Any?> ->
        @Suppress("UNCHECKED_CAST")
        val allDocs = args[0] as List<DocumentEntity>
        @Suppress("UNCHECKED_CAST")
        val categories = args[1] as List<CategoryEntity>
        val query = args[2] as String
        val categoryId = args[3] as String?
        val tab = args[4] as DocumentTab
        val sort = args[5] as SortOption
        val isGrid = args[6] as Boolean
        val isImporting = args[7] as Boolean
        val showAiBanner = args[8] as Boolean

        val totalCount = allDocs.size
        val favCount = allDocs.count { it.isFavorite }

        var filtered = allDocs

        // Tab filter
        when (tab) {
            DocumentTab.ALL -> { /* no filter */ }
            DocumentTab.FAVORITES -> { filtered = filtered.filter { it.isFavorite } }
            DocumentTab.RECENT -> {
                // Last 7 days or top 10 most recent
                filtered = filtered.sortedByDescending { it.createdAt }.take(10)
            }
        }

        // Category filter
        if (categoryId != null) {
            filtered = filtered.filter { it.categoryId.equals(categoryId, ignoreCase = true) }
        }

        // Search query filter
        if (query.isNotBlank()) {
            filtered = filtered.filter {
                it.displayName.contains(query, ignoreCase = true) ||
                it.originalName.contains(query, ignoreCase = true) ||
                (it.extractedText?.contains(query, ignoreCase = true) == true)
            }
        }

        // Sort (if not already strictly recent)
        if (tab != DocumentTab.RECENT) {
            filtered = when (sort) {
                SortOption.DATE_DESC -> filtered.sortedByDescending { it.createdAt }
                SortOption.DATE_ASC -> filtered.sortedBy { it.createdAt }
                SortOption.NAME_ASC -> filtered.sortedBy { it.displayName.lowercase() }
                SortOption.SIZE_DESC -> filtered.sortedByDescending { it.sizeBytes }
            }
        }

        DocumentsUiState(
            documents = filtered,
            categories = categories,
            selectedCategoryId = categoryId,
            searchQuery = query,
            showOnlyFavorites = tab == DocumentTab.FAVORITES,
            selectedTab = tab,
            sortOption = sort,
            isGridView = isGrid,
            isImporting = isImporting,
            isLoading = false,
            showAiBanner = showAiBanner,
            totalCount = totalCount,
            favoritesCount = favCount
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

    fun selectTab(tab: DocumentTab) {
        _selectedTab.value = tab
    }

    fun onToggleFavoritesOnly() {
        if (_selectedTab.value == DocumentTab.FAVORITES) {
            _selectedTab.value = DocumentTab.ALL
        } else {
            _selectedTab.value = DocumentTab.FAVORITES
        }
    }

    fun onSetSortOption(option: SortOption) {
        _sortOption.value = option
    }

    fun onToggleViewMode() {
        _isGridView.value = !_isGridView.value
    }

    fun dismissAiBanner() {
        _showAiBanner.value = false
    }

    fun toggleFavorite(documentId: String, currentFavorite: Boolean) {
        viewModelScope.launch(dispatchers.io) {
            documentDao.setFavorite(documentId, !currentFavorite)
        }
    }

    fun deleteDocument(documentId: String) {
        viewModelScope.launch(dispatchers.io) {
            documentDao.deleteDocumentById(documentId)
        }
    }

    fun renameDocument(documentId: String, newName: String) {
        viewModelScope.launch(dispatchers.io) {
            documentDao.updateTitle(documentId, newName, System.currentTimeMillis())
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

