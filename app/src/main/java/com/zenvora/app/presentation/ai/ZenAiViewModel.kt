package com.zenvora.app.presentation.ai

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zenvora.app.core.util.DispatcherProvider
import com.zenvora.app.data.ai.ZenAiMatchedDoc
import com.zenvora.app.data.ai.ZenAiRetrievalEngine
import dagger.hilt.android.lifecycle.HiltViewModel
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
    val isUncertain: Boolean = false
)

data class ZenAiUiState(
    val messages: List<ZenChatMessage> = emptyList(),
    val inputText: String = "",
    val isProcessing: Boolean = false,
    val processingStatus: String? = null,
    val suggestedQueries: List<String> = listOf(
        "Find my driving licence",
        "Show all my certificates",
        "Find my latest electricity bill",
        "Show my education documents",
        "Find documents containing my name"
    )
)

@HiltViewModel
class ZenAiViewModel @Inject constructor(
    private val retrievalEngine: ZenAiRetrievalEngine,
    private val sessionManager: com.zenvora.app.data.ai.ZenAiSessionManager,
    private val dispatchers: DispatcherProvider
) : ViewModel() {

    private val _uiState = MutableStateFlow(ZenAiUiState())
    val uiState: StateFlow<ZenAiUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch(dispatchers.main) {
            try {
                sessionManager.messages.collect { msgs ->
                    _uiState.value = _uiState.value.copy(messages = msgs)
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

    fun sendMessage(queryText: String? = null) {
        val queryToSend = (queryText ?: _uiState.value.inputText).trim()
        if (queryToSend.isBlank() || _uiState.value.isProcessing) return

        val userMessage = ZenChatMessage(
            isUser = true,
            text = queryToSend
        )

        sessionManager.addMessage(userMessage)
        _uiState.value = _uiState.value.copy(
            inputText = "",
            isProcessing = true,
            processingStatus = "Searching documents…"
        )

        viewModelScope.launch(dispatchers.io) {
            try {
                // Stage 1: Searching documents in local database
                _uiState.value = _uiState.value.copy(processingStatus = "Searching documents…")
                kotlinx.coroutines.delay(200)

                // Stage 2: Analyzing local index and matching keywords
                _uiState.value = _uiState.value.copy(processingStatus = "Analyzing local index…")

                val response = retrievalEngine.query(queryToSend)

                // Stage 3: Preparing results
                _uiState.value = _uiState.value.copy(processingStatus = "Preparing results…")
                kotlinx.coroutines.delay(150)

                val botMessage = ZenChatMessage(
                    isUser = false,
                    text = response.replyText,
                    matchedDocuments = response.matchedDocuments,
                    isUncertain = response.isUncertain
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
                    text = "I couldn't complete that search right now. Please try again or rephrase your query.",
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

    fun clearChat() {
        sessionManager.clearChat()
        _uiState.value = _uiState.value.copy(
            inputText = "",
            isProcessing = false,
            processingStatus = null
        )
    }
}
