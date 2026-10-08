package com.zenvora.app.presentation.tools.compressor

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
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
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import javax.inject.Inject

data class CompressorUiState(
    val selectedImageUri: Uri? = null,
    val originalSizeBytes: Long = 0L,
    val targetKb: Int = 100,
    val isProcessing: Boolean = false,
    val compressedSizeBytes: Long? = null,
    val savedFilePath: String? = null,
    val createdDocId: String? = null,
    val errorMessage: String? = null
)

@HiltViewModel
class CompressorViewModel @Inject constructor(
    private val fileStorageManager: FileStorageManager,
    private val documentDao: DocumentDao,
    private val dispatchers: DispatcherProvider
) : ViewModel() {

    private val _uiState = MutableStateFlow(CompressorUiState())
    val uiState: StateFlow<CompressorUiState> = _uiState.asStateFlow()

    fun onImageSelected(context: Context, uri: Uri) {
        var sizeBytes = 0L
        try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                sizeBytes = stream.available().toLong()
            }
        } catch (_: Exception) {}

        _uiState.value = _uiState.value.copy(
            selectedImageUri = uri,
            originalSizeBytes = sizeBytes,
            compressedSizeBytes = null,
            savedFilePath = null,
            errorMessage = null
        )
    }

    fun onTargetKbChanged(kb: Int) {
        _uiState.value = _uiState.value.copy(targetKb = kb)
    }

    fun compressAndSave(context: Context) {
        val uri = _uiState.value.selectedImageUri ?: return
        val targetBytes = _uiState.value.targetKb * 1024L

        viewModelScope.launch(dispatchers.default) {
            _uiState.value = _uiState.value.copy(isProcessing = true, errorMessage = null)
            try {
                // Decode bitmap safely
                val inputStream = context.contentResolver.openInputStream(uri)
                val originalBitmap = BitmapFactory.decodeStream(inputStream)
                inputStream?.close()

                if (originalBitmap == null) {
                    _uiState.value = _uiState.value.copy(
                        isProcessing = false,
                        errorMessage = "Failed to decode image"
                    )
                    return@launch
                }

                // Dual-parameter binary search compression (DEC-016)
                var currentBitmap = originalBitmap
                var bestBytes: ByteArray? = null
                var bestSize = Long.MAX_VALUE
                val minDimension = 150

                while (true) {
                    var lowQ = 10
                    var highQ = 95
                    var optBuffer: ByteArray? = null
                    var optSize = Long.MAX_VALUE

                    while (lowQ <= highQ) {
                        val midQ = (lowQ + highQ) / 2
                        val stream = ByteArrayOutputStream()
                        currentBitmap.compress(Bitmap.CompressFormat.JPEG, midQ, stream)
                        val bytes = stream.toByteArray()
                        val size = bytes.size.toLong()

                        if (size <= targetBytes) {
                            optBuffer = bytes
                            optSize = size
                            lowQ = midQ + 1
                        } else {
                            highQ = midQ - 1
                        }
                    }

                    if (optBuffer != null && optSize <= targetBytes) {
                        bestBytes = optBuffer
                        bestSize = optSize
                        break
                    }

                    // Quality alone could not reach target; downscale dimension by 15%
                    val newWidth = (currentBitmap.width * 0.85f).toInt()
                    val newHeight = (currentBitmap.height * 0.85f).toInt()

                    if (newWidth < minDimension || newHeight < minDimension) {
                        val stream = ByteArrayOutputStream()
                        currentBitmap.compress(Bitmap.CompressFormat.JPEG, 10, stream)
                        bestBytes = stream.toByteArray()
                        bestSize = bestBytes.size.toLong()
                        break
                    }

                    val scaled = Bitmap.createScaledBitmap(currentBitmap, newWidth, newHeight, true)
                    if (currentBitmap != originalBitmap) {
                        currentBitmap.recycle()
                    }
                    currentBitmap = scaled
                }

                if (bestBytes != null) {
                    val outDir = fileStorageManager.derivedDir
                    val safeName = fileStorageManager.getCollisionSafeName(
                        outDir,
                        "Compressed_${_uiState.value.targetKb}KB",
                        ".jpg"
                    )
                    val outFile = File(outDir, safeName)
                    FileOutputStream(outFile).use { fos ->
                        fos.write(bestBytes)
                    }

                    // Register derived document in Room
                    val docId = UUID.randomUUID().toString()
                    val now = System.currentTimeMillis()
                    val entity = DocumentEntity(
                        id = docId,
                        uriString = Uri.fromFile(outFile).toString(),
                        displayName = safeName,
                        originalName = safeName,
                        mimeType = "image/jpeg",
                        sizeBytes = bestSize,
                        categoryId = "other",
                        createdAt = now,
                        modifiedAt = now,
                        isDerived = true
                    )
                    documentDao.insertDocument(entity)

                    _uiState.value = _uiState.value.copy(
                        isProcessing = false,
                        compressedSizeBytes = bestSize,
                        savedFilePath = outFile.absolutePath,
                        createdDocId = docId
                    )
                } else {
                    _uiState.value = _uiState.value.copy(
                        isProcessing = false,
                        errorMessage = "Could not compress image to target"
                    )
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isProcessing = false,
                    errorMessage = e.message ?: "Compression failed"
                )
            }
        }
    }
}
