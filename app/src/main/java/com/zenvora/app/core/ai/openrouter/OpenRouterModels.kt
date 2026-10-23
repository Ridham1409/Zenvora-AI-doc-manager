package com.zenvora.app.core.ai.openrouter

sealed class OpenRouterResult<out T> {
    data class Success<out T>(val data: T, val modelUsed: String) : OpenRouterResult<T>()
    data class Error(val message: String, val code: Int? = null, val isRateLimit: Boolean = false) : OpenRouterResult<Nothing>()
}

data class OpenRouterMessage(
    val role: String, // "system", "user", "assistant"
    val content: String
)

data class OpenRouterResponse(
    val content: String,
    val model: String,
    val finishReason: String? = null
)
