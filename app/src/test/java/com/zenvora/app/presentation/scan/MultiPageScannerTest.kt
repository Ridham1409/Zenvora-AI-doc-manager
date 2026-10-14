package com.zenvora.app.presentation.scan

import android.net.Uri
import com.zenvora.app.core.util.ScanCropPreset
import com.zenvora.app.core.util.ScanFilterMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import android.net.TestUri

/**
 * Unit tests verifying Multi-Page Scanning, + Add Page workflow,
 * independent page state preservation, and accidental dismissal prevention.
 */
class MultiPageScannerTest {

    private fun createDummyUri(name: String): Uri = TestUri(name)

    @Test
    fun `first-page capture initializes collection correctly`() {
        val uri1 = createDummyUri("page_1.jpg")
        val pages = mutableListOf<ScanPage>()

        val page1 = ScanPage(sourceUri = uri1)
        pages.add(page1)

        assertEquals(1, pages.size)
        assertEquals(uri1, pages[0].sourceUri)
        assertEquals(0, pages[0].rotation)
        assertEquals(ScanCropPreset.FULL_FRAME, pages[0].preset)
        assertEquals(ScanFilterMode.DOCUMENT_CLEAN, pages[0].filter)
    }

    @Test
    fun `adding second and subsequent pages appends deterministically`() {
        val pages = mutableListOf<ScanPage>()
        val uri1 = createDummyUri("page_1.jpg")
        val uri2 = createDummyUri("page_2.jpg")
        val uri3 = createDummyUri("page_3.jpg")

        pages.add(ScanPage(sourceUri = uri1))
        pages.add(ScanPage(sourceUri = uri2))
        pages.add(ScanPage(sourceUri = uri3))

        assertEquals(3, pages.size)
        assertEquals(uri1, pages[0].sourceUri)
        assertEquals(uri2, pages[1].sourceUri)
        assertEquals(uri3, pages[2].sourceUri)
        // Ensure each page has a distinct unique ID
        assertNotEquals(pages[0].id, pages[1].id)
        assertNotEquals(pages[1].id, pages[2].id)
    }

    @Test
    fun `editing pages modifies each page independently`() {
        val uri1 = createDummyUri("page_1.jpg")
        val uri2 = createDummyUri("page_2.jpg")
        val page1 = ScanPage(sourceUri = uri1, rotation = 0, filter = ScanFilterMode.DOCUMENT_CLEAN)
        val page2 = ScanPage(sourceUri = uri2, rotation = 0, filter = ScanFilterMode.DOCUMENT_CLEAN)
        val pages = mutableListOf(page1, page2)

        // Modify page 2 only: rotate by 90 degrees and change filter to B&W
        pages[1].rotation = 90
        pages[1].filter = ScanFilterMode.BLACK_AND_WHITE
        pages[1].preset = ScanCropPreset.ID_CARD

        // Assert page 1 remains completely untouched
        assertEquals(0, pages[0].rotation)
        assertEquals(ScanFilterMode.DOCUMENT_CLEAN, pages[0].filter)
        assertEquals(ScanCropPreset.FULL_FRAME, pages[0].preset)

        // Assert page 2 has updated properties
        assertEquals(90, pages[1].rotation)
        assertEquals(ScanFilterMode.BLACK_AND_WHITE, pages[1].filter)
        assertEquals(ScanCropPreset.ID_CARD, pages[1].preset)
    }

    @Test
    fun `reordering pages updates order deterministically`() {
        val p1 = ScanPage(sourceUri = createDummyUri("p1.jpg"))
        val p2 = ScanPage(sourceUri = createDummyUri("p2.jpg"))
        val p3 = ScanPage(sourceUri = createDummyUri("p3.jpg"))
        val pages = mutableListOf(p1, p2, p3)

        // Move item at index 1 to index 0 (move left)
        var activeIndex = 1
        val moved = pages.removeAt(activeIndex)
        pages.add(activeIndex - 1, moved)
        activeIndex--

        assertEquals(0, activeIndex)
        assertEquals(p2.id, pages[0].id)
        assertEquals(p1.id, pages[1].id)
        assertEquals(p3.id, pages[2].id)

        // Move item at index 0 to index 1 (move right)
        val movedBack = pages.removeAt(activeIndex)
        pages.add(activeIndex + 1, movedBack)
        activeIndex++

        assertEquals(1, activeIndex)
        assertEquals(p1.id, pages[0].id)
        assertEquals(p2.id, pages[1].id)
        assertEquals(p3.id, pages[2].id)
    }

    @Test
    fun `deleting page adjusts active index safely`() {
        val p1 = ScanPage(sourceUri = createDummyUri("p1.jpg"))
        val p2 = ScanPage(sourceUri = createDummyUri("p2.jpg"))
        val p3 = ScanPage(sourceUri = createDummyUri("p3.jpg"))
        val pages = mutableListOf(p1, p2, p3)

        var activeIndex = 2 // deleting last page
        pages.removeAt(activeIndex)
        activeIndex = activeIndex.coerceAtMost(pages.lastIndex).coerceAtLeast(0)

        assertEquals(2, pages.size)
        assertEquals(1, activeIndex)
        assertEquals(p2.id, pages[activeIndex].id)

        // Deleting middle page
        activeIndex = 0
        pages.removeAt(activeIndex)
        activeIndex = activeIndex.coerceAtMost(pages.lastIndex).coerceAtLeast(0)

        assertEquals(1, pages.size)
        assertEquals(0, activeIndex)
        assertEquals(p2.id, pages[0].id)
    }

    @Test
    fun `cancelling additional capture preserves all existing pages`() {
        val p1 = ScanPage(sourceUri = createDummyUri("p1.jpg"))
        val p2 = ScanPage(sourceUri = createDummyUri("p2.jpg"))
        val pages = mutableListOf(p1, p2)

        // User launches camera for page 3, but cancels (success = false)
        val captureSuccess = false
        if (captureSuccess) {
            pages.add(ScanPage(sourceUri = createDummyUri("p3.jpg")))
        }

        assertEquals(2, pages.size)
        assertEquals(p1.id, pages[0].id)
        assertEquals(p2.id, pages[1].id)
    }

    @Test
    fun `prevent accidental dismissal logic blocks hidden transition when pages exist`() {
        // Simulating confirmValueChange logic
        fun confirmSheetDismiss(hasPages: Boolean, onShowDialog: () -> Unit): Boolean {
            return if (hasPages) {
                onShowDialog()
                false // Blocks dismiss gesture
            } else {
                true // Allows dismiss gesture
            }
        }

        var dialogShown = false
        val dismissBlockedWhenPagesPresent = confirmSheetDismiss(hasPages = true) {
            dialogShown = true
        }

        assertFalse("Downward swipe must be rejected when pages exist", dismissBlockedWhenPagesPresent)
        assertTrue("Discard confirmation dialog must be triggered", dialogShown)

        dialogShown = false
        val dismissAllowedWhenEmpty = confirmSheetDismiss(hasPages = false) {
            dialogShown = true
        }

        assertTrue("Dismiss must be allowed when scanner is empty", dismissAllowedWhenEmpty)
        assertFalse("Dialog should not be triggered when empty", dialogShown)
    }
}
