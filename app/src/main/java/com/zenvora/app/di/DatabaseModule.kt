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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Provider
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideZenvoraDatabase(
        @ApplicationContext context: Context,
        databaseProvider: Provider<ZenvoraDatabase>
    ): ZenvoraDatabase {
        return Room.databaseBuilder(
            context,
            ZenvoraDatabase::class.java,
            ZenvoraDatabase.DATABASE_NAME
        )
        .addCallback(object : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                CoroutineScope(Dispatchers.IO).launch {
                    databaseProvider.get().categoryDao().insertCategories(
                        ZenvoraDatabase.PRESEEDED_CATEGORIES
                    )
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
}
