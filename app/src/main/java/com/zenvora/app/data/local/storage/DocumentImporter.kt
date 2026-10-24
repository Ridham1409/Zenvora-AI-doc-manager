package com.zenvora.app.data.local.storage

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import com.zenvora.app.data.local.db.dao.DocumentDao
import com.zenvora.app.data.local.db.dao.FolderDao
import com.zenvora.app.data.local.db.entity.DocumentEntity
import com.zenvora.app.data.local.db.entity.FolderEntity
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.security.MessageDigest
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

sealed class ImportResult {
    data class Success(val document: DocumentEntity) : ImportResult()
    data class Duplicate(val existingDocument: DocumentEntity, val reason: String) : ImportResult()
    data class Error(val message: String, val throwable: Throwable? = null) : ImportResult()
}

data class BatchImportSummary(
    val imported: List<DocumentEntity>,
    val duplicates: List<DocumentEntity>,
    val errors: List<String>
) {
    val totalCount: Int get() = imported.size + duplicates.size + errors.size
}

data class FolderImportProgress(
    val scannedFiles: Int,
    val importedFiles: Int,
    val skippedDuplicates: Int,
    val currentFolderName: String
)

data class FolderImportSummary(
    var foldersCreated: Int = 0,
    var documentsImported: Int = 0,
    var duplicatesSkipped: Int = 0,
    val errors: MutableList<String> = mutableListOf()
)

/**
 * Handles persistent import of user documents via SAF URIs.
 * Never modifies or relocates the original user file (DEC-009).
 * Implements layered duplicate detection via URI identity, streaming SHA-256 hash, and Mutex concurrency control.
 */
