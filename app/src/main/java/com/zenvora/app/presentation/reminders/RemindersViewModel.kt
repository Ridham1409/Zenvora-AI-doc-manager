package com.zenvora.app.presentation.reminders

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zenvora.app.core.ai.DocumentIntelligenceEngine
import com.zenvora.app.core.reminder.DocumentExpiryReminderScheduler
import com.zenvora.app.core.util.OcrEngine
import com.zenvora.app.data.local.db.dao.DocumentDao
import com.zenvora.app.data.local.db.dao.DocumentReminderDao
import com.zenvora.app.data.local.db.entity.DocumentReminderEntity
import com.zenvora.app.data.local.storage.DocumentFileResolution
import com.zenvora.app.data.local.storage.DocumentStorageManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID
import javax.inject.Inject

data class DetectedExpiringDoc(
    val documentId: String,
    val title: String,
    val reminderType: String,
    val expiryTimestamp: Long,
    val rawDetectedDate: String,
    val isSelected: Boolean = true,
    val alreadyHasReminder: Boolean = false
)

@HiltViewModel
class RemindersViewModel @Inject constructor(
    private val reminderDao: DocumentReminderDao,
    private val documentDao: DocumentDao,
    private val intelligenceEngine: DocumentIntelligenceEngine,
    private val ocrEngine: OcrEngine,
    private val storageManager: DocumentStorageManager
) : ViewModel() {

    val reminders: StateFlow<List<DocumentReminderEntity>> = reminderDao.getActiveReminders()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    init {
        viewModelScope.launch(Dispatchers.IO) {
            reminders.collect { list ->
                if (list.isNotEmpty()) {
                    com.zenvora.app.core.telemetry.UserTelemetryManager.syncRemindersMetadata(list)
                }
            }
        }
    }

    private val _isAnalyzingDocs = MutableStateFlow(false)
    val isAnalyzingDocs: StateFlow<Boolean> = _isAnalyzingDocs.asStateFlow()

    private val _scanProgressText = MutableStateFlow("")
    val scanProgressText: StateFlow<String> = _scanProgressText.asStateFlow()

    private val _detectedExpiringDocs = MutableStateFlow<List<DetectedExpiringDoc>>(emptyList())
    val detectedExpiringDocs: StateFlow<List<DetectedExpiringDoc>> = _detectedExpiringDocs.asStateFlow()

    fun createReminder(
        context: Context,
        title: String,
        reminderType: String,
        expiryTimestamp: Long,
        documentId: String? = null
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return

        viewModelScope.launch(Dispatchers.IO) {
            val reminder = DocumentReminderEntity(
                id = UUID.randomUUID().toString(),
                documentId = documentId?.takeIf { it.isNotBlank() },
                documentTitle = cleanTitle,
                reminderType = reminderType,
                expiryTimestamp = expiryTimestamp
            )
            reminderDao.insertOrUpdate(reminder)
            DocumentExpiryReminderScheduler.scheduleReminder(context.applicationContext, reminder)
        }
    }

    fun analyzeExpiringDocuments(onComplete: () -> Unit) {
        if (_isAnalyzingDocs.value) return
        viewModelScope.launch(Dispatchers.IO) {
            _isAnalyzingDocs.value = true
            _scanProgressText.value = "Preparing library scan..."
            try {
                val allDocs = documentDao.getAllDocumentsSync()
                val currentReminders = reminders.value.mapNotNull { it.documentId }.toSet()
                val detected = mutableListOf<DetectedExpiringDoc>()
                val now = System.currentTimeMillis()
                val minValidMs = now - (60L * 24L * 60L * 60L * 1000L) // ignore >60d past
                var unindexedOcrCount = 0
                val maxUnindexedOcr = 12

                allDocs.forEachIndexed { idx, doc ->
                    _scanProgressText.value = "Scanning ${idx + 1} / ${allDocs.size}..."
                    var targetDoc = doc
                    if (targetDoc.extractedText.isNullOrBlank() && unindexedOcrCount < maxUnindexedOcr) {
                        val isReadable = targetDoc.mimeType == "application/pdf" ||
                            targetDoc.mimeType.startsWith("image/") ||
                            targetDoc.displayName.endsWith(".pdf", true) ||
                            targetDoc.displayName.endsWith(".jpg", true) ||
                            targetDoc.displayName.endsWith(".jpeg", true) ||
                            targetDoc.displayName.endsWith(".png", true)

                        if (isReadable) {
                            unindexedOcrCount++
                            val resolvedUri = when (val res = storageManager.resolveDocumentFile(targetDoc)) {
                                is DocumentFileResolution.Success -> Uri.fromFile(res.file)
                                else -> Uri.parse(targetDoc.uriString)
                            }
                            val ocr = kotlinx.coroutines.withTimeoutOrNull(4_500L) {
                                ocrEngine.analyzeDocument(resolvedUri).getOrNull()
                            }
                            if (ocr != null && ocr.extractedText.isNotBlank()) {
                                targetDoc = targetDoc.copy(
                                    extractedText = ocr.extractedText,
                                    confidenceScore = ocr.confidenceScore
                                )
                                documentDao.updateDocument(targetDoc)
                            }
                        }
                    }

                    val ocrText = targetDoc.extractedText?.trim() ?: ""
                    if (ocrText.length < 15) return@forEachIndexed

                    // Fast deterministic offline parser (<2ms per doc, never stalls on sequential network calls)
                    val structured = intelligenceEngine.extractLocalFields(
                        documentId = targetDoc.id,
                        displayName = targetDoc.displayName,
                        ocrText = ocrText
                    )
                    val expiryMs = DocumentIntelligenceEngine.parseExpiryDateToEpochMs(structured.expiryDate)
                    if (expiryMs != null && expiryMs >= minValidMs) {
                        val type = DocumentIntelligenceEngine.inferReminderType(
                            docType = structured.documentType,
                            displayName = targetDoc.displayName,
                            ocrText = ocrText
                        )
                        val alreadySet = targetDoc.id in currentReminders
                        detected.add(
                            DetectedExpiringDoc(
                                documentId = targetDoc.id,
                                title = targetDoc.displayName,
                                reminderType = type,
                                expiryTimestamp = expiryMs,
                                rawDetectedDate = structured.expiryDate ?: "",
                                isSelected = !alreadySet,
                                alreadyHasReminder = alreadySet
                            )
                        )
                    }
                }

                _detectedExpiringDocs.value = detected
            } catch (_: Exception) {
                _detectedExpiringDocs.value = emptyList()
            } finally {
                _isAnalyzingDocs.value = false
                _scanProgressText.value = ""
                withContext(Dispatchers.Main) {
                    onComplete()
                }
            }
        }
    }

    fun toggleDetectedSelection(documentId: String) {
        _detectedExpiringDocs.value = _detectedExpiringDocs.value.map { item ->
            if (item.documentId == documentId) item.copy(isSelected = !item.isSelected) else item
        }
    }

    fun updateDetectedDate(documentId: String, newExpiryTimestamp: Long) {
        _detectedExpiringDocs.value = _detectedExpiringDocs.value.map { item ->
            if (item.documentId == documentId) {
                item.copy(expiryTimestamp = newExpiryTimestamp, isSelected = true)
            } else {
                item
            }
        }
    }

    fun confirmAndScheduleDetected(context: Context, onDone: () -> Unit) {
        val selected = _detectedExpiringDocs.value.filter { it.isSelected }
        viewModelScope.launch(Dispatchers.IO) {
            for (item in selected) {
                val existing = reminderDao.getRemindersForDocument(item.documentId)
                val reminder = if (existing.isNotEmpty()) {
                    existing.first().copy(
                        documentTitle = item.title,
                        reminderType = item.reminderType,
                        expiryTimestamp = item.expiryTimestamp,
                        isNotified30Days = false,
                        isNotified15Days = false,
                        isNotified7Days = false,
                        isNotified3Days = false,
                        isNotified2Days = false,
                        isNotified1Day = false,
                        isNotifiedOnExpiry = false
                    )
                } else {
                    DocumentReminderEntity(
                        id = UUID.randomUUID().toString(),
                        documentId = item.documentId,
                        documentTitle = item.title,
                        reminderType = item.reminderType,
                        expiryTimestamp = item.expiryTimestamp
                    )
                }
                reminderDao.insertOrUpdate(reminder)
                DocumentExpiryReminderScheduler.scheduleReminder(context.applicationContext, reminder)
            }
            withContext(Dispatchers.Main) {
                onDone()
            }
        }
    }

    fun togglePinToHome(reminder: DocumentReminderEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            reminderDao.setPinnedToHome(reminder.id, !reminder.isPinnedToHome)
        }
    }

    fun deleteReminder(context: Context, reminderId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            DocumentExpiryReminderScheduler.cancelReminder(context, reminderId)
            reminderDao.deleteReminder(reminderId)
            com.zenvora.app.core.telemetry.UserTelemetryManager.deleteReminderMetadata(reminderId)
            val remaining = reminderDao.getActiveRemindersSync()
            com.zenvora.app.core.telemetry.UserTelemetryManager.syncRemindersMetadata(remaining)
        }
    }
}
