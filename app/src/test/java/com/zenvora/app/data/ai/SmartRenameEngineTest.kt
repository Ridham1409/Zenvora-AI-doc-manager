package com.zenvora.app.data.ai

import com.zenvora.app.data.local.db.entity.DocumentEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit test suite verifying SmartRenameEngine behavior, safety,
 * entity extraction, and extension preservation.
 */
class SmartRenameEngineTest {

    private val engine = SmartRenameEngine()

    @Test
    fun drivingLicenceWithHolderName_suggestsCleanFilename() {
        val doc = DocumentEntity(
            id = "doc-1",
            displayName = "document123.pdf",
            originalName = "document123.pdf",
            uriString = "content://docs/1",
            mimeType = "application/pdf",
            sizeBytes = 1024L,
            categoryId = "identity",
            createdAt = 1710000000000L,
            modifiedAt = 1710000000000L,
            extractedText = "Transport Department Gujarat Driving Licence\nName: Ridham Bhavnagariya\nDOB: 15/08/1998"
        )

        val suggestion = engine.suggestRename(doc)

        assertEquals("Driving Licence", suggestion.detectedType)
        assertEquals("Ridham_Bhavnagariya", suggestion.detectedEntity)
        assertEquals("Driving_Licence_Ridham_Bhavnagariya.pdf", suggestion.suggestedName)
        assertTrue(suggestion.rationale.contains("Driving Licence"))
        assertTrue(suggestion.rationale.contains("Ridham Bhavnagariya"))
    }

    @Test
    fun documentWithoutName_suggestsDocTypeWithDate() {
        val doc = DocumentEntity(
            id = "doc-2",
            displayName = "scan_bill.pdf",
            originalName = "scan_bill.pdf",
            uriString = "content://docs/2",
            mimeType = "application/pdf",
            sizeBytes = 2048L,
            categoryId = "finance",
            createdAt = 1710000000000L,
            modifiedAt = 1710000000000L,
            extractedText = "Torrent Power Limited Electricity Bill Amount Due Rs 1200"
        )

        val suggestion = engine.suggestRename(doc)

        assertEquals("Electricity Bill", suggestion.detectedType)
        assertTrue(suggestion.suggestedName.startsWith("Electricity_Bill_"))
        assertTrue(suggestion.suggestedName.endsWith(".pdf"))
    }

    @Test
    fun sanitization_removesIllegalFilesystemCharacters() {
        val rawCandidate = "Driving/Licence: Ridham? *Bhavnagariya* <test>|"
        val clean = engine.sanitizeFilename(rawCandidate)

        assertFalse(clean.contains("/"))
        assertFalse(clean.contains("\\"))
        assertFalse(clean.contains(":"))
        assertFalse(clean.contains("?"))
        assertFalse(clean.contains("*"))
        assertFalse(clean.contains("<"))
        assertFalse(clean.contains(">"))
        assertFalse(clean.contains("|"))
    }

    @Test
    fun extensionPreservation_retainsOriginalExtension() {
        val docJpg = DocumentEntity(
            id = "doc-3",
            displayName = "photo_id.jpg",
            originalName = "photo_id.jpg",
            uriString = "content://docs/3",
            mimeType = "image/jpeg",
            sizeBytes = 512L,
            categoryId = "identity",
            createdAt = 1710000000000L,
            modifiedAt = 1710000000000L,
            extractedText = "Election Commission of India Voter ID Card Name: Aarav Patel"
        )

        val suggestion = engine.suggestRename(docJpg)
        assertTrue(suggestion.suggestedName.endsWith(".jpg"))
        assertEquals("Voter_ID_Aarav_Patel.jpg", suggestion.suggestedName)
    }

    @Test
    fun entityExtraction_rejectsGovernmentAndDepartmentWords() {
        val text = "Government of India Department of Transport Authority"
        val extracted = engine.extractVerifiedEntityName(text)
        assertEquals(null, extracted)
    }
}
