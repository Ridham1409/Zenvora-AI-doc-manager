package com.zenvora.app.di

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.zenvora.app.data.local.db.ZenvoraDatabase
import com.zenvora.app.data.local.db.dao.CategoryDao
import com.zenvora.app.data.local.db.dao.DocumentDao
import com.zenvora.app.data.local.db.dao.SearchDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideZenvoraDatabase(
        @ApplicationContext context: Context
    ): ZenvoraDatabase {
        return Room.databaseBuilder(
            context,
            ZenvoraDatabase::class.java,
            ZenvoraDatabase.DATABASE_NAME
        )
        .addMigrations(
            ZenvoraDatabase.MIGRATION_1_2,
            ZenvoraDatabase.MIGRATION_2_3,
            ZenvoraDatabase.MIGRATION_3_4,
            ZenvoraDatabase.MIGRATION_4_5
        )
        .addCallback(object : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                db.beginTransaction()
                try {
                    for (category in ZenvoraDatabase.PRESEEDED_CATEGORIES) {
                        db.execSQL(
                            "INSERT OR IGNORE INTO categories (id, name, icon_res_name, sort_order) VALUES (?, ?, ?, ?)",
                            arrayOf(category.id, category.name, category.iconResName, category.sortOrder)
                        )
                    }
                    db.setTransactionSuccessful()
                } catch (e: Exception) {
                    e.printStackTrace()
                } finally {
                    db.endTransaction()
                }
            }
        })
        .fallbackToDestructiveMigration()
        .build()
    }

    @Provides
    fun provideDocumentDao(database: ZenvoraDatabase): DocumentDao {
        return database.documentDao()
    }

    @Provides
    fun provideCategoryDao(database: ZenvoraDatabase): CategoryDao {
        return database.categoryDao()
    }

    @Provides
    fun provideSearchDao(database: ZenvoraDatabase): SearchDao {
        return database.searchDao()
    }

    @Provides
    fun provideFolderDao(database: ZenvoraDatabase): com.zenvora.app.data.local.db.dao.FolderDao {
        return database.folderDao()
    }
}
