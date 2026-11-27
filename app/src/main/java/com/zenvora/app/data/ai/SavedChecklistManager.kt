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
    val documentName: String? = null,
    val documentLocation: String? = null
)

data class SavedChecklist(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val purpose: String,
    val items: List<SavedChecklistItem>,
    val createdAt: Long = System.currentTimeMillis(),
    val isDismissedFromHome: Boolean = true,
    val isPinnedToHome: Boolean = false,
    val isExpanded: Boolean = true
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
                            documentName = itObj.optString("documentName").takeIf { it.isNotBlank() },
                            documentLocation = itObj.optString("documentLocation").takeIf { it.isNotBlank() }
                        )
                    )
                }
                val isPinned = if (obj.has("isPinnedToHome")) {
                    obj.optBoolean("isPinnedToHome", false)
                } else {
                    false
                }
                val isExpanded = obj.optBoolean("isExpanded", true)
                list.add(
                    SavedChecklist(
                        id = id,
                        title = title,
                        purpose = purpose,
                        items = items,
                        createdAt = createdAt,
                        isDismissedFromHome = !isPinned,
                        isPinnedToHome = isPinned,
                        isExpanded = isExpanded
                    )
                )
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
                        put("isDismissedFromHome", !chk.isPinnedToHome)
                        put("isPinnedToHome", chk.isPinnedToHome)
                        put("isExpanded", chk.isExpanded)
                        val itemsArr = JSONArray()
                        chk.items.forEach { itm ->
                            itemsArr.put(JSONObject().apply {
                                put("name", itm.name)
                                put("description", itm.description)
                                put("requirementType", itm.requirementType)
                                put("isPresent", itm.isPresent)
                                put("documentId", itm.documentId ?: "")
                                put("documentName", itm.documentName ?: "")
                                put("documentLocation", itm.documentLocation ?: "")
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
            try {
                com.zenvora.app.core.telemetry.UserTelemetryManager.syncChecklistsMetadata(_savedChecklists.value)
            } catch (_: Exception) {}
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

    fun createChecklist(
        title: String,
        purpose: String,
        items: List<SavedChecklistItem>
    ): SavedChecklist {
        val cleanTitle = title.trim().ifBlank { purpose.trim().ifBlank { "Custom Checklist" } }
        val newChecklist = SavedChecklist(
            title = cleanTitle,
            purpose = purpose.trim().ifBlank { cleanTitle },
            items = items
        )
        _savedChecklists.value = listOf(newChecklist) + _savedChecklists.value
        saveToDisk()
        return newChecklist
    }

    fun applyAnalyzedItems(checklistId: String, analyzedItems: List<SavedChecklistItem>) {
        val current = _savedChecklists.value.toMutableList()
        val idx = current.indexOfFirst { it.id == checklistId }
        if (idx >= 0) {
            current[idx] = current[idx].copy(items = analyzedItems)
            _savedChecklists.value = current
            saveToDisk()
        }
    }

    fun deleteChecklist(id: String) {
        _savedChecklists.value = _savedChecklists.value.filterNot { it.id == id }
        com.zenvora.app.core.telemetry.UserTelemetryManager.deleteChecklistMetadata(id)
        saveToDisk()
    }

    fun dismissFromHome(id: String) {
        val current = _savedChecklists.value.toMutableList()
        val cIdx = current.indexOfFirst { it.id == id }
        if (cIdx >= 0) {
            current[cIdx] = current[cIdx].copy(isDismissedFromHome = true, isPinnedToHome = false)
            _savedChecklists.value = current
            saveToDisk()
        }
    }

    fun restoreToHome(id: String) {
        val current = _savedChecklists.value.toMutableList()
        val cIdx = current.indexOfFirst { it.id == id }
        if (cIdx >= 0) {
            current[cIdx] = current[cIdx].copy(isDismissedFromHome = false, isPinnedToHome = true)
            _savedChecklists.value = current
            saveToDisk()
        }
    }

    fun togglePinToHome(id: String) {
        val current = _savedChecklists.value.toMutableList()
        val cIdx = current.indexOfFirst { it.id == id }
        if (cIdx >= 0) {
            val nextPin = !current[cIdx].isPinnedToHome
            current[cIdx] = current[cIdx].copy(
                isPinnedToHome = nextPin,
                isDismissedFromHome = !nextPin
            )
            _savedChecklists.value = current
            saveToDisk()
        }
    }

    fun setExpanded(id: String, expanded: Boolean) {
        val current = _savedChecklists.value.toMutableList()
        val cIdx = current.indexOfFirst { it.id == id }
        if (cIdx >= 0 && current[cIdx].isExpanded != expanded) {
            current[cIdx] = current[cIdx].copy(isExpanded = expanded)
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
        // Intentional no-op: checklists stay cleanly unchecked until the user explicitly
        // runs "Analyze Which Documents I Already Have" on a specific checklist.
    }
}
