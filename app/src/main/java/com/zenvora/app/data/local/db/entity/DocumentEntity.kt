package com.zenvora.app.data.local.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "documents",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["category_id"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index(value = ["category_id"]),
        Index(value = ["is_favorite"]),
        Index(value = ["created_at"]),
        Index(value = ["display_name"]),
        Index(value = ["processing_status"]),
        Index(value = ["content_hash"]),
        Index(value = ["folder_id"]),
        Index(value = ["storage_type"])
    ]
)
data class DocumentEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,

    @ColumnInfo(name = "uri_string")
    val uriString: String,

    @ColumnInfo(name = "display_name")
    val displayName: String,

    @ColumnInfo(name = "original_name")
    val originalName: String,

    @ColumnInfo(name = "mime_type")
    val mimeType: String,

    @ColumnInfo(name = "size_bytes")
    val sizeBytes: Long,

    @ColumnInfo(name = "category_id")
    val categoryId: String,

    @ColumnInfo(name = "is_favorite")
    val isFavorite: Boolean = false,

    @ColumnInfo(name = "created_at")
    val createdAt: Long,

    @ColumnInfo(name = "modified_at")
    val modifiedAt: Long,

    @ColumnInfo(name = "last_opened_at")
    val lastOpenedAt: Long? = null,

    @ColumnInfo(name = "extracted_text")
    val extractedText: String? = null,

    @ColumnInfo(name = "confidence_score")
    val confidenceScore: Float = 1.0f,

    @ColumnInfo(name = "processing_status")
    val processingStatus: String = "COMPLETED",

    @ColumnInfo(name = "is_derived")
    val isDerived: Boolean = false,

    @ColumnInfo(name = "derived_source_id")
    val derivedSourceId: String? = null,

    @ColumnInfo(name = "content_hash")
    val contentHash: String? = null,

    @ColumnInfo(name = "folder_id")
    val folderId: String? = null,

    @ColumnInfo(name = "local_copy_path")
    val localCopyPath: String? = null,

    @ColumnInfo(name = "storage_type", defaultValue = "'SAF'")
    val storageType: String = "SAF",

    @ColumnInfo(name = "original_uri_string")
    val originalUriString: String? = null
)

