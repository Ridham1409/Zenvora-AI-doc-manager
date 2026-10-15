package com.zenvora.app.data.local.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.util.LruCache
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.encryption.InvalidPasswordException
import com.zenvora.app.core.util.DispatcherProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton

data class PdfPageInfo(
    val index: Int,
    val pageNumber: Int,
    val width: Int,
    val height: Int,
    val aspectRatio: Float
) {
    val formattedPageNumber: String
        get() = "%02d".format(pageNumber)
}

data class PdfDocumentOverview(
    val file: File,
    val pageCount: Int,
    val pages: List<PdfPageInfo>,
    val isEncrypted: Boolean
)

enum class ImageExportFormat(
    val extension: String,
    val mimeType: String,
    val compressFormat: Bitmap.CompressFormat,
    val quality: Int
) {
    JPEG("jpg", "image/jpeg", Bitmap.CompressFormat.JPEG, 92),
    PNG("png", "image/png", Bitmap.CompressFormat.PNG, 100)
}

@Singleton
class PdfPageEngine @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dispatchers: DispatcherProvider
) {
    // In-memory LRU cache holding up to 32 active rendered page bitmaps
    private val memoryCache = object : LruCache<String, Bitmap>(32) {
        override fun entryRemoved(evicted: Boolean, key: String?, oldValue: Bitmap?, newValue: Bitmap?) {
            // Reclaimed safely
        }
    }

    private val diskCacheDir by lazy {
        File(context.cacheDir, "pdf_gallery_cache").apply { mkdirs() }
    }

    private val renderLock = Mutex()

    fun evictCache() {
        memoryCache.evictAll()
        try {
            diskCacheDir.listFiles()?.forEach { it.delete() }
        } catch (_: Exception) {}
    }

    /**
     * Inspects a PDF file and extracts document-level and page-level metadata.
     */
    suspend fun loadDocumentOverview(pdfFile: File): Result<PdfDocumentOverview> = withContext(dispatchers.io) {
        runCatching {
            require(pdfFile.exists() && pdfFile.canRead()) { "PDF file does not exist or cannot be read" }
            require(pdfFile.length() >= 32L) { "PDF file is empty or corrupted" }

            // Check encryption via PDFBox
            var isEncrypted = false
            try {
                val pdDoc = PDDocument.load(pdfFile)
                isEncrypted = pdDoc.isEncrypted
                pdDoc.close()
            } catch (e: InvalidPasswordException) {
                isEncrypted = true
            } catch (_: Exception) {}

            if (isEncrypted) {
                return@runCatching PdfDocumentOverview(
                    file = pdfFile,
                    pageCount = 0,
                    pages = emptyList(),
                    isEncrypted = true
                )
            }

            // Read pages and dimensions via native PdfRenderer
            val pfd = ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY)
            pfd.use { descriptor ->
                val renderer = PdfRenderer(descriptor)
                renderer.use { pdfRenderer ->
                    val total = pdfRenderer.pageCount
                    val pages = ArrayList<PdfPageInfo>(total)

                    for (i in 0 until total) {
                        val page = pdfRenderer.openPage(i)
                        val w = page.width.coerceAtLeast(1)
                        val h = page.height.coerceAtLeast(1)
                        page.close()
                        val ratio = w.toFloat() / h.toFloat()
                        pages.add(
                            PdfPageInfo(
                                index = i,
                                pageNumber = i + 1,
                                width = w,
                                height = h,
                                aspectRatio = ratio
                            )
                        )
                    }

                    PdfDocumentOverview(
                        file = pdfFile,
                        pageCount = total,
                        pages = pages,
                        isEncrypted = false
                    )
                }
            }
        }
    }

    /**
     * Renders a specific page of the PDF to a memory-cached and disk-cached bitmap.
     * Preserves original page aspect ratio.
     */
    suspend fun renderPageBitmap(
        pdfFile: File,
        pageIndex: Int,
        targetWidth: Int = 800
    ): Bitmap? = withContext(dispatchers.default) {
        val fileKey = "${pdfFile.name}_${pdfFile.lastModified()}"
        val cacheKey = "${fileKey}_p${pageIndex}_w$targetWidth"

        // 1. Check RAM LRU cache
        memoryCache.get(cacheKey)?.let { return@withContext it }

        // 2. Check Disk Cache
        val diskFile = File(diskCacheDir, "${cacheKey.hashCode()}.jpg")
        if (diskFile.exists() && diskFile.length() > 0L) {
            val diskBitmap = BitmapFactory.decodeFile(diskFile.absolutePath)
            if (diskBitmap != null) {
                memoryCache.put(cacheKey, diskBitmap)
                return@withContext diskBitmap
            }
        }

        // 3. Render from file
        renderLock.withLock {
            // Re-check RAM cache inside lock
            memoryCache.get(cacheKey)?.let { return@withLock it }

            try {
                val pfd = ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY)
                pfd.use { descriptor ->
                    val renderer = PdfRenderer(descriptor)
                    renderer.use { pdfRenderer ->
                        if (pageIndex !in 0 until pdfRenderer.pageCount) return@withLock null

                        val page = pdfRenderer.openPage(pageIndex)
                        page.use { openedPage ->
                            val origW = openedPage.width.coerceAtLeast(1)
                            val origH = openedPage.height.coerceAtLeast(1)

                            val effectiveWidth = targetWidth.coerceIn(240, 2400)
                            val scale = effectiveWidth.toFloat() / origW.toFloat()
                            val targetHeight = (origH * scale).toInt().coerceAtLeast(50)

                            val bitmap = Bitmap.createBitmap(effectiveWidth, targetHeight, Bitmap.Config.ARGB_8888)
                            val canvas = Canvas(bitmap)
                            canvas.drawColor(Color.WHITE)
                            openedPage.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)

                            // Save to disk cache asynchronously without blocking RAM return
                            try {
                                FileOutputStream(diskFile).use { out ->
                                    bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
                                }
                            } catch (_: Exception) {}

                            memoryCache.put(cacheKey, bitmap)
                            bitmap
                        }
                    }
                }
            } catch (_: Exception) {
                null
            }
        }
    }

    /**
     * Exports selected pages to a newly synthesized PDF file.
     * If any pages have in-memory edits, those edited bitmaps are rendered into the new PDF.
     * Otherwise preserves original page vector data, dimensions, orientation, and content.
     */
    suspend fun exportSelectedPagesToPdf(
        sourceFile: File,
        selectedPageIndices: List<Int>,
        outputFile: File,
        editedBitmaps: Map<Int, Bitmap> = emptyMap()
    ): Result<File> = withContext(dispatchers.io) {
        runCatching {
            require(sourceFile.exists()) { "Source file does not exist" }
            require(selectedPageIndices.isNotEmpty()) { "No pages selected for export" }

            outputFile.parentFile?.mkdirs()
            if (outputFile.exists()) outputFile.delete()

            val hasEdits = selectedPageIndices.any { editedBitmaps.containsKey(it) }

            if (!hasEdits) {
                // Pure vector/lossless PDFBox fast path when no pages were cropped/rotated
                val srcDoc = PDDocument.load(sourceFile)
                val destDoc = PDDocument()
                try {
                    val totalPages = srcDoc.numberOfPages
                    val sortedIndices = selectedPageIndices.filter { it in 0 until totalPages }
                    require(sortedIndices.isNotEmpty()) { "Selected pages are out of bounds" }

                    for (idx in sortedIndices) {
                        val page = srcDoc.getPage(idx)
                        destDoc.importPage(page)
                    }

                    destDoc.save(outputFile)
                    require(outputFile.exists() && outputFile.length() > 0L) { "Generated PDF is empty" }
                    return@runCatching outputFile
                } finally {
                    try { destDoc.close() } catch (_: Exception) {}
                    try { srcDoc.close() } catch (_: Exception) {}
                }
            } else {
                // Hybrid/Edited PDF synthesis: render edited bitmaps and untouched pages into a crisp new PDF
                val pfd = ParcelFileDescriptor.open(sourceFile, ParcelFileDescriptor.MODE_READ_ONLY)
                pfd.use { descriptor ->
                    val renderer = PdfRenderer(descriptor)
                    renderer.use { pdfRenderer ->
                        val totalPages = pdfRenderer.pageCount
                        val sortedIndices = selectedPageIndices.filter { it in 0 until totalPages }
                        require(sortedIndices.isNotEmpty()) { "Selected pages are out of bounds" }

                        val pdfDocument = android.graphics.pdf.PdfDocument()
                        try {
                            var pdfPageNum = 1
                            for (idx in sortedIndices) {
                                val pageBitmap: Bitmap = editedBitmaps[idx] ?: run {
                                    val openedPage = pdfRenderer.openPage(idx)
                                    try {
                                        val scale = 2.0f
                                        val w = (openedPage.width * scale).toInt().coerceIn(720, 2400)
                                        val h = (openedPage.height * scale).toInt().coerceIn(720, 3600)
                                        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                                        val canvas = Canvas(bmp)
                                        canvas.drawColor(Color.WHITE)
                                        openedPage.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)
                                        bmp
                                    } finally {
                                        openedPage.close()
                                    }
                                }

                                val pageInfo = android.graphics.pdf.PdfDocument.PageInfo.Builder(
                                    pageBitmap.width,
                                    pageBitmap.height,
                                    pdfPageNum++
                                ).create()

                                val page = pdfDocument.startPage(pageInfo)
                                page.canvas.drawBitmap(pageBitmap, 0f, 0f, null)
                                pdfDocument.finishPage(page)
                            }

                            FileOutputStream(outputFile).use { out ->
                                pdfDocument.writeTo(out)
                            }
                            require(outputFile.exists() && outputFile.length() > 0L) { "Generated PDF is empty" }
                            return@runCatching outputFile
                        } finally {
                            pdfDocument.close()
                        }
                    }
                }
            }
        }
    }

    /**
     * Exports selected pages as high-resolution individual image files (JPEG or PNG).
     * Incorporates any edited page bitmaps.
     */
    suspend fun exportSelectedPagesToImages(
        sourceFile: File,
        selectedPageIndices: List<Int>,
        outputDir: File,
        baseName: String,
        format: ImageExportFormat = ImageExportFormat.JPEG,
        editedBitmaps: Map<Int, Bitmap> = emptyMap()
    ): Result<List<File>> = withContext(dispatchers.io) {
        runCatching {
            require(sourceFile.exists()) { "Source file does not exist" }
            require(selectedPageIndices.isNotEmpty()) { "No pages selected for export" }

            outputDir.mkdirs()
            val generatedFiles = mutableListOf<File>()

            val pfd = ParcelFileDescriptor.open(sourceFile, ParcelFileDescriptor.MODE_READ_ONLY)
            pfd.use { descriptor ->
                val renderer = PdfRenderer(descriptor)
                renderer.use { pdfRenderer ->
                    val total = pdfRenderer.pageCount
                    val cleanBaseName = baseName.substringBeforeLast(".")
                        .replace(Regex("[/\\\\:*?\"<>|]"), "_")
                        .ifBlank { "Document" }

                    for (idx in selectedPageIndices) {
                        if (idx in 0 until total) {
                            val targetBitmap: Bitmap = editedBitmaps[idx] ?: run {
                                val page = pdfRenderer.openPage(idx)
                                try {
                                    val scale = 2.0f
                                    val width = (page.width * scale).toInt().coerceIn(720, 2400)
                                    val height = (page.height * scale).toInt().coerceIn(720, 3600)

                                    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                                    val canvas = Canvas(bitmap)
                                    canvas.drawColor(Color.WHITE)
                                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)
                                    bitmap
                                } finally {
                                    page.close()
                                }
                            }

                            val pageNumStr = "%02d".format(idx + 1)
                            val imgFile = File(outputDir, "${cleanBaseName}_page_${pageNumStr}.${format.extension}")
                            FileOutputStream(imgFile).use { out ->
                                targetBitmap.compress(format.compressFormat, format.quality, out)
                            }
                            generatedFiles.add(imgFile)
                        }
                    }
                }
            }

            require(generatedFiles.isNotEmpty()) { "Failed to export any page images" }
            generatedFiles
        }
    }

    /**
     * Clears cached thumbnails.
     */
    fun clearCache() {
        memoryCache.evictAll()
        try {
            diskCacheDir.listFiles()?.forEach { it.delete() }
        } catch (_: Exception) {}
    }
}
