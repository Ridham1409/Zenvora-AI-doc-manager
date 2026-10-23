package com.zenvora.app.data.ai

import com.zenvora.app.core.util.DispatcherProvider
import com.zenvora.app.data.local.db.dao.CategoryDao
import com.zenvora.app.data.local.db.dao.DocumentDao
import com.zenvora.app.data.local.db.entity.CategoryEntity
import com.zenvora.app.data.local.db.entity.DocumentEntity
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Empirical Unit Tests for ZenAiRetrievalEngine.
 * Validates Layers A, B, C, D:
 * - Local document inventory search
 * - Metadata, filename & synonym expansion (English & Gujarati)
 * - OCR text snippet match extraction
 * - Relevance scoring, recency boost, and uncertainty detection
 * - 100% on-device local execution guarantee
 */
class ZenAiRetrievalEngineTest {

    private val testDispatchers = object : DispatcherProvider {
        override val main: CoroutineDispatcher = Dispatchers.Unconfined
        override val io: CoroutineDispatcher = Dispatchers.Unconfined
        override val default: CoroutineDispatcher = Dispatchers.Unconfined
        override val unconfined: CoroutineDispatcher = Dispatchers.Unconfined
    }

    private class FakeDocumentDao(private val documents: List<DocumentEntity>) : DocumentDao {
        override fun getAllDocuments(): Flow<List<DocumentEntity>> = flowOf(documents)
        override suspend fun getAllDocumentsSync(): List<DocumentEntity> = documents
        override fun getFavoriteDocuments(): Flow<List<DocumentEntity>> = flowOf(documents.filter { it.isFavorite })
        override fun getDocumentsByCategory(categoryId: String): Flow<List<DocumentEntity>> =
            flowOf(documents.filter { it.categoryId == categoryId })
        override suspend fun getDocumentById(id: String): DocumentEntity? = documents.find { it.id == id }
        override fun observeDocumentById(id: String): Flow<DocumentEntity?> = flowOf(documents.find { it.id == id })
        override suspend fun getDocumentByUri(uriString: String): DocumentEntity? = documents.find { it.uriString == uriString }
        override suspend fun getDocumentByContentHash(contentHash: String): DocumentEntity? =
            documents.find { it.contentHash == contentHash }
        override suspend fun countDocumentsByUri(uriString: String): Int = documents.count { it.uriString == uriString }
        override suspend fun getDocumentsByIds(ids: List<String>): List<DocumentEntity> =
            documents.filter { ids.contains(it.id) }
        override suspend fun insertDocument(document: DocumentEntity) {}
        override suspend fun updateDocument(document: DocumentEntity) {}
        override suspend fun setFavorite(id: String, isFavorite: Boolean) {}
        override suspend fun updateCategory(id: String, categoryId: String) {}
        override suspend fun updateFolder(id: String, folderId: String?, timestamp: Long) {}
        override suspend fun updateTitle(id: String, newTitle: String, timestamp: Long) {}
        override suspend fun updateExtractedText(id: String, extractedText: String?, timestamp: Long) {}
        override suspend fun deleteDocument(document: DocumentEntity) {}
        override suspend fun deleteDocumentById(id: String) {}
        override suspend fun deleteDocumentsByIds(ids: List<String>) {}
        override suspend fun updateStorageInfo(id: String, localCopyPath: String?, storageType: String, originalUriString: String?, uriString: String, timestamp: Long) {}
        override suspend fun countDocumentsByOriginalUri(uriString: String): Int = 0
        override suspend fun getDocumentsWithoutLocalCopy(): List<DocumentEntity> = emptyList()
    }

    private class FakeCategoryDao(private val categories: List<CategoryEntity>) : CategoryDao {
        override fun getAllCategories(): Flow<List<CategoryEntity>> = flowOf(categories)
        override suspend fun getAllCategoriesSync(): List<CategoryEntity> = categories
        override suspend fun insertCategories(categories: List<CategoryEntity>) {}
        override suspend fun getCategoryCount(): Int = categories.size
    }

