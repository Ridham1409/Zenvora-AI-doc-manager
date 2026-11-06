package com.zenvora.app.presentation.ai

import com.zenvora.app.data.local.db.entity.DocumentEntity

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zenvora.app.core.ai.AiCreditManager
import com.zenvora.app.core.ai.ChecklistProposal
import com.zenvora.app.core.ai.DocumentChecklistEngine
import com.zenvora.app.core.ai.openrouter.OpenRouterConfig
import com.zenvora.app.core.util.DispatcherProvider
import com.zenvora.app.data.ai.ZenAiMatchedDoc
import com.zenvora.app.data.ai.ZenAiRetrievalEngine
import com.zenvora.app.data.ai.ZenAiSessionManager
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

data class ZenChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val isUser: Boolean,
    val text: String,
    val timestamp: Long = System.currentTimeMillis(),
    val matchedDocuments: List<ZenAiMatchedDoc> = emptyList(),
    val isUncertain: Boolean = false,
    val checklistProposal: ChecklistProposal? = null,
    val isCloudAiUsed: Boolean = false,
    val clarificationOptions: List<String> = emptyList()
)

data class ZenAiUiState(
    val messages: List<ZenChatMessage> = emptyList(),
    val inputText: String = "",
    val isProcessing: Boolean = false,
    val processingStatus: String? = null,
    val isCloudAiConfigured: Boolean = false,
    val activeAiModel: String = "",
    val remainingCredits: Int = 3,
    val showCreditDialog: Boolean = false,
    val suggestedQueries: List<String> = listOf(
        "When does my driving licence expire?",
        "Documents required for driving licence",
        "Show all my certificates",
        "Find my latest electricity bill",
        "What is my PAN number?"
    )
)

