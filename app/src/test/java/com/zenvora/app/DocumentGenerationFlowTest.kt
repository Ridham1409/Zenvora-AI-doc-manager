package com.zenvora.app

import com.zenvora.app.data.local.db.entity.DocumentEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.UUID

class DocumentGenerationFlowTest {

    @Test
    fun generatedDocument_hasDerivedFlagAndProperMimeType() {
        val docId = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        val fileName = "Scan_12345.pdf"

        val entity = DocumentEntity(
            id = docId,
            uriString = "content://com.xpeartz.zenvora.fileprovider/derived/$fileName",
            displayName = fileName,
            originalName = fileName,
            mimeType = "application/pdf",
            sizeBytes = 245000L,
            categoryId = "other",
            createdAt = now,
            modifiedAt = now,
            isDerived = true
        )

        assertNotNull(entity.id)
        assertTrue(entity.isDerived)
        assertEquals("application/pdf", entity.mimeType)
        assertEquals("other", entity.categoryId)
        assertEquals(245000L, entity.sizeBytes)
    }

    @Test
    fun compressedImageDocument_hasDerivedFlagAndJpegMimeType() {
        val docId = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        val fileName = "Compressed_100KB.jpg"

        val entity = DocumentEntity(
            id = docId,
            uriString = "content://com.xpeartz.zenvora.fileprovider/derived/$fileName",
            displayName = fileName,
            originalName = fileName,
            mimeType = "image/jpeg",
            sizeBytes = 98000L,
            categoryId = "other",
            createdAt = now,
            modifiedAt = now,
            isDerived = true
        )

        assertTrue(entity.isDerived)
        assertEquals("image/jpeg", entity.mimeType)
        assertTrue(entity.sizeBytes <= 100 * 1024L)
    }
}
