package com.zenvora.app.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.zenvora.app.data.local.db.entity.FolderEntity
import kotlinx.coroutines.flow.Flow

data class FolderWithCount(
    val id: String,
    val name: String,
    val colorHex: String,
    val createdAt: Long,
    val updatedAt: Long,
    val documentCount: Int,
    val parentFolderId: String? = null,
    val coverUri: String? = null,
    val subfolderCount: Int = 0
)

@Dao
interface FolderDao {
    @Query("""
        SELECT f.id, f.name, f.color_hex as colorHex, f.created_at as createdAt, f.updated_at as updatedAt,
               f.parent_folder_id as parentFolderId, f.cover_uri as coverUri,
               COUNT(d.id) as documentCount,
               (SELECT COUNT(*) FROM folders sub WHERE sub.parent_folder_id = f.id) as subfolderCount
        FROM folders f
        LEFT JOIN documents d ON d.folder_id = f.id
        GROUP BY f.id
        ORDER BY f.name ASC
    """)
    fun getFoldersWithCount(): Flow<List<FolderWithCount>>

    @Query("""
        SELECT f.id, f.name, f.color_hex as colorHex, f.created_at as createdAt, f.updated_at as updatedAt,
               f.parent_folder_id as parentFolderId, f.cover_uri as coverUri,
               COUNT(d.id) as documentCount,
               (SELECT COUNT(*) FROM folders sub WHERE sub.parent_folder_id = f.id) as subfolderCount
        FROM folders f
        LEFT JOIN documents d ON d.folder_id = f.id
        WHERE f.parent_folder_id IS NULL
        GROUP BY f.id
        ORDER BY f.name ASC
    """)
    fun getRootFoldersWithCount(): Flow<List<FolderWithCount>>

    @Query("""
        SELECT f.id, f.name, f.color_hex as colorHex, f.created_at as createdAt, f.updated_at as updatedAt,
               f.parent_folder_id as parentFolderId, f.cover_uri as coverUri,
               COUNT(d.id) as documentCount,
               (SELECT COUNT(*) FROM folders sub WHERE sub.parent_folder_id = f.id) as subfolderCount
        FROM folders f
        LEFT JOIN documents d ON d.folder_id = f.id
        WHERE f.parent_folder_id = :parentId
        GROUP BY f.id
        ORDER BY f.name ASC
    """)
    fun getSubfoldersWithCount(parentId: String): Flow<List<FolderWithCount>>

    @Query("SELECT * FROM folders ORDER BY name ASC")
    fun getAllFolders(): Flow<List<FolderEntity>>

    @Query("SELECT * FROM folders ORDER BY name ASC")
    suspend fun getAllFoldersSync(): List<FolderEntity>

    @Query("SELECT * FROM folders WHERE parent_folder_id = :parentId ORDER BY name ASC")
    fun getSubfolders(parentId: String): Flow<List<FolderEntity>>

    @Query("SELECT * FROM folders WHERE parent_folder_id = :parentId ORDER BY name ASC")
    suspend fun getSubfoldersSync(parentId: String): List<FolderEntity>

    @Query("SELECT * FROM folders WHERE parent_folder_id IS NULL ORDER BY name ASC")
    fun getRootFolders(): Flow<List<FolderEntity>>

    @Query("SELECT * FROM folders WHERE id = :id LIMIT 1")
    suspend fun getFolderById(id: String): FolderEntity?

    @Query("SELECT * FROM folders WHERE LOWER(name) = LOWER(:name) LIMIT 1")
    suspend fun getFolderByName(name: String): FolderEntity?

    @Query("SELECT * FROM folders WHERE LOWER(name) = LOWER(:name) AND (parent_folder_id = :parentId OR (parent_folder_id IS NULL AND :parentId IS NULL)) LIMIT 1")
    suspend fun getFolderByNameAndParent(name: String, parentId: String?): FolderEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertFolder(folder: FolderEntity)

    @Update
    suspend fun updateFolder(folder: FolderEntity)

    @Query("UPDATE folders SET name = :newName, updated_at = :timestamp WHERE id = :id")
    suspend fun renameFolder(id: String, newName: String, timestamp: Long = System.currentTimeMillis())

    @Query("UPDATE folders SET cover_uri = :coverUri, updated_at = :timestamp WHERE id = :id")
    suspend fun updateFolderCover(id: String, coverUri: String?, timestamp: Long = System.currentTimeMillis())

    @Query("UPDATE folders SET parent_folder_id = :parentFolderId, updated_at = :timestamp WHERE id = :id")
    suspend fun updateParentFolder(id: String, parentFolderId: String?, timestamp: Long = System.currentTimeMillis())

    @Query("UPDATE folders SET parent_folder_id = :newParentId, updated_at = :timestamp WHERE parent_folder_id = :oldParentId")
    suspend fun reparentSubfolders(oldParentId: String, newParentId: String?, timestamp: Long = System.currentTimeMillis())

    @Query("UPDATE documents SET folder_id = :newFolderId WHERE folder_id = :oldFolderId")
    suspend fun reassignDocumentsFolder(oldFolderId: String, newFolderId: String?)

    @Query("UPDATE documents SET folder_id = NULL WHERE folder_id = :folderId")
    suspend fun unassignDocumentsFromFolder(folderId: String)

    @Query("DELETE FROM folders WHERE id = :id")
    suspend fun deleteFolderById(id: String)

    @Query("UPDATE documents SET folder_id = :folderId WHERE id = :documentId")
    suspend fun moveDocumentToFolder(documentId: String, folderId: String?)

    @Query("UPDATE documents SET folder_id = :folderId WHERE id IN (:documentIds)")
    suspend fun moveDocumentsToFolder(documentIds: List<String>, folderId: String?)
}