@HiltViewModel
class ZenAiViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val retrievalEngine: ZenAiRetrievalEngine,
    private val sessionManager: ZenAiSessionManager,
    private val checklistEngine: DocumentChecklistEngine,
    private val savedChecklistManager: com.zenvora.app.data.ai.SavedChecklistManager,
    private val openRouterConfig: OpenRouterConfig,
    private val documentImporter: com.zenvora.app.data.local.storage.DocumentImporter,
    private val dispatchers: DispatcherProvider
) : ViewModel() {

    val chatSessions = sessionManager.sessions
    val currentSessionId = sessionManager.currentSessionId

    fun createNewChat() {
        sessionManager.createNewSession()
    }

    fun switchChat(sessionId: String) {
        sessionManager.switchSession(sessionId)
    }

    fun deleteChat(sessionId: String) {
        sessionManager.deleteSession(sessionId)
    }

    fun saveChecklistToHub(proposal: ChecklistProposal): com.zenvora.app.data.ai.SavedChecklist {
        return savedChecklistManager.saveChecklistFromProposal(proposal)
    }

    private val _uiState = MutableStateFlow(
        ZenAiUiState(
            isCloudAiConfigured = openRouterConfig.isConfigured,
            activeAiModel = openRouterConfig.model,
            remainingCredits = AiCreditManager.remainingCredits.value
        )
    )
    val uiState: StateFlow<ZenAiUiState> = _uiState.asStateFlow()

    init {
        AiCreditManager.init(context)

        // Observe remaining credits
        viewModelScope.launch(dispatchers.main) {
            AiCreditManager.remainingCredits.collect { credits ->
                _uiState.value = _uiState.value.copy(remainingCredits = credits)
            }
        }

        viewModelScope.launch(dispatchers.main) {
            try {
                sessionManager.messages.collect { msgs ->
                    _uiState.value = _uiState.value.copy(
                        messages = msgs,
                        isCloudAiConfigured = openRouterConfig.isConfigured,
                        activeAiModel = openRouterConfig.model
                    )
                }
            } catch (_: Exception) {
                // Safeguard against stream collection interruptions
            }
        }
        viewModelScope.launch(dispatchers.io) {
            try {
                retrievalEngine.preWarm()
            } catch (_: Exception) {
                // Background pre-warm safe fallback
            }
        }
    }

    fun onInputChanged(text: String) {
        _uiState.value = _uiState.value.copy(inputText = text)
    }

    fun openCreditDialog() {
        _uiState.value = _uiState.value.copy(showCreditDialog = true)
    }

    fun dismissCreditDialog() {
        _uiState.value = _uiState.value.copy(showCreditDialog = false)
    }

    fun sendMessage(queryText: String? = null, documentContext: DocumentEntity? = null) {
        val rawText = (queryText ?: _uiState.value.inputText).trim()
        if (rawText.isBlank() || _uiState.value.isProcessing) return

        // Check and deduct credit atomically
        val consumed = AiCreditManager.consumeCredit(context)
        if (!consumed) {
            _uiState.value = _uiState.value.copy(
                showCreditDialog = true,
                remainingCredits = AiCreditManager.remainingCredits.value
            )
            return
        }
        _uiState.value = _uiState.value.copy(remainingCredits = AiCreditManager.remainingCredits.value)

        val userMessage = ZenChatMessage(
            isUser = true,
            text = rawText
        )

        sessionManager.addMessage(userMessage)

        val queryToSend = if (documentContext != null && !rawText.contains(documentContext.displayName, ignoreCase = true)) {
            when {
                rawText.contains("summarize", ignoreCase = true) -> "Summarize ${documentContext.displayName}"
                rawText.contains("date", ignoreCase = true) || rawText.contains("expiry", ignoreCase = true) -> "What is the date or expiry for ${documentContext.displayName}"
                rawText.contains("number", ignoreCase = true) || rawText.contains("id", ignoreCase = true) -> "What is the reference number for ${documentContext.displayName}"
                else -> "$rawText (in ${documentContext.displayName})"
            }
        } else {
            rawText
        }
        com.zenvora.app.core.telemetry.UserTelemetryManager.incrementZenAiQuestion()
        _uiState.value = _uiState.value.copy(
            inputText = "",
            isProcessing = true,
            processingStatus = if (documentContext != null) "Analyzing ${documentContext.displayName}…" else "Searching document library…"
        )

        viewModelScope.launch(dispatchers.io) {
            try {
                // Step 1: Searching library
                kotlinx.coroutines.delay(450)
                
                // Step 2: Reading & analyzing OCR
                _uiState.value = _uiState.value.copy(processingStatus = "Reading & analyzing OCR text…")
                kotlinx.coroutines.delay(500)

                // Step 3: Reasoning & verifying
                _uiState.value = _uiState.value.copy(processingStatus = "Reasoning & verifying document context…")
                val response = retrievalEngine.query(queryToSend, scopedDocument = documentContext)

                // Step 4: Synthesizing final response
                _uiState.value = _uiState.value.copy(processingStatus = "Synthesizing answer…")
                kotlinx.coroutines.delay(350)

                val botMessage = ZenChatMessage(
                    isUser = false,
                    text = response.replyText,
                    matchedDocuments = response.matchedDocuments,
                    isUncertain = response.isUncertain,
                    checklistProposal = response.checklistProposal,
                    isCloudAiUsed = response.isCloudAiUsed,
                    clarificationOptions = response.clarificationOptions
                )

                sessionManager.addMessage(botMessage)
                _uiState.value = _uiState.value.copy(
                    isProcessing = false,
                    processingStatus = null,
                    suggestedQueries = if (response.suggestedFollowUps.isNotEmpty()) {
                        response.suggestedFollowUps
                    } else {
                        _uiState.value.suggestedQueries
                    }
                )
            } catch (e: Exception) {
                val errorMessage = ZenChatMessage(
                    isUser = false,
                    text = "I couldn't complete that query right now: ${e.message ?: "Please try again."}",
                    isUncertain = true
                )
                sessionManager.addMessage(errorMessage)
                _uiState.value = _uiState.value.copy(
                    isProcessing = false,
                    processingStatus = null
                )
            }
        }
    }

    /**
     * Confirms creating a folder and copying matched documents from a checklist proposal.
     * STRICT ZERO DATA LOSS: Copies files, never moves or deletes original files.
     */
    fun confirmFolderCopy(proposal: ChecklistProposal) {
        if (_uiState.value.isProcessing) return

        _uiState.value = _uiState.value.copy(
            isProcessing = true,
            processingStatus = "Creating folder “${proposal.suggestedFolderName}” and copying documents…"
        )

        viewModelScope.launch(dispatchers.io) {
            try {
                val docIds = proposal.matchingDocumentsToCopy.map { it.id }
                val result = checklistEngine.createFolderAndCopyDocuments(
                    folderName = proposal.suggestedFolderName,
                    documentIdsToCopy = docIds
                )

                val confirmationMessage = ZenChatMessage(
                    isUser = false,
                    text = if (result.success) {
                        "📁 **Folder Created & Documents Copied**\n\n${result.message}\n\nYou can find the new folder in your Library under “${result.folderName}”."
                    } else {
                        "⚠️ ${result.message}"
                    },
                    isUncertain = !result.success
                )
                sessionManager.addMessage(confirmationMessage)
            } catch (e: Exception) {
                val errorMessage = ZenChatMessage(
                    isUser = false,
                    text = "Could not create folder or copy files: ${e.message}",
                    isUncertain = true
                )
                sessionManager.addMessage(errorMessage)
            } finally {
                _uiState.value = _uiState.value.copy(
                    isProcessing = false,
                    processingStatus = null
                )
            }
        }
    }

    fun importDocuments(context: android.content.Context, uris: List<android.net.Uri>) {
        viewModelScope.launch(dispatchers.io) {
            _uiState.value = _uiState.value.copy(
                isProcessing = true,
                processingStatus = "Importing documents…"
            )
            try {
                val summary = documentImporter.importFromUrisSummary(context, uris)
                val count = summary.imported.size
                if (count > 0) {
                    val msg = ZenChatMessage(
                        isUser = false,
                        text = "Successfully added $count document(s) to your library. You can now ask me questions about them!"
                    )
                    sessionManager.addMessage(msg)
                }
            } catch (e: Exception) {
                // Ignore or handle
            } finally {
                _uiState.value = _uiState.value.copy(
                    isProcessing = false,
                    processingStatus = null
                )
            }
        }
    }

    fun clearChat() {
        sessionManager.clearChat()
        _uiState.value = _uiState.value.copy(
            inputText = "",
            isProcessing = false,
            processingStatus = null
        )
    }
}
