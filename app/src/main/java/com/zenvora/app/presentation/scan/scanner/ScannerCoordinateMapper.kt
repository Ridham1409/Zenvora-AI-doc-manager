package com.zenvora.app.presentation.scan.scanner

import androidx.compose.ui.geometry.Offset

/**
 * Pure mathematical coordinate mapper between CameraX PreviewView
 * (FIT_CENTER or FILL_CENTER) and the captured high-resolution image sensor coordinate space.
 *
 * Accounts for aspect ratio scaling, letterboxing/pillarboxing offset, and center cropping.
 */
object ScannerCoordinateMapper {

    /**
     * Maps a normalized point [0f..1f] on the PreviewView to a normalized point [0f..1f]
     * on the captured image.
     */
    fun mapPreviewPointToImage(
        previewPoint: Offset,
        viewWidth: Float,
        viewHeight: Float,
        imageWidth: Float,
        imageHeight: Float,
        isFitCenter: Boolean = false
    ): Offset {
        if (viewWidth <= 0f || viewHeight <= 0f || imageWidth <= 0f || imageHeight <= 0f) {
            return previewPoint
        }

        // FIT_CENTER fits entire image within view without cropping; FILL_CENTER crops to cover
        val scale = if (isFitCenter) {
            minOf(viewWidth / imageWidth, viewHeight / imageHeight)
        } else {
            maxOf(viewWidth / imageWidth, viewHeight / imageHeight)
        }
        val scaledWidth = imageWidth * scale
        val scaledHeight = imageHeight * scale

        // Offset of the image relative to the view
        val dx = (viewWidth - scaledWidth) / 2f
        val dy = (viewHeight - scaledHeight) / 2f

        // Convert normalized preview coordinate to screen pixels
        val screenX = previewPoint.x * viewWidth
        val screenY = previewPoint.y * viewHeight

        // Convert screen pixels to image pixels
        val imgX = (screenX - dx) / scale
        val imgY = (screenY - dy) / scale

        // Normalize to [0f..1f] on the captured image
        val normX = (imgX / imageWidth).coerceIn(0f, 1f)
        val normY = (imgY / imageHeight).coerceIn(0f, 1f)

        return Offset(normX, normY)
    }

    /**
     * Maps a list of 4 normalized preview corners to normalized coordinates on the captured image.
     */
    fun mapPreviewCornersToImage(
        corners: List<Offset>,
        viewWidth: Float,
        viewHeight: Float,
        imageWidth: Float,
        imageHeight: Float,
        isFitCenter: Boolean = false
    ): List<Offset> {
        return corners.map { pt ->
            mapPreviewPointToImage(pt, viewWidth, viewHeight, imageWidth, imageHeight, isFitCenter)
        }
    }

    /**
     * Maps a normalized image point [0f..1f] to a normalized point [0f..1f] on the PreviewView.
     */
    fun mapImagePointToPreview(
        imagePoint: Offset,
        viewWidth: Float,
        viewHeight: Float,
        imageWidth: Float,
        imageHeight: Float,
        isFitCenter: Boolean = false
    ): Offset {
        if (viewWidth <= 0f || viewHeight <= 0f || imageWidth <= 0f || imageHeight <= 0f) {
            return imagePoint
        }

        val scale = if (isFitCenter) {
            minOf(viewWidth / imageWidth, viewHeight / imageHeight)
        } else {
            maxOf(viewWidth / imageWidth, viewHeight / imageHeight)
        }
        val scaledWidth = imageWidth * scale
        val scaledHeight = imageHeight * scale

        val dx = (viewWidth - scaledWidth) / 2f
        val dy = (viewHeight - scaledHeight) / 2f

        val imgPixelX = imagePoint.x * imageWidth
        val imgPixelY = imagePoint.y * imageHeight

        val screenX = imgPixelX * scale + dx
        val screenY = imgPixelY * scale + dy

        val normScreenX = (screenX / viewWidth).coerceIn(0f, 1f)
        val normScreenY = (screenY / viewHeight).coerceIn(0f, 1f)

        return Offset(normScreenX, normScreenY)
    }

    /**
     * Maps a list of 4 normalized image corners to normalized coordinates on the PreviewView.
     */
    fun mapImageCornersToPreview(
        corners: List<Offset>,
        viewWidth: Float,
        viewHeight: Float,
        imageWidth: Float,
        imageHeight: Float,
        isFitCenter: Boolean = false
    ): List<Offset> {
        return corners.map { pt ->
            mapImagePointToPreview(pt, viewWidth, viewHeight, imageWidth, imageHeight, isFitCenter)
        }
    }

    /**
     * Converts normalized corners [0f..1f] to absolute pixel coordinates.
     */
    fun denormalizeCorners(corners: List<Offset>, width: Int, height: Int): List<Offset> {
        return corners.map { Offset(it.x * width.toFloat(), it.y * height.toFloat()) }
    }
}
