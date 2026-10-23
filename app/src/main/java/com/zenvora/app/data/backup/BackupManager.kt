package com.zenvora.app.data.backup

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.zenvora.app.core.util.DispatcherProvider
import com.zenvora.app.data.local.db.ZenvoraDatabase
import com.zenvora.app.data.local.db.entity.CategoryEntity
import com.zenvora.app.data.local.db.entity.DocumentEntity
import com.zenvora.app.data.local.db.entity.FolderEntity
import com.zenvora.app.data.local.storage.FileStorageManager
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.inject.Inject
import javax.inject.Singleton

sealed class BackupProgress {
    data class InProgress(val progress: Float, val currentTask: String) : BackupProgress()
    data class Completed(val summary: BackupSummary) : BackupProgress()
    data class Error(val message: String, val cause: Throwable? = null) : BackupProgress()
}

sealed class RestoreProgress {
    data class InProgress(val progress: Float, val currentTask: String) : RestoreProgress()
    data class Completed(val summary: RestoreSummary) : RestoreProgress()
    data class Error(val message: String, val cause: Throwable? = null) : RestoreProgress()
}

/**
 * Manages complete, 100% on-device Local Backup and Restore for Zenvora (DEC-009).
 *
 * Core Principles:
 * 1. Zero Cloud: Backups are stored strictly on the local device or user-selected SAF folder.
 * 2. Complete: Archives include document metadata, categories, folders, and actual file copies.
 * 3. Deduplication: Content-addressed hashing avoids duplicating identical PDF/image files inside the archive.
 * 4. Security: Strict Zip Slip validation guards against directory traversal attacks.
 * 5. Streaming: Constant memory usage via buffered stream processing.
 */
