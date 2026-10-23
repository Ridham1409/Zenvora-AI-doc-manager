package com.zenvora.app.presentation.documents

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zenvora.app.core.util.DispatcherProvider
import com.zenvora.app.data.local.db.dao.CategoryDao
import com.zenvora.app.data.local.db.dao.DocumentDao
import com.zenvora.app.data.local.db.dao.FolderDao
import com.zenvora.app.data.local.db.dao.FolderWithCount
import com.zenvora.app.data.local.db.entity.CategoryEntity
import com.zenvora.app.data.local.db.entity.DocumentEntity
import com.zenvora.app.data.local.db.entity.FolderEntity
import com.zenvora.app.data.local.storage.DocumentImporter
import com.zenvora.app.data.local.storage.FileStorageManager
import com.zenvora.app.data.local.storage.ImportResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID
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
    RECENT,
    FOLDERS
}

data class DocumentsUiState(
    val documents: List<DocumentEntity> = emptyList(),
    val categories: List<CategoryEntity> = emptyList(),
    val folders: List<FolderWithCount> = emptyList(),
    val rootFolders: List<FolderWithCount> = emptyList(),
    val unfiledDocuments: List<DocumentEntity> = emptyList(),
    val selectedFolderIds: Set<String> = emptySet(),
    val isFolderSelectionMode: Boolean = false,
    val selectedCategoryId: String? = null,
    val selectedFolderId: String? = null,
    val currentFolder: FolderWithCount? = null,
    val currentSubfolders: List<FolderWithCount> = emptyList(),
    val folderBreadcrumbs: List<FolderWithCount> = emptyList(),
    val searchQuery: String = "",
    val showOnlyFavorites: Boolean = false,
    val selectedTab: DocumentTab = DocumentTab.FOLDERS,
    val sortOption: SortOption = SortOption.DATE_DESC,
    val isGridView: Boolean = false,
    val isImporting: Boolean = false,
    val isLoading: Boolean = false,
    val showAiBanner: Boolean = true,
    val totalCount: Int = 0,
    val favoritesCount: Int = 0,
    val isSelectionMode: Boolean = false,
    val selectedDocumentIds: Set<String> = emptySet(),
    val isDeleting: Boolean = false,
    val userFeedbackMessage: String? = null
)

