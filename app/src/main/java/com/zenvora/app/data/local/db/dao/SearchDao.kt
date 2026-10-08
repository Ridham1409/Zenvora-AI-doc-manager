package com.zenvora.app.data.local.db.dao

import androidx.room.Dao
import androidx.room.Query
import com.zenvora.app.data.local.db.entity.DocumentEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SearchDao {
    @Query("""
        SELECT documents.* FROM documents 
        JOIN documents_fts ON documents.id = documents_fts.docid
        WHERE documents_fts MATCH :query
        ORDER BY documents.created_at DESC
    """)
    fun searchDocuments(query: String): Flow<List<DocumentEntity>>
}
