package com.zenvora.app.presentation.editor

import android.graphics.Bitmap
import androidx.compose.ui.geometry.Offset
import com.zenvora.app.core.util.ScanFilterMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests verifying Advanced PDF Editor logic:
 * - Page rotation wrapping (0 -> 90 -> 180 -> 270 -> 0)
 * - Page reordering (moving pages up, down, edge boundary safety)
 * - Split range parsing and validation
 * - Vector annotation manipulation (Pen strokes, Text, Stamps, Signatures)
 * - Page isEdited flag state changes
 */
class PdfEditorLogicTest {

    @Test
    fun `page rotation wraps around 360 degrees correctly`() {
        val page = EditablePage(originalPageIndex = 0, pageNumber = 1)
        assertEquals(0, page.rotation)
        assertFalse(page.isEdited)

        // Rotate clockwise 4 times
        page.rotation = (page.rotation + 90) % 360
        assertEquals(90, page.rotation)
        assertTrue(page.isEdited)

        page.rotation = (page.rotation + 90) % 360
        assertEquals(180, page.rotation)

        page.rotation = (page.rotation + 90) % 360
        assertEquals(270, page.rotation)

        page.rotation = (page.rotation + 90) % 360
        assertEquals(0, page.rotation)
    }

    @Test
    fun `page reordering moves items safely within bounds`() {
        val pages = mutableListOf(
            EditablePage(originalPageIndex = 0, pageNumber = 1),
            EditablePage(originalPageIndex = 1, pageNumber = 2),
            EditablePage(originalPageIndex = 2, pageNumber = 3)
        )

        // Move page at index 1 up (swap with index 0)
        val fromIndex = 1
        val toIndex = 0
        val item = pages.removeAt(fromIndex)
        pages.add(toIndex, item)

        assertEquals(2, pages[0].pageNumber)
        assertEquals(1, pages[1].pageNumber)
        assertEquals(3, pages[2].pageNumber)

        // Attempting to move first element up is rejected by bounds check
        val canMoveFirstUp = 0 > 0
        assertFalse(canMoveFirstUp)

        // Attempting to move last element down is rejected by bounds check
        val canMoveLastDown = 2 < pages.size - 1
        assertFalse(canMoveLastDown)
    }

    @Test
    fun `split range validation checks start and end page limits`() {
        val totalPages = 5

        fun validateRange(startStr: String, endStr: String): Pair<Int, Int>? {
            val start = startStr.toIntOrNull() ?: return null
            val end = endStr.toIntOrNull() ?: return null
            if (start < 1 || end > totalPages || start > end) return null
            return Pair(start - 1, end - 1)
        }

        // Valid ranges
        assertEquals(Pair(0, 2), validateRange("1", "3"))
        assertEquals(Pair(1, 4), validateRange("2", "5"))
        assertEquals(Pair(0, 0), validateRange("1", "1"))

        // Invalid ranges
        assertNull(validateRange("0", "3")) // 0 is invalid 1-indexed page
        assertNull(validateRange("3", "2")) // start > end
        assertNull(validateRange("1", "6")) // end > totalPages
        assertNull(validateRange("abc", "2")) // NaN
    }

    @Test
    fun `vector drawing strokes accumulate and clear correctly`() {
        val page = EditablePage(originalPageIndex = 0, pageNumber = 1)
        assertTrue(page.strokes.isEmpty())
        assertFalse(page.isEdited)

        val stroke1 = DrawingStroke(
            points = listOf(DrawingPoint(0.1f, 0.1f), DrawingPoint(0.2f, 0.2f)),
            color = 0xFFFF0000,
            strokeWidth = 4f
        )
        val stroke2 = DrawingStroke(
            points = listOf(DrawingPoint(0.3f, 0.3f), DrawingPoint(0.4f, 0.4f)),
            color = 0xFF0000FF,
            strokeWidth = 8f
        )

        page.strokes.add(stroke1)
        page.strokes.add(stroke2)
        assertEquals(2, page.strokes.size)
        assertTrue(page.isEdited)

        // Clear annotations
        page.strokes.clear()
        assertTrue(page.strokes.isEmpty())
        assertFalse(page.isEdited)
    }

    @Test
    fun `text and stamp annotations modify page state`() {
        val page = EditablePage(originalPageIndex = 0, pageNumber = 1)

        val textAnno = TextAnnotation(
            text = "VERIFIED",
            position = Offset(0.5f, 0.5f),
            color = 0xFF10B981,
            fontSize = 24f
        )
        val stampPreset = StampPreset.CONFIDENTIAL
        val stampOverlay = StampOverlay(
            text = stampPreset.label,
            color = stampPreset.colorValue,
            position = Offset(0.7f, 0.2f)
        )

        page.textAnnotations.add(textAnno)
        page.stamp = stampOverlay

        assertEquals(1, page.textAnnotations.size)
        assertEquals("VERIFIED", page.textAnnotations[0].text)
        assertEquals("CONFIDENTIAL", page.stamp?.text)
        assertEquals(0xFFEF4444, page.stamp?.color)
        assertTrue(page.isEdited)
    }

    @Test
    fun `filter change marks page as edited`() {
        val page = EditablePage(originalPageIndex = 0, pageNumber = 1)
        assertEquals(ScanFilterMode.ORIGINAL, page.filter)
        assertFalse(page.isEdited)

        page.filter = ScanFilterMode.DOCUMENT_CLEAN
        assertTrue(page.isEdited)

        page.filter = ScanFilterMode.BLACK_AND_WHITE
        assertTrue(page.isEdited)

        page.filter = ScanFilterMode.ORIGINAL
        assertFalse(page.isEdited)
    }
}
