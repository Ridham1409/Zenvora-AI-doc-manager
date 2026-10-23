package com.zenvora.app.data.backup

import org.json.JSONArray
import org.json.JSONObject

data class BackupManifest(
    val formatVersion: Int = 1,
    val appVersion: String = "1.0.0",
    val appIdentifier: String = "com.xpeartz.zenvora",
    val createdAt: Long = System.currentTimeMillis(),
    val totalDocuments: Int,
    val totalFolders: Int,
    val totalCategories: Int,
    val totalSizeBytes: Long,
    val documents: List<BackupDocumentItem>,
    val folders: List<BackupFolderItem>,
    val categories: List<BackupCategoryItem>
)

data class BackupDocumentItem(
    val id: String,
    val displayName: String,
    val originalName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val categoryId: String,
    val isFavorite: Boolean,
    val createdAt: Long,
    val modifiedAt: Long,
    val lastOpenedAt: Long?,
    val extractedText: String?,
    val confidenceScore: Float,
    val processingStatus: String,
    val isDerived: Boolean,
    val derivedSourceId: String?,
    val contentHash: String?,
    val folderId: String?,
    val archiveEntryPath: String?,
    val storageType: String? = null,
    val originalUriString: String? = null
)

data class BackupFolderItem(
    val id: String,
    val name: String,
    val colorHex: String,
    val createdAt: Long,
    val updatedAt: Long,
    val parentFolderId: String? = null,
    val coverUri: String? = null,
    val coverArchiveEntryPath: String? = null
)

data class BackupCategoryItem(
    val id: String,
    val name: String,
    val iconResName: String,
    val sortOrder: Int
)

data class BackupValidationResult(
    val isValid: Boolean,
    val manifest: BackupManifest? = null,
    val documentCount: Int = 0,
    val fileEntriesCount: Int = 0,
    val totalArchiveSizeBytes: Long = 0L,
    val formatVersion: Int = 0,
    val errors: List<String> = emptyList()
)

data class BackupSummary(
    val isSuccess: Boolean,
    val outputFileName: String,
    val totalDocuments: Int,
    val filesArchived: Int,
    val filesSkipped: Int,
    val totalBytesWritten: Long,
    val message: String,
    val errors: List<String> = emptyList()
)

data class RestoreSummary(
    val isSuccess: Boolean,
    val documentsRestored: Int,
    val foldersRestored: Int,
    val documentsSkipped: Int,
    val filesExtracted: Int,
    val errors: List<String> = emptyList(),
    val message: String
)

enum class RestoreStrategy {
    MERGE,  // Keep existing library, insert restored non-duplicates
    REPLACE // Replace library with backup archive content
}

object BackupManifestSerializer {

    const val MANIFEST_ENTRY_NAME = "backup_manifest.json"
    const val CURRENT_FORMAT_VERSION = 1

    fun toJson(manifest: BackupManifest): String {
        val root = JSONObject()
        root.put("format_version", manifest.formatVersion)
        root.put("app_version", manifest.appVersion)
        root.put("app_identifier", manifest.appIdentifier)
        root.put("created_at", manifest.createdAt)
        root.put("total_documents", manifest.totalDocuments)
        root.put("total_folders", manifest.totalFolders)
        root.put("total_categories", manifest.totalCategories)
        root.put("total_size_bytes", manifest.totalSizeBytes)

        // Folders
        val foldersArray = JSONArray()
        manifest.folders.forEach { folder ->
            val obj = JSONObject().apply {
                put("id", folder.id)
                put("name", folder.name)
                put("color_hex", folder.colorHex)
                put("created_at", folder.createdAt)
                put("updated_at", folder.updatedAt)
                if (folder.parentFolderId != null) put("parent_folder_id", folder.parentFolderId)
                if (folder.coverUri != null) put("cover_uri", folder.coverUri)
                if (folder.coverArchiveEntryPath != null) put("cover_archive_entry_path", folder.coverArchiveEntryPath)
            }
            foldersArray.put(obj)
        }
        root.put("folders", foldersArray)

        // Categories
        val categoriesArray = JSONArray()
        manifest.categories.forEach { cat ->
            val obj = JSONObject().apply {
                put("id", cat.id)
                put("name", cat.name)
                put("icon_res_name", cat.iconResName)
                put("sort_order", cat.sortOrder)
            }
            categoriesArray.put(obj)
        }
        root.put("categories", categoriesArray)

        // Documents
        val docsArray = JSONArray()
        manifest.documents.forEach { doc ->
            val obj = JSONObject().apply {
                put("id", doc.id)
                put("display_name", doc.displayName)
                put("original_name", doc.originalName)
                put("mime_type", doc.mimeType)
                put("size_bytes", doc.sizeBytes)
                put("category_id", doc.categoryId)
                put("is_favorite", doc.isFavorite)
                put("created_at", doc.createdAt)
                put("modified_at", doc.modifiedAt)
                put("last_opened_at", doc.lastOpenedAt ?: JSONObject.NULL)
                put("extracted_text", doc.extractedText ?: JSONObject.NULL)
                put("confidence_score", doc.confidenceScore.toDouble())
                put("processing_status", doc.processingStatus)
                put("is_derived", doc.isDerived)
                put("derived_source_id", doc.derivedSourceId ?: JSONObject.NULL)
                put("content_hash", doc.contentHash ?: JSONObject.NULL)
                put("folder_id", doc.folderId ?: JSONObject.NULL)
                put("archive_entry_path", doc.archiveEntryPath ?: JSONObject.NULL)
                put("storage_type", doc.storageType ?: JSONObject.NULL)
                put("original_uri_string", doc.originalUriString ?: JSONObject.NULL)
            }
            docsArray.put(obj)
        }
        root.put("documents", docsArray)

        return root.toString(2)
    }

