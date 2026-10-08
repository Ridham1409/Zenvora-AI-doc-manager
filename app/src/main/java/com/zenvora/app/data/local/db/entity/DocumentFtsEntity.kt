package com.zenvora.app.data.local.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Fts4

@Fts4(contentEntity = DocumentEntity::class)
@Entity(tableName = "documents_fts")
data class DocumentFtsEntity(
    @ColumnInfo(name = "display_name")
    val displayName: String,

    @ColumnInfo(name = "extracted_text")
    val extractedText: String?
)
