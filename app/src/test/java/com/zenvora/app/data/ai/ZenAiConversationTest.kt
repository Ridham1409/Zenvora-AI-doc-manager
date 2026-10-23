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
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests verifying basic local conversation capabilities in ZenAiRetrievalEngine:
 * Greetings, capabilities, local date/time, and privacy inquiries.
 */
class ZenAiConversationTest {

    private val testDispatchers = object : DispatcherProvider {
        override val main: CoroutineDispatcher = Dispatchers.Unconfined
        override val io: CoroutineDispatcher = Dispatchers.Unconfined
        override val default: CoroutineDispatcher = Dispatchers.Unconfined
        override val unconfined: CoroutineDispatcher = Dispatchers.Unconfined
    }

    private class FakeDocDao(private val docs: List<DocumentEntity>) : DocumentDao {
        override fun getAllDocuments(): Flow<List<DocumentEntity>> = flowOf(docs)
        override suspend fun getAllDocumentsSync(): List<DocumentEntity> = docs
        override fun getFavoriteDocuments(): Flow<List<DocumentEntity>> = flowOf(emptyList())
        override fun getDocumentsByCategory(categoryId: String): Flow<List<DocumentEntity>> = flowOf(emptyList())
        override suspend fun getDocumentById(id: String): DocumentEntity? = docs.find { it.id == id }
        override fun observeDocumentById(id: String): Flow<DocumentEntity?> = flowOf(null)
        override suspend fun getDocumentByUri(uriString: String): DocumentEntity? = docs.find { it.uriString == uriString }
        override suspend fun getDocumentByContentHash(contentHash: String): DocumentEntity? = docs.find { it.contentHash == contentHash }
        override suspend fun countDocumentsByUri(uriString: String): Int = 0
        override suspend fun getDocumentsByIds(ids: List<String>): List<DocumentEntity> = emptyList()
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

    private class FakeCatDao : CategoryDao {
        override fun getAllCategories(): Flow<List<CategoryEntity>> = flowOf(emptyList())
        override suspend fun getAllCategoriesSync(): List<CategoryEntity> = emptyList()
        override suspend fun insertCategories(categories: List<CategoryEntity>) {}
        override suspend fun getCategoryCount(): Int = 0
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

    private fun createEngine(docs: List<DocumentEntity> = emptyList()): ZenAiRetrievalEngine {
        val dataLoader = com.zenvora.app.core.ai.ZenAiDataLoader()
        val taxStream = javaClass.getResourceAsStream("/app_taxonomy.json")
            ?: javaClass.classLoader!!.getResourceAsStream("app_taxonomy.json")!!
        val intentsStream = javaClass.getResourceAsStream("/zen_ai_intents.json")
            ?: javaClass.classLoader!!.getResourceAsStream("zen_ai_intents.json")!!
        dataLoader.loadFromStreams(taxStream, intentsStream)
        val resolver = com.zenvora.app.core.ai.ZenAiIntentResolver(dataLoader)
        val retriever = com.zenvora.app.core.ai.ZenAiDocumentRetriever(dataLoader)
        return ZenAiRetrievalEngine(
            documentDao = FakeDocDao(docs),
            categoryDao = FakeCatDao(),
            folderDao = FakeFolderDao(),
            resolver = resolver,
            retriever = retriever,
            dataLoader = dataLoader,
            dispatchers = testDispatchers
        )
    }

    private val engine by lazy { createEngine() }

    @Test
    fun greeting_returnsHelpfulResponseWithoutAccessingDocs() = runBlocking {
        val response = engine.query("Hello")
        assertTrue(response.replyText.contains("How can I help you with your documents"))
        assertTrue(response.matchedDocuments.isEmpty())
        assertFalse(response.isUncertain)
    }

    @Test
    fun capabilities_explainsDocumentManagementFeatures() = runBlocking {
        val response = engine.query("What can you do?")
        assertTrue(response.replyText.contains("find, search", ignoreCase = true))
        assertTrue(response.matchedDocuments.isEmpty())
    }

    @Test
    fun dateInquiry_returnsCurrentDateString() = runBlocking {
        val response = engine.query("What is today's date?")
        assertTrue(response.replyText.startsWith("Today's date is"))
        assertTrue(response.matchedDocuments.isEmpty())
    }

    @Test
    fun timeInquiry_returnsCurrentTimeString() = runBlocking {
        val response = engine.query("What time is it?")
        assertTrue(response.replyText.startsWith("The current time is"))
        assertTrue(response.matchedDocuments.isEmpty())
    }

    @Test
    fun privacyInquiry_assuresLocalOnDeviceSecurity() = runBlocking {
        val response = engine.query("Is my data safe and private?")
        assertTrue(response.replyText.contains("stored privately", ignoreCase = true))
        assertTrue(response.matchedDocuments.isEmpty())
    }

    @Test
    fun recentDocuments_retrievesRealDocumentsSortedByRecency() = runBlocking {
        val now = System.currentTimeMillis()
        val doc1 = DocumentEntity(
            id = "d1", displayName = "Old.pdf", originalName = "Old.pdf",
            uriString = "content://1", mimeType = "application/pdf", sizeBytes = 100L,
            categoryId = "other", createdAt = now - 100000, modifiedAt = now - 100000
        )
        val doc2 = DocumentEntity(
            id = "d2", displayName = "Newest.pdf", originalName = "Newest.pdf",
            uriString = "content://2", mimeType = "application/pdf", sizeBytes = 100L,
            categoryId = "other", createdAt = now, modifiedAt = now
        )

        val populatedEngine = createEngine(listOf(doc1, doc2))
        val response = populatedEngine.query("Show my recent documents")

        assertEquals(2, response.matchedDocuments.size)
        assertEquals("d2", response.matchedDocuments[0].document.id)
        assertEquals("d1", response.matchedDocuments[1].document.id)
    }
}
