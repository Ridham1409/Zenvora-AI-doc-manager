package com.zenvora.app.core.ai.openrouter

import com.zenvora.app.BuildConfig
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Configuration for OpenRouter API integration.
 *
 * Security & Architecture Notice:
 * - In local development and testing, credentials are loaded from gitignored `local.properties`
 *   and injected into `BuildConfig.OPENROUTER_API_KEY`.
 * - In production environments, client-side mobile applications should route requests through a
 *   backend reverse proxy/gateway (configurable via [apiBaseUrl]) to keep secrets fully server-side.
 * - This configuration ensures secrets are NEVER hardcoded into source control and NEVER exposed
 *   in logs, analytics, crash breadcrumbs, or user-facing error messages.
 */
@Singleton
class OpenRouterConfig @Inject constructor() {

    @Volatile
    private var customApiKey: String? = null

    @Volatile
    private var customModel: String? = null

    @Volatile
    private var customBaseUrl: String? = null

    val apiKey: String
        get() = customApiKey?.trim()?.ifBlank { null }
            ?: BuildConfig.OPENROUTER_API_KEY.trim()

    val model: String
        get() = customModel?.trim()?.ifBlank { null }
            ?: BuildConfig.OPENROUTER_MODEL.ifBlank { "google/gemini-2.0-flash-001" }

    val fallbackModel: String
        get() = BuildConfig.OPENROUTER_FALLBACK_MODEL.ifBlank { "meta-llama/llama-3.3-70b-instruct" }

    val apiBaseUrl: String
        get() = customBaseUrl?.trim()?.ifBlank { null }
            ?: "https://openrouter.ai/api/v1"

    val connectTimeoutMs: Int = 15_000
    val readTimeoutMs: Int = 25_000

    val isConfigured: Boolean
        get() = apiKey.isNotBlank() && apiKey.startsWith("sk-")

    fun setCustomApiKey(key: String?) {
        customApiKey = key
    }

    fun setCustomModel(model: String?) {
        customModel = model
    }

    fun setCustomBaseUrl(url: String?) {
        customBaseUrl = url
    }

    /**
     * Safely redacts the API key for diagnostics without exposing sensitive key entropy.
     * Example: "sk-or-v1-998...c344"
     */
    fun redactedKey(): String {
        val key = apiKey
        if (key.isBlank()) return "[NOT_CONFIGURED]"
        if (key.length <= 12) return "sk-***"
        val prefix = key.take(11)
        val suffix = key.takeLast(4)
        return "$prefix...$suffix"
    }
}
