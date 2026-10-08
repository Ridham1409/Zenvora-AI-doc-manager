package com.zenvora.app.presentation.tools.imagetopdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zenvora.app.core.util.DispatcherProvider
import com.zenvora.app.data.local.db.dao.DocumentDao
import com.zenvora.app.data.local.db.entity.DocumentEntity
import com.zenvora.app.data.local.storage.FileStorageManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import javax.inject.Inject

data class SelectedImageItem(
    val uri: Uri,
    val displayName: String,
    val sizeBytes: Long
)

data class ImageToPdfUiState(
    val images: List<SelectedImageItem> = emptyList(),
    val isConverting: Boolean = false,
    val convertedPdfPath: String? = null,
    val convertedPdfSize: Long? = null,
    val createdDocId: String? = null,
    val errorMessage: String? = null
)

@HiltViewModel
class ImageToPdfViewModel @Inject constructor(
    private val fileStorageManager: FileStorageManager,
    private val documentDao: DocumentDao,
    private val dispatchers: DispatcherProvider
) : ViewModel() {

    private val _uiState = MutableStateFlow(ImageToPdfUiState())
    val uiState: StateFlow<ImageToPdfUiState> = _uiState.asStateFlow()

    fun onImagesSelected(context: Context, uris: List<Uri>) {
        if (uris.isEmpty()) return

        val newItems = uris.map { uri ->
            var name = "image_${System.currentTimeMillis()}.jpg"
            var size = 0L

            try {
                context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (cursor.moveToFirst()) {
                        if (nameIndex != -1) name = cursor.getString(nameIndex) ?: name
                        if (sizeIndex != -1) size = cursor.getLong(sizeIndex)
                    }
                }
            } catch (_: Exception) {}

            SelectedImageItem(uri = uri, displayName = name, sizeBytes = size)
        }

        _uiState.value = _uiState.value.copy(
            images = _uiState.value.images + newItems,
            convertedPdfPath = null,
            convertedPdfSize = null,
            createdDocId = null,
            errorMessage = null
        )
    }

    fun removeImage(index: Int) {
        if (index in _uiState.value.images.indices) {
            val updated = _uiState.value.images.toMutableList().apply { removeAt(index) }
            _uiState.value = _uiState.value.copy(images = updated)
        }
    }

    fun clearAll() {
        _uiState.value = ImageToPdfUiState()
    }

    fun convertToPdf(context: Context) {
        val imageList = _uiState.value.images
        if (imageList.isEmpty()) return

        viewModelScope.launch(dispatchers.default) {
            _uiState.value = _uiState.value.copy(isConverting = true, errorMessage = null)
            val pdfDoc = PdfDocument()

            try {
                // A4 dimensions in PostScript points: 595 x 842 pt
                val pageWidth = 595
                val pageHeight = 842
                val margin = 24f
                val contentWidth = pageWidth - (margin * 2)
                val contentHeight = pageHeight - (margin * 2)
                val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

                for ((index, item) in imageList.withIndex()) {
                    // Safe bounded decode to avoid OOM on high-res camera photos
                    val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    context.contentResolver.openInputStream(item.uri)?.use { stream ->
                        BitmapFactory.decodeStream(stream, null, boundsOptions)
                    }

                    var sampleSize = 1
                    var origW = boundsOptions.outWidth
                    var origH = boundsOptions.outHeight
                    while (origW / sampleSize > 2048 || origH / sampleSize > 2048) {
                        sampleSize *= 2
                    }

                    val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                    val bitmap = context.contentResolver.openInputStream(item.uri)?.use { stream ->
                        BitmapFactory.decodeStream(stream, null, decodeOptions)
                    } ?: continue

                    val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, index + 1).create()
                    val page = pdfDoc.startPage(pageInfo)
                    val canvas = page.canvas

                    // Calculate aspect ratio fit within content bounds
                    val scaleX = contentWidth / bitmap.width.toFloat()
                    val scaleY = contentHeight / bitmap.height.toFloat()
                    val scale = minOf(scaleX, scaleY)

                    val scaledWidth = bitmap.width * scale
                    val scaledHeight = bitmap.height * scale
                    val left = margin + (contentWidth - scaledWidth) / 2f
                    val top = margin + (contentHeight - scaledHeight) / 2f

                    val matrix = Matrix().apply {
                        postScale(scale, scale)
                        postTranslate(left, top)
                    }

                    canvas.drawBitmap(bitmap, matrix, paint)
                    pdfDoc.finishPage(page)
                    bitmap.recycle()
                }

                // Write PDF to Zenvora derived storage
                val outDir = fileStorageManager.derivedDir
                val safeName = fileStorageManager.getCollisionSafeName(
                    outDir,
                    "Scan_${System.currentTimeMillis()}",
                    ".pdf"
                )
                val outFile = File(outDir, safeName)
                FileOutputStream(outFile).use { fos ->
                    pdfDoc.writeTo(fos)
                }

                // Register document in Room database
                val docId = UUID.randomUUID().toString()
                val now = System.currentTimeMillis()
                val entity = DocumentEntity(
                    id = docId,
                    uriString = Uri.fromFile(outFile).toString(),
                    displayName = safeName,
                    originalName = safeName,
                    mimeType = "application/pdf",
                    sizeBytes = outFile.length(),
                    categoryId = "other",
                    createdAt = now,
                    modifiedAt = now,
                    isDerived = true
                )
                documentDao.insertDocument(entity)

                _uiState.value = _uiState.value.copy(
                    isConverting = false,
                    convertedPdfPath = outFile.absolutePath,
                    convertedPdfSize = outFile.length(),
                    createdDocId = docId
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isConverting = false,
                    errorMessage = e.message ?: "PDF generation failed"
                )
            } finally {
                try {
                    pdfDoc.close()
                } catch (_: Exception) {}
            }
        }
    }
}
