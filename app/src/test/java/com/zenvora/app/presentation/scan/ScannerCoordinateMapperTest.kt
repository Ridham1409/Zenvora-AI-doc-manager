package com.zenvora.app.presentation.scan

import androidx.compose.ui.geometry.Offset
import com.zenvora.app.presentation.scan.scanner.ScannerCoordinateMapper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScannerCoordinateMapperTest {

    @Test
    fun `matching aspect ratios map coordinates 1 to 1`() {
        val viewW = 1080f
        val viewH = 1920f
        val imgW = 1080f
        val imgH = 1920f

        val previewCenter = Offset(0.5f, 0.5f)
        val imageCenter = ScannerCoordinateMapper.mapPreviewPointToImage(
            previewCenter, viewW, viewH, imgW, imgH
        )

        assertEquals(0.5f, imageCenter.x, 0.001f)
        assertEquals(0.5f, imageCenter.y, 0.001f)
    }

    @Test
    fun `center point remains invariant under different aspect ratios`() {
        // View is 16:9 (1080x1920), sensor image is 4:3 (3000x4000)
        val viewW = 1080f
        val viewH = 1920f
        val imgW = 3000f
        val imgH = 4000f

        val previewCenter = Offset(0.5f, 0.5f)
        val imageCenter = ScannerCoordinateMapper.mapPreviewPointToImage(
            previewCenter, viewW, viewH, imgW, imgH
        )

        // Center must still map to center (0.5, 0.5) because FILL_CENTER centers the image
        assertEquals(0.5f, imageCenter.x, 0.001f)
        assertEquals(0.5f, imageCenter.y, 0.001f)
    }

    @Test
    fun `bidirectional mapping is invertible`() {
        val viewW = 1080f
        val viewH = 2400f
        val imgW = 3000f
        val imgH = 4000f

        val originalPreviewPt = Offset(0.35f, 0.65f)
        val mappedImgPt = ScannerCoordinateMapper.mapPreviewPointToImage(
            originalPreviewPt, viewW, viewH, imgW, imgH
        )
        val invertedPreviewPt = ScannerCoordinateMapper.mapImagePointToPreview(
            mappedImgPt, viewW, viewH, imgW, imgH
        )

        assertEquals(originalPreviewPt.x, invertedPreviewPt.x, 0.01f)
        assertEquals(originalPreviewPt.y, invertedPreviewPt.y, 0.01f)
    }

    @Test
    fun `all 4 corners are clamped within 0 and 1 bounds`() {
        val viewW = 1080f
        val viewH = 1920f
        val imgW = 4000f
        val imgH = 3000f // Landscape image sensor in portrait view

        val previewCorners = listOf(
            Offset(0f, 0f),
            Offset(1f, 0f),
            Offset(1f, 1f),
            Offset(0f, 1f)
        )

        val mappedCorners = ScannerCoordinateMapper.mapPreviewCornersToImage(
            previewCorners, viewW, viewH, imgW, imgH
        )

        assertEquals(4, mappedCorners.size)
        for (corner in mappedCorners) {
            assertTrue(corner.x in 0f..1f)
            assertTrue(corner.y in 0f..1f)
        }
    }

    @Test
    fun `denormalize corners converts to absolute pixel space`() {
        val normCorners = listOf(
            Offset(0.1f, 0.1f),
            Offset(0.9f, 0.1f),
            Offset(0.9f, 0.9f),
            Offset(0.1f, 0.9f)
        )

        val pixelCorners = ScannerCoordinateMapper.denormalizeCorners(normCorners, 1000, 2000)

        assertEquals(100f, pixelCorners[0].x, 0.01f)
        assertEquals(200f, pixelCorners[0].y, 0.01f)
        assertEquals(900f, pixelCorners[1].x, 0.01f)
        assertEquals(200f, pixelCorners[1].y, 0.01f)
        assertEquals(900f, pixelCorners[2].x, 0.01f)
        assertEquals(1800f, pixelCorners[2].y, 0.01f)
        assertEquals(100f, pixelCorners[3].x, 0.01f)
        assertEquals(1800f, pixelCorners[3].y, 0.01f)
    }
}
