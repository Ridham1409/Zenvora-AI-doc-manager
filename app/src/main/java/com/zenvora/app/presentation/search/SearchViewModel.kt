package com.zenvora.app.presentation.search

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
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class SearchTypeFilter(val label: String) {
    ALL("All Types"),
    PDF("PDF Documents"),
    IMAGE("Scans & Images")
}

data class SearchMatchResult(
    val document: DocumentEntity,
    val matchedInName: Boolean = false,
    val matchedInCategory: Boolean = false,
    val matchedInOcrText: Boolean = false,
    val ocrSnippet: String? = null
)

data class SearchUiState(
    val query: String = "",
    val selectedCategoryId: String? = null,
    val selectedTypeFilter: SearchTypeFilter = SearchTypeFilter.ALL,
    val categories: List<CategoryEntity> = emptyList(),
    val totalDocumentCount: Int = 0,
    val results: List<SearchMatchResult> = emptyList(),
    val recentDocuments: List<DocumentEntity> = emptyList(),
    val isLoading: Boolean = false
)

@HiltViewModel
class SearchViewModel @Inject constructor(
    private val documentDao: DocumentDao,
    private val categoryDao: CategoryDao,
    private val dispatchers: DispatcherProvider,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val initialQuery: String = savedStateHandle["q"] ?: ""
    private val _query = MutableStateFlow(initialQuery)
    val query: StateFlow<String> = _query.asStateFlow()

    private val _selectedCategoryId = MutableStateFlow<String?>(null)
    private val _selectedTypeFilter = MutableStateFlow(SearchTypeFilter.ALL)

    val uiState: StateFlow<SearchUiState> = combine(
        documentDao.getAllDocuments(),
        categoryDao.getAllCategories(),
        _query,
        _selectedCategoryId,
        _selectedTypeFilter
    ) { documents, categories, q, catId, typeFilter ->
        val trimmedQuery = q.trim()

        val filteredByType = when (typeFilter) {
            SearchTypeFilter.ALL -> documents
            SearchTypeFilter.PDF -> documents.filter { it.mimeType == "application/pdf" || it.displayName.endsWith(".pdf", ignoreCase = true) }
            SearchTypeFilter.IMAGE -> documents.filter { it.mimeType.startsWith("image/") }
        }

        val filteredByCategory = if (catId != null) {
            filteredByType.filter { it.categoryId.equals(catId, ignoreCase = true) }
        } else {
            filteredByType
        }

        val matchedResults = if (trimmedQuery.isNotBlank()) {
            filteredByCategory.mapNotNull { doc ->
                val nameMatch = doc.displayName.contains(trimmedQuery, ignoreCase = true) ||
                        doc.originalName.contains(trimmedQuery, ignoreCase = true)
                val catMatch = doc.categoryId.contains(trimmedQuery, ignoreCase = true)
                val ocrText = doc.extractedText
                val ocrMatch = ocrText?.contains(trimmedQuery, ignoreCase = true) == true

                if (nameMatch || catMatch || ocrMatch) {
                    val snippet = if (ocrMatch && !ocrText.isNullOrBlank()) {
                        extractSnippet(ocrText, trimmedQuery)
                    } else null

                    SearchMatchResult(
                        document = doc,
                        matchedInName = nameMatch,
                        matchedInCategory = catMatch,
                        matchedInOcrText = ocrMatch,
                        ocrSnippet = snippet
                    )
                } else null
            }
        } else {
            emptyList()
        }

        SearchUiState(
            query = q,
            selectedCategoryId = catId,
            selectedTypeFilter = typeFilter,
            categories = categories,
            totalDocumentCount = documents.size,
            results = matchedResults,
            recentDocuments = documents.take(8),
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SearchUiState(isLoading = true)
    )

    fun onQueryChanged(newQuery: String) {
        _query.value = newQuery
    }

    fun clearQuery() {
        _query.value = ""
    }

    fun onSelectCategory(categoryId: String?) {
        _selectedCategoryId.value = categoryId
    }

    fun onSelectTypeFilter(filter: SearchTypeFilter) {
        _selectedTypeFilter.value = filter
    }

    fun toggleFavorite(documentId: String, currentFavorite: Boolean) {
        viewModelScope.launch(dispatchers.io) {
            documentDao.setFavorite(documentId, !currentFavorite)
        }
    }

    private fun extractSnippet(fullText: String, query: String): String {
        val index = fullText.indexOf(query, ignoreCase = true)
        if (index == -1) return ""
        val start = (index - 40).coerceAtLeast(0)
        val end = (index + query.length + 40).coerceAtMost(fullText.length)
        val prefix = if (start > 0) "…" else ""
        val suffix = if (end < fullText.length) "…" else ""
        return prefix + fullText.substring(start, end).replace("\n", " ").trim() + suffix
    }
}
