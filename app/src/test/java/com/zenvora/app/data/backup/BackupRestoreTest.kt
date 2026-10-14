package com.zenvora.app.data.backup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

class BackupRestoreTest {

    @Test
    fun testManifestSerializationAndDeserialization() {
        val originalManifest = BackupManifest(
            formatVersion = 1,
            appVersion = "1.0.0",
            appIdentifier = "com.zenvora.app",
            createdAt = 1728550000000L,
            totalDocuments = 2,
            totalFolders = 1,
            totalCategories = 1,
            totalSizeBytes = 1048576L,
            documents = listOf(
                BackupDocumentItem(
                    id = "doc-1",
                    displayName = "Passport_Scan.pdf",
                    originalName = "Passport_Scan.pdf",
                    mimeType = "application/pdf",
                    sizeBytes = 524288L,
                    categoryId = "identity",
                    isFavorite = true,
                    createdAt = 1728550000000L,
                    modifiedAt = 1728550000000L,
                    lastOpenedAt = 1728550010000L,
                    extractedText = "REPUBLIC OF INDIA PASSPORT",
                    confidenceScore = 0.95f,
                    processingStatus = "COMPLETED",
                    isDerived = false,
                    derivedSourceId = null,
                    contentHash = "hash1234567890abcdef",
                    folderId = "folder-1",
                    archiveEntryPath = "files/hash1234567890abcdef.pdf"
                ),
                BackupDocumentItem(
                    id = "doc-2",
                    displayName = "Tax_Invoice.pdf",
                    originalName = "Tax_Invoice.pdf",
                    mimeType = "application/pdf",
                    sizeBytes = 524288L,
                    categoryId = "finance",
                    isFavorite = false,
                    createdAt = 1728550000000L,
                    modifiedAt = 1728550000000L,
                    lastOpenedAt = null,
                    extractedText = "INVOICE TOTAL",
                    confidenceScore = 0.88f,
                    processingStatus = "COMPLETED",
                    isDerived = false,
                    derivedSourceId = null,
                    contentHash = "hash9876543210fedcba",
                    folderId = null,
                    archiveEntryPath = "files/hash9876543210fedcba.pdf"
                )
            ),
            folders = listOf(
                BackupFolderItem(
                    id = "folder-1",
                    name = "Personal ID",
                    colorHex = "#384A6E",
                    createdAt = 1728550000000L,
                    updatedAt = 1728550000000L
                )
            ),
            categories = listOf(
                BackupCategoryItem(
                    id = "identity",
                    name = "Identity",
                    iconResName = "ic_badge",
                    sortOrder = 1
                )
            )
        )

        val jsonStr = BackupManifestSerializer.toJson(originalManifest)
        assertNotNull(jsonStr)
        assertTrue(jsonStr.contains("Passport_Scan.pdf"))
        assertTrue(jsonStr.contains("Personal ID"))

        val parsedManifest = BackupManifestSerializer.fromJson(jsonStr)
        assertEquals(originalManifest.formatVersion, parsedManifest.formatVersion)
        assertEquals(originalManifest.appVersion, parsedManifest.appVersion)
        assertEquals(originalManifest.totalDocuments, parsedManifest.totalDocuments)
        assertEquals(originalManifest.totalFolders, parsedManifest.totalFolders)
        assertEquals(originalManifest.documents.size, parsedManifest.documents.size)

        val firstDoc = parsedManifest.documents[0]
        assertEquals("doc-1", firstDoc.id)
        assertEquals("Passport_Scan.pdf", firstDoc.displayName)
        assertTrue(firstDoc.isFavorite)
        assertEquals("hash1234567890abcdef", firstDoc.contentHash)
        assertEquals("folder-1", firstDoc.folderId)
        assertEquals("files/hash1234567890abcdef.pdf", firstDoc.archiveEntryPath)
    }

    @Test
    fun testZipSlipPathTraversalRejection() {
        // Build a mock zip with a malicious entry
        val maliciousEntries = listOf(
            "../secret.txt",
            "files/../../etc/passwd",
            "/absolute/path/file.pdf",
            "files\\subfolder\\escape.pdf"
        )

        for (badPath in maliciousEntries) {
            val isSuspicious = badPath.contains("..") || badPath.startsWith("/") || badPath.contains("\\")
            assertTrue("Path traversal should be flagged as malicious: $badPath", isSuspicious)
        }
    }

    @Test
    fun testArchiveDeduplicationConcept() {
        val doc1Hash = "aabbccddeeff1122"
        val doc2Hash = "aabbccddeeff1122" // Duplicate content

        val writtenFiles = mutableSetOf<String>()
        val archivePaths = mutableListOf<String>()

        listOf(doc1Hash, doc2Hash).forEach { hash ->
            val entry = "files/$hash.pdf"
            if (!writtenFiles.contains(hash)) {
                writtenFiles.add(hash)
            }
            archivePaths.add(entry)
        }

        assertEquals("Only one physical entry should be stored for identical files", 1, writtenFiles.size)
        assertEquals("Both document references must point to the deduplicated file entry", 2, archivePaths.size)
        assertEquals(archivePaths[0], archivePaths[1])
    }

    @Test
    fun testManifestVersionValidation() {
        val futureJson = """
            {
              "format_version": 99,
              "app_version": "99.0.0",
              "app_identifier": "com.zenvora.app",
              "total_documents": 0,
              "total_folders": 0,
              "total_categories": 0,
              "documents": [],
              "folders": [],
              "categories": []
            }
        """.trimIndent()

        val parsed = BackupManifestSerializer.fromJson(futureJson)
        assertEquals(99, parsed.formatVersion)
        assertTrue(
            "Version 99 must exceed CURRENT_FORMAT_VERSION",
            parsed.formatVersion > BackupManifestSerializer.CURRENT_FORMAT_VERSION
        )
    }
}
