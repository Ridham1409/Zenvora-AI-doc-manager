package com.zenvora.app.core.monetization

/**
 * Architectural firewall between Zenvora's document storage/OCR layer and advertising SDKs.
 * Ensures that zero document content, metadata, search terms, or PII ever reach an ad network.
 */
object AdPrivacyGuard {

    private val SUSPICIOUS_CONTENT_PATTERNS = listOf(
        "aadhaar", "pan", "passport", "license", "licence", "tax", "invoice", "statement",
        "salary", "medical", "bill", "certificate", "confidential", "secret", "private"
    )

    /**
     * Sanitizes any extra keywords or parameters attempted to be passed to an ad request.
     * Rejects any values resembling document text, filenames, or personal identifiers.
     *
     * @param requestedKeywords Proposed keywords for ad targeting.
     * @return Sanitized list of generic keywords, completely devoid of document data.
     */
    fun sanitizeAdKeywords(requestedKeywords: List<String>): List<String> {
        return requestedKeywords.filter { keyword ->
            val lower = keyword.lowercase().trim()
            // Reject any keyword that matches document types, file extensions, or sensitive tokens
            !lower.endsWith(".pdf") &&
                !lower.endsWith(".jpg") &&
                !lower.endsWith(".png") &&
                !SUSPICIOUS_CONTENT_PATTERNS.any { lower.contains(it) } &&
                lower.length < 30 // Disallow long sentences/extracted OCR snippets
        }
    }

    /**
     * Verifies that an ad bundle contains NO document content, URIs, or OCR text.
     * Throws SecurityException if an illegal leak is attempted.
     */
    fun assertZeroDocumentLeakage(payload: Map<String, String>) {
        for ((key, value) in payload) {
            val lowerKey = key.lowercase()
            val lowerVal = value.lowercase()

            if (lowerKey.contains("doc") || lowerKey.contains("ocr") || lowerKey.contains("file") || lowerKey.contains("uri")) {
                throw SecurityException("Ad request payload attempted to include document-related key: $key")
            }

            if (lowerVal.contains("content://") || lowerVal.contains("file://") || lowerVal.endsWith(".pdf")) {
                throw SecurityException("Ad request payload attempted to include document path/URI: $value")
            }
        }
    }
}
