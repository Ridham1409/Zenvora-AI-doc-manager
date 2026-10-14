package com.zenvora.app.data.ai

import com.zenvora.app.presentation.ai.ZenChatMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * In-memory singleton session manager for Zen AI chat conversation.
 * Keeps chat history intact across bottom sheet dismissals and tab switches during app process lifetime.
 */
@Singleton
class ZenAiSessionManager @Inject constructor() {

    private val initialGreeting = ZenChatMessage(
        isUser = false,
        text = "Hi! I'm Zen AI, your private on-device assistant. Ask me to find your driving licence, marksheets, bills, or any document in your library.",
        timestamp = 0L
    )

    private val _messages = MutableStateFlow<List<ZenChatMessage>>(listOf(initialGreeting))
    val messages: StateFlow<List<ZenChatMessage>> = _messages.asStateFlow()

    fun addMessage(message: ZenChatMessage) {
        _messages.value = _messages.value + message
    }

    fun setMessages(newMessages: List<ZenChatMessage>) {
        _messages.value = newMessages
    }

    fun clearChat() {
        val greeting = ZenChatMessage(
            isUser = false,
            text = "Conversation cleared. How can I help you find your documents?",
            timestamp = 0L
        )
        _messages.value = listOf(greeting)
    }
}
