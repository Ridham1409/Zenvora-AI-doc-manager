package com.zenvora.app.data.local.storage

import android.content.Context
import com.zenvora.app.data.local.db.dao.DocumentDao
import com.zenvora.app.data.local.db.entity.DocumentEntity
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

data class RecycledDocument(
    val id: String,
    val uriString: String,
    val displayName: String,
    val originalName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val categoryId: String,
    val folderId: String?,
    val localCopyPath: String?,
    val deletedAt: Long = System.currentTimeMillis()
)

@Singleton
class RecycleBinManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val documentDao: DocumentDao
) {
    private val scope = CoroutineScope(Dispatchers.IO)
    private val trashFile = File(context.filesDir, "recycle_bin.json")

    private val _recycledItems = MutableStateFlow<List<RecycledDocument>>(emptyList())
    val recycledItems: StateFlow<List<RecycledDocument>> = _recycledItems.asStateFlow()

    init {
        loadFromDisk()
    }

    private fun loadFromDisk() {
        try {
            if (!trashFile.exists()) return
            val jsonStr = trashFile.readText()
            if (jsonStr.isBlank()) return
            val arr = JSONArray(jsonStr)
            val list = mutableListOf<RecycledDocument>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                list.add(
                    RecycledDocument(
                        id = obj.getString("id"),
                        uriString = obj.getString("uriString"),
                        displayName = obj.getString("displayName"),
                        originalName = obj.optString("originalName", obj.getString("displayName")),
                        mimeType = obj.optString("mimeType", "application/octet-stream"),
                        sizeBytes = obj.optLong("sizeBytes", 0L),
                        categoryId = obj.optString("categoryId", "other"),
                        folderId = obj.optString("folderId").takeIf { it.isNotBlank() },
                        localCopyPath = obj.optString("localCopyPath").takeIf { it.isNotBlank() },
                        deletedAt = obj.optLong("deletedAt", System.currentTimeMillis())
                    )
                )
            }
            _recycledItems.value = list
        } catch (_: Exception) {
            // Fail safe
        }
    }

    private fun saveToDisk() {
        try {
            val arr = JSONArray()
            _recycledItems.value.forEach { doc ->
                val obj = JSONObject().apply {
                    put("id", doc.id)
                    put("uriString", doc.uriString)
                    put("displayName", doc.displayName)
                    put("originalName", doc.originalName)
                    put("mimeType", doc.mimeType)
                    put("sizeBytes", doc.sizeBytes)
                    put("categoryId", doc.categoryId)
                    put("folderId", doc.folderId ?: "")
                    put("localCopyPath", doc.localCopyPath ?: "")
                    put("deletedAt", doc.deletedAt)
                }
                arr.put(obj)
            }
            trashFile.writeText(arr.toString())
        } catch (_: Exception) {
            // Fail safe
        }
    }

    fun moveToRecycleBin(document: DocumentEntity, onComplete: () -> Unit = {}) {
        scope.launch(Dispatchers.IO) {
            try {
                // Remove from active database so it vanishes from library
                documentDao.deleteDocumentById(document.id)

                val recycled = RecycledDocument(
                    id = document.id,
                    uriString = document.uriString,
                    displayName = document.displayName,
                    originalName = document.originalName,
                    mimeType = document.mimeType,
                    sizeBytes = document.sizeBytes,
                    categoryId = document.categoryId,
                    folderId = document.folderId,
                    localCopyPath = document.localCopyPath,
                    deletedAt = System.currentTimeMillis()
                )

                _recycledItems.value = listOf(recycled) + _recycledItems.value.filter { it.id != document.id }
                saveToDisk()
            } catch (_: Exception) {
            }
            withContext(Dispatchers.Main) {
                onComplete()
            }
        }
    }

    fun restoreDocument(id: String, onRestored: (DocumentEntity) -> Unit = {}) {
        scope.launch(Dispatchers.IO) {
            val item = _recycledItems.value.firstOrNull { it.id == id } ?: return@launch
            try {
                val entity = DocumentEntity(
                    id = item.id,
                    uriString = item.uriString,
                    displayName = item.displayName,
                    originalName = item.originalName,
                    mimeType = item.mimeType,
                    sizeBytes = item.sizeBytes,
                    categoryId = item.categoryId,
                    folderId = item.folderId,
                    localCopyPath = item.localCopyPath,
                    createdAt = System.currentTimeMillis(),
                    modifiedAt = System.currentTimeMillis(),
                    storageType = if (item.localCopyPath != null) "INTERNAL" else "SAF"
                )
                documentDao.insertDocument(entity)

                _recycledItems.value = _recycledItems.value.filterNot { it.id == id }
                saveToDisk()

                withContext(Dispatchers.Main) {
                    onRestored(entity)
                }
            } catch (_: Exception) {
            }
        }
    }

    fun deletePermanently(id: String, onComplete: () -> Unit = {}) {
        scope.launch(Dispatchers.IO) {
            val item = _recycledItems.value.firstOrNull { it.id == id }
            if (item?.localCopyPath != null) {
                try {
                    File(item.localCopyPath).delete()
                } catch (_: Exception) {}
            }
            _recycledItems.value = _recycledItems.value.filterNot { it.id == id }
            saveToDisk()
            withContext(Dispatchers.Main) {
                onComplete()
            }
        }
    }

    fun emptyRecycleBin(onComplete: () -> Unit = {}) {
        scope.launch(Dispatchers.IO) {
            _recycledItems.value.forEach { item ->
                if (item.localCopyPath != null) {
                    try {
                        File(item.localCopyPath).delete()
                    } catch (_: Exception) {}
                }
            }
            _recycledItems.value = emptyList()
            saveToDisk()
            withContext(Dispatchers.Main) {
                onComplete()
            }
        }
    }
}
