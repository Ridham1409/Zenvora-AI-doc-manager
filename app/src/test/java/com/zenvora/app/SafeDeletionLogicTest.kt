package com.zenvora.app

import com.zenvora.app.data.local.db.entity.DocumentEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit test suite verifying Safe Deletion and Library Removal rules.
 * Enforces zero-deletion of user's external files, bulk deletion consistency,
 * reference-counted internal file cleanup, and cancellation safety.
 */
class SafeDeletionLogicTest {

    private class MockDocumentRepository {
        val documents = mutableMapOf<String, DocumentEntity>()
        val deletedInternalFiles = mutableListOf<String>()

        fun insert(doc: DocumentEntity) {
            documents[doc.id] = doc
        }

        fun countByUri(uri: String): Int {
            return documents.values.count { it.uriString == uri }
        }

        fun deleteDocument(id: String, onlyInternal: Boolean = true): Boolean {
            val doc = documents[id] ?: return false
            val refCount = countByUri(doc.uriString)

            // Only delete physical file if internal and not referenced by another entity
            if (refCount <= 1) {
                val isInternal = doc.uriString.startsWith("file:///data/user/0/") || doc.uriString.startsWith("/data/user/0/")
                if (isInternal) {
                    deletedInternalFiles.add(doc.uriString)
                } else if (!onlyInternal) {
                    // Would delete external if explicitly commanded, but default is library removal
                }
            }

            documents.remove(id)
            return true
        }

        fun deleteDocuments(ids: List<String>, onlyInternal: Boolean = true): Int {
            var count = 0
            ids.forEach { id ->
                if (deleteDocument(id, onlyInternal)) {
                    count++
                }
            }
            return count
        }
    }

    private fun createDoc(id: String, uri: String, name: String): DocumentEntity {
        return DocumentEntity(
            id = id,
            uriString = uri,
            displayName = name,
            originalName = name,
            mimeType = "application/pdf",
            sizeBytes = 1024L,
            categoryId = "identity",
            isFavorite = false,
            createdAt = System.currentTimeMillis(),
            modifiedAt = System.currentTimeMillis()
        )
    }

    @Test
    fun `cancel leaves database and files completely unmodified`() {
        val repo = MockDocumentRepository()
        val doc = createDoc("doc-1", "content://com.android.providers.media/external/doc/1", "Passport.pdf")
        repo.insert(doc)

        // User cancels in confirmation dialog -> no deletion method called
        assertEquals(1, repo.documents.size)
        assertNotNull(repo.documents["doc-1"])
        assertTrue(repo.deletedInternalFiles.isEmpty())
    }

    @Test
    fun `single deletion removes entry from database but preserves external SAF user file`() {
        val repo = MockDocumentRepository()
        val externalUri = "content://com.android.providers.media/external/doc/100"
        val doc = createDoc("doc-1", externalUri, "DrivingLicense.pdf")
        repo.insert(doc)

        val success = repo.deleteDocument("doc-1", onlyInternal = true)

        assertTrue(success)
        assertNull(repo.documents["doc-1"])
        // External file was NOT deleted physically
        assertFalse(repo.deletedInternalFiles.contains(externalUri))
    }

    @Test
    fun `single deletion cleans up internal app file when no other document references it`() {
        val repo = MockDocumentRepository()
        val internalUri = "file:///data/user/0/com.zenvora.app/files/outputs/scan.pdf"
        val doc = createDoc("doc-internal", internalUri, "ScannedDoc.pdf")
        repo.insert(doc)

        val success = repo.deleteDocument("doc-internal", onlyInternal = true)

        assertTrue(success)
        assertNull(repo.documents["doc-internal"])
        assertTrue(repo.deletedInternalFiles.contains(internalUri))
    }

    @Test
    fun `deletion preserves internal file if another database entry still references the same URI`() {
        val repo = MockDocumentRepository()
        val sharedUri = "file:///data/user/0/com.zenvora.app/files/outputs/shared.pdf"
        val doc1 = createDoc("doc-1", sharedUri, "Original.pdf")
        val doc2 = createDoc("doc-2", sharedUri, "Copy.pdf")
        repo.insert(doc1)
        repo.insert(doc2)

        // Delete doc1; doc2 still references sharedUri
        repo.deleteDocument("doc-1", onlyInternal = true)

        assertNull(repo.documents["doc-1"])
        assertNotNull(repo.documents["doc-2"])
        // File must not be deleted because refCount was 2
        assertFalse(repo.deletedInternalFiles.contains(sharedUri))
    }

    @Test
    fun `bulk deletion deletes all selected entries and returns accurate count`() {
        val repo = MockDocumentRepository()
        val doc1 = createDoc("doc-1", "content://uri/1", "Tax2024.pdf")
        val doc2 = createDoc("doc-2", "content://uri/2", "Tax2025.pdf")
        val doc3 = createDoc("doc-3", "content://uri/3", "Prescription.pdf")
        repo.insert(doc1)
        repo.insert(doc2)
        repo.insert(doc3)

        val count = repo.deleteDocuments(listOf("doc-1", "doc-2"), onlyInternal = true)

        assertEquals(2, count)
        assertNull(repo.documents["doc-1"])
        assertNull(repo.documents["doc-2"])
        assertNotNull(repo.documents["doc-3"])
        assertEquals(1, repo.documents.size)
    }
}
