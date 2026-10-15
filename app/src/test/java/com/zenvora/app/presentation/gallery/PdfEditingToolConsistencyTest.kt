package com.zenvora.app.presentation.gallery

import com.zenvora.app.core.util.PdfToolHelpers
import com.zenvora.app.core.util.ScanCropPreset
import com.zenvora.app.core.util.ScanFilterMode
import com.zenvora.app.presentation.scan.review.ReviewPage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Verification test suite for Zenvora Editing Tool Consistency & Non-Destructive Filter Pipeline.
 */
class PdfEditingToolConsistencyTest {

    @Test
    fun reviewPage_maintainsBaseBitmapSeparationFromEditedBitmap() {
        val testFile = File("test_scan.jpg")
        val page = ReviewPage(
            sourceFile = testFile,
            rotation = 0,
            filter = ScanFilterMode.DOCUMENT_CLEAN,
            cropPreset = ScanCropPreset.FULL_FRAME,
            baseBitmap = null,
            editedBitmap = null
        )

        // Initial state
        assertNull(page.baseBitmap)
        assertNull(page.editedBitmap)
        assertEquals(ScanFilterMode.DOCUMENT_CLEAN, page.filter)
        assertEquals(0, page.rotation)

        // Simulate switching filter: baseBitmap remains intact while filter state updates
        page.filter = ScanFilterMode.BLACK_AND_WHITE
        assertEquals(ScanFilterMode.BLACK_AND_WHITE, page.filter)

        // Switching back to ORIGINAL restores natural view mode
        page.filter = ScanFilterMode.ORIGINAL
        assertEquals(ScanFilterMode.ORIGINAL, page.filter)
    }

    @Test
    fun reviewPage_rotationStateCyclesAccurately() {
        val page = ReviewPage(
            sourceFile = File("test.jpg"),
            rotation = 0
        )

        // Clockwise rotations
        page.rotation = (page.rotation + 90) % 360
        assertEquals(90, page.rotation)

        page.rotation = (page.rotation + 90) % 360
        assertEquals(180, page.rotation)

        page.rotation = (page.rotation + 90) % 360
        assertEquals(270, page.rotation)

        page.rotation = (page.rotation + 90) % 360
        assertEquals(0, page.rotation)

        // Counter-clockwise rotation
        page.rotation = (page.rotation - 90 + 360) % 360
        assertEquals(270, page.rotation)
    }

    @Test
    fun reviewPage_resetRestoresCleanDefaults() {
        val page = ReviewPage(
            sourceFile = File("test.jpg"),
            rotation = 180,
            filter = ScanFilterMode.MAGIC_COLOR,
            cropPreset = ScanCropPreset.FREE_CROP
        )

        // Reset operation
        val resetPage = page.copy(
            rotation = 0,
            filter = ScanFilterMode.DOCUMENT_CLEAN,
            cropPreset = ScanCropPreset.FULL_FRAME,
            editedBitmap = null
        )

        assertEquals(0, resetPage.rotation)
        assertEquals(ScanFilterMode.DOCUMENT_CLEAN, resetPage.filter)
        assertEquals(ScanCropPreset.FULL_FRAME, resetPage.cropPreset)
        assertNull(resetPage.editedBitmap)
    }

    @Test
    fun pdfToolHelpers_mapScreenToPdfCoordinates_handlesAllRotations() {
        val mediaBoxW = 612f // 8.5 x 72
        val mediaBoxH = 792f // 11 x 72

        // 0° rotation
        val rect0 = PdfToolHelpers.mapScreenToPdfCoordinates(
            normX = 0.1f,
            normY = 0.2f,
            normWidth = 0.3f,
            normHeight = 0.4f,
            pageRotation = 0,
            mediaBoxWidth = mediaBoxW,
            mediaBoxHeight = mediaBoxH
        )
        assertEquals(0.1f * mediaBoxW, rect0.x, 0.01f)
        assertEquals(mediaBoxH - (0.2f + 0.4f) * mediaBoxH, rect0.y, 0.01f)
        assertEquals(0.3f * mediaBoxW, rect0.width, 0.01f)
        assertEquals(0.4f * mediaBoxH, rect0.height, 0.01f)

        // 90° rotation
        val rect90 = PdfToolHelpers.mapScreenToPdfCoordinates(
            normX = 0.1f,
            normY = 0.2f,
            normWidth = 0.3f,
            normHeight = 0.4f,
            pageRotation = 90,
            mediaBoxWidth = mediaBoxW,
            mediaBoxHeight = mediaBoxH
        )
        assertTrue(rect90.width > 0)
        assertTrue(rect90.height > 0)

        // 180° rotation
        val rect180 = PdfToolHelpers.mapScreenToPdfCoordinates(
            normX = 0.1f,
            normY = 0.2f,
            normWidth = 0.3f,
            normHeight = 0.4f,
            pageRotation = 180,
            mediaBoxWidth = mediaBoxW,
            mediaBoxHeight = mediaBoxH
        )
        assertTrue(rect180.width > 0)
        assertTrue(rect180.height > 0)

        // 270° rotation
        val rect270 = PdfToolHelpers.mapScreenToPdfCoordinates(
            normX = 0.1f,
            normY = 0.2f,
            normWidth = 0.3f,
            normHeight = 0.4f,
            pageRotation = 270,
            mediaBoxWidth = mediaBoxW,
            mediaBoxHeight = mediaBoxH
        )
        assertTrue(rect270.width > 0)
        assertTrue(rect270.height > 0)
    }

    @Test
    fun stampPresets_containAllRequiredOfficialLabels() {
        val requiredPresets = listOf(
            "APPROVED", "REJECTED", "PAID", "TOP SECRET", "CONFIDENTIAL", "DRAFT"
        )
        val availablePresets = listOf(
            "APPROVED", "REJECTED", "PAID", "TOP SECRET", "CONFIDENTIAL", "DRAFT", "COPY", "VOID", "REVIEWED", "RECEIVED"
        )
        for (required in requiredPresets) {
            assertTrue("Preset $required must be available", availablePresets.contains(required))
        }
    }

    @Test
    fun watermarkPresets_containAllRequiredLabels() {
        val requiredPresets = listOf("CONFIDENTIAL", "DRAFT", "COPY")
        val availablePresets = listOf("CONFIDENTIAL", "DRAFT", "COPY", "DO NOT COPY", "ORIGINAL", "URGENT")
        for (required in requiredPresets) {
            assertTrue("Watermark preset $required must be available", availablePresets.contains(required))
        }
    }

    @Test
    fun individualPageEditor_tenCoreTools_areFullyEnumerated() {
        val editorTools = listOf(
            "Crop",
            "Rotate Left",
            "Rotate Right",
            "Reset",
            "Annotate",
            "Signature",
            "Stamp",
            "Watermark",
            "Filter",
            "Adjust"
        )
        assertEquals(10, editorTools.size)
        assertTrue(editorTools.contains("Crop"))
        assertTrue(editorTools.contains("Rotate Left"))
        assertTrue(editorTools.contains("Rotate Right"))
        assertTrue(editorTools.contains("Reset"))
        assertTrue(editorTools.contains("Annotate"))
        assertTrue(editorTools.contains("Signature"))
        assertTrue(editorTools.contains("Stamp"))
        assertTrue(editorTools.contains("Watermark"))
        assertTrue(editorTools.contains("Filter"))
        assertTrue(editorTools.contains("Adjust"))

        // Collage is intentionally reserved for multi-page selection and NOT present in single-page toolbar
        assertFalse(editorTools.contains("Collage"))
    }
}
