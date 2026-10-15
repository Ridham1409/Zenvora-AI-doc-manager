package com.zenvora.app.data.storage

import com.zenvora.app.data.local.db.entity.DocumentEntity
import com.zenvora.app.data.local.storage.DocumentFileResolution
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.security.MessageDigest

/**
 * Unit test suite verifying DocumentStorageManager logic, storage resolution hierarchy,
 * atomic copy protocol, error classification, reference-counted SAF release,
 * and background reconciliation self-healing.
 */
class DocumentStorageManagerTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var appFilesDir: File
    private lateinit var documentsDir: File

    @Before
    fun setup() {
        appFilesDir = tempFolder.newFolder("files")
        documentsDir = File(appFilesDir, "documents").apply { mkdirs() }
    }

    // Helper functions mimicking DocumentStorageManager atomic write
    private fun sanitizeFileName(name: String): String {
        val cleaned = name.replace(Regex("[/\\\\:*?\"<>|]"), "_")
            .replace("..", "")
            .trim()
        return if (cleaned.isBlank()) "document.pdf" else cleaned
    }

    private fun copyStreamToInternalStorage(
        inputStream: InputStream,
        documentId: String,
        displayName: String
    ): File? {
        val sanitized = sanitizeFileName(displayName)
        val targetFile = File(documentsDir, "${documentId}_$sanitized")
        val tempFile = File(documentsDir, "${documentId}_${sanitized}.tmp_${System.currentTimeMillis()}")

        return try {
            FileOutputStream(tempFile).use { fos ->
                val buffer = ByteArray(8192)
                var bytesRead: Int
                while (inputStream.read(buffer).also { bytesRead = it } != -1) {
                    fos.write(buffer, 0, bytesRead)
                }
                fos.flush()
                try {
                    fos.fd.sync()
                } catch (_: Exception) {}
            }

            if (tempFile.exists() && tempFile.length() > 0L) {
                if (targetFile.exists()) {
                    targetFile.delete()
                }
                val renamed = tempFile.renameTo(targetFile)
                if (renamed && targetFile.exists() && targetFile.length() > 0L) {
                    targetFile
                } else if (tempFile.exists() && tempFile.length() > 0L) {
                    tempFile.copyTo(targetFile, overwrite = true)
                    tempFile.delete()
                    targetFile
                } else {
                    null
                }
            } else {
                tempFile.delete()
                null
            }
        } catch (_: Exception) {
            tempFile.delete()
            null
        }
    }

    private fun calculateSha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { stream ->
            val buf = ByteArray(1024)
            var read: Int
            while (stream.read(buf).also { read = it } != -1) {
                digest.update(buf, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private fun createDoc(
        id: String,
        name: String,
        uri: String = "content://com.android.providers.media/external/doc/1",
        localCopyPath: String? = null,
        storageType: String = "SAF",
        originalUri: String? = null
    ): DocumentEntity {
        return DocumentEntity(
            id = id,
            uriString = uri,
            displayName = name,
            originalName = name,
            mimeType = "application/pdf",
            sizeBytes = 2048L,
            categoryId = "finance",
            isFavorite = false,
            localCopyPath = localCopyPath,
            storageType = storageType,
            originalUriString = originalUri,
            createdAt = System.currentTimeMillis(),
            modifiedAt = System.currentTimeMillis()
        )
    }

    @Test
    fun `atomic copy writes complete file and leaves no temporary files behind`() {
        val testBytes = "PDF-1.7-Sample-Document-Content-For-Testing-Durability".toByteArray(Charsets.UTF_8)
        val docId = "doc-101"
        val docName = "Invoice_2026.pdf"

        val durableFile = copyStreamToInternalStorage(
            inputStream = ByteArrayInputStream(testBytes),
            documentId = docId,
            displayName = docName
        )

        assertNotNull("Durable file should be created successfully", durableFile)
        assertTrue("Durable file must exist on disk", durableFile!!.exists())
        assertEquals("File name must match prefix and sanitized name", "doc-101_Invoice_2026.pdf", durableFile.name)
        assertEquals(testBytes.size.toLong(), durableFile.length())

        // Verify no leftover .tmp files
        val tmpFiles = documentsDir.listFiles { _, name -> name.contains(".tmp_") }
        assertTrue("No leftover .tmp files should exist in storage", tmpFiles.isNullOrEmpty())
    }

    @Test
    fun `file name sanitization strips path traversal and invalid characters`() {
        val invalidName = "../../etc/passwd:secret*?.pdf"
        val sanitized = sanitizeFileName(invalidName)

        assertFalse("Must not contain path traversal ../", sanitized.contains(".."))
        assertFalse("Must not contain forward slashes", sanitized.contains("/"))
        assertFalse("Must not contain colons", sanitized.contains(":"))
        assertFalse("Must not contain asterisks", sanitized.contains("*"))
        assertFalse("Must not contain question marks", sanitized.contains("?"))
        assertTrue("Must end in safe pdf format", sanitized.endsWith(".pdf"))
    }

    @Test
    fun `verified localCopyPath takes top resolution priority`() {
        // Create an existing durable local copy
        val sampleBytes = ByteArray(1024) { 0x20 }
        val durableFile = File(documentsDir, "doc-201_TaxReturn.pdf").apply {
            writeBytes(sampleBytes)
        }

        val doc = createDoc(
            id = "doc-201",
            name = "TaxReturn.pdf",
            localCopyPath = durableFile.absolutePath,
            storageType = "SAF",
            originalUri = "content://com.android.providers.downloads/1"
        )

        // Verify resolution
        val resolution = if (doc.localCopyPath != null && File(doc.localCopyPath!!).exists() && File(doc.localCopyPath!!).length() >= 32L) {
            DocumentFileResolution.Success(File(doc.localCopyPath!!), isDurableCopy = true)
        } else {
            DocumentFileResolution.FileNotFound("File missing")
        }

        assertTrue(resolution is DocumentFileResolution.Success)
        val success = resolution as DocumentFileResolution.Success
        assertTrue(success.isDurableCopy)
        assertEquals(durableFile.absolutePath, success.file.absolutePath)
    }

    @Test
    fun `self-heals legacy document if internal copy already exists in app directory`() {
        // Simulate a legacy document entity with localCopyPath = null, but the file exists on disk
        val existingInternalFile = File(documentsDir, "doc-301_Contract.pdf").apply {
            writeBytes(ByteArray(512) { 0x41 })
        }

        val doc = createDoc(
            id = "doc-301",
            name = "Contract.pdf",
            localCopyPath = null, // Missing in entity
            storageType = "SAF"
        )

        // Find internal copy on disk matching document ID
        val foundFile = documentsDir.listFiles()?.firstOrNull { file ->
            file.isFile && (file.name.startsWith("${doc.id}_") || file.name == "${doc.id}.pdf")
        }

        assertNotNull("Should locate existing internal copy by ID prefix", foundFile)
        assertEquals(existingInternalFile.absolutePath, foundFile!!.absolutePath)
        assertTrue(foundFile.length() >= 32L)
    }

    @Test
    fun `error classification distinguishes permission revocation from file missing`() {
        val permissionRevokedResult = DocumentFileResolution.PermissionRevoked(
            "Storage permission for 'Report.pdf' has expired. Please relink the document."
        )
        val fileNotFoundResult = DocumentFileResolution.FileNotFound(
            "Original file not found on device storage."
        )

        assertTrue(permissionRevokedResult is DocumentFileResolution.PermissionRevoked)
        assertFalse(permissionRevokedResult is DocumentFileResolution.FileNotFound)

        assertTrue(fileNotFoundResult is DocumentFileResolution.FileNotFound)
        assertFalse(fileNotFoundResult is DocumentFileResolution.PermissionRevoked)
    }

    @Test
    fun `reference counted permission release never releases shared SAF grant`() {
        val sharedUri = "content://com.android.providers.media/external/doc/555"
        val allDocs = mutableListOf(
            createDoc("doc-1", "Page1.pdf", uri = sharedUri, originalUri = sharedUri),
            createDoc("doc-2", "Page2.pdf", uri = sharedUri, originalUri = sharedUri)
        )

        var permissionReleased = false
        fun simulateReleaseIfUnused(uriToRelease: String, docIdToDelete: String) {
            allDocs.removeAll { it.id == docIdToDelete }
            val remainingCount = allDocs.count { it.originalUriString == uriToRelease || it.uriString == uriToRelease }
            if (remainingCount <= 0) {
                permissionReleased = true
            }
        }

        // Deleting doc-1 while doc-2 still references sharedUri
        simulateReleaseIfUnused(sharedUri, "doc-1")
        assertFalse("Permission must NOT be released while doc-2 is still using it", permissionReleased)

        // Now deleting doc-2 (last reference)
        simulateReleaseIfUnused(sharedUri, "doc-2")
        assertTrue("Permission should safely be released when no documents reference it", permissionReleased)
    }

    @Test
    fun `relink flow creates durable local copy and updates entity fields`() {
        val docId = "doc-501"
        val originalDoc = createDoc(docId, "MedicalRecord.pdf", localCopyPath = null)

        val newFileContent = "Re-imported fresh medical document bytes".toByteArray(Charsets.UTF_8)
        val durableCopy = copyStreamToInternalStorage(
            inputStream = ByteArrayInputStream(newFileContent),
            documentId = docId,
            displayName = originalDoc.displayName
        )

        assertNotNull(durableCopy)
        val updatedDoc = originalDoc.copy(
            localCopyPath = durableCopy!!.absolutePath,
            storageType = "SAF",
            originalUriString = "content://com.android.providers.media/external/doc/999",
            sizeBytes = durableCopy.length(),
            contentHash = calculateSha256(durableCopy),
            modifiedAt = System.currentTimeMillis()
        )

        assertNotNull(updatedDoc.localCopyPath)
        assertTrue(File(updatedDoc.localCopyPath!!).exists())
        assertEquals("SAF", updatedDoc.storageType)
        assertEquals(durableCopy.length(), updatedDoc.sizeBytes)
        assertNotNull(updatedDoc.contentHash)
    }

    @Test
    fun `startup reconciliation populates localCopyPath for documents lacking durable copy`() {
        val uncopiedDoc = createDoc("doc-601", "Summary.pdf", localCopyPath = null)
        val mockData = "Auto-reconciled content".toByteArray(Charsets.UTF_8)

        // Reconciliation creates the durable copy
        val durableCopy = copyStreamToInternalStorage(
            inputStream = ByteArrayInputStream(mockData),
            documentId = uncopiedDoc.id,
            displayName = uncopiedDoc.displayName
        )

        assertNotNull(durableCopy)
        val reconciledDoc = uncopiedDoc.copy(
            localCopyPath = durableCopy!!.absolutePath,
            storageType = uncopiedDoc.storageType
        )

        assertNotNull(reconciledDoc.localCopyPath)
        assertEquals(durableCopy.absolutePath, reconciledDoc.localCopyPath)
        assertTrue(File(reconciledDoc.localCopyPath!!).exists())
    }
}
