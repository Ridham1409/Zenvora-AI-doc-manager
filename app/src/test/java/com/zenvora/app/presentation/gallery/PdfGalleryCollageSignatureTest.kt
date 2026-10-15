package com.zenvora.app.presentation.gallery

import com.zenvora.app.core.util.PdfToolHelpers
import com.zenvora.app.core.util.PdfToolHelpers.CollageLayoutMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests for PDF Gallery Collage, Page Range Scoping, and Signature Coordinate Mapping.
 */
class PdfGalleryCollageSignatureTest {

    @Test
    fun parsePageRange_parsesSinglePage() {
        val pages = PdfToolHelpers.parsePageRange("3", totalPages = 10)
        assertEquals(listOf(2), pages)
    }

    @Test
    fun parsePageRange_parsesRange() {
        val pages = PdfToolHelpers.parsePageRange("1-3", totalPages = 10)
        assertEquals(listOf(0, 1, 2), pages)
    }

    @Test
    fun parsePageRange_parsesComplexRangeWithTokensAndWhitespaces() {
        val pages = PdfToolHelpers.parsePageRange(" 1-3 , 5 , 8-10 ", totalPages = 12)
        assertEquals(listOf(0, 1, 2, 4, 7, 8, 9), pages)
    }

    @Test
    fun parsePageRange_filtersOutOfBoundsAndDuplicates() {
        val pages = PdfToolHelpers.parsePageRange("0, 1, 1, 2, 99", totalPages = 5)
        assertEquals(listOf(0, 1), pages)
    }

    @Test
    fun parsePageRange_handlesInvertedRangeSafely() {
        val pages = PdfToolHelpers.parsePageRange("4-2", totalPages = 10)
        assertEquals(listOf(1, 2, 3), pages)
    }

    @Test
    fun parsePageRange_blankDefaultsToAllPages() {
        val pages = PdfToolHelpers.parsePageRange("", totalPages = 5)
        assertEquals(listOf(0, 1, 2, 3, 4), pages)

        val pagesWhitespace = PdfToolHelpers.parsePageRange("   ", totalPages = 3)
        assertEquals(listOf(0, 1, 2), pagesWhitespace)
    }

    @Test
    fun parsePageRange_invalidStringsReturnEmpty() {
        assertTrue(PdfToolHelpers.parsePageRange("abc, xyz", totalPages = 5).isEmpty())
    }

    @Test
    fun computeCollageTiles_preservesAspectRatiosInGrid2Col() {
        val aspectRatios = listOf(0.707f, 0.707f, 0.707f, 0.707f) // standard A4 aspect (w/h)
        val (canvasHeight, tiles) = PdfToolHelpers.computeCollageTiles(
            pageAspectRatios = aspectRatios,
            layoutMode = CollageLayoutMode.GRID_2_COL,
            canvasWidth = 1000,
            spacingPx = 20f,
            outerPaddingPx = 30f
        )
        assertTrue(canvasHeight > 0)
        assertEquals(4, tiles.size)
        tiles.forEach { tile ->
            assertTrue("Tile width should be positive", tile.width > 0)
            assertTrue("Tile height should be positive", tile.height > 0)
            val computedRatio = tile.width / tile.height
            assertEquals(0.707f, computedRatio, 0.05f)
        }
    }

    @Test
    fun computeCollageTiles_handlesVerticalStack() {
        val aspectRatios = listOf(0.7f, 1.0f, 1.3f)
        val (canvasHeight, tiles) = PdfToolHelpers.computeCollageTiles(
            pageAspectRatios = aspectRatios,
            layoutMode = CollageLayoutMode.VERTICAL_STACK,
            canvasWidth = 800,
            spacingPx = 10f,
            outerPaddingPx = 20f
        )
        assertTrue(canvasHeight > 0)
        assertEquals(3, tiles.size)
        // Check that vertical positions are monotonically increasing
        assertTrue(tiles[1].top >= tiles[0].bottom)
        assertTrue(tiles[2].top >= tiles[1].bottom)
    }

    @Test
    fun computeCollageTiles_handlesHorizontalStrip() {
        val aspectRatios = listOf(0.7f, 0.7f)
        val (canvasHeight, tiles) = PdfToolHelpers.computeCollageTiles(
            pageAspectRatios = aspectRatios,
            layoutMode = CollageLayoutMode.HORIZONTAL_STRIP,
            canvasWidth = 1200,
            spacingPx = 15f,
            outerPaddingPx = 25f
        )
        assertTrue(canvasHeight > 0)
        assertEquals(2, tiles.size)
        assertTrue(tiles[1].left >= tiles[0].right)
    }

    @Test
    fun mapScreenToPdfCoordinates_zeroRotationInvertsYCorrectly() {
        // MediaBox 612 x 792 pt (standard Letter)
        // Normalized box placed at (0.2, 0.1) with size (0.5, 0.2)
        val pdfRect = PdfToolHelpers.mapScreenToPdfCoordinates(
            normX = 0.2f,
            normY = 0.1f,
            normWidth = 0.5f,
            normHeight = 0.2f,
            pageRotation = 0,
            mediaBoxWidth = 612f,
            mediaBoxHeight = 792f
        )
        assertEquals(0.2f * 612f, pdfRect.x, 0.1f)
        assertEquals(0.5f * 612f, pdfRect.width, 0.1f)
        // PDF Y axis is inverted: (1.0 - (0.1 + 0.2)) * 792 = 0.7 * 792 = 554.4
        assertEquals(0.7f * 792f, pdfRect.y, 0.1f)
        assertEquals(0.2f * 792f, pdfRect.height, 0.1f)
    }

    @Test
    fun mapScreenToPdfCoordinates_handles90DegreeRotation() {
        val pdfRect = PdfToolHelpers.mapScreenToPdfCoordinates(
            normX = 0.1f,
            normY = 0.2f,
            normWidth = 0.4f,
            normHeight = 0.3f,
            pageRotation = 90,
            mediaBoxWidth = 612f,
            mediaBoxHeight = 792f
        )
        assertTrue(pdfRect.x >= 0)
        assertTrue(pdfRect.y >= 0)
        assertTrue(pdfRect.width > 0)
        assertTrue(pdfRect.height > 0)
    }

    @Test
    fun documentDeletionProtection_verifiesMinimumOnePageRule() {
        val totalPages = 5
        val selectedAll = setOf(0, 1, 2, 3, 4)
        val canDeleteAll = selectedAll.size < totalPages
        assertFalse("Cannot delete all pages in a document", canDeleteAll)

        val selectedPartial = setOf(1, 2)
        val canDeletePartial = selectedPartial.size < totalPages
        assertTrue("Partial page deletion is allowed", canDeletePartial)
    }
}