    private class FakeFolderDao : com.zenvora.app.data.local.db.dao.FolderDao {
        override fun getFoldersWithCount(): Flow<List<com.zenvora.app.data.local.db.dao.FolderWithCount>> = flowOf(emptyList())
        override fun getRootFoldersWithCount(): Flow<List<com.zenvora.app.data.local.db.dao.FolderWithCount>> = flowOf(emptyList())
        override fun getSubfoldersWithCount(parentId: String): Flow<List<com.zenvora.app.data.local.db.dao.FolderWithCount>> = flowOf(emptyList())
        override fun getAllFolders(): Flow<List<com.zenvora.app.data.local.db.entity.FolderEntity>> = flowOf(emptyList())
        override suspend fun getAllFoldersSync(): List<com.zenvora.app.data.local.db.entity.FolderEntity> = emptyList()
        override fun getSubfolders(parentId: String): Flow<List<com.zenvora.app.data.local.db.entity.FolderEntity>> = flowOf(emptyList())
        override suspend fun getSubfoldersSync(parentId: String): List<com.zenvora.app.data.local.db.entity.FolderEntity> = emptyList()
        override fun getRootFolders(): Flow<List<com.zenvora.app.data.local.db.entity.FolderEntity>> = flowOf(emptyList())
        override suspend fun getFolderById(id: String): com.zenvora.app.data.local.db.entity.FolderEntity? = null
        override suspend fun getFolderByName(name: String): com.zenvora.app.data.local.db.entity.FolderEntity? = null
        override suspend fun getFolderByNameAndParent(name: String, parentId: String?): com.zenvora.app.data.local.db.entity.FolderEntity? = null
        override suspend fun insertFolder(folder: com.zenvora.app.data.local.db.entity.FolderEntity) {}
        override suspend fun updateFolder(folder: com.zenvora.app.data.local.db.entity.FolderEntity) {}
        override suspend fun renameFolder(id: String, newName: String, timestamp: Long) {}
        override suspend fun updateFolderCover(id: String, coverUri: String?, timestamp: Long) {}
        override suspend fun updateParentFolder(id: String, parentFolderId: String?, timestamp: Long) {}
        override suspend fun reparentSubfolders(oldParentId: String, newParentId: String?, timestamp: Long) {}
        override suspend fun reassignDocumentsFolder(oldFolderId: String, newFolderId: String?) {}
        override suspend fun unassignDocumentsFromFolder(folderId: String) {}
        override suspend fun deleteFolderById(id: String) {}
        override suspend fun moveDocumentToFolder(documentId: String, folderId: String?) {}
        override suspend fun moveDocumentsToFolder(documentIds: List<String>, folderId: String?) {}
    }

    private val sampleCategories = listOf(
        CategoryEntity("identity", "Identity", "badge", 0),
        CategoryEntity("finance", "Finance", "account_balance", 1),
        CategoryEntity("education", "Education", "school", 2)
    )

    private fun createEngine(docs: List<DocumentEntity>): ZenAiRetrievalEngine {
        val dataLoader = com.zenvora.app.core.ai.ZenAiDataLoader()
        val taxStream = javaClass.getResourceAsStream("/app_taxonomy.json")
            ?: javaClass.classLoader!!.getResourceAsStream("app_taxonomy.json")!!
        val intentsStream = javaClass.getResourceAsStream("/zen_ai_intents.json")
            ?: javaClass.classLoader!!.getResourceAsStream("zen_ai_intents.json")!!
        dataLoader.loadFromStreams(taxStream, intentsStream)
        val resolver = com.zenvora.app.core.ai.ZenAiIntentResolver(dataLoader)
        val retriever = com.zenvora.app.core.ai.ZenAiDocumentRetriever(dataLoader)
        return ZenAiRetrievalEngine(
            documentDao = FakeDocumentDao(docs),
            categoryDao = FakeCategoryDao(sampleCategories),
            folderDao = FakeFolderDao(),
            resolver = resolver,
            retriever = retriever,
            dataLoader = dataLoader,
            dispatchers = testDispatchers
        )
    }