@Singleton
class DocumentImporter @Inject constructor(
    private val documentDao: DocumentDao,
    private val folderDao: FolderDao,
    private val ocrEngine: com.zenvora.app.core.util.OcrEngine,
    private val storageManager: DocumentStorageManager
) {
    private val importMutex = Mutex()

    /**
     * Imports a document with full result reporting (Success, Duplicate, Error).
     */
    suspend fun importFromUriResult(
        context: Context,
        uri: Uri,
        customDisplayName: String? = null,
        folderId: String? = null
    ): ImportResult = importMutex.withLock {
        var displayName = customDisplayName ?: "Document_${System.currentTimeMillis()}"
        var sizeBytes = 0L

        if (uri.scheme == "file") {
            try {
                val file = java.io.File(uri.path ?: "")
                if (file.exists() && file.isFile) {
                    sizeBytes = file.length()
                    if (customDisplayName == null) {
                        displayName = file.name
                    }
                }
            } catch (_: Exception) {}
        } else {
            try {
                context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (cursor.moveToFirst()) {
                        if (nameIndex != -1 && customDisplayName == null) {
                            cursor.getString(nameIndex)?.let { if (it.isNotBlank()) displayName = it }
                        }
                        if (sizeIndex != -1) {
                            sizeBytes = cursor.getLong(sizeIndex)
                        }
                    }
                }
            } catch (_: Exception) {
                // Fallback to default name if query fails
            }
        }

        if (sizeBytes <= 0L) {
            try {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    sizeBytes = stream.available().toLong().coerceAtLeast(0L)
                }
            } catch (_: Exception) {}
        }

        val mimeType = context.contentResolver.getType(uri) ?: when {
            displayName.endsWith(".pdf", ignoreCase = true) || uri.path?.endsWith(".pdf", ignoreCase = true) == true -> "application/pdf"
            displayName.endsWith(".jpg", ignoreCase = true) || displayName.endsWith(".jpeg", ignoreCase = true) ||
                uri.path?.endsWith(".jpg", ignoreCase = true) == true || uri.path?.endsWith(".jpeg", ignoreCase = true) == true -> "image/jpeg"
            displayName.endsWith(".png", ignoreCase = true) || uri.path?.endsWith(".png", ignoreCase = true) == true -> "image/png"
            displayName.endsWith(".webp", ignoreCase = true) || uri.path?.endsWith(".webp", ignoreCase = true) == true -> "image/webp"
            else -> "application/pdf"
        }

        if (!displayName.contains(".")) {
            val extension = when (mimeType) {
                "application/pdf" -> ".pdf"
                "image/jpeg" -> ".jpg"
                "image/png" -> ".png"
                "image/webp" -> ".webp"
                else -> ".pdf"
            }
            displayName = "$displayName$extension"
        }

        // Layer 1: Check existing document by original URI identity
        val existingDocByUri = documentDao.getDocumentByUri(uri.toString())
        if (existingDocByUri != null) {
            return@withLock ImportResult.Duplicate(
                existingDocument = existingDocByUri,
                reason = "URI already registered in library"
            )
        }

        val documentId = UUID.randomUUID().toString()
        val originalUriString = uri.toString()
        val isContentScheme = uri.scheme == "content"

        // Step 1: Request persistable read permission if content URI
        if (isContentScheme) {
            storageManager.takePersistableReadPermission(uri)
        }

        // Step 2: Create atomic, verified durable local copy in app-managed documents storage
        val durableCopy = storageManager.createDurableLocalCopy(uri, documentId, displayName)
        val localCopyPath: String?
        val persistentUri: Uri
        val storageType: String

        if (durableCopy != null && durableCopy.exists() && durableCopy.length() > 0L) {
            localCopyPath = durableCopy.absolutePath
            persistentUri = Uri.fromFile(durableCopy)
            storageType = if (isContentScheme) "SAF" else "INTERNAL"
            if (sizeBytes <= 0L) {
                sizeBytes = durableCopy.length()
            }
        } else {
            localCopyPath = null
            persistentUri = uri
            storageType = if (isContentScheme) "SAF" else "INTERNAL"
        }

        // Layer 2: Compute streaming SHA-256 content hash (does not load full file into memory)
        val contentHash = if (durableCopy != null && durableCopy.exists()) {
            storageManager.calculateSha256(durableCopy)
        } else {
            calculateSha256(context, persistentUri)
        }

        if (contentHash != null) {
            val existingDocByHash = documentDao.getDocumentByContentHash(contentHash)
            if (existingDocByHash != null) {
                // Reclaim storage if this is a duplicate of existing content
                durableCopy?.delete()
                return@withLock ImportResult.Duplicate(
                    existingDocument = existingDocByHash,
                    reason = "Document with identical content already exists (${existingDocByHash.displayName})"
                )
            }
        }

        // Layer 3: Layered text extraction & classification
        var extractedText: String? = null
        var categoryId = inferCategory(displayName)
        var confidenceScore = if (categoryId != "other") 0.85f else 0.40f

        if (mimeType == "application/pdf" || displayName.endsWith(".pdf", ignoreCase = true) ||
            mimeType.startsWith("image/") || displayName.endsWith(".jpg", ignoreCase = true) ||
            displayName.endsWith(".jpeg", ignoreCase = true) || displayName.endsWith(".png", ignoreCase = true)) {
            try {
                val ocrResult = ocrEngine.analyzeDocument(persistentUri).getOrNull()
                if (ocrResult != null && ocrResult.extractedText.isNotBlank()) {
                    extractedText = ocrResult.extractedText
                    if (ocrResult.confidenceScore >= 0.60f || categoryId == "other") {
                        categoryId = ocrResult.suggestedCategory
                        confidenceScore = ocrResult.confidenceScore
                    }
                }
            } catch (_: Exception) {}
        }

        val now = System.currentTimeMillis()

        val entity = DocumentEntity(
            id = documentId,
            uriString = persistentUri.toString(),
            displayName = displayName,
            originalName = displayName,
            mimeType = mimeType,
            sizeBytes = sizeBytes,
            categoryId = categoryId,
            isFavorite = false,
            createdAt = now,
            modifiedAt = now,
            lastOpenedAt = null,
            extractedText = extractedText,
            confidenceScore = confidenceScore,
            processingStatus = "COMPLETED",
            isDerived = false,
            contentHash = contentHash,
            folderId = folderId,
            localCopyPath = localCopyPath,
            storageType = storageType,
            originalUriString = originalUriString
        )

        try {
            documentDao.insertDocument(entity)
            com.zenvora.app.core.telemetry.UserTelemetryManager.recordDocumentAdded(entity.displayName, entity.categoryId)
            com.zenvora.app.core.telemetry.UserTelemetryManager.logUserAction(
                "DOCUMENT_IMPORTED",
                "Imported '${entity.displayName}' into category '${entity.categoryId}'"
            )
            checkAndAwardReferralBonus(context)
            ImportResult.Success(entity)
        } catch (e: Exception) {
            durableCopy?.delete()
            ImportResult.Error("Failed to register document in library: ${e.message}", e)
        }
    }

    /**
     * Convenience method returning DocumentEntity on success, null on duplicate or error.
     */
    suspend fun importFromUri(context: Context, uri: Uri, folderId: String? = null): DocumentEntity? {
        return when (val result = importFromUriResult(context, uri, folderId = folderId)) {
            is ImportResult.Success -> result.document
            is ImportResult.Duplicate -> null
            is ImportResult.Error -> null
        }
    }

    /**
     * Batch import with duplicate skipping and detailed summary reporting.
     */
    suspend fun importFromUrisSummary(context: Context, uris: List<Uri>, folderId: String? = null): BatchImportSummary {
        val imported = mutableListOf<DocumentEntity>()
        val duplicates = mutableListOf<DocumentEntity>()
        val errors = mutableListOf<String>()

        for (uri in uris) {
            when (val res = importFromUriResult(context, uri, folderId = folderId)) {
                is ImportResult.Success -> imported.add(res.document)
                is ImportResult.Duplicate -> duplicates.add(res.existingDocument)
                is ImportResult.Error -> errors.add(res.message)
            }
        }

        return BatchImportSummary(imported, duplicates, errors)
    }

    /**
     * Batch import returning only newly imported documents.
     */
    suspend fun importFromUris(context: Context, uris: List<Uri>, folderId: String? = null): List<DocumentEntity> {
        return importFromUrisSummary(context, uris, folderId = folderId).imported
    }

    /**
     * Computes SHA-256 hash using streaming 8KB buffer without loading entire file into RAM.
     */
    fun calculateSha256(context: Context, uri: Uri): String? {
        return try {
            context.contentResolver.openInputStream(uri)?.use { inputStream ->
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

    private fun inferCategory(name: String): String {
        val lower = name.lowercase()
        return when {
            lower.contains("passport") || lower.contains("id") || lower.contains("license") || lower.contains("aadhaar") || lower.contains("pan") -> "identity"
            lower.contains("invoice") || lower.contains("bill") || lower.contains("statement") || lower.contains("tax") -> "finance"
            lower.contains("receipt") -> "receipt"
            lower.contains("medical") || lower.contains("health") || lower.contains("doctor") || lower.contains("prescription") -> "medical"
            lower.contains("degree") || lower.contains("diploma") || lower.contains("school") || lower.contains("college") || lower.contains("certificate") -> "education"
            lower.contains("contract") || lower.contains("business") || lower.contains("offer") || lower.contains("salary") -> "business"
            lower.contains("gov") || lower.contains("official") || lower.contains("visa") -> "government"
            else -> "other"
        }
    }

    /**
     * Recursively traverses a SAF Document Tree (folder), creates matching nested Folders in Room,
     * and imports supported documents with deduplication and progress reporting.
     */
    suspend fun importDocumentTree(
        context: Context,
        treeUri: Uri,
        targetParentFolderId: String? = null,
        onProgress: ((FolderImportProgress) -> Unit)? = null
    ): FolderImportSummary {
        val summary = FolderImportSummary()
        try {
            val takeFlags = Intent.FLAG_GRANT_READ_URI_PERMISSION
            context.contentResolver.takePersistableUriPermission(treeUri, takeFlags)
        } catch (_: Exception) {}

        val treeDocId = DocumentsContract.getTreeDocumentId(treeUri)
        val rootDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, treeDocId)

        // Resolve folder display name from SAF
        var rootFolderName = "Imported Folder"
        try {
            context.contentResolver.query(rootDocUri, arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                    if (nameIdx != -1) {
                        cursor.getString(nameIdx)?.let { if (it.isNotBlank()) rootFolderName = it }
                    }
                }
            }
        } catch (_: Exception) {}

        // Create or get root folder
        val existingFolder = folderDao.getFolderByNameAndParent(rootFolderName, targetParentFolderId)
        val rootFolderId = if (existingFolder != null) {
            existingFolder.id
        } else {
            val newId = UUID.randomUUID().toString()
            val newFolder = FolderEntity(
                id = newId,
                name = rootFolderName,
                parentFolderId = targetParentFolderId,
                createdAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis()
            )
            folderDao.insertFolder(newFolder)
            summary.foldersCreated++
            newId
        }

        // Recursively traverse contents
        traverseTreeInternal(context, treeUri, treeDocId, rootFolderId, summary, onProgress)

        return summary
    }

    private suspend fun traverseTreeInternal(
        context: Context,
        treeUri: Uri,
        parentDocId: String,
        currentFolderId: String,
        summary: FolderImportSummary,
        onProgress: ((FolderImportProgress) -> Unit)?
    ) {
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_SIZE
        )

        val subdirectories = mutableListOf<Pair<String, String>>()
        val filesToImport = mutableListOf<Pair<String, String>>()

        try {
            context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                val idCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                val mimeCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)

                while (cursor.moveToNext()) {
                    val docId = if (idCol != -1) cursor.getString(idCol) else continue
                    val name = if (nameCol != -1) cursor.getString(nameCol) ?: "Document" else "Document"
                    val mime = if (mimeCol != -1) cursor.getString(mimeCol) ?: "" else ""

                    if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                        subdirectories.add(docId to name)
                    } else {
                        filesToImport.add(docId to name)
                    }
                }
            }
        } catch (e: Exception) {
            summary.errors.add("Failed reading folder contents: ${e.message}")
            return
        }

        // Import files within this folder
        for ((docId, name) in filesToImport) {
            val fileDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
            when (val res = importFromUriResult(context, fileDocUri, customDisplayName = name, folderId = currentFolderId)) {
                is ImportResult.Success -> summary.documentsImported++
                is ImportResult.Duplicate -> summary.duplicatesSkipped++
                is ImportResult.Error -> summary.errors.add(res.message)
            }
            onProgress?.invoke(
                FolderImportProgress(
                    scannedFiles = summary.documentsImported + summary.duplicatesSkipped,
                    importedFiles = summary.documentsImported,
                    skippedDuplicates = summary.duplicatesSkipped,
                    currentFolderName = name
                )
            )
        }

        // Recursively create and traverse child folders
        for ((subDocId, subName) in subdirectories) {
            val existingSub = folderDao.getFolderByNameAndParent(subName, currentFolderId)
            val subFolderId = if (existingSub != null) {
                existingSub.id
            } else {
                val newId = UUID.randomUUID().toString()
                val newFolder = FolderEntity(
                    id = newId,
                    name = subName,
                    parentFolderId = currentFolderId,
                    createdAt = System.currentTimeMillis(),
                    updatedAt = System.currentTimeMillis()
                )
                folderDao.insertFolder(newFolder)
                summary.foldersCreated++
                newId
            }

            traverseTreeInternal(context, treeUri, subDocId, subFolderId, summary, onProgress)
        }
    }

    private fun checkAndAwardReferralBonus(context: Context) {
        try {
            val refPrefs = context.getSharedPreferences("zenvora_referral_prefs", Context.MODE_PRIVATE)
            val referrerCode = refPrefs.getString("referred_by_code", null)
            val bonusAwarded = refPrefs.getBoolean("referral_reward_awarded", false)

            if (!referrerCode.isNullOrBlank() && !bonusAwarded) {
                val currentUid = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid
                if (referrerCode != currentUid) {
                    com.google.firebase.firestore.FirebaseFirestore.getInstance()
                        .collection("users")
                        .document(referrerCode)
                        .update(
                            "aiCreditsRemaining", com.google.firebase.firestore.FieldValue.increment(5),
                            "totalReferralsCount", com.google.firebase.firestore.FieldValue.increment(1)
                        )
                        .addOnSuccessListener {
                            refPrefs.edit().putBoolean("referral_reward_awarded", true).apply()
                            com.zenvora.app.core.telemetry.UserTelemetryManager.logUserAction(
                                "REFERRAL_REWARD_CLAIMED",
                                "Referred user imported first document; +5 credits granted to referrer: $referrerCode"
                            )
                        }
                }
            }
        } catch (_: Exception) {}
    }
}
