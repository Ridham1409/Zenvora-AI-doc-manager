package com.zenvora.app.data.scan

import android.content.Context
import android.net.Uri
import android.os.Environment
import com.zenvora.app.data.local.db.dao.DocumentDao
import com.zenvora.app.data.local.db.entity.DocumentEntity
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Represents a document discovered during auto-scan.
 */
data class ScannedFile(
    val path: String,
    val name: String,
    val size: Long,
    val lastModified: Long,
    val extension: String
)

/**
 * Real-time progress status of an active document scan.
 */
data class ScanProgress(
    val scannedCount: Int,
    val totalFound: Int,
    val isScanning: Boolean,
    val currentBatch: Int = 0
)

/**
 * On-device Document Auto-Scan Manager.
 * Scans standard user document directories in batches of 50 up to 500 files on Dispatchers.IO.
 * Automatically classifies each discovered file using DocumentClassifier:
 * - If confidence >= 60: auto-assigns category and imports into Room DB.
 * - If confidence < 60: collects into the "needs review" list.
 *
 * Step 3 Integration:
 * - If filename confidence < 60: calls OcrClassifier.classifyByContent(path).
 * - OCR only processes FIRST PAGE of PDF (fast, saves battery).
 * - Max OCR per scan session: 50 files (remaining go to "needs review").
 * - Runs OCR in background after Home loads, not during initial scan.
 */
