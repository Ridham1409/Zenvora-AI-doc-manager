package com.zenvora.app

import com.zenvora.app.core.util.FolderCountHelper
import com.zenvora.app.data.local.db.dao.FolderWithCount
import com.zenvora.app.data.local.db.entity.DocumentEntity
import org.junit.Assert.assertEquals
import org.junit.Test

class FolderCountHelperTest {

    private fun createFolder(
        id: String,
        parentId: String? = null,
        name: String = id,
        subfolderCount: Int = 0,
        directDocCount: Int = 0
    ): FolderWithCount {
        return FolderWithCount(
            id = id,
            name = name,
            colorHex = "#3B82F6",
            createdAt = 1000L,
            updatedAt = 1000L,
            documentCount = directDocCount,
            parentFolderId = parentId,
            subfolderCount = subfolderCount
        )
    }

    private fun createDoc(id: String, folderId: String?): DocumentEntity {
        return DocumentEntity(
            id = id,
            uriString = "content://docs/$id",
            displayName = "doc_$id.pdf",
            originalName = "doc_$id.pdf",
            mimeType = "application/pdf",
            sizeBytes = 1024L,
            categoryId = "other",
            createdAt = 1000L,
            modifiedAt = 1000L,
            folderId = folderId
        )
    }

    @Test
    fun computeRecursiveCounts_emptyFolders_returnsEmptyList() {
        val result = FolderCountHelper.computeRecursiveCounts(emptyList(), emptyList())
        assertEquals(0, result.size)
    }

    @Test
    fun computeRecursiveCounts_singleFolderNoDocuments_returnsZeroCounts() {
        val folder = createFolder("root_1")
        val result = FolderCountHelper.computeRecursiveCounts(listOf(folder), emptyList())

        assertEquals(1, result.size)
        val rootResult = result.first { it.id == "root_1" }
        assertEquals(0, rootResult.documentCount)
    }

    @Test
    fun computeRecursiveCounts_unfiledDocuments_areNotCountedInFolders() {
        val folder = createFolder("root_1")
        val doc1 = createDoc("1", "root_1")
        val doc2 = createDoc("2", null) // unfiled
        val doc3 = createDoc("3", null) // unfiled

        val result = FolderCountHelper.computeRecursiveCounts(
            folders = listOf(folder),
            documents = listOf(doc1, doc2, doc3)
        )

        val rootResult = result.first { it.id == "root_1" }
        assertEquals(1, rootResult.documentCount)
    }

    @Test
    fun computeRecursiveCounts_nestedSubfolders_aggregatesRecursivelyWithoutDoubleCounting() {
        // Hierarchy:
        // root (2 direct docs)
        //   ├── child_a (3 direct docs)
        //   │     └── grandchild (1 direct doc)
        //   └── child_b (0 direct docs)
        val root = createFolder("root", null, subfolderCount = 2)
        val childA = createFolder("child_a", "root", subfolderCount = 1)
        val childB = createFolder("child_b", "root", subfolderCount = 0)
        val grandChild = createFolder("grandchild", "child_a", subfolderCount = 0)

        val folders = listOf(root, childA, childB, grandChild)

        val docs = listOf(
            createDoc("d1", "root"),
            createDoc("d2", "root"),
            createDoc("d3", "child_a"),
            createDoc("d4", "child_a"),
            createDoc("d5", "child_a"),
            createDoc("d6", "grandchild")
        )

        val result = FolderCountHelper.computeRecursiveCounts(folders, docs).associateBy { it.id }

        // Verify root:
        // direct docs: 2
        // total recursive docs: 2 + 3 + 1 = 6
        // direct subfolders: 2 (child_a, child_b)
        val rootCounts = result["root"]
        assertEquals(6, rootCounts?.documentCount)
        assertEquals(2, rootCounts?.subfolderCount)

        // Verify child_a:
        // direct docs: 3
        // total recursive docs: 3 + 1 = 4
        // direct subfolders: 1 (grandchild)
        val childACounts = result["child_a"]
        assertEquals(4, childACounts?.documentCount)
        assertEquals(1, childACounts?.subfolderCount)

        // Verify child_b:
        // direct docs: 0
        // total recursive docs: 0
        val childBCounts = result["child_b"]
        assertEquals(0, childBCounts?.documentCount)
        assertEquals(0, childBCounts?.subfolderCount)

        // Verify grandchild:
        // direct docs: 1
        // total recursive docs: 1
        val grandChildCounts = result["grandchild"]
        assertEquals(1, grandChildCounts?.documentCount)
        assertEquals(0, grandChildCounts?.subfolderCount)
    }

    @Test
    fun computeRecursiveCounts_handlesCircularHierarchyGracefully() {
        // Defensive check: circular link folder_a <-> folder_b
        val folderA = createFolder("a", "b")
        val folderB = createFolder("b", "a")

        val docA = createDoc("da", "a")
        val docB = createDoc("db", "b")

        val result = FolderCountHelper.computeRecursiveCounts(listOf(folderA, folderB), listOf(docA, docB)).associateBy { it.id }

        // Ensure no StackOverflow and each resolves without crashing
        assertEquals(2, result["a"]?.documentCount)
        assertEquals(2, result["b"]?.documentCount)
    }
}
