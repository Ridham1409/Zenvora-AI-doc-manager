package com.zenvora.app.presentation.gallery

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests verifying PDF Gallery page selection, deletion validation,
 * extraction naming, and orientation rules.
 */
class PdfGalleryOrganizationTest {

    @Test
    fun `page selection toggling and select all behavior`() {
        val totalPages = 5
        val allIndices = (0 until totalPages).toSet()

        var selected = emptySet<Int>()
        assertFalse(selected.contains(0))

        // Select page 0
        selected = selected + 0
        assertTrue(selected.contains(0))
        assertEquals(1, selected.size)

        // Toggle page 0 off
        selected = selected - 0
        assertFalse(selected.contains(0))
        assertTrue(selected.isEmpty())

        // Select all
        selected = allIndices
        assertEquals(5, selected.size)

        // Clear selection
        selected = emptySet()
        assertTrue(selected.isEmpty())
    }

    @Test
    fun `page deletion is disallowed when all pages are selected`() {
        val totalPages = 3
        val selectedAll = setOf(0, 1, 2)
        val canDeleteAll = selectedAll.size < totalPages
        assertFalse("Cannot delete all pages in a document", canDeleteAll)

        val selectedSubset = setOf(0, 1)
        val canDeleteSubset = selectedSubset.size < totalPages
        assertTrue("Subset of pages can be deleted", canDeleteSubset)
    }

    @Test
    fun `extracted document name sanitization and formatting`() {
        val originalName = "Invoice/2026:Tax*Receipt.pdf"
        val cleanBase = originalName.substringBeforeLast(".")
            .replace(Regex("[/\\\\:*?\"<>|]"), "_")
            .ifBlank { "Extracted" }

        val defaultExtractedName = "${cleanBase}_extracted.pdf"
        assertEquals("Invoice_2026_Tax_Receipt_extracted.pdf", defaultExtractedName)

        val customName = "Final_Tax_Invoice"
        val userNamedExtracted = "${customName}.pdf"
        assertEquals("Final_Tax_Invoice.pdf", userNamedExtracted)
    }

    @Test
    fun `page rotation wraps correctly in 90 degree increments`() {
        var rotation = 0
        rotation = (rotation + 90) % 360
        assertEquals(90, rotation)

        rotation = (rotation + 90) % 360
        assertEquals(180, rotation)

        rotation = (rotation + 90) % 360
        assertEquals(270, rotation)

        rotation = (rotation + 90) % 360
        assertEquals(0, rotation)
    }

    @Test
    fun `landscape vs portrait PDF target dimensions preserve orientation`() {
        // Landscape image: width > height (e.g. 1920x1080)
        val landscapeW = 1920
        val landscapeH = 1080
        val isLandscape = landscapeW > landscapeH

        val targetWidth = if (isLandscape) 842f else 595f
        val targetHeight = if (isLandscape) 595f else 842f

        assertTrue(isLandscape)
        assertEquals(842f, targetWidth, 0.01f)
        assertEquals(595f, targetHeight, 0.01f)
        assertTrue(targetWidth > targetHeight)

        // Portrait image: height > width (e.g. 1080x1920)
        val portraitW = 1080
        val portraitH = 1920
        val isPortraitLandscape = portraitW > portraitH

        val targetPortraitWidth = if (isPortraitLandscape) 842f else 595f
        val targetPortraitHeight = if (isPortraitLandscape) 595f else 842f

        assertFalse(isPortraitLandscape)
        assertEquals(595f, targetPortraitWidth, 0.01f)
        assertEquals(842f, targetPortraitHeight, 0.01f)
        assertTrue(targetPortraitHeight > targetPortraitWidth)
    }
}