@Singleton
class DocumentScanManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val scanPreferences: ScanPreferences,
    private val documentClassifier: DocumentClassifier,
    private val ocrClassifier: OcrClassifier,
    private val documentDao: DocumentDao
) {
    private val _scanProgress = MutableStateFlow<ScanProgress?>(null)
    val scanProgress: StateFlow<ScanProgress?> = _scanProgress.asStateFlow()

    private val _needsReviewFiles = MutableStateFlow<List<ScannedFile>>(emptyList())
    val needsReviewFiles: StateFlow<List<ScannedFile>> = _needsReviewFiles.asStateFlow()

    private val _importedDocuments = MutableStateFlow<List<DocumentEntity>>(emptyList())
    val importedDocuments: StateFlow<List<DocumentEntity>> = _importedDocuments.asStateFlow()

    private val _isOcrRunning = MutableStateFlow(false)
    val isOcrRunning: StateFlow<Boolean> = _isOcrRunning.asStateFlow()

    private val _scanSummary = MutableStateFlow<String?>(null)
    val scanSummary: StateFlow<String?> = _scanSummary.asStateFlow()

    fun dismissScanSummary() {
        _scanSummary.value = null
    }

    fun removeNeedsReviewFile(filePath: String) {
        _needsReviewFiles.value = _needsReviewFiles.value.filterNot { it.path == filePath }
    }

    companion object {
        const val MAX_FILES_PER_SCAN = 1000
        const val BATCH_SIZE = 50
        const val MIN_FILE_SIZE_BYTES = 100L // Don't skip small receipts or 1-page docs
        const val CONFIDENCE_AUTO_IMPORT_THRESHOLD = 60
        const val MAX_OCR_PER_SESSION = 50

        val INCLUDED_EXTENSIONS = setOf("pdf", "jpg", "jpeg", "png")
        val SKIPPED_EXTENSIONS = setOf("apk", "zip", "mp4", "mp3")
    }

    /**
     * Classifies a file name using DocumentClassifier.
     */
    fun classifyFile(filename: String): Pair<DocCategory, Int> {
        return documentClassifier.classifyByFilename(filename)
    }

    /**
     * Classifies file content using OcrClassifier (ML Kit offline OCR).
     */
    suspend fun classifyFileByContent(filePath: String): Pair<DocCategory, Int> {
        return ocrClassifier.classifyByContent(filePath)
    }

    /**
     * Executes folder scan across Downloads, Documents, and app external storage directories.
     */
    suspend fun scanDocuments(
        onBatchProcessed: (suspend (List<ScannedFile>, Int, Int) -> Unit)? = null
    ): List<ScannedFile> = withContext(Dispatchers.IO) {
        _scanProgress.value = ScanProgress(scannedCount = 0, totalFound = 0, isScanning = true)
        _needsReviewFiles.value = emptyList()
        _importedDocuments.value = emptyList()

        val targetDirs = listOfNotNull(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS),
            context.getExternalFilesDir(null)
        )

        val collectedFiles = mutableListOf<File>()

        for (dir in targetDirs) {
            if (dir.exists() && dir.canRead()) {
                collectFilesRecursively(dir, collectedFiles)
                if (collectedFiles.size >= MAX_FILES_PER_SCAN) break
            }
        }

        val totalFound = collectedFiles.size.coerceAtMost(MAX_FILES_PER_SCAN)
        val filesToProcess = collectedFiles.take(MAX_FILES_PER_SCAN)
        val allScanned = mutableListOf<ScannedFile>()

        var processedCount = 0
        val batches = filesToProcess.chunked(BATCH_SIZE)

        for ((batchIndex, batch) in batches.withIndex()) {
            val scannedBatch = batch.map { file ->
                ScannedFile(
                    path = file.absolutePath,
                    name = file.name,
                    size = file.length(),
                    lastModified = file.lastModified(),
                    extension = file.extension.lowercase()
                )
            }
            allScanned.addAll(scannedBatch)
            processedCount += scannedBatch.size

            val batchImported = mutableListOf<DocumentEntity>()

            for (scannedFile in scannedBatch) {
                val fileObj = File(scannedFile.path)
                val fileUri = Uri.fromFile(fileObj).toString()
                val contentHash = calculateFileSha256(fileObj)

                val existingByUri = documentDao.getDocumentByUri(fileUri)
                val existingByHash = if (contentHash != null) documentDao.getDocumentByContentHash(contentHash) else null
                val existing = existingByUri ?: existingByHash

                if (existing == null) {
                    val (fnCategory, fnConfidence) = documentClassifier.classifyByFilename(scannedFile.name)
                    var finalCategory = fnCategory.categoryId
                    var finalConfidence = fnConfidence / 100f
                    var extractedText: String? = null

                    // If PDF, attempt fast selectable text extraction via PDFTextStripper
                    if (scannedFile.extension == "pdf") {
                        val directText = com.zenvora.app.core.util.OcrEngine.extractDirectPdfTextFromFile(fileObj)
                        if (directText.isNotBlank() && directText.length >= 20) {
                            extractedText = directText
                            val (contentCat, contentConf) = com.zenvora.app.core.util.OcrEngine.classifyText(directText)
                            if (contentConf >= 0.60f) {
                                finalCategory = contentCat
                                finalConfidence = contentConf
                            }
                        }
                    }

                    val now = System.currentTimeMillis()
                    val mimeType = when (scannedFile.extension) {
                        "pdf" -> "application/pdf"
                        "jpg", "jpeg" -> "image/jpeg"
                        "png" -> "image/png"
                        "webp" -> "image/webp"
                        else -> "application/octet-stream"
                    }

                    val entity = DocumentEntity(
                        id = UUID.randomUUID().toString(),
                        uriString = fileUri,
                        displayName = scannedFile.name,
                        originalName = scannedFile.name,
                        mimeType = mimeType,
                        sizeBytes = scannedFile.size,
                        categoryId = finalCategory,
                        isFavorite = false,
                        createdAt = if (scannedFile.lastModified > 0) scannedFile.lastModified else now,
                        modifiedAt = if (scannedFile.lastModified > 0) scannedFile.lastModified else now,
                        lastOpenedAt = null,
                        extractedText = extractedText,
                        confidenceScore = finalConfidence,
                        processingStatus = "COMPLETED",
                        isDerived = false,
                        contentHash = contentHash
                    )
                    try {
                        documentDao.insertDocument(entity)
                        if (!entity.extractedText.isNullOrBlank()) {
                            com.zenvora.app.core.reminder.DocumentExpiryAutoDetector.detectAndScheduleIfFound(
                                context = context,
                                document = entity,
                                showToast = false
                            )
                        }
                        com.zenvora.app.core.telemetry.UserTelemetryManager.recordDocumentAdded(entity.displayName, entity.categoryId)
                        batchImported.add(entity)
                    } catch (_: Exception) {}
                } else {
                    batchImported.add(existing)
                }
            }

            _importedDocuments.value = _importedDocuments.value + batchImported

            _scanProgress.value = ScanProgress(
                scannedCount = processedCount,
                totalFound = totalFound,
                isScanning = true,
                currentBatch = batchIndex + 1
            )

            onBatchProcessed?.invoke(scannedBatch, processedCount, totalFound)
        }

        // Record scan completion and timestamp
        scanPreferences.setScanCompleted(true)
        scanPreferences.setLastScanTime(System.currentTimeMillis())

        _scanProgress.value = ScanProgress(
            scannedCount = processedCount,
            totalFound = totalFound,
            isScanning = false
        )

        // Clear scan summary banner (no "documents need your input" banner per Priority 1)
        _scanSummary.value = null

        // Run OCR in background for documents without extracted text
        CoroutineScope(Dispatchers.IO).launch {
            delay(1200)
            processOcrForUnclearFiles()
        }

        allScanned
    }

    /**
     * Runs OCR classifier for files whose filename confidence was < 60%.
     * - Only processes FIRST PAGE of PDF (performed inside OcrClassifier).
     * - Max OCR per scan session: 50 files (remaining stay in "needs review").
     * - Runs on Dispatchers.IO in background; never blocks UI thread.
     * - If OCR confidence >= 60: auto-assigns category and imports into Room DB.
     * - If OCR confidence < 60: remains in "needs review" list.
     */
    suspend fun processOcrForUnclearFiles(): List<DocumentEntity> = withContext(Dispatchers.IO) {
        if (_isOcrRunning.value) return@withContext emptyList()
        val currentNeedsReview = _needsReviewFiles.value
        if (currentNeedsReview.isEmpty()) return@withContext emptyList()

        _isOcrRunning.value = true

        val candidatesForOcr = currentNeedsReview.take(MAX_OCR_PER_SESSION)
        val remainingNeedsReview = currentNeedsReview.drop(MAX_OCR_PER_SESSION).toMutableList()
        val newlyImported = mutableListOf<DocumentEntity>()

        for (file in candidatesForOcr) {
            val (category, confidence, extractedOcrText) = ocrClassifier.classifyAndExtractText(file.path)
            if (confidence >= CONFIDENCE_AUTO_IMPORT_THRESHOLD) {
                val fileUri = Uri.fromFile(File(file.path)).toString()
                val existing = documentDao.getDocumentByUri(fileUri)
                if (existing == null) {
                    val now = System.currentTimeMillis()
                    val mimeType = when (file.extension.lowercase()) {
                        "pdf" -> "application/pdf"
                        "jpg", "jpeg" -> "image/jpeg"
                        "png" -> "image/png"
                        "webp" -> "image/webp"
                        else -> "application/octet-stream"
                    }
                    val entity = DocumentEntity(
                        id = UUID.randomUUID().toString(),
                        uriString = fileUri,
                        displayName = file.name,
                        originalName = file.name,
                        mimeType = mimeType,
                        sizeBytes = file.size,
                        categoryId = category.categoryId,
                        isFavorite = false,
                        createdAt = if (file.lastModified > 0) file.lastModified else now,
                        modifiedAt = if (file.lastModified > 0) file.lastModified else now,
                        extractedText = extractedOcrText.takeIf { it.isNotBlank() },
                        processingStatus = "COMPLETED",
                        isDerived = false,
                        confidenceScore = confidence / 100f
                    )
                    try {
                        documentDao.insertDocument(entity)
                        if (!entity.extractedText.isNullOrBlank()) {
                            com.zenvora.app.core.reminder.DocumentExpiryAutoDetector.detectAndScheduleIfFound(
                                context = context,
                                document = entity,
                                showToast = false
                            )
                        }
                        newlyImported.add(entity)
                    } catch (_: Exception) {
                        remainingNeedsReview.add(file)
                    }
                } else {
                    newlyImported.add(existing)
                }
            } else {
                remainingNeedsReview.add(file)
            }
        }

        _needsReviewFiles.value = remainingNeedsReview
        _importedDocuments.value = _importedDocuments.value + newlyImported
        _isOcrRunning.value = false

        if (newlyImported.isNotEmpty()) {
            val totalProcessed = _importedDocuments.value.size + _needsReviewFiles.value.size
            _scanSummary.value = "Found $totalProcessed documents. ${_importedDocuments.value.size} organized automatically, ${_needsReviewFiles.value.size} need your input."
        }

        newlyImported
    }

    /**
     * Helper collecting files matching inclusion criteria while filtering out non-document types and files < 5KB.
     */
    internal fun collectFilesRecursively(dir: File, collected: MutableList<File>) {
        if (collected.size >= MAX_FILES_PER_SCAN) return

        val files = try {
            dir.listFiles()
        } catch (_: Exception) {
            null
        } ?: return

        for (file in files) {
            if (collected.size >= MAX_FILES_PER_SCAN) break

            if (file.isDirectory && !file.name.startsWith(".")) {
                collectFilesRecursively(file, collected)
            } else if (file.isFile) {
                val ext = file.extension.lowercase()
                if (ext in SKIPPED_EXTENSIONS) continue
                if (ext in INCLUDED_EXTENSIONS) {
                    if (file.length() >= MIN_FILE_SIZE_BYTES) {
                        collected.add(file)
                    }
                }
            }
        }
    }

    /**
     * Calculates streaming SHA-256 hash without loading entire file into memory.
     */
    internal fun calculateFileSha256(file: File): String? {
        return try {
            file.inputStream().use { inputStream ->
                val digest = MessageDigest.getInstance("SHA-256")
                val buffer = ByteArray(8192)
                var bytesRead: Int
                while (inputStream.read(buffer).also { bytesRead = it } != -1) {
                    digest.update(buffer, 0, bytesRead)
                }
                digest.digest().joinToString("") { "%02x".format(it) }
            }
        } catch (_: Exception) {
            null
        }
    }
}

