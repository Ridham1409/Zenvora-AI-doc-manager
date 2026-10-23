package com.zenvora.app.core.ai.model

/**
 * Structured document representation extracted from OCR and AI analysis.
 *
 * All extracted fields are nullable when information is unavailable.
 * Fields are grounded strictly in the source document without hallucinations.
 */
data class StructuredDocumentData(
    val sourceDocumentId: String,
    val documentType: String? = null,
    val documentTitle: String? = null,
    val documentDate: String? = null,
    val personOrOrgName: String? = null,
    val dateOfBirth: String? = null,
    val issueDate: String? = null,
    val expiryDate: String? = null,
    val referenceNumber: String? = null,
    val extractionConfidence: Float = 0.0f,
    val ocrExtractionStatus: String = "COMPLETED",
    val rawTextSnippet: String? = null,
    val isAmbiguous: Boolean = false,
    val ambiguityReason: String? = null
) {
    /**
     * Checks if this document has a verified non-empty expiry date.
     */
    val hasVerifiedExpiryDate: Boolean
        get() = !expiryDate.isNullOrBlank() && !expiryDate.equals("null", ignoreCase = true)

    /**
     * Checks if this document has an identified document type.
     */
    val hasDocumentType: Boolean
        get() = !documentType.isNullOrBlank() && !documentType.equals("unknown", ignoreCase = true)
}