@Singleton
class BackupManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val database: ZenvoraDatabase,
    private val fileStorageManager: FileStorageManager,
    private val dispatchers: DispatcherProvider
) {

    private val documentDao = database.documentDao()
    private val folderDao = database.folderDao()
    private val categoryDao = database.categoryDao()

    fun generateBackupFileName(): String {
        val dateFormat = SimpleDateFormat("yyyy-MM-dd_HH-mm", Locale.US)
        val timestamp = dateFormat.format(Date())
        return "Zenvora_Backup_$timestamp.zenbackup"
    }

    suspend fun calculateEstimatedSize(): Pair<Int, Long> = withContext(dispatchers.io) {
        val documents = documentDao.getAllDocumentsSync()
        val totalBytes = documents.sumOf { it.sizeBytes }
        Pair(documents.size, totalBytes)
    }

    /**
     * Creates a complete local backup archive into the user-selected SAF destination URI.
     */
    fun createBackup(destinationUri: Uri): Flow<BackupProgress> = flow {
        emit(BackupProgress.InProgress(0.05f, "Preparing document catalog..."))

        val documents = documentDao.getAllDocumentsSync()
        val folders = folderDao.getAllFoldersSync()
        val categories = categoryDao.getAllCategoriesSync()

        val tempBackupFile = File(context.cacheDir, "temp_backup_${System.currentTimeMillis()}.zenbackup")
        val errors = mutableListOf<String>()
        val writtenFileHashes = mutableSetOf<String>()
        val backupDocItems = mutableListOf<BackupDocumentItem>()

        var filesArchived = 0
        var filesSkipped = 0
        var bytesWritten = 0L

        try {
            ZipOutputStream(BufferedOutputStream(FileOutputStream(tempBackupFile))).use { zipOut ->
                val totalDocs = documents.size
                val stepWeight = if (totalDocs > 0) 0.85f / totalDocs else 0.85f

                for ((index, doc) in documents.withIndex()) {
                    val progress = 0.05f + (index * stepWeight)
                    emit(BackupProgress.InProgress(progress, "Archiving: ${doc.displayName} (${index + 1}/$totalDocs)"))

                    val contentHash = doc.contentHash ?: calculateSha256ForDocument(doc.localCopyPath, doc.uriString)
                    var archiveEntryPath: String? = null

                    if (contentHash != null) {
                        val extension = getExtensionFromMime(doc.mimeType, doc.originalName)
                        val entryFileName = "files/${contentHash}.$extension"

                        // Deduplication: Only write physical file content once per unique hash
                        if (!writtenFileHashes.contains(contentHash)) {
                            val fileCopied = copyFileToZip(doc.localCopyPath, doc.uriString, entryFileName, zipOut)
                            if (fileCopied) {
                                writtenFileHashes.add(contentHash)
                                filesArchived++
                                archiveEntryPath = entryFileName
                            } else {
                                filesSkipped++
                                errors.add("Could not read file for: ${doc.displayName}")
                            }
                        } else {
                            // Deduplicated reference: points to existing entry in zip
                            archiveEntryPath = entryFileName
                            filesArchived++
                        }
                    } else {
                        // Stream directly using doc ID as fallback
                        val extension = getExtensionFromMime(doc.mimeType, doc.originalName)
                        val fallbackEntry = "files/${doc.id}.$extension"
                        val copied = copyFileToZip(doc.localCopyPath, doc.uriString, fallbackEntry, zipOut)
                        if (copied) {
                            archiveEntryPath = fallbackEntry
                            filesArchived++
                        } else {
                            filesSkipped++
                            errors.add("Could not read file for: ${doc.displayName}")
                        }
                    }

                    backupDocItems.add(
                        BackupDocumentItem(
                            id = doc.id,
                            displayName = doc.displayName,
                            originalName = doc.originalName,
                            mimeType = doc.mimeType,
                            sizeBytes = doc.sizeBytes,
                            categoryId = doc.categoryId,
                            isFavorite = doc.isFavorite,
                            createdAt = doc.createdAt,
                            modifiedAt = doc.modifiedAt,
                            lastOpenedAt = doc.lastOpenedAt,
                            extractedText = doc.extractedText,
                            confidenceScore = doc.confidenceScore,
                            processingStatus = doc.processingStatus,
                            isDerived = doc.isDerived,
                            derivedSourceId = doc.derivedSourceId,
                            contentHash = contentHash,
                            folderId = doc.folderId,
                            archiveEntryPath = archiveEntryPath,
                            storageType = doc.storageType,
                            originalUriString = doc.originalUriString
                        )
                    )
                }

                // Archive folder covers
                val backupFolderItems = mutableListOf<BackupFolderItem>()
                for (folder in folders) {
                    var coverEntryPath: String? = null
                    if (!folder.coverUri.isNullOrBlank()) {
                        val extension = if (folder.coverUri.endsWith(".png", ignoreCase = true)) "png" else "jpg"
                        val coverEntryName = "covers/${folder.id}.$extension"
                        val copied = copyFileToZip(null, folder.coverUri, coverEntryName, zipOut)
                        if (copied) {
                            coverEntryPath = coverEntryName
                        }
                    }
                    backupFolderItems.add(
                        BackupFolderItem(
                            id = folder.id,
                            name = folder.name,
                            colorHex = folder.colorHex,
                            createdAt = folder.createdAt,
                            updatedAt = folder.updatedAt,
                            parentFolderId = folder.parentFolderId,
                            coverUri = folder.coverUri,
                            coverArchiveEntryPath = coverEntryPath
                        )
                    )
                }

                // Write backup manifest
                emit(BackupProgress.InProgress(0.92f, "Writing backup manifest..."))
                val manifest = BackupManifest(
                    formatVersion = BackupManifestSerializer.CURRENT_FORMAT_VERSION,
                    appVersion = "1.0.0",
                    appIdentifier = "com.xpeartz.zenvora",
                    createdAt = System.currentTimeMillis(),
                    totalDocuments = backupDocItems.size,
                    totalFolders = folders.size,
                    totalCategories = categories.size,
                    totalSizeBytes = tempBackupFile.length(),
                    documents = backupDocItems,
                    folders = backupFolderItems,
                    categories = categories.map { BackupCategoryItem(it.id, it.name, it.iconResName, it.sortOrder) }
                )

                val manifestJson = BackupManifestSerializer.toJson(manifest)
                val manifestEntry = ZipEntry(BackupManifestSerializer.MANIFEST_ENTRY_NAME)
                zipOut.putNextEntry(manifestEntry)
                zipOut.write(manifestJson.toByteArray(Charsets.UTF_8))
                zipOut.closeEntry()
            }

            // Validate the generated archive before flushing to destination
            emit(BackupProgress.InProgress(0.96f, "Verifying archive integrity..."))
            val validation = validateArchiveInternal(tempBackupFile)
            if (!validation.isValid) {
                throw IllegalStateException("Backup archive validation failed: ${validation.errors.joinToString(", ")}")
            }

            // Stream temp file to SAF destination
            emit(BackupProgress.InProgress(0.98f, "Finalizing backup destination..."))
            context.contentResolver.openOutputStream(destinationUri)?.use { outStream ->
                FileInputStream(tempBackupFile).use { inStream ->
                    val buffer = ByteArray(8192)
                    var bytes: Int
                    while (inStream.read(buffer).also { bytes = it } != -1) {
                        outStream.write(buffer, 0, bytes)
                        bytesWritten += bytes
                    }
                    outStream.flush()
                }
            } ?: throw IllegalStateException("Could not open output stream for selected destination URI.")

            val summary = BackupSummary(
                isSuccess = true,
                outputFileName = destinationUri.lastPathSegment ?: "Zenvora_Backup.zenbackup",
                totalDocuments = documents.size,
                filesArchived = filesArchived,
                filesSkipped = filesSkipped,
                totalBytesWritten = bytesWritten,
                message = "Backup created successfully with $filesArchived document files.",
                errors = errors
            )
            emit(BackupProgress.Completed(summary))

        } catch (e: Exception) {
            emit(BackupProgress.Error("Backup failed: ${e.localizedMessage ?: "Unknown error"}", e))
        } finally {
            try {
                if (tempBackupFile.exists()) tempBackupFile.delete()
            } catch (_: Exception) {}
        }
    }.flowOn(dispatchers.io)

    /**
     * Validates a backup archive before restoring.
     * Enforces Zip Slip prevention and checks version compatibility.
     */
    suspend fun validateBackupArchive(archiveUri: Uri): BackupValidationResult = withContext(dispatchers.io) {
        val errors = mutableListOf<String>()
        var manifest: BackupManifest? = null
        var fileEntriesCount = 0
        var formatVersion = 0

        try {
            context.contentResolver.openInputStream(archiveUri)?.use { inStream ->
                ZipInputStream(BufferedInputStream(inStream)).use { zipIn ->
                    var entry: ZipEntry? = zipIn.nextEntry
                    while (entry != null) {
                        val name = entry.name

                        // Zip Slip Protection
                        if (name.contains("..") || name.startsWith("/") || name.contains("\\")) {
                            errors.add("Security violation: Suspicious path traversal entry detected: $name")
                            return@withContext BackupValidationResult(
                                isValid = false,
                                errors = errors
                            )
                        }

                        if (name == BackupManifestSerializer.MANIFEST_ENTRY_NAME) {
                            val baos = ByteArrayOutputStream()
                            val buf = ByteArray(4096)
                            var len: Int
                            while (zipIn.read(buf).also { len = it } != -1) {
                                baos.write(buf, 0, len)
                            }
                            val jsonStr = baos.toString(Charsets.UTF_8.name())
                            manifest = BackupManifestSerializer.fromJson(jsonStr)
                            formatVersion = manifest!!.formatVersion
                        } else if (name.startsWith("files/") || name.startsWith("covers/")) {
                            fileEntriesCount++
                        }

                        zipIn.closeEntry()
                        entry = zipIn.nextEntry
                    }
                }
            } ?: run {
                errors.add("Unable to access archive stream.")
            }

            if (manifest == null) {
                errors.add("Archive is missing valid ${BackupManifestSerializer.MANIFEST_ENTRY_NAME}.")
            } else if (manifest!!.formatVersion > BackupManifestSerializer.CURRENT_FORMAT_VERSION) {
                errors.add("Archive format version ${manifest!!.formatVersion} is newer than supported (${BackupManifestSerializer.CURRENT_FORMAT_VERSION}).")
            }

            BackupValidationResult(
                isValid = errors.isEmpty() && manifest != null,
                manifest = manifest,
                documentCount = manifest?.totalDocuments ?: 0,
                fileEntriesCount = fileEntriesCount,
                totalArchiveSizeBytes = 0L,
                formatVersion = formatVersion,
                errors = errors
            )
        } catch (e: Exception) {
            BackupValidationResult(
                isValid = false,
                errors = listOf("Validation error: ${e.localizedMessage ?: "Corrupted archive file."}")
            )
        }
    }

    /**
     * Restores library documents, categories, and folders from a validated .zenbackup archive.
     */
    fun restoreBackup(
        archiveUri: Uri,
        strategy: RestoreStrategy = RestoreStrategy.MERGE
    ): Flow<RestoreProgress> = flow {
        emit(RestoreProgress.InProgress(0.05f, "Validating archive integrity..."))

        val validation = validateBackupArchive(archiveUri)
        if (!validation.isValid || validation.manifest == null) {
            emit(RestoreProgress.Error(validation.errors.joinToString("\n")))
            return@flow
        }

        val manifest = validation.manifest
        val restoreDir = File(context.filesDir, "restored_docs").apply { mkdirs() }
        val errors = mutableListOf<String>()
        val extractedFilesMap = mutableMapOf<String, File>() // entryName -> restoredFile

        emit(RestoreProgress.InProgress(0.15f, "Extracting document files..."))

        // Phase 1: Extract all file contents safely
        try {
            context.contentResolver.openInputStream(archiveUri)?.use { inStream ->
                ZipInputStream(BufferedInputStream(inStream)).use { zipIn ->
                    var entry: ZipEntry? = zipIn.nextEntry
                    while (entry != null) {
                        val name = entry.name

                        // Zip Slip Protection
                        if (name.contains("..") || name.startsWith("/") || name.contains("\\")) {
                            throw SecurityException("Malicious zip entry name: $name")
                        }

                        if (name.startsWith("files/")) {
                            val fileName = name.substringAfter("files/")
                            if (fileName.isNotBlank()) {
                                val targetFile = File(restoreDir, fileName)
                                FileOutputStream(targetFile).use { fileOut ->
                                    val buffer = ByteArray(8192)
                                    var count: Int
                                    while (zipIn.read(buffer).also { count = it } != -1) {
                                        fileOut.write(buffer, 0, count)
                                    }
                                    fileOut.flush()
                                }
                                extractedFilesMap[name] = targetFile
                            }
                        } else if (name.startsWith("covers/")) {
                            val coversDir = File(context.filesDir, "folder_covers").apply { mkdirs() }
                            val fileName = name.substringAfter("covers/")
                            if (fileName.isNotBlank()) {
                                val targetFile = File(coversDir, fileName)
                                FileOutputStream(targetFile).use { fileOut ->
                                    val buffer = ByteArray(8192)
                                    var count: Int
                                    while (zipIn.read(buffer).also { count = it } != -1) {
                                        fileOut.write(buffer, 0, count)
                                    }
                                    fileOut.flush()
                                }
                                extractedFilesMap[name] = targetFile
                            }
                        }

                        zipIn.closeEntry()
                        entry = zipIn.nextEntry
                    }
                }
            } ?: throw IllegalStateException("Could not open archive input stream.")
        } catch (e: Exception) {
            emit(RestoreProgress.Error("Failed to extract files from archive: ${e.localizedMessage}", e))
            return@flow
        }

        emit(RestoreProgress.InProgress(0.60f, "Restoring database records..."))

        var docsRestored = 0
        var foldersRestored = 0
        var docsSkipped = 0

        // Phase 2: Transactional database update
        try {
            database.withTransaction {
                // Restore folders
                for (folderItem in manifest.folders) {
                    val existing = folderDao.getFolderById(folderItem.id)
                    if (existing == null) {
                        val restoredCoverFile = folderItem.coverArchiveEntryPath?.let { extractedFilesMap[it] }
                        val sanitizedCoverUri = when {
                            restoredCoverFile != null && restoredCoverFile.exists() -> {
                                Uri.fromFile(restoredCoverFile).toString()
                            }
                            !folderItem.coverUri.isNullOrBlank() -> {
                                val uri = Uri.parse(folderItem.coverUri)
                                val exists = when (uri.scheme) {
                                    "file" -> File(uri.path ?: "").exists()
                                    "content" -> {
                                        try {
                                            context.contentResolver.openInputStream(uri)?.use { true } ?: false
                                        } catch (_: Exception) {
                                            false
                                        }
                                    }
                                    else -> File(folderItem.coverUri).exists()
                                }
                                if (exists) folderItem.coverUri else null
                            }
                            else -> null
                        }

                        folderDao.insertFolder(
                            FolderEntity(
                                id = folderItem.id,
                                name = folderItem.name,
                                colorHex = folderItem.colorHex,
                                parentFolderId = folderItem.parentFolderId,
                                coverUri = sanitizedCoverUri,
                                createdAt = folderItem.createdAt,
                                updatedAt = folderItem.updatedAt
                            )
                        )
                        foldersRestored++
                    }
                }

                // Restore custom categories if present
                val categoriesToInsert = manifest.categories.map {
                    CategoryEntity(it.id, it.name, it.iconResName, it.sortOrder)
                }
                categoryDao.insertCategories(categoriesToInsert)

                // Restore documents
                for (docItem in manifest.documents) {
                    val existing = documentDao.getDocumentById(docItem.id)
                    if (existing != null && strategy == RestoreStrategy.MERGE) {
                        docsSkipped++
                        continue
                    }

                    // Determine the target URI: restored internal file, or fallback
                    val restoredFile = docItem.archiveEntryPath?.let { extractedFilesMap[it] }
                    val targetDocsDir = File(context.filesDir, "documents").apply { mkdirs() }
                    val permanentFile = if (restoredFile != null && restoredFile.exists()) {
                        val sanitized = docItem.displayName.replace(Regex("[/\\\\:*?\"<>|]"), "_")
                        val dest = File(targetDocsDir, "${docItem.id}_$sanitized")
                        restoredFile.copyTo(dest, overwrite = true)
                        dest
                    } else null

                    val finalUriString = if (permanentFile != null && permanentFile.exists()) {
                        Uri.fromFile(permanentFile).toString()
                    } else {
                        // Original file reference if internal file extraction wasn't present
                        "file://" + File(restoreDir, "${docItem.id}.pdf").absolutePath
                    }

                    val entity = DocumentEntity(
                        id = docItem.id,
                        uriString = finalUriString,
                        displayName = docItem.displayName,
                        originalName = docItem.originalName,
                        mimeType = docItem.mimeType,
                        sizeBytes = permanentFile?.length() ?: docItem.sizeBytes,
                        categoryId = docItem.categoryId,
                        isFavorite = docItem.isFavorite,
                        createdAt = docItem.createdAt,
                        modifiedAt = docItem.modifiedAt,
                        lastOpenedAt = docItem.lastOpenedAt,
                        extractedText = docItem.extractedText,
                        confidenceScore = docItem.confidenceScore,
                        processingStatus = docItem.processingStatus,
                        isDerived = docItem.isDerived,
                        derivedSourceId = docItem.derivedSourceId,
                        contentHash = docItem.contentHash,
                        folderId = docItem.folderId,
                        localCopyPath = permanentFile?.absolutePath,
                        storageType = docItem.storageType ?: "INTERNAL",
                        originalUriString = docItem.originalUriString
                    )

                    documentDao.insertDocument(entity)
                    docsRestored++
                }

                // Phase 3: Rebuild FTS search indexes
                try {
                    database.openHelper.writableDatabase.execSQL("INSERT INTO documents_fts(documents_fts) VALUES('rebuild')")
                } catch (e: Exception) {
                    errors.add("FTS index rebuild notice: ${e.message}")
                }
            }

            emit(RestoreProgress.InProgress(0.95f, "Verifying restored documents..."))

            val summary = RestoreSummary(
                isSuccess = true,
                documentsRestored = docsRestored,
                foldersRestored = foldersRestored,
                documentsSkipped = docsSkipped,
                filesExtracted = extractedFilesMap.size,
                errors = errors,
                message = "Restored $docsRestored documents and $foldersRestored folders successfully."
            )
            emit(RestoreProgress.Completed(summary))

        } catch (e: Exception) {
            emit(RestoreProgress.Error("Database restore transaction failed: ${e.localizedMessage}", e))
        }
    }.flowOn(dispatchers.io)

    private fun copyFileToZip(localCopyPath: String?, uriString: String, entryName: String, zipOut: ZipOutputStream): Boolean {
        return try {
            val inStream: InputStream? = if (!localCopyPath.isNullOrBlank()) {
                val f = File(localCopyPath)
                if (f.exists() && f.canRead()) FileInputStream(f) else null
            } else null ?: run {
                val uri = Uri.parse(uriString)
                if (uri.scheme == "file") {
                    val f = File(uri.path ?: "")
                    if (f.exists() && f.canRead()) FileInputStream(f) else null
                } else if (uri.scheme == "content") {
                    try {
                        context.contentResolver.openInputStream(uri)
                    } catch (_: Exception) {
                        null
                    }
                } else {
                    val f = File(uriString)
                    if (f.exists() && f.canRead()) FileInputStream(f) else null
                }
            }

            if (inStream == null) return false

            inStream.use { stream ->
                val entry = ZipEntry(entryName)
                zipOut.putNextEntry(entry)
                val buffer = ByteArray(8192)
                var count: Int
                while (stream.read(buffer).also { count = it } != -1) {
                    zipOut.write(buffer, 0, count)
                }
                zipOut.closeEntry()
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun validateArchiveInternal(zipFile: File): BackupValidationResult {
        return try {
            ZipFile(zipFile).use { zf ->
                val manifestEntry = zf.getEntry(BackupManifestSerializer.MANIFEST_ENTRY_NAME)
                    ?: return BackupValidationResult(isValid = false, errors = listOf("Missing manifest"))

                val manifestStr = zf.getInputStream(manifestEntry).bufferedReader().readText()
                val manifest = BackupManifestSerializer.fromJson(manifestStr)
                BackupValidationResult(
                    isValid = true,
                    manifest = manifest,
                    documentCount = manifest.totalDocuments
                )
            }
        } catch (e: Exception) {
            BackupValidationResult(isValid = false, errors = listOf(e.localizedMessage ?: "Invalid zip"))
        }
    }

    private fun calculateSha256ForDocument(localCopyPath: String?, uriString: String): String? {
        return try {
            val stream: InputStream = if (!localCopyPath.isNullOrBlank()) {
                val f = File(localCopyPath)
                if (f.exists() && f.canRead()) FileInputStream(f) else null
            } else {
                null
            } ?: run {
                val uri = Uri.parse(uriString)
                if (uri.scheme == "file") {
                    FileInputStream(File(uri.path ?: ""))
                } else {
                    context.contentResolver.openInputStream(uri)
                }
            } ?: return null

            stream.use { s ->
                val digest = MessageDigest.getInstance("SHA-256")
                val buffer = ByteArray(8192)
                var bytesRead: Int
                while (s.read(buffer).also { bytesRead = it } != -1) {
                    digest.update(buffer, 0, bytesRead)
                }
                digest.digest().joinToString("") { "%02x".format(it) }
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun getExtensionFromMime(mimeType: String, originalName: String): String {
        return when (mimeType.lowercase()) {
            "application/pdf" -> "pdf"
            "image/jpeg", "image/jpg" -> "jpg"
            "image/png" -> "png"
            "image/webp" -> "webp"
            else -> {
                val dotIndex = originalName.lastIndexOf('.')
                if (dotIndex != -1 && dotIndex < originalName.length - 1) {
                    originalName.substring(dotIndex + 1).lowercase()
                } else {
                    "bin"
                }
            }
        }
    }
}
