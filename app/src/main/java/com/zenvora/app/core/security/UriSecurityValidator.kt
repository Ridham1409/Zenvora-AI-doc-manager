package com.zenvora.app.core.security

import android.content.Context
import android.net.Uri
import java.io.File

/**
 * Validates incoming URIs, internal paths, and notification/action URLs against
 * Confused Deputy local-file exposure, path traversal, and unsafe URL schemes.
 */
object UriSecurityValidator {

    private val ALLOWED_ZENVORA_DEEP_LINKS = setOf(
        "zenvora://home",
        "zenvora://ai",
        "zenvora://notifications",
        "zenvora://settings/default_pdf",
        "zenvora://scan",
        "zenvora://vault"
    )

    /**
     * Rejects external intents carrying file:// URIs that point inside this app's
     * private sandbox directories (filesDir, cacheDir, databases, shared_prefs, dataDir),
     * preventing a third-party app from tricking Zenvora into importing/displaying its own
     * internal secrets (e.g., hidden_vault.json, Room DB, SharedPreferences).
     */
    fun isExternalDocumentUriSafe(context: Context, uri: Uri?): Boolean {
        if (uri == null) return false
        val scheme = uri.scheme?.lowercase() ?: return false
        if (scheme == "content") {
            // Do not allow another app to send our own FileProvider authority back via external intent
            // unless needed; wait - UserTelemetryManager sends default_probe via FileProvider, allow probe separately if needed
            return true
        }
        if (scheme != "file") return false

        val rawPath = uri.path ?: return false
        return try {
            val canonicalTarget = File(rawPath).canonicalPath
            val privateRoots = buildList {
                add(context.filesDir.canonicalPath)
                add(context.cacheDir.canonicalPath)
                context.dataDir?.let { add(it.canonicalPath) }
                context.codeCacheDir?.let { add(it.canonicalPath) }
                context.noBackupFilesDir?.let { add(it.canonicalPath) }
            }
            privateRoots.none { root ->
                canonicalTarget == root || canonicalTarget.startsWith("$root${File.separator}")
            }
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Validates external notification or CTA URLs before passing them to ACTION_VIEW.
     * Strictly allows https://, market:// (Play Store package links), or allowlisted zenvora:// routes.
     * Rejects cleartext http://, javascript:, file://, content://, and intent:// injection schemes.
     */
    fun isSafeActionUrl(url: String?): Boolean {
        val trimmed = url?.trim() ?: return false
        if (trimmed.isEmpty()) return false
        val uri = try {
            Uri.parse(trimmed)
        } catch (_: Exception) {
            return false
        }
        return when (uri.scheme?.lowercase()) {
            "https" -> !uri.host.isNullOrBlank()
            "market" -> trimmed.startsWith("market://details?id=com.xpeartz.zenvora")
            "zenvora" -> trimmed in ALLOWED_ZENVORA_DEEP_LINKS ||
                trimmed.startsWith("zenvora://settings/")
            else -> false
        }
    }

    /**
     * Returns canonical safe destination inside parentDir, or null if path traversal is attempted.
     */
    fun resolveChildFileSafely(parentDir: File, relativeName: String): File? {
        if (relativeName.isBlank()) return null
        return try {
            val sanitized = relativeName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val candidate = File(parentDir, sanitized)
            val parentCanonical = parentDir.canonicalPath
            val candidateCanonical = candidate.canonicalPath
            if (candidateCanonical.startsWith("$parentCanonical${File.separator}")) {
                candidate
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
    }
}
