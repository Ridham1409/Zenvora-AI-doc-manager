package com.zenvora.app

import com.zenvora.app.data.scan.DocumentScanManager
import com.zenvora.app.data.scan.ScannedFile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Unit test suite verifying DocumentScanManager filtering rules and batching configuration.
 */
class DocumentScanManagerTest {

    @Test
    fun `file type inclusion rules correctly identify supported document formats`() {
        val includedExts = DocumentScanManager.INCLUDED_EXTENSIONS
        assertTrue(includedExts.contains("pdf"))
        assertTrue(includedExts.contains("jpg"))
        assertTrue(includedExts.contains("jpeg"))
        assertTrue(includedExts.contains("png"))
    }

    @Test
    fun `file type exclusion rules reject non-document formats`() {
        val skippedExts = DocumentScanManager.SKIPPED_EXTENSIONS
        assertTrue(skippedExts.contains("apk"))
        assertTrue(skippedExts.contains("zip"))
        assertTrue(skippedExts.contains("mp4"))
        assertTrue(skippedExts.contains("mp3"))
    }

    @Test
    fun `minimum file size threshold is 100 bytes`() {
        assertEquals(100L, DocumentScanManager.MIN_FILE_SIZE_BYTES)
    }

    @Test
    fun `max files per scan is 1000 and batch size is 50`() {
        assertEquals(1000, DocumentScanManager.MAX_FILES_PER_SCAN)
        assertEquals(50, DocumentScanManager.BATCH_SIZE)
    }

    @Test
    fun `batch chunking divides 120 files into batches of 50`() {
        val simulatedFiles = (1..120).map { i ->
            ScannedFile(
                path = "/storage/emulated/0/Download/doc_$i.pdf",
                name = "doc_$i.pdf",
                size = 10000L,
                lastModified = System.currentTimeMillis(),
                extension = "pdf"
            )
        }

        val batches = simulatedFiles.chunked(DocumentScanManager.BATCH_SIZE)
        assertEquals(3, batches.size)
        assertEquals(50, batches[0].size)
        assertEquals(50, batches[1].size)
        assertEquals(20, batches[2].size)
    }
}
