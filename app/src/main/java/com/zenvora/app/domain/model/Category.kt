package com.zenvora.app.domain.model

data class Category(
    val id: String,
    val name: String,
    val iconRes: String,
    val sortOrder: Int,
    val isDefault: Boolean = true
)
