package com.zenvora.app.presentation.home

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
import com.zenvora.app.data.scan.DocumentScanManager
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID
import javax.inject.Inject

data class HomeUiState(
    val recentDocuments: List<DocumentEntity> = emptyList(),
    val favoriteDocuments: List<DocumentEntity> = emptyList(),
    val categories: List<CategoryEntity> = emptyList(),
    val categoryCounts: Map<String, Int> = emptyMap(),
    val folders: List<FolderWithCount> = emptyList(),
    val totalCount: Int = 0,
    val searchQuery: String = "",
    val searchResults: List<DocumentEntity> = emptyList(),
    val isImporting: Boolean = false,
    val isLoading: Boolean = false,
    val unclassifiedCount: Int = 0,
    val scanSummaryBanner: String? = null,
    val customPhotoUri: String? = null,
    val customDisplayName: String? = null,
    val unfiledDocuments: List<DocumentEntity> = emptyList(),
    val showAllOrganizedBanner: Boolean = false
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val documentDao: DocumentDao,
    private val categoryDao: CategoryDao,
    private val folderDao: FolderDao,
    private val documentImporter: DocumentImporter,
    private val documentScanManager: DocumentScanManager,
    private val authPreferenceManager: com.zenvora.app.core.util.AuthPreferenceManager,
    private val savedChecklistManager: com.zenvora.app.data.ai.SavedChecklistManager,
    private val recycleBinManager: com.zenvora.app.data.local.storage.RecycleBinManager,
    private val hiddenVaultManager: com.zenvora.app.data.local.storage.HiddenVaultManager,
    private val reminderDao: com.zenvora.app.data.local.db.dao.DocumentReminderDao,
    private val dispatchers: DispatcherProvider
) : ViewModel() {

    private val homePrefs = appContext.getSharedPreferences("zenvora_home_prefs", Context.MODE_PRIVATE)
    private val _dismissedUnfiledDocIds = MutableStateFlow(
        homePrefs.getStringSet("dismissed_unfiled_ids", emptySet()) ?: emptySet()
    )
    val dismissedUnfiledDocIds: StateFlow<Set<String>> = _dismissedUnfiledDocIds.asStateFlow()

    val savedChecklists = savedChecklistManager.savedChecklists
    val pinnedReminders: StateFlow<List<com.zenvora.app.data.local.db.entity.DocumentReminderEntity>> =
        reminderDao.getPinnedReminders()
            .flowOn(dispatchers.io)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val activeReminders: StateFlow<List<com.zenvora.app.data.local.db.entity.DocumentReminderEntity>> =
        reminderDao.getActiveReminders()
            .flowOn(dispatchers.io)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val recycleBinManagerInstance = recycleBinManager
    val savedChecklistManagerInstance = savedChecklistManager
    val hiddenVaultManagerInstance = hiddenVaultManager

    init {
        viewModelScope.launch(dispatchers.io) {
            try {
                kotlinx.coroutines.delay(1000) // Brief delay to ensure managers are initialized
                val vaultCount = hiddenVaultManager.vaultItems.value.size
                val checklists = savedChecklistManager.savedChecklists.value
                val clCount = checklists.size
                val completedClCount = checklists.count { c -> c.items.isNotEmpty() && c.items.all { it.isPresent } }
                val recycleCount = recycleBinManager.recycledItems.value.size
                com.zenvora.app.core.telemetry.UserTelemetryManager.updateFeatureStats(
                    vaultDocumentsCount = vaultCount,
                    checklistsCount = clCount,
                    completedChecklistsCount = completedClCount,
                    recycleBinCount = recycleCount
                )
            } catch (_: Exception) {}
        }
    }

    fun hideDocument(doc: DocumentEntity) {
        hiddenVaultManager.hideDocument(doc)
    }

    fun deleteChecklist(id: String) {
        savedChecklistManager.deleteChecklist(id)
    }

    fun dismissChecklistFromHome(id: String) {
        savedChecklistManager.dismissFromHome(id)
    }

    fun toggleChecklistItem(checklistId: String, itemIndex: Int) {
        savedChecklistManager.toggleItem(checklistId, itemIndex)
    }

    fun setChecklistExpanded(id: String, expanded: Boolean) {
        savedChecklistManager.setExpanded(id, expanded)
    }

    fun unpinReminderFromHome(id: String) {
        viewModelScope.launch(dispatchers.io) {
            reminderDao.setPinnedToHome(id, false)
        }
    }

    fun unpinUnfiledDocFromHome(docId: String) {
        val next = (_dismissedUnfiledDocIds.value + docId).toSet()
        _dismissedUnfiledDocIds.value = next
        homePrefs.edit().putStringSet("dismissed_unfiled_ids", next).apply()
    }

    fun moveToRecycleBin(document: DocumentEntity) {
        recycleBinManager.moveToRecycleBin(document)
    }

    fun renameDocument(documentId: String, newName: String) {
        viewModelScope.launch(dispatchers.io) {
            documentDao.updateTitle(documentId, newName, System.currentTimeMillis())
        }
    }

    private val _searchQuery = MutableStateFlow("")
    private val _isImporting = MutableStateFlow(false)
    private val _showAllOrganizedBanner = MutableStateFlow(false)
    private var previousUnfiledCount: Int? = null

    private val scanStateFlow = combine(
        documentScanManager.needsReviewFiles,
        documentScanManager.scanSummary
    ) { needsReview, scanSummary ->
        needsReview to scanSummary
    }

    val uiState: StateFlow<HomeUiState> = combine(
        documentDao.getAllDocuments(),
        categoryDao.getAllCategories(),
        folderDao.getFoldersWithCount(),
        _searchQuery,
        _isImporting,
        scanStateFlow,
        authPreferenceManager.customPhotoUri,
        authPreferenceManager.customDisplayName,
        _showAllOrganizedBanner
    ) { args: Array<Any?> ->
        @Suppress("UNCHECKED_CAST")
        val documents = args[0] as List<DocumentEntity>
        @Suppress("UNCHECKED_CAST")
        val categories = args[1] as List<CategoryEntity>
        @Suppress("UNCHECKED_CAST")
        val allFolders = args[2] as List<FolderWithCount>
        val query = args[3] as String
        val isImporting = args[4] as Boolean
        @Suppress("UNCHECKED_CAST")
        val reviewPair = args[5] as Pair<List<File>, String?>
        val needsReview = reviewPair.first
        val scanSummary = reviewPair.second
        val customPhoto = args[6] as String?
        val customName = args[7] as String?
        val showAllOrganized = args[8] as Boolean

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
        val otherDocsCount = documents.count { it.categoryId.equals("other", ignoreCase = true) }
        val totalUnclassified = needsReview.size + otherDocsCount

        val unfiled = documents.filter { it.folderId.isNullOrBlank() }

        // Track transition from unfiled > 0 to 0 (organization completed)
        if (previousUnfiledCount != null && previousUnfiledCount!! > 0 && unfiled.isEmpty()) {
            _showAllOrganizedBanner.value = true
        } else if (unfiled.isNotEmpty()) {
            _showAllOrganizedBanner.value = false
        }
        previousUnfiledCount = unfiled.size

        // Change 5: Calculate recursive document counts for folders
        val foldersWithRecursiveCounts = com.zenvora.app.core.util.FolderCountHelper.computeRecursiveCounts(
            folders = allFolders,
            documents = documents
        )
        // Home screen displays only root folders
        val rootFolders = foldersWithRecursiveCounts.filter { it.parentFolderId == null }

        HomeUiState(
            recentDocuments = documents.take(6),
            favoriteDocuments = favorites.take(6),
            categories = categories,
            categoryCounts = counts,
            folders = rootFolders,
            totalCount = documents.size,
            searchQuery = query,
            searchResults = searchResults,
            isImporting = isImporting,
            isLoading = false,
            unclassifiedCount = totalUnclassified,
            scanSummaryBanner = scanSummary,
            customPhotoUri = customPhoto,
            customDisplayName = customName,
            unfiledDocuments = unfiled,
            showAllOrganizedBanner = showAllOrganized
        )
    }.flowOn(dispatchers.default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HomeUiState(isLoading = true)
    )

    fun dismissAllOrganizedBanner() {
        _showAllOrganizedBanner.value = false
    }


    fun dismissScanSummary() {
        documentScanManager.dismissScanSummary()
    }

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

    val documentImporterInstance: DocumentImporter get() = documentImporter

    fun importMultipleDocuments(context: Context, uris: List<Uri>, onComplete: (com.zenvora.app.data.local.storage.BatchImportSummary) -> Unit = {}) {
        viewModelScope.launch(dispatchers.io) {
            _isImporting.value = true
            try {
                val summary = documentImporter.importFromUrisSummary(context, uris)
                kotlinx.coroutines.withContext(dispatchers.main) {
                    onComplete(summary)
                }
            } finally {
                _isImporting.value = false
            }
        }
    }

    fun importFromFolderTree(context: Context, treeUri: Uri, onComplete: (com.zenvora.app.data.local.storage.BatchImportSummary) -> Unit = {}) {
        viewModelScope.launch(dispatchers.io) {
            _isImporting.value = true
            try {
                try {
                    context.contentResolver.takePersistableUriPermission(
                        treeUri,
                        android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                } catch (_: Exception) {}

                val childrenUri = android.provider.DocumentsContract.buildChildDocumentsUriUsingTree(
                    treeUri,
                    android.provider.DocumentsContract.getTreeDocumentId(treeUri)
                )

                val fileUris = mutableListOf<Uri>()
                val projection = arrayOf(
                    android.provider.DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                    android.provider.DocumentsContract.Document.COLUMN_MIME_TYPE,
                    android.provider.DocumentsContract.Document.COLUMN_DISPLAY_NAME
                )

                context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                    val idIndex = cursor.getColumnIndex(android.provider.DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                    val mimeIndex = cursor.getColumnIndex(android.provider.DocumentsContract.Document.COLUMN_MIME_TYPE)
                    val nameIndex = cursor.getColumnIndex(android.provider.DocumentsContract.Document.COLUMN_DISPLAY_NAME)

                    while (cursor.moveToNext()) {
                        val docId = cursor.getString(idIndex)
                        val mime = cursor.getString(mimeIndex)
                        val name = if (nameIndex != -1) cursor.getString(nameIndex) else ""

                        val isDoc = mime == "application/pdf" ||
                                mime.startsWith("image/") ||
                                name.endsWith(".pdf", ignoreCase = true) ||
                                name.endsWith(".jpg", ignoreCase = true) ||
                                name.endsWith(".png", ignoreCase = true) ||
                                name.endsWith(".jpeg", ignoreCase = true) ||
                                name.endsWith(".webp", ignoreCase = true)

                        if (isDoc && !docId.isNullOrBlank()) {
                            val fileUri = android.provider.DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                            fileUris.add(fileUri)
                        }
                    }
                }

                val summary = documentImporter.importFromUrisSummary(context, fileUris)
                kotlinx.coroutines.withContext(dispatchers.main) {
                    onComplete(summary)
                }
            } catch (e: Exception) {
                kotlinx.coroutines.withContext(dispatchers.main) {
                    onComplete(com.zenvora.app.data.local.storage.BatchImportSummary(emptyList(), emptyList(), listOf(e.localizedMessage ?: "Folder query error")))
                }
            } finally {
                _isImporting.value = false
            }
        }
    }

    fun createFolder(name: String, colorHex: String = "#3B82F6", coverUri: String? = null) {
        val trimmed = name.trim()
        if (trimmed.isBlank()) return
        viewModelScope.launch(dispatchers.io) {
            val existing = folderDao.getFolderByNameAndParent(trimmed, null)
            if (existing != null) return@launch
            val newFolder = FolderEntity(
                id = UUID.randomUUID().toString(),
                name = trimmed,
                colorHex = colorHex,
                parentFolderId = null,
                coverUri = coverUri
            )
            folderDao.insertFolder(newFolder)
        }
    }

    fun createFolder(context: android.content.Context, name: String, colorHex: String = "#3B82F6", coverUri: Uri? = null) {
        val trimmed = name.trim()
        if (trimmed.isBlank()) return
        viewModelScope.launch(dispatchers.io) {
            val existing = folderDao.getFolderByNameAndParent(trimmed, null)
            if (existing != null) return@launch
            val folderId = UUID.randomUUID().toString()
            val persistentCover = if (coverUri != null) {
                com.zenvora.app.core.util.FolderThumbnailManager.persistFolderCover(context, coverUri, folderId)
            } else null
            val newFolder = FolderEntity(
                id = folderId,
                name = trimmed,
                colorHex = colorHex,
                parentFolderId = null,
                coverUri = persistentCover
            )
            folderDao.insertFolder(newFolder)
        }
    }

    fun updateFolderCover(folderId: String, coverUri: String?) {
        viewModelScope.launch(dispatchers.io) {
            folderDao.updateFolderCover(folderId, coverUri)
        }
    }

    fun updateFolderCover(context: android.content.Context, folderId: String, coverUri: Uri?) {
        viewModelScope.launch(dispatchers.io) {
            val persistentUri = if (coverUri != null) {
                com.zenvora.app.core.util.FolderThumbnailManager.persistFolderCover(context, coverUri, folderId)
            } else null
            folderDao.updateFolderCover(folderId, persistentUri)
        }
    }

    fun moveDocumentToFolder(documentId: String, folderId: String?) {
        viewModelScope.launch(dispatchers.io) {
            documentDao.updateFolder(documentId, folderId)
        }
    }

    fun createFolderAndMoveDocument(name: String, documentId: String, colorHex: String = "#3B82F6") {
        val trimmed = name.trim()
        if (trimmed.isBlank()) return
        viewModelScope.launch(dispatchers.io) {
            val existing = folderDao.getFolderByNameAndParent(trimmed, null)
            val folderId = existing?.id ?: run {
                val newId = UUID.randomUUID().toString()
                val newFolder = FolderEntity(
                    id = newId,
                    name = trimmed,
                    colorHex = colorHex,
                    parentFolderId = null
                )
                folderDao.insertFolder(newFolder)
                newId
            }
            documentDao.updateFolder(documentId, folderId)
        }
    }
}

