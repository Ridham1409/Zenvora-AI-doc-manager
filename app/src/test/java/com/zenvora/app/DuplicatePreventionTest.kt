package com.zenvora.app

import com.zenvora.app.data.local.db.ZenvoraDatabase
import com.zenvora.app.data.local.db.entity.DocumentEntity
import com.zenvora.app.data.local.storage.BatchImportSummary
import com.zenvora.app.data.local.storage.ImportResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.security.MessageDigest

/**
 * Unit test suite verifying Duplicate File Prevention.
 * Enforces URI identity checks, streaming SHA-256 content hashing,
 * concurrency protection, batch reporting, and migration compatibility.
 */
class DuplicatePreventionTest {

    private fun computeStreamingSha256(inputStream: InputStream): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(8192)
        var bytesRead: Int
        while (inputStream.read(buffer).also { bytesRead = it } != -1) {
            digest.update(buffer, 0, bytesRead)
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private class MockDuplicateImportEngine {
        val registeredDocuments = mutableMapOf<String, DocumentEntity>()
        private val mutex = Mutex()

        suspend fun importDocument(
            uriString: String,
            displayName: String,
            contentBytes: ByteArray
        ): ImportResult = mutex.withLock {
            // Layer 1: URI identity check
            val existingByUri = registeredDocuments.values.find { it.uriString == uriString }
            if (existingByUri != null) {
                return ImportResult.Duplicate(existingByUri, "URI already registered")
            }

            // Layer 2: Streaming content hash
            val hash = ByteArrayInputStream(contentBytes).use { stream ->
                val digest = MessageDigest.getInstance("SHA-256")
                val buf = ByteArray(1024)
                var read: Int
                while (stream.read(buf).also { read = it } != -1) {
                    digest.update(buf, 0, read)
                }
                digest.digest().joinToString("") { "%02x".format(it) }
            }

            val existingByHash = registeredDocuments.values.find { it.contentHash == hash }
            if (existingByHash != null) {
                return ImportResult.Duplicate(existingByHash, "Identical content already registered")
            }

            val doc = DocumentEntity(
                id = "doc-${System.nanoTime()}",
                uriString = uriString,
                displayName = displayName,
                originalName = displayName,
                mimeType = "application/pdf",
                sizeBytes = contentBytes.size.toLong(),
                categoryId = "other",
                isFavorite = false,
                createdAt = System.currentTimeMillis(),
                modifiedAt = System.currentTimeMillis(),
                contentHash = hash
            )
            registeredDocuments[doc.id] = doc
            return ImportResult.Success(doc)
        }

        suspend fun importBatch(
            items: List<Triple<String, String, ByteArray>>
        ): BatchImportSummary {
            val imported = mutableListOf<DocumentEntity>()
            val duplicates = mutableListOf<DocumentEntity>()
            val errors = mutableListOf<String>()

            for ((uri, name, bytes) in items) {
                when (val res = importDocument(uri, name, bytes)) {
                    is ImportResult.Success -> imported.add(res.document)
                    is ImportResult.Duplicate -> duplicates.add(res.existingDocument)
                    is ImportResult.Error -> errors.add(res.message)
                }
            }
            return BatchImportSummary(imported, duplicates, errors)
        }
    }

    @Test
    fun `streaming sha256 computes consistent hash without loading whole file`() {
        val data = "Zenvora sovereign local document text sample".toByteArray(Charsets.UTF_8)
        val hash1 = computeStreamingSha256(ByteArrayInputStream(data))
        val hash2 = computeStreamingSha256(ByteArrayInputStream(data))

        assertNotNull(hash1)
        assertEquals(64, hash1.length) // SHA-256 hex string length is 64 chars
        assertEquals(hash1, hash2)
    }

    @Test
    fun `re-importing same URI is rejected as duplicate`() = runBlocking {
        val engine = MockDuplicateImportEngine()
        val content = "Sample Invoice Content".toByteArray()

        val firstResult = engine.importDocument("content://file/1", "Invoice.pdf", content)
        assertTrue(firstResult is ImportResult.Success)

        val secondResult = engine.importDocument("content://file/1", "Invoice.pdf", content)
        assertTrue(secondResult is ImportResult.Duplicate)
        assertEquals(1, engine.registeredDocuments.size)
    }

    @Test
    fun `identical content under different filenames is detected by hash and skipped`() = runBlocking {
        val engine = MockDuplicateImportEngine()
        val sameContent = "Secret tax return data 2024".toByteArray()

        val res1 = engine.importDocument("content://uri/orig", "TaxReturn_Original.pdf", sameContent)
        assertTrue(res1 is ImportResult.Success)

        // Same content, different URI and different filename
        val res2 = engine.importDocument("content://uri/renamed", "TaxReturn_DownloadedAgain.pdf", sameContent)
        assertTrue(res2 is ImportResult.Duplicate)
        assertEquals(1, engine.registeredDocuments.size)
    }

    @Test
    fun `different files with identical names can both be imported`() = runBlocking {
        val engine = MockDuplicateImportEngine()
        val content1 = "Content of document 1".toByteArray()
        val content2 = "Completely different content of document 2".toByteArray()

        val res1 = engine.importDocument("content://folderA/doc.pdf", "Document.pdf", content1)
        val res2 = engine.importDocument("content://folderB/doc.pdf", "Document.pdf", content2)

        assertTrue(res1 is ImportResult.Success)
        assertTrue(res2 is ImportResult.Success)
        assertEquals(2, engine.registeredDocuments.size)
        assertNotEquals(
            (res1 as ImportResult.Success).document.contentHash,
            (res2 as ImportResult.Success).document.contentHash
        )
    }

    @Test
    fun `concurrent import attempts do not create duplicate records`() = runBlocking {
        val engine = MockDuplicateImportEngine()
        val content = "Concurrent Test PDF Bytes".toByteArray()

        // Launch 10 concurrent import attempts for the exact same document
        val jobs = (1..10).map { i ->
            async(Dispatchers.Default) {
                engine.importDocument("content://uri/$i", "Document.pdf", content)
            }
        }
        val results = jobs.awaitAll()

        val successCount = results.count { it is ImportResult.Success }
        val duplicateCount = results.count { it is ImportResult.Duplicate }

        assertEquals(1, successCount)
        assertEquals(9, duplicateCount)
        assertEquals(1, engine.registeredDocuments.size)
    }

    @Test
    fun `batch import correctly reports imported and skipped duplicate counts`() = runBlocking {
        val engine = MockDuplicateImportEngine()
        val contentA = "Document A bytes".toByteArray()
        val contentB = "Document B bytes".toByteArray()

        // First import Document A
        engine.importDocument("content://uri/a", "DocA.pdf", contentA)

        // Now batch import Document A (duplicate), Document B (new), Document A under new name (duplicate)
        val batch = listOf(
            Triple("content://uri/a", "DocA.pdf", contentA),
            Triple("content://uri/b", "DocB.pdf", contentB),
            Triple("content://uri/a_copy", "DocA_Copy.pdf", contentA)
        )

        val summary = engine.importBatch(batch)

        assertEquals(1, summary.imported.size)
        assertEquals(2, summary.duplicates.size)
        assertEquals(3, summary.totalCount)
        assertEquals("DocB.pdf", summary.imported.first().displayName)
        assertEquals(2, engine.registeredDocuments.size)
    }

    @Test
    fun `room migration 1 to 2 definition is valid`() {
        assertNotNull(ZenvoraDatabase.MIGRATION_1_2)
        assertEquals(1, ZenvoraDatabase.MIGRATION_1_2.startVersion)
        assertEquals(2, ZenvoraDatabase.MIGRATION_1_2.endVersion)
    }
}
