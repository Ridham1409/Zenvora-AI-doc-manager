package com.zenvora.app.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.zenvora.app.data.local.db.dao.CategoryDao
import com.zenvora.app.data.local.db.dao.DocumentDao
import com.zenvora.app.data.local.db.dao.FolderDao
import com.zenvora.app.data.local.db.dao.SearchDao
import com.zenvora.app.data.local.db.entity.CategoryEntity
import com.zenvora.app.data.local.db.entity.DocumentEntity
import com.zenvora.app.data.local.db.entity.DocumentFtsEntity
import com.zenvora.app.data.local.db.entity.FolderEntity

@Database(
    entities = [
        CategoryEntity::class,
        DocumentEntity::class,
        DocumentFtsEntity::class,
        FolderEntity::class
    ],
    version = 5,
    exportSchema = false
)
abstract class ZenvoraDatabase : RoomDatabase() {

    abstract fun documentDao(): DocumentDao
    abstract fun categoryDao(): CategoryDao
    abstract fun searchDao(): SearchDao
    abstract fun folderDao(): FolderDao

    companion object {
        const val DATABASE_NAME = "zenvora.db"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE documents ADD COLUMN content_hash TEXT")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_documents_content_hash ON documents(content_hash)")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS folders (
                        id TEXT NOT NULL PRIMARY KEY,
                        name TEXT NOT NULL,
                        color_hex TEXT NOT NULL,
                        created_at INTEGER NOT NULL,
                        updated_at INTEGER NOT NULL
                    )
                """)
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_folders_name ON folders(name)")
                db.execSQL("ALTER TABLE documents ADD COLUMN folder_id TEXT")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_documents_folder_id ON documents(folder_id)")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE folders ADD COLUMN parent_folder_id TEXT")
                db.execSQL("ALTER TABLE folders ADD COLUMN cover_uri TEXT")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_folders_parent_folder_id ON folders(parent_folder_id)")
                db.execSQL("DROP INDEX IF EXISTS index_folders_name")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_folders_name ON folders(name)")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE documents ADD COLUMN local_copy_path TEXT")
                db.execSQL("ALTER TABLE documents ADD COLUMN storage_type TEXT NOT NULL DEFAULT 'SAF'")
                db.execSQL("ALTER TABLE documents ADD COLUMN original_uri_string TEXT")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_documents_storage_type ON documents(storage_type)")
            }
        }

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
