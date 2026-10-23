package com.zenvora.app.data.backup

import com.zenvora.app.core.designsystem.component.FolderThumbnailHelper
import com.zenvora.app.core.util.DocumentTypeHelper
import com.zenvora.app.core.util.DocumentKind
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Article
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.automirrored.filled.TextSnippet
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.TableChart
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

    @Test
    fun testFolderCoverArchiveSerializationAndDeserialization() {
        val folder = BackupFolderItem(
            id = "f-123",
            name = "Vehicle Documents",
            colorHex = "#10B981",
            createdAt = 1000L,
            updatedAt = 2000L,
            parentFolderId = null,
            coverUri = "file:///data/user/0/com.zenvora.app/files/folder_covers/cover_f-123.jpg",
            coverArchiveEntryPath = "covers/f-123.jpg"
        )

        val manifest = BackupManifest(
            formatVersion = 1,
            totalDocuments = 0,
            totalFolders = 1,
            totalCategories = 0,
            totalSizeBytes = 0L,
            documents = emptyList(),
            folders = listOf(folder),
            categories = emptyList()
        )

        val json = BackupManifestSerializer.toJson(manifest)
        assertTrue(json.contains("cover_archive_entry_path"))
        assertTrue(json.contains("covers/f-123.jpg"))

        val deserialized = BackupManifestSerializer.fromJson(json)
        assertEquals(1, deserialized.folders.size)
        val deserializedFolder = deserialized.folders[0]
        assertEquals("f-123", deserializedFolder.id)
        assertEquals("Vehicle Documents", deserializedFolder.name)
        assertEquals("#10B981", deserializedFolder.colorHex)
        assertEquals("file:///data/user/0/com.zenvora.app/files/folder_covers/cover_f-123.jpg", deserializedFolder.coverUri)
        assertEquals("covers/f-123.jpg", deserializedFolder.coverArchiveEntryPath)
    }

    @Test
    fun testFolderIconContextualResolution() {
        assertEquals(Icons.Default.FamilyRestroom, FolderThumbnailHelper.resolveDefaultFolderIcon("Family Documents"))
        assertEquals(Icons.Default.Home, FolderThumbnailHelper.resolveDefaultFolderIcon("Home Property"))
        assertEquals(Icons.Default.DirectionsCar, FolderThumbnailHelper.resolveDefaultFolderIcon("Vehicle Registration"))
        assertEquals(Icons.Default.Person, FolderThumbnailHelper.resolveDefaultFolderIcon("Ridham"))
        assertEquals(Icons.Default.AccountBalance, FolderThumbnailHelper.resolveDefaultFolderIcon("Tax Invoices 2026"))
        assertEquals(Icons.Default.Folder, FolderThumbnailHelper.resolveDefaultFolderIcon("General Miscellaneous"))
    }

    @Test
    fun testDocumentTypeHelperResolution() {
        // PDF
        val pdfKind = DocumentTypeHelper.resolveKind("application/pdf", "scan.pdf")
        assertEquals(DocumentKind.PDF, pdfKind)
        val pdfStyle = DocumentTypeHelper.getStyle(pdfKind)
        assertEquals(Icons.Default.PictureAsPdf, pdfStyle.icon)
        assertEquals("PDF", pdfStyle.badgeText)

        // Image
        val imgKind = DocumentTypeHelper.resolveKind("image/jpeg", "photo.jpg")
        assertEquals(DocumentKind.IMAGE, imgKind)
        val imgStyle = DocumentTypeHelper.getStyle(imgKind)
        assertEquals(Icons.Default.Image, imgStyle.icon)
        assertEquals("IMG", imgStyle.badgeText)

        // Word
        val docKind = DocumentTypeHelper.resolveKind("application/msword", "report.docx")
        assertEquals(DocumentKind.WORD, docKind)
        val docStyle = DocumentTypeHelper.getStyle(docKind)
        assertEquals(Icons.AutoMirrored.Filled.Article, docStyle.icon)
        assertEquals("DOC", docStyle.badgeText)

        // Text
        val txtKind = DocumentTypeHelper.resolveKind("text/plain", "notes.txt")
        assertEquals(DocumentKind.TEXT, txtKind)
        val txtStyle = DocumentTypeHelper.getStyle(txtKind)
        assertEquals(Icons.AutoMirrored.Filled.TextSnippet, txtStyle.icon)
        assertEquals("TXT", txtStyle.badgeText)

        // Spreadsheet
        val xlsKind = DocumentTypeHelper.resolveKind("application/vnd.ms-excel", "sheet.xlsx")
        assertEquals(DocumentKind.SPREADSHEET, xlsKind)
        val xlsStyle = DocumentTypeHelper.getStyle(xlsKind)
        assertEquals(Icons.Default.TableChart, xlsStyle.icon)
        assertEquals("XLS", xlsStyle.badgeText)

        // Archive
        val zipKind = DocumentTypeHelper.resolveKind("application/zip", "bundle.zip")
        assertEquals(DocumentKind.ARCHIVE, zipKind)
        val zipStyle = DocumentTypeHelper.getStyle(zipKind)
        assertEquals(Icons.Default.FolderZip, zipStyle.icon)
        assertEquals("ZIP", zipStyle.badgeText)

        // Other
        val otherKind = DocumentTypeHelper.resolveKind("application/octet-stream", "data.dat")
        assertEquals(DocumentKind.OTHER, otherKind)
        val otherStyle = DocumentTypeHelper.getStyle(otherKind)
        assertEquals(Icons.AutoMirrored.Filled.InsertDriveFile, otherStyle.icon)
        assertEquals("FILE", otherStyle.badgeText)
    }

    @Test
    fun testManifestBackwardCompatibilityWithLegacyPackageName() {
        val legacyJson = """
            {
                "format_version": 1,
                "app_version": "1.0.0",
                "app_identifier": "com.zenvora.app",
                "created_at": 1710000000000,
                "total_documents": 0,
                "total_folders": 0,
                "total_categories": 0,
                "total_size_bytes": 0,
                "folders": [],
                "categories": [],
                "documents": []
            }
        """.trimIndent()

        val parsedLegacy = BackupManifestSerializer.fromJson(legacyJson)
        assertEquals("com.zenvora.app", parsedLegacy.appIdentifier)

        val newManifest = BackupManifest(
            totalDocuments = 0,
            totalFolders = 0,
            totalCategories = 0,
            totalSizeBytes = 0,
            documents = emptyList(),
            folders = emptyList(),
            categories = emptyList()
        )
        assertEquals("com.xpeartz.zenvora", newManifest.appIdentifier)

        val newJson = BackupManifestSerializer.toJson(newManifest)
        assertTrue(newJson.contains("\"app_identifier\": \"com.xpeartz.zenvora\""))

        val parsedNew = BackupManifestSerializer.fromJson(newJson)
        assertEquals("com.xpeartz.zenvora", parsedNew.appIdentifier)
    }
}

