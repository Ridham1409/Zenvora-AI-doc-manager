package com.zenvora.app.core.ai

/**
 * Filter constraints resolved from a user's natural language query.
 */
data class ZenAiFilter(
    val categories: List<String>? = null,
    val subtypes: List<String>? = null,
    val fileType: String? = null,
    val folder: String? = null,
    val dateFrom: String? = null,
    val dateTo: String? = null,
    val recentDays: Int? = null,
    val favorite: Boolean? = null,
    val needsReview: Boolean? = null,
    val nameTerms: List<String>? = null,
    val textTerms: List<String>? = null,
    val personTerms: List<String>? = null,
    val anyOf: List<ZenAiFilter>? = null
) {
    val isEmpty: Boolean
        get() = categories.isNullOrEmpty() &&
                subtypes.isNullOrEmpty() &&
                fileType == null &&
                folder == null &&
                dateFrom == null &&
                dateTo == null &&
                recentDays == null &&
                favorite == null &&
                needsReview == null &&
                nameTerms.isNullOrEmpty() &&
                textTerms.isNullOrEmpty() &&
                personTerms.isNullOrEmpty() &&
                anyOf.isNullOrEmpty()
}

/**
 * Resolution output mapping a query to an intent and hard filter constraints.
 */
data class ZenAiResolution(
    val intent: String,
    val filters: ZenAiFilter = ZenAiFilter(),
    val matchedDomain: String? = null,
    val explanation: String? = null
)

/**
 * Representation of a document indexed locally for Zen AI retrieval.
 */
data class ZenAiDocItem(
    val id: String,
    val filename: String,
    val category: String,
    val subtype: String,
    val folder: String,
    val fileType: String,
    val modifiedAt: String,
    val ocrText: String,
    val favorite: Boolean = false,
    val needsReview: Boolean = false,
    val personHint: String? = null,
    val classificationSource: String = "none"
)

/**
 * Result returned by Zen AI retrieval engine to presentation layers.
 */
data class ZenAiRetrievalResult(
    val intent: String,
    val documents: List<ZenAiDocItem>,
    val replyText: String,
    val suggestedFollowUps: List<String> = emptyList(),
    val isUncertain: Boolean = false
)
