package com.zenvora.app.data.local.storage

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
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
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

data class VaultDocument(
    val id: String,
    val uriString: String,
    val displayName: String,
    val originalName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val categoryId: String,
    val folderId: String?,
    val localCopyPath: String?,
    val hiddenAt: Long = System.currentTimeMillis(),
    val extractedText: String? = null
)

@Singleton
class HiddenVaultManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val documentDao: DocumentDao
) {
    private val scope = CoroutineScope(Dispatchers.IO)
    private val vaultFile = File(context.filesDir, "hidden_vault.json")

    private val _vaultItems = MutableStateFlow<List<VaultDocument>>(emptyList())
    val vaultItems: StateFlow<List<VaultDocument>> = _vaultItems.asStateFlow()

    init {
        loadFromDisk()
    }

    private fun loadFromDisk() {
        try {
            if (!vaultFile.exists()) return
            val rawDiskText = vaultFile.readText()
            if (rawDiskText.isBlank()) return
            val jsonStr = com.zenvora.app.core.security.VaultCryptoHelper.decryptOrLegacyPlaintext(rawDiskText)
            if (jsonStr.isBlank()) return
            val arr = JSONArray(jsonStr)
            val list = mutableListOf<VaultDocument>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                list.add(
                    VaultDocument(
                        id = obj.getString("id"),
                        uriString = obj.getString("uriString"),
                        displayName = obj.getString("displayName"),
                        originalName = obj.optString("originalName", obj.getString("displayName")),
                        mimeType = obj.getString("mimeType"),
                        sizeBytes = obj.getLong("sizeBytes"),
                        categoryId = obj.optString("categoryId", "other"),
                        folderId = if (obj.has("folderId") && !obj.isNull("folderId")) obj.getString("folderId") else null,
                        localCopyPath = if (obj.has("localCopyPath") && !obj.isNull("localCopyPath")) obj.getString("localCopyPath") else null,
                        hiddenAt = obj.optLong("hiddenAt", System.currentTimeMillis()),
                        extractedText = if (obj.has("extractedText") && !obj.isNull("extractedText")) obj.getString("extractedText") else null
                    )
                )
            }
            _vaultItems.value = list
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun persistToDisk() {
        try {
            val arr = JSONArray()
            _vaultItems.value.forEach { doc ->
                val obj = JSONObject().apply {
                    put("id", doc.id)
                    put("uriString", doc.uriString)
                    put("displayName", doc.displayName)
                    put("originalName", doc.originalName)
                    put("mimeType", doc.mimeType)
                    put("sizeBytes", doc.sizeBytes)
                    put("categoryId", doc.categoryId)
                    put("folderId", doc.folderId)
                    put("localCopyPath", doc.localCopyPath)
                    put("hiddenAt", doc.hiddenAt)
                    put("extractedText", doc.extractedText)
                }
                arr.put(obj)
            }
            vaultFile.writeText(
                com.zenvora.app.core.security.VaultCryptoHelper.encrypt(arr.toString())
            )
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun hideDocument(doc: DocumentEntity, onComplete: (() -> Unit)? = null) {
        scope.launch {
            val vaultDoc = VaultDocument(
                id = doc.id,
                uriString = doc.uriString,
                displayName = doc.displayName,
                originalName = doc.originalName,
                mimeType = doc.mimeType,
                sizeBytes = doc.sizeBytes,
                categoryId = doc.categoryId,
                folderId = doc.folderId,
                localCopyPath = doc.localCopyPath,
                hiddenAt = System.currentTimeMillis(),
                extractedText = doc.extractedText
            )

            // Remove from Room database so it is 100% invisible from normal app views
            documentDao.deleteDocumentById(doc.id)

            val updated = _vaultItems.value.toMutableList().apply {
                removeAll { it.id == doc.id }
                add(0, vaultDoc)
            }
            _vaultItems.value = updated
            persistToDisk()

            withContext(Dispatchers.Main) {
                onComplete?.invoke()
            }
        }
    }

    fun unhideDocument(vaultDoc: VaultDocument, onComplete: (() -> Unit)? = null) {
        scope.launch {
            val entity = DocumentEntity(
                id = vaultDoc.id,
                uriString = vaultDoc.uriString,
                displayName = vaultDoc.displayName,
                originalName = vaultDoc.originalName,
                mimeType = vaultDoc.mimeType,
                sizeBytes = vaultDoc.sizeBytes,
                categoryId = vaultDoc.categoryId,
                folderId = vaultDoc.folderId,
                localCopyPath = vaultDoc.localCopyPath,
                createdAt = vaultDoc.hiddenAt,
                modifiedAt = System.currentTimeMillis(),
                extractedText = vaultDoc.extractedText,
                processingStatus = "COMPLETED"
            )

            documentDao.insertDocument(entity)

            val updated = _vaultItems.value.toMutableList().apply {
                removeAll { it.id == vaultDoc.id }
            }
            _vaultItems.value = updated
            persistToDisk()

            withContext(Dispatchers.Main) {
                onComplete?.invoke()
            }
        }
    }

    fun deleteFromVault(id: String) {
        scope.launch {
            val doc = _vaultItems.value.find { it.id == id }
            if (doc?.localCopyPath != null) {
                try {
                    File(doc.localCopyPath).delete()
                } catch (_: Exception) {}
            }
            val updated = _vaultItems.value.filter { it.id != id }
            _vaultItems.value = updated
            persistToDisk()
        }
    }

    fun importDirectlyToVault(
        uri: Uri,
        onComplete: ((VaultDocument?) -> Unit)? = null
    ) {
        scope.launch {
            try {
                val contentResolver = context.contentResolver
                var displayName = "Private_Document"
                var sizeBytes = 0L
                val mimeType = contentResolver.getType(uri) ?: "application/octet-stream"

                contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (cursor.moveToFirst()) {
                        if (nameIndex != -1) {
                            cursor.getString(nameIndex)?.let { displayName = it }
                        }
                        if (sizeIndex != -1) {
                            sizeBytes = cursor.getLong(sizeIndex)
                        }
                    }
                }

                // Copy file securely into internal private vault directory
                val vaultDir = File(context.filesDir, "vault_documents").apply { if (!exists()) mkdirs() }
                val id = UUID.randomUUID().toString()
                val extension = displayName.substringAfterLast('.', "")
                val fileName = if (extension.isNotEmpty()) "$id.$extension" else id
                val destFile = File(vaultDir, fileName)

                contentResolver.openInputStream(uri)?.use { input ->
                    destFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }

                if (sizeBytes == 0L && destFile.exists()) {
                    sizeBytes = destFile.length()
                }

                val vaultDoc = VaultDocument(
                    id = id,
                    uriString = Uri.fromFile(destFile).toString(),
                    displayName = displayName,
                    originalName = displayName,
                    mimeType = mimeType,
                    sizeBytes = sizeBytes,
                    categoryId = if (mimeType.contains("pdf", ignoreCase = true)) "pdf" else "image",
                    folderId = null,
                    localCopyPath = destFile.absolutePath,
                    hiddenAt = System.currentTimeMillis(),
                    extractedText = null
                )

                val updated = _vaultItems.value.toMutableList().apply {
                    add(0, vaultDoc)
                }
                _vaultItems.value = updated
                persistToDisk()

                withContext(Dispatchers.Main) {
                    onComplete?.invoke(vaultDoc)
                }
            } catch (e: Exception) {
                e.printStackTrace()
                withContext(Dispatchers.Main) {
                    onComplete?.invoke(null)
                }
            }
        }
    }
}
