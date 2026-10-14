package com.zenvora.app.core.ai

/**
 * Deterministic query normalizer:
 * - Lowercases Latin text
 * - Preserves Unicode Devanagari (U+0900-U+097F) and Gujarati (U+0A80-U+0AFF) code points
 * - Separates English possessive apostrophe-s ('s) into a separate token
 * - Strips punctuation and collapses multiple spaces
 */
object ZenAiQueryNormalizer {
    private val PUNCTUATION_REGEX = Regex("[?!.,;:\"()]")
    private val MULTI_SPACE_REGEX = Regex("\\s+")
    private val POSSESSIVE_REGEX = Regex("['’]s\\b")

    fun normalize(query: String): String {
        var q = query.lowercase()
        q = POSSESSIVE_REGEX.replace(q, " 's")
        q = PUNCTUATION_REGEX.replace(q, " ")
        q = MULTI_SPACE_REGEX.replace(q, " ").trim()
        return q
    }
}
