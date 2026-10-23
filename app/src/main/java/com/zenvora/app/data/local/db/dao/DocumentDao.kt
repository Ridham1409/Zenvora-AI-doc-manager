package com.zenvora.app.data.local.db.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.zenvora.app.data.local.db.entity.DocumentEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DocumentDao {
    @Query("SELECT * FROM documents ORDER BY created_at DESC")
    fun getAllDocuments(): Flow<List<DocumentEntity>>

    @Query("SELECT * FROM documents ORDER BY created_at DESC")
    suspend fun getAllDocumentsSync(): List<DocumentEntity>

    @Query("SELECT * FROM documents WHERE is_favorite = 1 ORDER BY created_at DESC")
    fun getFavoriteDocuments(): Flow<List<DocumentEntity>>

    @Query("SELECT * FROM documents WHERE category_id = :categoryId ORDER BY created_at DESC")
    fun getDocumentsByCategory(categoryId: String): Flow<List<DocumentEntity>>

    @Query("SELECT * FROM documents WHERE id = :id LIMIT 1")
    suspend fun getDocumentById(id: String): DocumentEntity?

    @Query("SELECT * FROM documents WHERE id = :id LIMIT 1")
    fun observeDocumentById(id: String): Flow<DocumentEntity?>

    @Query("SELECT * FROM documents WHERE uri_string = :uriString LIMIT 1")
    suspend fun getDocumentByUri(uriString: String): DocumentEntity?

    @Query("SELECT * FROM documents WHERE content_hash = :contentHash LIMIT 1")
    suspend fun getDocumentByContentHash(contentHash: String): DocumentEntity?

    @Query("SELECT COUNT(*) FROM documents WHERE uri_string = :uriString")
    suspend fun countDocumentsByUri(uriString: String): Int

    @Query("SELECT * FROM documents WHERE id IN (:ids)")
    suspend fun getDocumentsByIds(ids: List<String>): List<DocumentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDocument(document: DocumentEntity)

    @Update
    suspend fun updateDocument(document: DocumentEntity)

    @Query("UPDATE documents SET is_favorite = :isFavorite WHERE id = :id")
    suspend fun setFavorite(id: String, isFavorite: Boolean)

    @Query("UPDATE documents SET folder_id = :folderId, modified_at = :timestamp WHERE id = :id")
    suspend fun updateFolder(id: String, folderId: String?, timestamp: Long = System.currentTimeMillis())

    @Query("UPDATE documents SET category_id = :categoryId, confidence_score = 1.0 WHERE id = :id")
    suspend fun updateCategory(id: String, categoryId: String)

    @Query("UPDATE documents SET display_name = :newTitle, modified_at = :timestamp WHERE id = :id")
    suspend fun updateTitle(id: String, newTitle: String, timestamp: Long)

    @Query("UPDATE documents SET extracted_text = :extractedText, modified_at = :timestamp WHERE id = :id")
    suspend fun updateExtractedText(id: String, extractedText: String?, timestamp: Long = System.currentTimeMillis())

    @Delete
    suspend fun deleteDocument(document: DocumentEntity)

    @Query("DELETE FROM documents WHERE id = :id")
    suspend fun deleteDocumentById(id: String)

    @Query("DELETE FROM documents WHERE id IN (:ids)")
    suspend fun deleteDocumentsByIds(ids: List<String>)

    @Query("UPDATE documents SET local_copy_path = :localCopyPath, storage_type = :storageType, original_uri_string = :originalUriString, uri_string = :uriString, modified_at = :timestamp WHERE id = :id")
    suspend fun updateStorageInfo(
        id: String,
        localCopyPath: String?,
        storageType: String,
        originalUriString: String?,
        uriString: String,
        timestamp: Long = System.currentTimeMillis()
    )

    @Query("SELECT COUNT(*) FROM documents WHERE original_uri_string = :uriString OR uri_string = :uriString")
    suspend fun countDocumentsByOriginalUri(uriString: String): Int

    @Query("SELECT * FROM documents WHERE local_copy_path IS NULL")
    suspend fun getDocumentsWithoutLocalCopy(): List<DocumentEntity>
}