    fun fromJson(jsonStr: String): BackupManifest {
        val root = JSONObject(jsonStr)
        val formatVersion = root.optInt("format_version", 1)
        val appVersion = root.optString("app_version", "1.0.0")
        val appIdentifier = root.optString("app_identifier", "com.xpeartz.zenvora")
        val createdAt = root.optLong("created_at", System.currentTimeMillis())
        val totalDocs = root.optInt("total_documents", 0)
        val totalFolders = root.optInt("total_folders", 0)
        val totalCategories = root.optInt("total_categories", 0)
        val totalSizeBytes = root.optLong("total_size_bytes", 0L)

        val folders = mutableListOf<BackupFolderItem>()
        val foldersArray = root.optJSONArray("folders")
        if (foldersArray != null) {
            for (i in 0 until foldersArray.length()) {
                val obj = foldersArray.getJSONObject(i)
                folders.add(
                    BackupFolderItem(
                        id = obj.getString("id"),
                        name = obj.getString("name"),
                        colorHex = obj.getString("color_hex"),
                        createdAt = obj.optLong("created_at", 0L),
                        updatedAt = obj.optLong("updated_at", 0L),
                        parentFolderId = obj.optString("parent_folder_id").ifBlank { null },
                        coverUri = obj.optString("cover_uri").ifBlank { null },
                        coverArchiveEntryPath = if (obj.isNull("cover_archive_entry_path")) null else obj.optString("cover_archive_entry_path").ifBlank { null }
                    )
                )
            }
        }

        val categories = mutableListOf<BackupCategoryItem>()
        val categoriesArray = root.optJSONArray("categories")
        if (categoriesArray != null) {
            for (i in 0 until categoriesArray.length()) {
                val obj = categoriesArray.getJSONObject(i)
                categories.add(
                    BackupCategoryItem(
                        id = obj.getString("id"),
                        name = obj.getString("name"),
                        iconResName = obj.optString("icon_res_name", "ic_description"),
                        sortOrder = obj.optInt("sort_order", i)
                    )
                )
            }
        }

        val documents = mutableListOf<BackupDocumentItem>()
        val docsArray = root.optJSONArray("documents")
        if (docsArray != null) {
            for (i in 0 until docsArray.length()) {
                val obj = docsArray.getJSONObject(i)
                documents.add(
                    BackupDocumentItem(
                        id = obj.getString("id"),
                        displayName = obj.getString("display_name"),
                        originalName = obj.optString("original_name", obj.getString("display_name")),
                        mimeType = obj.optString("mime_type", "application/octet-stream"),
                        sizeBytes = obj.optLong("size_bytes", 0L),
                        categoryId = obj.optString("category_id", "other"),
                        isFavorite = obj.optBoolean("is_favorite", false),
                        createdAt = obj.optLong("created_at", 0L),
                        modifiedAt = obj.optLong("modified_at", 0L),
                        lastOpenedAt = if (obj.isNull("last_opened_at")) null else obj.optLong("last_opened_at"),
                        extractedText = if (obj.isNull("extracted_text")) null else obj.optString("extracted_text"),
                        confidenceScore = obj.optDouble("confidence_score", 1.0).toFloat(),
                        processingStatus = obj.optString("processing_status", "COMPLETED"),
                        isDerived = obj.optBoolean("is_derived", false),
                        derivedSourceId = if (obj.isNull("derived_source_id")) null else obj.optString("derived_source_id"),
                        contentHash = if (obj.isNull("content_hash")) null else obj.optString("content_hash"),
                        folderId = if (obj.isNull("folder_id")) null else obj.optString("folder_id"),
                        archiveEntryPath = if (obj.isNull("archive_entry_path")) null else obj.optString("archive_entry_path"),
                        storageType = if (obj.isNull("storage_type")) null else obj.optString("storage_type"),
                        originalUriString = if (obj.isNull("original_uri_string")) null else obj.optString("original_uri_string")
                    )
                )
            }
        }

        return BackupManifest(
            formatVersion = formatVersion,
            appVersion = appVersion,
            appIdentifier = appIdentifier,
            createdAt = createdAt,
            totalDocuments = totalDocs,
            totalFolders = totalFolders,
            totalCategories = totalCategories,
            totalSizeBytes = totalSizeBytes,
            documents = documents,
            folders = folders,
            categories = categories
        )
    }
}
