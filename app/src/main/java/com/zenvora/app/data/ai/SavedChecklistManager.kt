package com.zenvora.app.data.ai

import android.content.Context
import com.zenvora.app.core.ai.ChecklistProposal
import com.zenvora.app.data.local.db.entity.DocumentEntity
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

data class SavedChecklistItem(
    val name: String,
    val description: String,
    val requirementType: String, // MANDATORY or OPTIONAL
    val isPresent: Boolean,
    val documentId: String? = null,
    val documentName: String? = null
)

data class SavedChecklist(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val purpose: String,
    val items: List<SavedChecklistItem>,
    val createdAt: Long = System.currentTimeMillis(),
    val isDismissedFromHome: Boolean = false
)

@Singleton
class SavedChecklistManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val scope = CoroutineScope(Dispatchers.IO)
    private val file = File(context.filesDir, "saved_checklists.json")

    private val _savedChecklists = MutableStateFlow<List<SavedChecklist>>(emptyList())
    val savedChecklists: StateFlow<List<SavedChecklist>> = _savedChecklists.asStateFlow()

    init {
        loadFromDisk()
    }

    private fun loadFromDisk() {
        try {
            if (!file.exists()) return
            val jsonStr = file.readText()
            if (jsonStr.isBlank()) return
            val jsonArray = JSONArray(jsonStr)
            val list = mutableListOf<SavedChecklist>()
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                val id = obj.optString("id", UUID.randomUUID().toString())
                val title = obj.optString("title", "Checklist")
                val purpose = obj.optString("purpose", "")
                val createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                val itemsArr = obj.optJSONArray("items") ?: JSONArray()
                val items = mutableListOf<SavedChecklistItem>()
                for (j in 0 until itemsArr.length()) {
                    val itObj = itemsArr.getJSONObject(j)
                    items.add(
                        SavedChecklistItem(
                            name = itObj.optString("name"),
                            description = itObj.optString("description"),
                            requirementType = itObj.optString("requirementType", "MANDATORY"),
                            isPresent = itObj.optBoolean("isPresent", false),
                            documentId = itObj.optString("documentId").takeIf { it.isNotBlank() },
                            documentName = itObj.optString("documentName").takeIf { it.isNotBlank() }
                        )
                    )
                }
                val isDismissed = obj.optBoolean("isDismissedFromHome", false)
                list.add(SavedChecklist(id, title, purpose, items, createdAt, isDismissed))
            }
            _savedChecklists.value = list
        } catch (_: Exception) {
            // Fail safe
        }
    }

    private fun saveToDisk() {
        scope.launch {
            try {
                val jsonArr = JSONArray()
                _savedChecklists.value.forEach { chk ->
                    val obj = JSONObject().apply {
                        put("id", chk.id)
                        put("title", chk.title)
                        put("purpose", chk.purpose)
                        put("createdAt", chk.createdAt)
                        put("isDismissedFromHome", chk.isDismissedFromHome)
                        val itemsArr = JSONArray()
                        chk.items.forEach { itm ->
                            itemsArr.put(JSONObject().apply {
                                put("name", itm.name)
                                put("description", itm.description)
                                put("requirementType", itm.requirementType)
                                put("isPresent", itm.isPresent)
                                put("documentId", itm.documentId ?: "")
                                put("documentName", itm.documentName ?: "")
                            })
                        }
                        put("items", itemsArr)
                    }
                    jsonArr.put(obj)
                }
                file.writeText(jsonArr.toString())
            } catch (_: Exception) {
                // Fail safe
            }
        }
    }

    fun saveChecklistFromProposal(proposal: ChecklistProposal): SavedChecklist {
        val items = proposal.items.map { item ->
            SavedChecklistItem(
                name = item.name,
                description = item.description,
                requirementType = item.requirementType.name,
                isPresent = item.isPresentInLibrary,
                documentId = item.matchedDocument?.id,
                documentName = item.matchedDocument?.displayName
            )
        }
        val newChecklist = SavedChecklist(
            title = proposal.title.ifBlank { proposal.purpose },
            purpose = proposal.purpose,
            items = items
        )
        _savedChecklists.value = listOf(newChecklist) + _savedChecklists.value.filter { it.title != newChecklist.title }
        saveToDisk()
        return newChecklist
    }

    fun deleteChecklist(id: String) {
        _savedChecklists.value = _savedChecklists.value.filterNot { it.id == id }
        saveToDisk()
    }

    fun dismissFromHome(id: String) {
        val current = _savedChecklists.value.toMutableList()
        val cIdx = current.indexOfFirst { it.id == id }
        if (cIdx >= 0) {
            current[cIdx] = current[cIdx].copy(isDismissedFromHome = true)
            _savedChecklists.value = current
            saveToDisk()
        }
    }

    fun restoreToHome(id: String) {
        val current = _savedChecklists.value.toMutableList()
        val cIdx = current.indexOfFirst { it.id == id }
        if (cIdx >= 0) {
            current[cIdx] = current[cIdx].copy(isDismissedFromHome = false)
            _savedChecklists.value = current
            saveToDisk()
        }
    }

    fun toggleItem(checklistId: String, itemIndex: Int) {
        val current = _savedChecklists.value.toMutableList()
        val cIdx = current.indexOfFirst { it.id == checklistId }
        if (cIdx >= 0) {
            val chk = current[cIdx]
            val items = chk.items.toMutableList()
            if (itemIndex in items.indices) {
                val old = items[itemIndex]
                items[itemIndex] = old.copy(isPresent = !old.isPresent)
                current[cIdx] = chk.copy(items = items)
                _savedChecklists.value = current
                saveToDisk()
            }
        }
    }

    fun updateItemStatus(
        checklistId: String,
        itemIndex: Int,
        isPresent: Boolean,
        documentId: String? = null,
        documentName: String? = null
    ) {
        val current = _savedChecklists.value.toMutableList()
        val cIdx = current.indexOfFirst { it.id == checklistId }
        if (cIdx >= 0) {
            val chk = current[cIdx]
            val items = chk.items.toMutableList()
            if (itemIndex in items.indices) {
                val old = items[itemIndex]
                items[itemIndex] = old.copy(
                    isPresent = isPresent,
                    documentId = documentId ?: old.documentId,
                    documentName = documentName ?: old.documentName
                )
                current[cIdx] = chk.copy(items = items)
                _savedChecklists.value = current
                saveToDisk()
            }
        }
    }

    fun autoAttachNewDocument(doc: DocumentEntity) {
        val normName = doc.displayName.lowercase()
        val current = _savedChecklists.value.toMutableList()
        var changed = false
        for (i in current.indices) {
            val chk = current[i]
            val items = chk.items.toMutableList()
            for (j in items.indices) {
                val itm = items[j]
                if (!itm.isPresent) {
                    val key = itm.name.lowercase()
                    val matches = when {
                        key.contains("aadhaar") && (normName.contains("aadhaar") || normName.contains("aadhar")) -> true
                        key.contains("pan") && normName.contains("pan") -> true
                        key.contains("licence") && (normName.contains("license") || normName.contains("licence") || normName.contains("dl")) -> true
                        key.contains("passport") && normName.contains("passport") -> true
                        key.contains("voter") && (normName.contains("voter") || normName.contains("election") || normName.contains("chutni")) -> true
                        key.contains("marksheet") && (normName.contains("marksheet") || normName.contains("certificate")) -> true
                        key.contains("electricity") && (normName.contains("electricity") || normName.contains("light bill")) -> true
                        else -> false
                    }
                    if (matches) {
                        items[j] = itm.copy(isPresent = true, documentId = doc.id, documentName = doc.displayName)
                        changed = true
                    }
                }
            }
            if (changed) {
                current[i] = chk.copy(items = items)
            }
        }
        if (changed) {
            _savedChecklists.value = current
            saveToDisk()
        }
    }
}
