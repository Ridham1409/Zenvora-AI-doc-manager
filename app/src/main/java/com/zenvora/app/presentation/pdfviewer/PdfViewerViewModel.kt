package com.zenvora.app.presentation.pdfviewer

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.util.LruCache
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zenvora.app.core.util.DispatcherProvider
import com.zenvora.app.data.local.db.dao.DocumentDao
import com.zenvora.app.data.local.db.entity.DocumentEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject

data class PdfViewerUiState(
    val document: DocumentEntity? = null,
    val pageCount: Int = 0,
    val currentPage: Int = 1,
    val isLoading: Boolean = true,
    val errorMessage: String? = null
)

@HiltViewModel
class PdfViewerViewModel @Inject constructor(
    private val documentDao: DocumentDao,
    private val dispatchers: DispatcherProvider,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    val documentId: String = checkNotNull(savedStateHandle["documentId"])

    private val _uiState = MutableStateFlow(PdfViewerUiState())
    val uiState: StateFlow<PdfViewerUiState> = _uiState.asStateFlow()

    private var parcelFileDescriptor: ParcelFileDescriptor? = null
    private var pdfRenderer: PdfRenderer? = null
    private val renderMutex = Mutex()

    // Memory-safe LRU Cache for rendered page bitmaps (max 8 pages in RAM)
    private val pageBitmapCache = object : LruCache<Int, Bitmap>(8) {
        override fun entryRemoved(evicted: Boolean, key: Int?, oldValue: Bitmap?, newValue: Bitmap?) {
            // Note: Don't immediately recycle if currently bound to a visible Compose Image,
            // let GC handle garbage collection cleanly.
        }
    }

    init {
        loadDocument()
    }

    private fun loadDocument() {
        viewModelScope.launch(dispatchers.io) {
            val doc = documentDao.getDocumentById(documentId)
            if (doc == null) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = "Document not found in library"
                )
            } else {
                _uiState.value = _uiState.value.copy(document = doc)
            }
        }
    }

    fun initializeRenderer(context: Context) {
        val doc = _uiState.value.document ?: return
        if (pdfRenderer != null) return

        viewModelScope.launch(dispatchers.io) {
            renderMutex.withLock {
                try {
                    val uri = Uri.parse(doc.uriString)
                    val pfd = when (uri.scheme) {
                        "content" -> context.contentResolver.openFileDescriptor(uri, "r")
                        "file" -> ParcelFileDescriptor.open(File(uri.path ?: doc.uriString), ParcelFileDescriptor.MODE_READ_ONLY)
                        else -> {
                            val localFile = File(doc.uriString)
                            if (localFile.exists()) {
                                ParcelFileDescriptor.open(localFile, ParcelFileDescriptor.MODE_READ_ONLY)
                            } else {
                                null
                            }
                        }
                    }

                    if (pfd == null) {
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            errorMessage = "Cannot access PDF file stream"
                        )
                        return@withLock
                    }

                    parcelFileDescriptor = pfd
                    val renderer = PdfRenderer(pfd)
                    pdfRenderer = renderer

                    _uiState.value = _uiState.value.copy(
                        pageCount = renderer.pageCount,
                        isLoading = false,
                        errorMessage = null
                    )
                } catch (e: Exception) {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        errorMessage = e.message ?: "Could not open PDF file"
                    )
                }
            }
        }
    }

    suspend fun getPageBitmap(pageIndex: Int, targetWidth: Int): Bitmap? {
        // Check cache first
        pageBitmapCache.get(pageIndex)?.let { return it }

        return withContext(dispatchers.default) {
            renderMutex.withLock {
                val renderer = pdfRenderer ?: return@withLock null
                if (pageIndex !in 0 until renderer.pageCount) return@withLock null

                try {
                    val page = renderer.openPage(pageIndex)
                    val pageW = page.width
                    val pageH = page.height

                    // Clamp target width to avoid memory spikes
                    val effectiveWidth = targetWidth.coerceIn(300, 1600)
                    val scale = effectiveWidth.toFloat() / pageW.toFloat()
                    val targetHeight = (pageH * scale).toInt().coerceAtLeast(100)

                    val bitmap = Bitmap.createBitmap(effectiveWidth, targetHeight, Bitmap.Config.ARGB_8888)
                    val canvas = Canvas(bitmap)
                    canvas.drawColor(Color.WHITE)

                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    page.close()

                    pageBitmapCache.put(pageIndex, bitmap)
                    bitmap
                } catch (_: Exception) {
                    null
                }
            }
        }
    }

    fun onPageVisible(pageNumber: Int) {
        if (pageNumber in 1.._uiState.value.pageCount) {
            _uiState.value = _uiState.value.copy(currentPage = pageNumber)
        }
    }

    override fun onCleared() {
        super.onCleared()
        try {
            pdfRenderer?.close()
            parcelFileDescriptor?.close()
        } catch (_: Exception) {}
        pageBitmapCache.evictAll()
    }
}
