package com.zenvora.app.presentation.editor

import android.graphics.Bitmap
import androidx.compose.ui.geometry.Offset
import com.zenvora.app.core.util.ScanCropPreset
import com.zenvora.app.core.util.ScanFilterMode
import java.util.UUID

enum class EditorTool(val label: String) {
    BROWSE("Browse"),
    ROTATE("Rotate"),
    CROP("Crop"),
    FILTER("Filter"),
    PEN("Draw"),
    TEXT("Text"),
    SIGNATURE("Signature"),
    STAMP("Stamp"),
    SPLIT("Split"),
    MERGE("Merge"),
    RESIZE("Resize")
}

data class DrawingPoint(
    val x: Float, // Normalized 0.0f..1.0f
    val y: Float  // Normalized 0.0f..1.0f
)

data class DrawingStroke(
    val points: List<DrawingPoint>,
    val color: Long, // Color value
    val strokeWidth: Float // in dp
)

enum class TextBackground(val label: String, val colorValue: Long?) {
    NONE("None", null),
    WHITE("White", 0xFFFFFFFF),
    BLACK("Black", 0xFF000000)
}

enum class TextFontFamily(val label: String) {
    DEFAULT("Default"),
    SERIF("Serif"),
    MONOSPACE("Monospace"),
    SANS_SERIF("Sans-Serif")
}

data class TextAnnotation(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val position: Offset, // Normalized 0.0f..1.0f
    val color: Long,
    val fontSize: Float = 16f,
    val rotation: Float = 0f,
    val background: TextBackground = TextBackground.NONE,
    val fontFamily: TextFontFamily = TextFontFamily.DEFAULT
)

data class SignatureOverlay(
    val id: String = UUID.randomUUID().toString(),
    val bitmap: Bitmap,
    val position: Offset = Offset(0.5f, 0.75f), // Normalized 0.0f..1.0f
    val scale: Float = 1.0f,
    val rotation: Float = 0f
)

enum class StampPreset(val label: String, val colorValue: Long) {
    APPROVED("APPROVED", 0xFF10B981),     // Green
    CONFIDENTIAL("CONFIDENTIAL", 0xFFEF4444), // Red
    DRAFT("DRAFT", 0xFFF59E0B),           // Amber
    PAID("PAID", 0xFF3B82F6),             // Blue
    REJECTED("REJECTED", 0xFFDC2626),     // Crimson
    URGENT("URGENT", 0xFFEA580C)          // Orange
}

enum class StampShape(val label: String) {
    RECTANGLE("Rectangle"),
    ROUND("Round")
}

data class StampOverlay(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val color: Long,
    val position: Offset = Offset(0.5f, 0.25f), // Normalized 0.0f..1.0f
    val scale: Float = 1.0f,
    val rotation: Float = 0f,
    val shape: StampShape = StampShape.RECTANGLE,
    val customLogo: Bitmap? = null
)

/**
 * State of an editable PDF page inside the Advanced PDF Editor.
 */
data class EditablePage(
    val id: String = UUID.randomUUID().toString(),
    val originalPageIndex: Int,
    val pageNumber: Int,
    var rotation: Int = 0,
    var cropPreset: ScanCropPreset = ScanCropPreset.FULL_FRAME,
    var filter: ScanFilterMode = ScanFilterMode.ORIGINAL,
    var editedBitmap: Bitmap? = null,
    val strokes: MutableList<DrawingStroke> = mutableListOf(),
    val textAnnotations: MutableList<TextAnnotation> = mutableListOf(),
    var signature: SignatureOverlay? = null,
    var stamp: StampOverlay? = null
) {
    val isEdited: Boolean
        get() = rotation != 0 || filter != ScanFilterMode.ORIGINAL ||
                editedBitmap != null || strokes.isNotEmpty() ||
                textAnnotations.isNotEmpty() || signature != null || stamp != null

    fun deepCopy(): EditablePage {
        return EditablePage(
            id = id,
            originalPageIndex = originalPageIndex,
            pageNumber = pageNumber,
            rotation = rotation,
            cropPreset = cropPreset,
            filter = filter,
            editedBitmap = editedBitmap,
            strokes = strokes.map { it.copy(points = it.points.toList()) }.toMutableList(),
            textAnnotations = textAnnotations.map { it.copy() }.toMutableList(),
            signature = signature?.copy(),
            stamp = stamp?.copy()
        )
    }
}
