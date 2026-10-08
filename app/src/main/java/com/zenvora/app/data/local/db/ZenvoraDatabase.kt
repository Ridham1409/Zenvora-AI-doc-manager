package com.zenvora.app.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase
import com.zenvora.app.data.local.db.dao.CategoryDao
import com.zenvora.app.data.local.db.dao.DocumentDao
import com.zenvora.app.data.local.db.dao.SearchDao
import com.zenvora.app.data.local.db.entity.CategoryEntity
import com.zenvora.app.data.local.db.entity.DocumentEntity
import com.zenvora.app.data.local.db.entity.DocumentFtsEntity

@Database(
    entities = [
        CategoryEntity::class,
        DocumentEntity::class,
        DocumentFtsEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class ZenvoraDatabase : RoomDatabase() {

    abstract fun documentDao(): DocumentDao
    abstract fun categoryDao(): CategoryDao
    abstract fun searchDao(): SearchDao

    companion object {
        const val DATABASE_NAME = "zenvora.db"

        val PRESEEDED_CATEGORIES = listOf(
            CategoryEntity("identity", "Identity", "ic_badge", 1),
            CategoryEntity("education", "Education", "ic_school", 2),
            CategoryEntity("finance", "Finance", "ic_account_balance", 3),
            CategoryEntity("business", "Business", "ic_business_center", 4),
            CategoryEntity("government", "Government", "ic_account_balance", 5),
            CategoryEntity("certificate", "Certificates", "ic_workspace_premium", 6),
            CategoryEntity("receipt", "Receipts", "ic_receipt_long", 7),
            CategoryEntity("medical", "Medical", "ic_medical_services", 8),
            CategoryEntity("other", "Other", "ic_description", 9)
        )
    }
}
