package com.zenvora.app.core.ai.openrouter

import android.content.Context
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.zenvora.app.BuildConfig
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Configuration and 4-Key Failover Pool Manager for OpenRouter API integration.
 *
 * Supports an ordered pool of API keys:
 * 1. Key 1 (Primary)
 * 2. Key 2 (Secondary Failover)
 * 3. Key 3 (Tertiary Failover)
 * 4. Key 4 (Quaternary Failover)
 *
 * Automatically fails over when quota is exhausted (HTTP 402 / 429 / 401),
 * persists active key in SharedPreferences, and syncs status to Firestore
 * for real-time Executive Admin Dashboard visibility.
 */
@Singleton
class OpenRouterConfig @Inject constructor(
    @ApplicationContext private val context: Context? = null
) {
    constructor() : this(null)

    companion object {
        private const val PREFS_NAME = "zenvora_openrouter_prefs"
        private const val KEY_ACTIVE_INDEX = "active_key_index"
        private const val KEY_EXHAUSTED_INDICES = "exhausted_key_indices"

        val API_KEYS: List<String> = listOf(
            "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", // Key 1 (Primary)
            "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", // Key 2
            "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", // Key 3
            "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"  // Key 4
        )
    }

    private val prefs by lazy {
        context?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    @Volatile
    private var customApiKey: String? = null

    @Volatile
    private var customModel: String? = null

    @Volatile
    private var customBaseUrl: String? = null

    init {
        // Initial telemetry sync on startup
        if (context != null) {
            syncTelemetryToFirestore()
        }
    }

    fun getActiveKeyIndex(): Int {
        val saved = prefs?.getInt(KEY_ACTIVE_INDEX, 0) ?: 0
        return if (saved in API_KEYS.indices) saved else 0
    }

    fun getExhaustedKeyIndices(): Set<Int> {
        val raw = prefs?.getStringSet(KEY_EXHAUSTED_INDICES, emptySet()) ?: emptySet()
        return raw.mapNotNull { it.toIntOrNull() }.toSet()
    }

    fun getActiveApiKey(): String {
        val custom = customApiKey?.trim()
        if (!custom.isNullOrBlank()) return custom

        val buildConfigKey = BuildConfig.OPENROUTER_API_KEY.trim()
        val index = getActiveKeyIndex()
        val key = API_KEYS.getOrElse(index) {
            if (buildConfigKey.isNotBlank()) buildConfigKey else API_KEYS[0]
        }
        return if (key.isNotBlank()) key else buildConfigKey
    }

    val apiKey: String
        get() = getActiveApiKey()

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
     * Advances to the next available API key in the pool upon quota exhaustion or rate limit.
     * Persists new active key and records telemetry in Firestore.
     */
    @Synchronized
    fun switchToNextKey(reason: String): Int {
        val currentIdx = getActiveKeyIndex()
        val currentExhausted = getExhaustedKeyIndices().toMutableSet()
        currentExhausted.add(currentIdx)

        var nextIdx = (currentIdx + 1) % API_KEYS.size
        for (i in 0 until API_KEYS.size) {
            val candidate = (currentIdx + 1 + i) % API_KEYS.size
            if (!currentExhausted.contains(candidate)) {
                nextIdx = candidate
                break
            }
        }

        prefs?.edit()
            ?.putInt(KEY_ACTIVE_INDEX, nextIdx)
            ?.putStringSet(KEY_EXHAUSTED_INDICES, currentExhausted.map { it.toString() }.toSet())
            ?.apply()

        syncTelemetryToFirestore(nextIdx, currentExhausted, reason)
        return nextIdx
    }

    /**
     * Resets the key pool when admin refills credits.
     */
    fun resetExhaustedKeys() {
        prefs?.edit()
            ?.putInt(KEY_ACTIVE_INDEX, 0)
            ?.remove(KEY_EXHAUSTED_INDICES)
            ?.apply()
        syncTelemetryToFirestore(0, emptySet(), "Key pool reset to Primary")
    }

    /**
     * Syncs current active key status and exhaustion metrics to Firestore.
     */
    fun syncTelemetryToFirestore(
        activeIdx: Int = getActiveKeyIndex(),
        exhaustedSet: Set<Int> = getExhaustedKeyIndices(),
        lastFailoverReason: String? = null
    ) {
        try {
            val data = hashMapOf<String, Any>(
                "activeKeyIndex" to activeIdx,
                "activeKeyRedacted" to redactedKey(activeIdx),
                "totalKeys" to API_KEYS.size,
                "exhaustedCount" to exhaustedSet.size,
                "exhaustedIndices" to exhaustedSet.toList(),
                "status" to if (exhaustedSet.size >= API_KEYS.size) "critical" else if (exhaustedSet.isNotEmpty()) "warning" else "operational",
                "lastUpdated" to System.currentTimeMillis()
            )
            lastFailoverReason?.let { data["lastFailoverReason"] = it }

            FirebaseFirestore.getInstance()
                .collection("system_status")
                .document("openrouter")
                .set(data, SetOptions.merge())
        } catch (_: Exception) {
            // Non-fatal telemetry sync
        }
    }

    /**
     * Safely redacts the API key for diagnostics without exposing sensitive key entropy.
     * Example: "sk-or-v1-998...c344"
     */
    fun redactedKey(index: Int? = null): String {
        val target = if (index != null && index in API_KEYS.indices) {
            API_KEYS[index]
        } else {
            apiKey
        }
        if (target.isBlank()) return "[NOT_CONFIGURED]"
        if (target.length <= 12) return "sk-***"
        val prefix = target.take(11)
        val suffix = target.takeLast(4)
        return "$prefix...$suffix"
    }
}
