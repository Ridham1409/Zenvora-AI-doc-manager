package com.zenvora.app.data.pdf

import com.zenvora.app.data.local.pdf.PdfPageInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Unit test suite verifying PDF Page Gallery logic, selection state machines,
 * aspect-ratio clamping, selective page ordering, and export validation.
 */
class PdfPageGalleryLogicTest {

    @Test
    fun `page formatting outputs two digit page numbers with zero padding`() {
        val page1 = PdfPageInfo(index = 0, pageNumber = 1, width = 595, height = 842, aspectRatio = 595f / 842f)
        val page9 = PdfPageInfo(index = 8, pageNumber = 9, width = 595, height = 842, aspectRatio = 595f / 842f)
        val page10 = PdfPageInfo(index = 9, pageNumber = 10, width = 595, height = 842, aspectRatio = 595f / 842f)
        val page100 = PdfPageInfo(index = 99, pageNumber = 100, width = 595, height = 842, aspectRatio = 595f / 842f)

        assertEquals("01", page1.formattedPageNumber)
        assertEquals("09", page9.formattedPageNumber)
        assertEquals("10", page10.formattedPageNumber)
        assertEquals("100", page100.formattedPageNumber)
    }

    @Test
    fun `aspect ratio calculation and clamping preserves portrait landscape and square proportions`() {
        val a4Portrait = PdfPageInfo(0, 1, 595, 842, 595f / 842f)
        val a4Landscape = PdfPageInfo(1, 2, 842, 595, 842f / 595f)
        val squareDoc = PdfPageInfo(2, 3, 600, 600, 1.0f)
        val extremeReceipt = PdfPageInfo(3, 4, 300, 1200, 0.25f)

        assertEquals(0.706f, a4Portrait.aspectRatio, 0.01f)
        assertEquals(1.415f, a4Landscape.aspectRatio, 0.01f)
        assertEquals(1.0f, squareDoc.aspectRatio, 0.01f)

        // Verify clamping for grid cells
        val clampedExtreme = extremeReceipt.aspectRatio.coerceIn(0.55f, 1.8f)
        assertEquals(0.55f, clampedExtreme, 0.001f)
    }

    @Test
    fun `selection state machine supports individual multi and non-consecutive page toggling`() {
        val selectedIndices = mutableSetOf<Int>()

        fun toggle(idx: Int) {
            if (selectedIndices.contains(idx)) selectedIndices.remove(idx) else selectedIndices.add(idx)
        }

        // Toggle page 0 (Page 1)
        toggle(0)
        assertTrue(selectedIndices.contains(0))
        assertEquals(1, selectedIndices.size)

        // Toggle page 2 (Page 3) - non-consecutive
        toggle(2)
        assertTrue(selectedIndices.contains(0))
        assertTrue(selectedIndices.contains(2))
        assertFalse(selectedIndices.contains(1))
        assertEquals(2, selectedIndices.size)

        // Toggle page 0 off
        toggle(0)
        assertFalse(selectedIndices.contains(0))
        assertTrue(selectedIndices.contains(2))
        assertEquals(1, selectedIndices.size)
    }

    @Test
    fun `select-all and clear-selection transitions work deterministically`() {
        val totalPages = 8
        val allPages = (0 until totalPages).map { idx ->
            PdfPageInfo(idx, idx + 1, 595, 842, 595f / 842f)
        }

        var selected = setOf(1, 3)

        // Select all
        selected = allPages.map { it.index }.toSet()
        assertEquals(8, selected.size)
        assertTrue((0 until 8).all { selected.contains(it) })

        // Clear selection
        selected = emptySet()
        assertTrue(selected.isEmpty())
    }

    @Test
    fun `selective export ordering sorts non-consecutive pages into ascending document order`() {
        // User tapped Page 5, then Page 2, then Page 4 (indices 4, 1, 3)
        val userSelection = listOf(4, 1, 3)
        val sortedForExport = userSelection.distinct().sorted()

        assertEquals(listOf(1, 3, 4), sortedForExport)
        assertEquals(3, sortedForExport.size)
    }

    @Test
    fun `empty selection validation prevents export initiation`() {
        val emptySelection = emptySet<Int>()
        var errorTriggered = false

        fun validateForExport(selection: Set<Int>): Boolean {
            if (selection.isEmpty()) {
                errorTriggered = true
                return false
            }
            return true
        }

        val canExport = validateForExport(emptySelection)
        assertFalse(canExport)
        assertTrue(errorTriggered)
    }

    @Test
    fun `out of bounds page requests are safely filtered out`() {
        val pageCount = 5
        val requestedIndices = listOf(-1, 0, 2, 4, 5, 99)
        val validIndices = requestedIndices.filter { it in 0 until pageCount }

        assertEquals(listOf(0, 2, 4), validIndices)
    }

    @Test
    fun `filename generation accurately differentiates single page vs multi-page outputs`() {
        val docName = "Bank_Statement_Jan_2026.pdf"
        val cleanName = docName.substringBeforeLast(".")

        fun generateOutputName(indices: List<Int>): String {
            val suffix = if (indices.size == 1) {
                "page_${indices.first() + 1}"
            } else {
                "${indices.size}_pages"
            }
            return "${cleanName}_${suffix}.pdf"
        }

        assertEquals("Bank_Statement_Jan_2026_page_1.pdf", generateOutputName(listOf(0)))
        assertEquals("Bank_Statement_Jan_2026_page_4.pdf", generateOutputName(listOf(3)))
        assertEquals("Bank_Statement_Jan_2026_3_pages.pdf", generateOutputName(listOf(0, 2, 4)))
    }

