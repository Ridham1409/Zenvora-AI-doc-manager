package com.zenvora.app.data.ai

import android.content.Context
import com.zenvora.app.presentation.ai.ZenChatMessage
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

data class AiChatSession(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "New Chat",
    val createdAt: Long = System.currentTimeMillis(),
    val messages: List<ZenChatMessage> = emptyList()
)

/**
 * Singleton session manager for Xpeartz AI chat conversations.
 * Supports multiple chat threads (ChatGPT style), persistent local storage across app restarts,
 * and seamless session switching.
 */
@Singleton
class ZenAiSessionManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val scope = CoroutineScope(Dispatchers.IO)
    private val file = File(context.filesDir, "ai_chat_sessions.json")

    private val defaultGreeting = ZenChatMessage(
        isUser = false,
        text = "Hello! I am Xpeartz, your intelligent document assistant. Ask me anything about your documents, expiry dates, or Indian government application checklists.",
        timestamp = 0L
    )

    private val _sessions = MutableStateFlow<List<AiChatSession>>(emptyList())
    val sessions: StateFlow<List<AiChatSession>> = _sessions.asStateFlow()

    private val _currentSessionId = MutableStateFlow<String>("")
    val currentSessionId: StateFlow<String> = _currentSessionId.asStateFlow()

    private val _messages = MutableStateFlow<List<ZenChatMessage>>(listOf(defaultGreeting))
    val messages: StateFlow<List<ZenChatMessage>> = _messages.asStateFlow()

    init {
        loadFromDisk()
    }

    private fun loadFromDisk() {
        try {
            if (file.exists()) {
                val jsonStr = file.readText()
                if (jsonStr.isNotBlank()) {
                    val arr = JSONArray(jsonStr)
                    val loaded = mutableListOf<AiChatSession>()
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        val sId = obj.optString("id", UUID.randomUUID().toString())
                        val title = obj.optString("title", "Chat")
                        val createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                        val msgsArr = obj.optJSONArray("messages") ?: JSONArray()
                        val msgs = mutableListOf<ZenChatMessage>()
                        for (j in 0 until msgsArr.length()) {
                            val mObj = msgsArr.getJSONObject(j)
                            msgs.add(
                                ZenChatMessage(
                                    id = mObj.optString("id", UUID.randomUUID().toString()),
                                    isUser = mObj.optBoolean("isUser", false),
                                    text = mObj.optString("text", ""),
                                    timestamp = mObj.optLong("timestamp", System.currentTimeMillis())
                                )
                            )
                        }
                        if (msgs.isEmpty()) {
                            msgs.add(defaultGreeting)
                        }
                        loaded.add(AiChatSession(sId, title, createdAt, msgs))
                    }
                    if (loaded.isNotEmpty()) {
                        _sessions.value = loaded
                        val first = loaded.first()
                        _currentSessionId.value = first.id
                        _messages.value = first.messages
                        return
                    }
                }
            }
        } catch (_: Exception) {
            // Safe fallback
        }

        // Initialize fresh default session
        val initSession = AiChatSession(
            id = UUID.randomUUID().toString(),
            title = "New Chat",
            messages = listOf(defaultGreeting)
        )
        _sessions.value = listOf(initSession)
        _currentSessionId.value = initSession.id
        _messages.value = initSession.messages
    }

    private fun saveToDisk() {
        scope.launch {
            try {
                val arr = JSONArray()
                _sessions.value.forEach { session ->
                    val sObj = JSONObject().apply {
                        put("id", session.id)
                        put("title", session.title)
                        put("createdAt", session.createdAt)
                        val mArr = JSONArray()
                        session.messages.forEach { msg ->
                            mArr.put(JSONObject().apply {
                                put("id", msg.id)
                                put("isUser", msg.isUser)
                                put("text", msg.text)
                                put("timestamp", msg.timestamp)
                            })
                        }
                        put("messages", mArr)
                    }
                    arr.put(sObj)
                }
                file.writeText(arr.toString())
            } catch (_: Exception) {
                // Fail safe
            }
        }
    }

    fun addMessage(message: ZenChatMessage) {
        val updatedMsgs = _messages.value + message
        _messages.value = updatedMsgs

        val curId = _currentSessionId.value
        val list = _sessions.value.toMutableList()
        val idx = list.indexOfFirst { it.id == curId }
        if (idx >= 0) {
            val session = list[idx]
            // Auto generate title from first user query
            val newTitle = if (session.title == "New Chat" && message.isUser) {
                message.text.take(30).trim()
            } else {
                session.title
            }
            list[idx] = session.copy(title = newTitle, messages = updatedMsgs)
            _sessions.value = list
            saveToDisk()
        }
    }

    fun setMessages(newMessages: List<ZenChatMessage>) {
        _messages.value = newMessages
        val curId = _currentSessionId.value
        val list = _sessions.value.toMutableList()
        val idx = list.indexOfFirst { it.id == curId }
        if (idx >= 0) {
            list[idx] = list[idx].copy(messages = newMessages)
            _sessions.value = list
            saveToDisk()
        }
    }

    fun createNewSession(): AiChatSession {
        val newSession = AiChatSession(
            id = UUID.randomUUID().toString(),
            title = "New Chat",
            createdAt = System.currentTimeMillis(),
            messages = listOf(defaultGreeting)
        )
        _sessions.value = listOf(newSession) + _sessions.value
        _currentSessionId.value = newSession.id
        _messages.value = newSession.messages
        saveToDisk()
        return newSession
    }

    fun switchSession(sessionId: String) {
        val session = _sessions.value.firstOrNull { it.id == sessionId } ?: return
        _currentSessionId.value = session.id
        _messages.value = session.messages
    }

    fun deleteSession(sessionId: String) {
        val remaining = _sessions.value.filterNot { it.id == sessionId }
        if (remaining.isEmpty()) {
            createNewSession()
        } else {
            _sessions.value = remaining
            if (_currentSessionId.value == sessionId) {
                val next = remaining.first()
                _currentSessionId.value = next.id
                _messages.value = next.messages
            }
            saveToDisk()
        }
    }

    fun clearChat() {
        val greeting = ZenChatMessage(
            isUser = false,
            text = "Chat has been reset. How can I help you find or check your documents today?",
            timestamp = System.currentTimeMillis()
        )
        _messages.value = listOf(greeting)
        val curId = _currentSessionId.value
        val list = _sessions.value.toMutableList()
        val idx = list.indexOfFirst { it.id == curId }
        if (idx >= 0) {
            list[idx] = list[idx].copy(title = "New Chat", messages = listOf(greeting))
            _sessions.value = list
            saveToDisk()
        }
    }
}