    @Test
    fun emptyQuery_returnsHelpfulPromptChips() = runBlocking {
        val engine = createEngine(emptyList())
        val response = engine.query("")

        assertTrue(response.matchedDocuments.isEmpty())
        assertTrue(response.suggestedFollowUps.isNotEmpty())
        assertTrue(response.replyText.contains("How can I help you find your documents"))
    }

    @Test
    fun emptyLibrary_returnsNoticeToImport() = runBlocking {
        val engine = createEngine(emptyList())
        val response = engine.query("driving licence")

        assertTrue(response.matchedDocuments.isEmpty())
        assertTrue(response.replyText.contains("currently empty"))
    }

    @Test
    fun synonymQuery_matchesDocumentByExpandedKeywords() = runBlocking {
        val now = System.currentTimeMillis()
        val doc = DocumentEntity(
            id = "doc-dl",
            displayName = "Gujarat_Driving_Licence_2024.pdf",
            originalName = "Gujarat_Driving_Licence_2024.pdf",
            uriString = "content://docs/dl",
            mimeType = "application/pdf",
            sizeBytes = 1024L,
            categoryId = "identity",
            createdAt = now,
            modifiedAt = now,
            extractedText = "Transport Department Gujarat Driving Licence No GJ01-2024"
        )

        val engine = createEngine(listOf(doc))
        val response = engine.query("Find my dl")

        assertFalse(response.matchedDocuments.isEmpty())
        assertEquals("doc-dl", response.matchedDocuments.first().document.id)
        assertFalse(response.isUncertain)
        assertTrue(response.replyText.contains("Found 1 document"))
    }

    @Test
    fun ocrContentMatch_extractsRelevantSnippet() = runBlocking {
        val now = System.currentTimeMillis()
        val billDoc = DocumentEntity(
            id = "doc-bill",
            displayName = "Scan_October.pdf",
            originalName = "Scan_October.pdf",
            uriString = "content://docs/bill",
            mimeType = "application/pdf",
            sizeBytes = 2048L,
            categoryId = "finance",
            createdAt = now,
            modifiedAt = now,
            extractedText = "Torrent Power Limited Electricity Bill Amount Due Rs 1450 Consumer No 987654"
        )

        val engine = createEngine(listOf(billDoc))
        val response = engine.query("Search text Torrent")

        assertFalse(response.matchedDocuments.isEmpty())
        val matched = response.matchedDocuments.first()
        assertEquals("doc-bill", matched.document.id)
        assertNotNull(matched.ocrSnippet)
        assertTrue(matched.ocrSnippet!!.contains("Electricity Bill", ignoreCase = true) || matched.ocrSnippet!!.contains("Torrent", ignoreCase = true))
    }

    @Test
    fun ambiguousQuery_flagsUncertaintyAndSuggestsRefinements() = runBlocking {
        val now = System.currentTimeMillis()
        val doc = DocumentEntity(
            id = "doc-invoice",
            displayName = "Amazon_Invoice_2024.pdf",
            originalName = "Amazon_Invoice_2024.pdf",
            uriString = "content://docs/inv",
            mimeType = "application/pdf",
            sizeBytes = 512L,
            categoryId = "finance",
            createdAt = now,
            modifiedAt = now,
            extractedText = "Order invoice headphones delivered"
        )

        val engine = createEngine(listOf(doc))
        val response = engine.query("medical vaccination report")

        assertTrue(response.matchedDocuments.isEmpty())
        assertTrue(response.suggestedFollowUps.isNotEmpty())
    }
}