@HiltViewModel
class DocumentsViewModel @Inject constructor(
    private val documentDao: DocumentDao,
    private val categoryDao: CategoryDao,
    private val folderDao: FolderDao,
    private val documentImporter: DocumentImporter,
    private val fileStorageManager: FileStorageManager,
    private val documentClassifier: com.zenvora.app.data.scan.DocumentClassifier,
    private val recycleBinManager: com.zenvora.app.data.local.storage.RecycleBinManager,
    private val hiddenVaultManager: com.zenvora.app.data.local.storage.HiddenVaultManager,
    private val dispatchers: DispatcherProvider
) : ViewModel() {

    fun hideDocument(doc: DocumentEntity) {
        hiddenVaultManager.hideDocument(doc)
    }

    private val _searchQuery = MutableStateFlow("")
    private val _selectedCategoryId = MutableStateFlow<String?>(null)
    private val _selectedFolderId = MutableStateFlow<String?>(null)
    private val _selectedTab = MutableStateFlow(DocumentTab.FOLDERS)
    private val _sortOption = MutableStateFlow(SortOption.DATE_DESC)
    private val _isGridView = MutableStateFlow(false)
    private val _isImporting = MutableStateFlow(false)
    private val _showAiBanner = MutableStateFlow(true)
    private val _isSelectionMode = MutableStateFlow(false)
    private val _selectedDocumentIds = MutableStateFlow<Set<String>>(emptySet())
    private val _selectedFolderIds = MutableStateFlow<Set<String>>(emptySet())
    private val _isDeleting = MutableStateFlow(false)
    private val _userFeedbackMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<DocumentsUiState> = combine(
        documentDao.getAllDocuments(),
        categoryDao.getAllCategories(),
        folderDao.getFoldersWithCount(),
        _searchQuery,
        _selectedCategoryId,
        _selectedFolderId,
        _selectedTab,
        _sortOption,
        _isGridView,
        _isImporting,
        _showAiBanner,
        _isSelectionMode,
        _selectedDocumentIds,
        _selectedFolderIds,
        _isDeleting,
        _userFeedbackMessage
    ) { args: Array<Any?> ->
        @Suppress("UNCHECKED_CAST")
        val allDocs = args[0] as List<DocumentEntity>
        @Suppress("UNCHECKED_CAST")
        val categories = args[1] as List<CategoryEntity>
        @Suppress("UNCHECKED_CAST")
        val folders = args[2] as List<FolderWithCount>
        val query = args[3] as String
        val categoryId = args[4] as String?
        val folderId = args[5] as String?
        val tab = args[6] as DocumentTab
        val sort = args[7] as SortOption
        val isGrid = args[8] as Boolean
        val isImporting = args[9] as Boolean
        val showAiBanner = args[10] as Boolean
        val isSelectionMode = args[11] as Boolean
        @Suppress("UNCHECKED_CAST")
        val selectedDocIds = args[12] as Set<String>
        @Suppress("UNCHECKED_CAST")
        val selectedFolderIds = args[13] as Set<String>
        val isDeleting = args[14] as Boolean
        val userFeedback = args[15] as String?

        val totalCount = allDocs.size
        val favCount = allDocs.count { it.isFavorite }

        var filtered = allDocs

        // Tab filter
        when (tab) {
            DocumentTab.ALL -> { /* no tab filter */ }
            DocumentTab.FAVORITES -> { filtered = filtered.filter { it.isFavorite } }
            DocumentTab.RECENT -> {
                filtered = filtered.sortedByDescending { it.createdAt }.take(10)
            }
            DocumentTab.FOLDERS -> {
                // If a specific folder is selected, show its documents
                if (folderId != null) {
                    filtered = filtered.filter { it.folderId == folderId }
                }
            }
        }

        // Folder filter (if active in any tab)
        if (folderId != null && tab != DocumentTab.FOLDERS) {
            filtered = filtered.filter { it.folderId == folderId }
        }

        // Category filter: Apply ONLY when not browsing a specific folder (Change 4)
        if (categoryId != null && (folderId == null || tab != DocumentTab.FOLDERS)) {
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

        // Sort (if not strictly recent)
        if (tab != DocumentTab.RECENT) {
            filtered = when (sort) {
                SortOption.DATE_DESC -> filtered.sortedByDescending { it.createdAt }
                SortOption.DATE_ASC -> filtered.sortedBy { it.createdAt }
                SortOption.NAME_ASC -> filtered.sortedBy { it.displayName.lowercase() }
                SortOption.SIZE_DESC -> filtered.sortedByDescending { it.sizeBytes }
            }
        }

        // Change 5: Calculate recursive subtree document counts for all folders
        val foldersWithRecursive = com.zenvora.app.core.util.FolderCountHelper.computeRecursiveCounts(
            folders = folders,
            documents = allDocs
        )
        // Change 2: Root-level folders only for root folder screen
        val rootFolders = foldersWithRecursive.filter { it.parentFolderId == null }

        // Compute current folder hierarchy using recursive-count folders
        val currentFolder = if (folderId != null) foldersWithRecursive.find { it.id == folderId } else null
        val currentSubfolders = if (folderId != null) {
            foldersWithRecursive.filter { it.parentFolderId == folderId }
        } else {
            rootFolders
        }

        val breadcrumbs = mutableListOf<FolderWithCount>()
        var curr = currentFolder
        while (curr != null) {
            breadcrumbs.add(0, curr)
            val pId = curr.parentFolderId
            curr = if (pId != null) foldersWithRecursive.find { it.id == pId } else null
        }

        val unfiledDocs = allDocs.filter { it.folderId == null }

        com.zenvora.app.core.telemetry.UserTelemetryManager.updateLibraryCounts(
            totalDocs = totalCount,
            totalFolders = folders.size,
            storageBytes = allDocs.sumOf { it.sizeBytes }
        )

        DocumentsUiState(
            documents = filtered,
            categories = categories,
            folders = foldersWithRecursive,
            rootFolders = rootFolders,
            unfiledDocuments = unfiledDocs,
            selectedFolderIds = selectedFolderIds,
            isFolderSelectionMode = selectedFolderIds.isNotEmpty(),
            selectedCategoryId = categoryId,
            selectedFolderId = folderId,
            currentFolder = currentFolder,
            currentSubfolders = currentSubfolders,
            folderBreadcrumbs = breadcrumbs,
            searchQuery = query,
            showOnlyFavorites = tab == DocumentTab.FAVORITES,
            selectedTab = tab,
            sortOption = sort,
            isGridView = isGrid,
            isImporting = isImporting,
            isLoading = false,
            showAiBanner = showAiBanner,
            totalCount = totalCount,
            favoritesCount = favCount,
            isSelectionMode = isSelectionMode,
            selectedDocumentIds = selectedDocIds,
            isDeleting = isDeleting,
            userFeedbackMessage = userFeedback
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

    fun onSelectFolder(folderId: String?) {
        _selectedFolderId.value = folderId
        if (folderId != null) {
            // Change 4: Clear lingering category filter and ensure FOLDERS tab is active
            _selectedCategoryId.value = null
            _selectedTab.value = DocumentTab.FOLDERS
        }
    }

    fun selectFolder(folderId: String?) = onSelectFolder(folderId)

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

    fun onDismissAiBanner() {
        _showAiBanner.value = false
    }

    fun dismissAiBanner() = onDismissAiBanner()

    // ==================== USER FOLDER MANAGEMENT ====================

    fun createFolder(
        name: String,
        colorHex: String = "#3B82F6",
        parentFolderId: String? = _selectedFolderId.value,
        coverUri: String? = null
    ) {
        val trimmed = name.trim()
        if (trimmed.isBlank()) {
            _userFeedbackMessage.value = "Folder name cannot be blank."
            return
        }

        viewModelScope.launch(dispatchers.io) {
            val existing = folderDao.getFolderByNameAndParent(trimmed, parentFolderId)
            if (existing != null) {
                _userFeedbackMessage.value = "A folder named \"$trimmed\" already exists here."
                return@launch
            }

            val newFolder = FolderEntity(
                id = UUID.randomUUID().toString(),
                name = trimmed,
                colorHex = colorHex,
                parentFolderId = parentFolderId,
                coverUri = coverUri
            )
            folderDao.insertFolder(newFolder)
            _userFeedbackMessage.value = "Folder \"$trimmed\" created."
        }
    }

    fun createFolder(
        context: android.content.Context,
        name: String,
        colorHex: String = "#3B82F6",
        parentFolderId: String? = _selectedFolderId.value,
        coverUri: Uri? = null
    ) {
        val trimmed = name.trim()
        if (trimmed.isBlank()) {
            _userFeedbackMessage.value = "Folder name cannot be blank."
            return
        }

        viewModelScope.launch(dispatchers.io) {
            val existing = folderDao.getFolderByNameAndParent(trimmed, parentFolderId)
            if (existing != null) {
                _userFeedbackMessage.value = "A folder named \"$trimmed\" already exists here."
                return@launch
            }

            val folderId = UUID.randomUUID().toString()
            val persistentCover = if (coverUri != null) {
                com.zenvora.app.core.util.FolderThumbnailManager.persistFolderCover(context, coverUri, folderId)
            } else null

            val newFolder = FolderEntity(
                id = folderId,
                name = trimmed,
                colorHex = colorHex,
                parentFolderId = parentFolderId,
                coverUri = persistentCover
            )
            folderDao.insertFolder(newFolder)
            _userFeedbackMessage.value = "Folder \"$trimmed\" created."
        }
    }

    fun updateFolderCover(folderId: String, coverUri: String?) {
        viewModelScope.launch(dispatchers.io) {
            folderDao.updateFolderCover(folderId, coverUri)
            _userFeedbackMessage.value = "Folder cover updated."
        }
    }

    fun updateFolderCover(context: android.content.Context, folderId: String, coverUri: Uri?) {
        viewModelScope.launch(dispatchers.io) {
            val persistentUri = if (coverUri != null) {
                com.zenvora.app.core.util.FolderThumbnailManager.persistFolderCover(context, coverUri, folderId)
            } else null
            folderDao.updateFolderCover(folderId, persistentUri)
            _userFeedbackMessage.value = "Folder cover updated."
        }
    }

    fun renameFolder(folderId: String, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isBlank()) return

        viewModelScope.launch(dispatchers.io) {
            val existing = folderDao.getFolderByName(trimmed)
            if (existing != null && existing.id != folderId) {
                _userFeedbackMessage.value = "A folder named \"$trimmed\" already exists."
                return@launch
            }

            folderDao.renameFolder(folderId, trimmed)
            _userFeedbackMessage.value = "Folder renamed to \"$trimmed\"."
        }
    }

    fun moveFolder(folderId: String, newParentFolderId: String?) {
        if (folderId == newParentFolderId) {
            _userFeedbackMessage.value = "Cannot move folder into itself."
            return
        }

        viewModelScope.launch(dispatchers.io) {
            if (newParentFolderId != null && isDescendant(folderId, newParentFolderId)) {
                _userFeedbackMessage.value = "Cannot move folder into its own subfolder."
                return@launch
            }
            folderDao.updateParentFolder(folderId, newParentFolderId)
            _userFeedbackMessage.value = "Folder moved."
        }
    }

    private suspend fun isDescendant(ancestorId: String, candidateChildId: String): Boolean {
        var currentId: String? = candidateChildId
        while (currentId != null) {
            if (currentId == ancestorId) return true
            val parent = folderDao.getFolderById(currentId)
            currentId = parent?.parentFolderId
        }
        return false
    }

    fun deleteFolder(folderId: String, folderName: String = "", preserveDocumentsToUnfiled: Boolean = true) {
        viewModelScope.launch(dispatchers.io) {
            _isDeleting.value = true
            try {
                if (preserveDocumentsToUnfiled) {
                    val folder = folderDao.getFolderById(folderId)
                    val parentId = folder?.parentFolderId
                    folderDao.reassignDocumentsFolder(folderId, parentId)
                    folderDao.reparentSubfolders(folderId, parentId)
                    folderDao.deleteFolderById(folderId)
                    _userFeedbackMessage.value = "Folder \"$folderName\" deleted. Documents safely preserved in library."
                } else {
                    val docs = documentDao.getAllDocumentsSync().filter { it.folderId == folderId }
                    for (doc in docs) {
                        recycleBinManager.moveToRecycleBin(doc)
                    }
                    folderDao.deleteFolderById(folderId)
                    _userFeedbackMessage.value = "Folder \"$folderName\" and documents moved to Recycle Bin."
                }
                if (_selectedFolderId.value == folderId) {
                    _selectedFolderId.value = null
                }
            } catch (e: Exception) {
                _userFeedbackMessage.value = "Failed to delete folder: ${e.message}"
            } finally {
                _isDeleting.value = false
            }
        }
    }

    fun duplicateSelectedDocuments(context: Context) {
        val selectedIds = _selectedDocumentIds.value.toList()
        if (selectedIds.isEmpty()) return

        viewModelScope.launch(dispatchers.io) {
            try {
                val docs = documentDao.getDocumentsByIds(selectedIds)
                val docsDir = File(context.filesDir, "documents").apply { mkdirs() }
                for (doc in docs) {
                    val newId = UUID.randomUUID().toString()
                    val ext = if (doc.displayName.contains(".")) ".${doc.displayName.substringAfterLast(".")}" else ""
                    val baseName = doc.displayName.substringBeforeLast(".")
                    val newName = "Copy of $baseName$ext"

                    val srcFile = File(doc.uriString.replace("file://", ""))
                    val destFile = File(docsDir, "$newId$ext")
                    if (srcFile.exists()) {
                        srcFile.copyTo(destFile, overwrite = true)
                    }

                    val copyDoc = doc.copy(
                        id = newId,
                        uriString = if (destFile.exists()) destFile.absolutePath else doc.uriString,
                        displayName = newName,
                        originalName = newName,
                        createdAt = System.currentTimeMillis(),
                        modifiedAt = System.currentTimeMillis()
                    )
                    documentDao.insertDocument(copyDoc)
                }
                val count = docs.size
                clearSelection()
                _userFeedbackMessage.value = "Duplicated $count document(s)."
            } catch (e: Exception) {
                _userFeedbackMessage.value = "Failed to copy documents: ${e.message}"
            }
        }
    }

    fun registerNewDocument(file: File, mimeType: String, displayName: String) {
        viewModelScope.launch(dispatchers.io) {
            val newId = UUID.randomUUID().toString()
            val doc = DocumentEntity(
                id = newId,
                uriString = file.absolutePath,
                displayName = displayName,
                originalName = displayName,
                mimeType = mimeType,
                sizeBytes = file.length(),
                categoryId = _selectedCategoryId.value ?: "other",
                folderId = _selectedFolderId.value,
                createdAt = System.currentTimeMillis(),
                modifiedAt = System.currentTimeMillis()
            )
            documentDao.insertDocument(doc)
            _userFeedbackMessage.value = "Saved \"$displayName\""
        }
    }

    fun moveDocumentsToFolder(documentIds: List<String>, folderId: String?, targetFolderName: String? = null) {
        if (documentIds.isEmpty()) return

        viewModelScope.launch(dispatchers.io) {
            folderDao.moveDocumentsToFolder(documentIds, folderId)
            if (targetFolderName != null) {
                val currentDocs = uiState.value.documents.filter { it.id in documentIds }
                for (doc in currentDocs) {
                    documentClassifier.recordUserCorrection(doc.displayName, targetFolderName)
                }
            }
            val msg = if (targetFolderName != null) {
                "Moved ${documentIds.size} document(s) to \"$targetFolderName\""
            } else {
                "Removed ${documentIds.size} document(s) from folder"
            }
            _userFeedbackMessage.value = msg
            clearSelection()
        }
    }

    // ==================== MULTI-SELECTION & DOCUMENT OPERATIONS ====================

    fun onDocumentLongClick(documentId: String) {
        if (!_isSelectionMode.value) {
            _isSelectionMode.value = true
            _selectedDocumentIds.value = setOf(documentId)
        }
    }

    fun enterSelectionMode(documentId: String) = onDocumentLongClick(documentId)

    fun enterSelectionMode() {
        _isSelectionMode.value = true
    }

    fun toggleDocumentSelection(documentId: String) {
        val currentSelected = _selectedDocumentIds.value.toMutableSet()
        if (currentSelected.contains(documentId)) {
            currentSelected.remove(documentId)
            if (currentSelected.isEmpty()) {
                _isSelectionMode.value = false
            }
        } else {
            currentSelected.add(documentId)
        }
        _selectedDocumentIds.value = currentSelected
    }

    fun toggleSelection(documentId: String) = toggleDocumentSelection(documentId)

    fun selectAll() {
        val currentDocs = uiState.value.documents.map { it.id }.toSet()
        _selectedDocumentIds.value = currentDocs
    }

    fun clearSelection() {
        _isSelectionMode.value = false
        _selectedDocumentIds.value = emptySet()
    }

    fun exitSelectionMode() = clearSelection()

    fun selectAll(ids: List<String>) {
        _selectedDocumentIds.value = ids.toSet()
    }

    fun deleteSelectedDocuments() {
        val selectedIds = _selectedDocumentIds.value.toList()
        if (selectedIds.isEmpty()) return

        viewModelScope.launch(dispatchers.io) {
            _isDeleting.value = true
            try {
                val count = selectedIds.size
                for (id in selectedIds) {
                    val doc = documentDao.getDocumentById(id)
                    if (doc != null) {
                        recycleBinManager.moveToRecycleBin(doc)
                    } else {
                        documentDao.deleteDocumentById(id)
                    }
                }
                clearSelection()
                _userFeedbackMessage.value = "$count document(s) moved to Recycle Bin"
            } catch (e: Exception) {
                _userFeedbackMessage.value = "Failed to delete documents: ${e.message}"
            } finally {
                _isDeleting.value = false
            }
        }
    }

    fun deleteDocument(documentId: String) {
        viewModelScope.launch(dispatchers.io) {
            _isDeleting.value = true
            try {
                val doc = documentDao.getDocumentById(documentId)
                if (doc != null) {
                    recycleBinManager.moveToRecycleBin(doc)
                } else {
                    documentDao.deleteDocumentById(documentId)
                }
                _userFeedbackMessage.value = "Document moved to Recycle Bin"
            } catch (e: Exception) {
                _userFeedbackMessage.value = "Failed to delete document: ${e.message}"
            } finally {
                _isDeleting.value = false
            }
        }
    }

    fun renameDocument(documentId: String, newName: String) {
        viewModelScope.launch(dispatchers.io) {
            documentDao.updateTitle(documentId, newName, System.currentTimeMillis())
            _userFeedbackMessage.value = "Document renamed"
        }
    }

    fun toggleFavorite(documentId: String, currentFavorite: Boolean) {
        viewModelScope.launch(dispatchers.io) {
            documentDao.setFavorite(documentId, !currentFavorite)
        }
    }

    val documentImporterInstance: DocumentImporter get() = documentImporter

    fun importDocument(context: Context, uri: Uri, targetFolderId: String? = _selectedFolderId.value) {
        viewModelScope.launch(dispatchers.io) {
            _isImporting.value = true
            try {
                when (val result = documentImporter.importFromUriResult(context, uri, folderId = targetFolderId)) {
                    is ImportResult.Success -> {
                        val folderName = if (targetFolderId != null) {
                            folderDao.getFolderById(targetFolderId)?.name ?: result.document.categoryId.replaceFirstChar { it.uppercase() }
                        } else {
                            result.document.categoryId.replaceFirstChar { it.uppercase() }
                        }
                        _userFeedbackMessage.value = "\"${result.document.displayName}\"\nSaved in: $folderName"
                    }
                    is ImportResult.Duplicate -> {
                        _userFeedbackMessage.value = "\"${result.existingDocument.displayName}\" has already been imported."
                    }
                    is ImportResult.Error -> {
                        _userFeedbackMessage.value = "Import failed: ${result.message}"
                    }
                }
            } catch (e: Exception) {
                _userFeedbackMessage.value = "Import failed: ${e.message}"
            } finally {
                _isImporting.value = false
            }
        }
    }

    fun importDocuments(context: Context, uris: List<Uri>, targetFolderId: String? = _selectedFolderId.value) {
        viewModelScope.launch(dispatchers.io) {
            _isImporting.value = true
            try {
                val summary = documentImporter.importFromUrisSummary(context, uris, folderId = targetFolderId)
                _userFeedbackMessage.value = when {
                    summary.imported.isNotEmpty() -> {
                        val folderLabel = if (targetFolderId != null) {
                            folderDao.getFolderById(targetFolderId)?.name ?: "Folder"
                        } else {
                            summary.imported.map { it.categoryId.replaceFirstChar { c -> c.uppercase() } }.distinct().joinToString(", ")
                        }
                        "Imported ${summary.imported.size} documents\nSaved in: $folderLabel"
                    }
                    summary.duplicates.isNotEmpty() -> "${summary.duplicates.size} documents were already imported"
                    else -> "No documents imported"
                }
            } catch (e: Exception) {
                _userFeedbackMessage.value = "Import failed: ${e.message}"
            } finally {
                _isImporting.value = false
            }
        }
    }

    fun clearFeedbackMessage() {
        _userFeedbackMessage.value = null
    }

    fun clearUserFeedbackMessage() = clearFeedbackMessage()

    fun toggleFolderSelection(folderId: String) {
        val current = _selectedFolderIds.value.toMutableSet()
        if (current.contains(folderId)) {
            current.remove(folderId)
        } else {
            current.add(folderId)
        }
        _selectedFolderIds.value = current
    }

    fun clearFolderSelection() {
        _selectedFolderIds.value = emptySet()
    }

    fun deleteSelectedFolders(preserveDocumentsToUnfiled: Boolean) {
        val folderIds = _selectedFolderIds.value.toList()
        if (folderIds.isEmpty()) return

        viewModelScope.launch(dispatchers.io) {
            _isDeleting.value = true
            try {
                for (id in folderIds) {
                    if (preserveDocumentsToUnfiled) {
                        folderDao.unassignDocumentsFromFolder(id)
                    } else {
                        val docs = documentDao.getAllDocumentsSync().filter { it.folderId == id }
                        for (doc in docs) {
                            recycleBinManager.moveToRecycleBin(doc)
                        }
                    }
                    folderDao.deleteFolderById(id)
                }
                clearFolderSelection()
                _userFeedbackMessage.value = if (preserveDocumentsToUnfiled) {
                    "${folderIds.size} folder(s) removed; documents kept in unfiled library"
                } else {
                    "${folderIds.size} folder(s) and documents deleted"
                }
            } catch (e: Exception) {
                _userFeedbackMessage.value = "Failed to delete folders: ${e.message}"
            } finally {
                _isDeleting.value = false
            }
        }
    }

    fun moveSingleFolderToParent(folderId: String, targetParentFolderId: String?, targetParentFolderName: String? = null) {
        viewModelScope.launch(dispatchers.io) {
            try {
                val allFolders = folderDao.getAllFoldersSync()
                val folderMap = allFolders.associateBy { it.id }

                // Cycle check: targetParentFolderId cannot be folderId, nor can it be a descendant of folderId
                if (targetParentFolderId != null) {
                    if (targetParentFolderId == folderId) {
                        _userFeedbackMessage.value = "Cannot move a folder into itself"
                        return@launch
                    }
                    var curr = folderMap[targetParentFolderId]
                    while (curr != null) {
                        if (curr.id == folderId) {
                            _userFeedbackMessage.value = "Cannot move a folder into its own subfolder"
                            return@launch
                        }
                        curr = curr.parentFolderId?.let { folderMap[it] }
                    }
                }

                folderDao.updateParentFolder(folderId, targetParentFolderId)

                val destName = targetParentFolderName ?: (targetParentFolderId?.let { folderMap[it]?.name } ?: "Home (Root)")
                val movedFolderName = folderMap[folderId]?.name ?: "Folder"
                _userFeedbackMessage.value = "Moved \"$movedFolderName\" to \"$destName\""
            } catch (e: Exception) {
                _userFeedbackMessage.value = "Failed to move folder: ${e.message}"
            }
        }
    }

    fun moveSelectedFoldersToParent(targetParentFolderId: String?, targetParentFolderName: String? = null) {
        val folderIds = _selectedFolderIds.value.toList()
        if (folderIds.isEmpty()) return

        viewModelScope.launch(dispatchers.io) {
            try {
                val allFolders = folderDao.getAllFoldersSync()
                val folderMap = allFolders.associateBy { it.id }

                // Cycle check: targetParentFolderId cannot be any of folderIds, nor can it be a descendant of any folder in folderIds
                if (targetParentFolderId != null) {
                    if (folderIds.contains(targetParentFolderId)) {
                        _userFeedbackMessage.value = "Cannot move a folder into itself"
                        return@launch
                    }
                    var curr = folderMap[targetParentFolderId]
                    while (curr != null) {
                        if (folderIds.contains(curr.id)) {
                            _userFeedbackMessage.value = "Cannot move a folder into its own subfolder"
                            return@launch
                        }
                        curr = curr.parentFolderId?.let { folderMap[it] }
                    }
                }

                for (id in folderIds) {
                    folderDao.updateParentFolder(id, targetParentFolderId)
                }

                val destName = targetParentFolderName ?: (targetParentFolderId?.let { folderMap[it]?.name } ?: "Home (Root)")
                _userFeedbackMessage.value = "Moved ${folderIds.size} folder(s) to \"$destName\""
                clearFolderSelection()
            } catch (e: Exception) {
                _userFeedbackMessage.value = "Failed to move folders: ${e.message}"
            }
        }
    }
}
