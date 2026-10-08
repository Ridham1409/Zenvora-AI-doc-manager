package com.zenvora.app.domain.model

data class Document(
    val id: String,
    val title: String,
    val originalFilename: String,
    val fileUri: String,
    val filePath: String? = null,
    val mimeType: String,
    val fileSize: Long,
    val pageCount: Int = 1,
    val categoryId: String? = null,
    val ocrText: String? = null,
    val ocrConfidence: Float = 0f,
    val isFavorite: Boolean = false,
    val isDerived: Boolean = false,
    val isMissing: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