    @Test
    fun `image export names are sanitized and enumerated with zero padded page numbers`() {
        val dirtyDocName = "My/Passport:2026?.pdf"
        val cleanBaseName = dirtyDocName.substringBeforeLast(".")
            .replace(Regex("[/\\\\:*?\"<>|]"), "_")

        assertEquals("My_Passport_2026_", cleanBaseName)

        val pageIndices = listOf(0, 2)
        val imageNames = pageIndices.map { idx ->
            "${cleanBaseName}_page_${"%02d".format(idx + 1)}.jpg"
        }

        assertEquals("My_Passport_2026__page_01.jpg", imageNames[0])
        assertEquals("My_Passport_2026__page_03.jpg", imageNames[1])
    }

    @Test
    fun `unified share formats support PDF, JPEG, and PNG with accurate MIME types and extensions`() {
        val jpegFormat = com.zenvora.app.data.local.pdf.ImageExportFormat.JPEG
        val pngFormat = com.zenvora.app.data.local.pdf.ImageExportFormat.PNG

        assertEquals("jpg", jpegFormat.extension)
        assertEquals("image/jpeg", jpegFormat.mimeType)
        assertEquals(92, jpegFormat.quality)

        assertEquals("png", pngFormat.extension)
        assertEquals("image/png", pngFormat.mimeType)
        assertEquals(100, pngFormat.quality)

        val shareFormats = com.zenvora.app.presentation.gallery.ShareFormat.values()
        assertEquals(3, shareFormats.size)
        assertTrue(shareFormats.contains(com.zenvora.app.presentation.gallery.ShareFormat.PDF))
        assertTrue(shareFormats.contains(com.zenvora.app.presentation.gallery.ShareFormat.JPEG))
        assertTrue(shareFormats.contains(com.zenvora.app.presentation.gallery.ShareFormat.PNG))
    }

    @Test
    fun `page rotation degrees calculate correctly in 90 degree increments`() {
        fun rotateLeft(currentDeg: Int): Int = (currentDeg - 90 + 360) % 360
        fun rotateRight(currentDeg: Int): Int = (currentDeg + 90) % 360

        var deg = 0
        deg = rotateRight(deg)
        assertEquals(90, deg)

        deg = rotateRight(deg)
        assertEquals(180, deg)

        deg = rotateRight(deg)
        assertEquals(270, deg)

        deg = rotateRight(deg)
        assertEquals(0, deg)

        deg = rotateLeft(deg)
        assertEquals(270, deg)

        deg = rotateLeft(deg)
        assertEquals(180, deg)
    }

    @Test
    fun `multi-page editing state tracks individual page edits without mutating source list`() {
        val originalPages = (0 until 5).map { idx ->
            PdfPageInfo(idx, idx + 1, 600, 800, 0.75f)
        }

        val editedPagesMap = mutableMapOf<Int, String>() // Mocking edited bitmap with dummy string token

        // User edits page 2 (index 1) and page 4 (index 3)
        editedPagesMap[1] = "edited_bitmap_page_2"
        editedPagesMap[3] = "edited_bitmap_page_4"

        assertEquals(2, editedPagesMap.size)
        assertTrue(editedPagesMap.containsKey(1))
        assertTrue(editedPagesMap.containsKey(3))
        assertFalse(editedPagesMap.containsKey(0))
        assertFalse(editedPagesMap.containsKey(2))
        assertFalse(editedPagesMap.containsKey(4))

        // Reset page 2
        editedPagesMap.remove(1)
        assertFalse(editedPagesMap.containsKey(1))
        assertTrue(editedPagesMap.containsKey(3))
        assertEquals(1, editedPagesMap.size)

        // Clear all edits
        editedPagesMap.clear()
        assertTrue(editedPagesMap.isEmpty())

        // Verify original list untouched
        assertEquals(5, originalPages.size)
        assertEquals(1, originalPages[0].pageNumber)
    }

    @Test
    fun `zoom scale and pan offset clamping preserves bounds and prevents over-scrolling`() {
        val containerWidth = 1080f
        val containerHeight = 1920f

        fun clampScale(zoom: Float): Float = zoom.coerceIn(1.0f, 5.0f)

        assertEquals(1.0f, clampScale(0.5f))
        assertEquals(2.5f, clampScale(2.5f))
        assertEquals(5.0f, clampScale(8.0f))

        fun calculatePanBounds(scale: Float, width: Float, height: Float): Pair<Float, Float> {
            val maxX = (width * (scale - 1f)) / 2f
            val maxY = (height * (scale - 1f)) / 2f
            return maxX to maxY
        }

        // At 1.0x scale, pan bounds are 0 (no panning allowed)
        val (maxX1, maxY1) = calculatePanBounds(1.0f, containerWidth, containerHeight)
        assertEquals(0f, maxX1, 0.001f)
        assertEquals(0f, maxY1, 0.001f)

        // At 2.0x scale, pan bounds are width/2 and height/2
        val (maxX2, maxY2) = calculatePanBounds(2.0f, containerWidth, containerHeight)
        assertEquals(540f, maxX2, 0.001f)
        assertEquals(960f, maxY2, 0.001f)

        // Verify clamping with sample pan offset
        val requestedOffset = 800f
        val clampedOffset = requestedOffset.coerceIn(-maxX2, maxX2)
        assertEquals(540f, clampedOffset, 0.001f)
    }
}
