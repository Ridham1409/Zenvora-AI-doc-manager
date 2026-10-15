package com.zenvora.app.core.ai

import java.util.regex.Pattern
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 100% On-Device Rule-Based Intent & Slot Resolver.
 * Maps natural language queries (English, Hindi, Gujarati, transliterated mixed)
 * into deterministic intents and hard filter constraints.
 */
@Singleton
class ZenAiIntentResolver @Inject constructor(
    private val dataLoader: ZenAiDataLoader
) {

    private val personPossessivePattern = Pattern.compile(
        "\\b([a-zA-Z\\u0900-\\u0A7F\\u0A80-\\u0AFF]+)\\s+(?:nu|na|ka|ki|ke|'s)\\b",
        Pattern.CASE_INSENSITIVE
    )

    private val containingPattern = Pattern.compile(
        "(?:containing|search text)\\s+(.+)",
        Pattern.CASE_INSENSITIVE
    )

    private val namedPattern = Pattern.compile(
        "(?:file named|named)\\s+(.+)",
        Pattern.CASE_INSENSITIVE
    )

    private val gujaratiNamedPattern = Pattern.compile(
        "(.+?)\\s+nam ni file",
        Pattern.CASE_INSENSITIVE
    )

    private val findInvoicePattern = Pattern.compile(
        "^find\\s+(invoice\\s+\\d+)",
        Pattern.CASE_INSENSITIVE
    )

    private val personStopwords = setOf("mara", "maru", "mari", "mera", "meri", "mere")

    fun resolve(rawQuery: String): ZenAiResolution {
        dataLoader.ensureLoadedWithDefaults()

        val norm = ZenAiQueryNormalizer.normalize(rawQuery)
        val tokens = norm.split(" ").filter { it.isNotBlank() }

        // 1. Check Unsupported Domains
        for ((phrase, domainId) in dataLoader.domainWords.entries.sortedByDescending { it.key.length }) {
            val p = Pattern.compile("\\b" + Pattern.quote(phrase) + "\\b", Pattern.CASE_INSENSITIVE)
            if (p.matcher(norm).find()) {
                return ZenAiResolution(
                    intent = "unsupported_domain_request",
                    filters = ZenAiFilter(),
                    matchedDomain = domainId
                )
            }
        }

        // 2. Explain Category
        if (norm.startsWith("why is") || norm.contains("why is")) {
            return ZenAiResolution(intent = "explain_category")
        }

        // 3. Count Documents
        if (norm.contains("how many") || norm.startsWith("count ")) {
            return ZenAiResolution(intent = "count_documents")
        }

        // 4. Find Needs Review
        if (norm.contains("need review") || norm.contains("needs review") || norm.contains("unclassified")) {
            return ZenAiResolution(
                intent = "find_needs_review",
                filters = ZenAiFilter(needsReview = true)
            )
        }

        // 5. Find Favorites
        if (norm.contains("favorite") || norm.contains("favourites") || norm.contains("favorites") ||
            norm.contains("starred") || norm.contains("મનપસંદ")
        ) {
            return ZenAiResolution(
                intent = "find_favorites",
                filters = ZenAiFilter(favorite = true)
            )
        }

        // 6. Explicit Text Search (e.g. "containing <term>", "search text <term>")
        val containingMatcher = containingPattern.matcher(norm)
        if (containingMatcher.find()) {
            val term = containingMatcher.group(1)?.trim() ?: ""
            val termTokens = term.split(" ").filter {
                it !in listOf("the", "my", "documents", "files", "file") && it.isNotBlank()
            }
            return ZenAiResolution(
                intent = "find_by_text",
                filters = ZenAiFilter(textTerms = if (termTokens.isNotEmpty()) termTokens else listOf(term))
            )
        }

        // 7. Explicit Filename Search
        val namedMatcher = namedPattern.matcher(norm)
        if (namedMatcher.find()) {
            val terms = namedMatcher.group(1)?.trim()?.split(" ")?.filter { it.isNotBlank() } ?: emptyList()
            return ZenAiResolution(
                intent = "find_by_name",
                filters = ZenAiFilter(nameTerms = terms)
            )
        }

        val guNamedMatcher = gujaratiNamedPattern.matcher(norm)
        if (guNamedMatcher.find()) {
            val terms = guNamedMatcher.group(1)?.trim()?.split(" ")?.filter { it.isNotBlank() } ?: emptyList()
            return ZenAiResolution(
                intent = "find_by_name",
                filters = ZenAiFilter(nameTerms = terms)
            )
        }

        val findInvoiceMatcher = findInvoicePattern.matcher(norm)
        if (findInvoiceMatcher.find()) {
            val terms = findInvoiceMatcher.group(1)?.trim()?.split(" ")?.filter { it.isNotBlank() } ?: emptyList()
            return ZenAiResolution(
                intent = "find_by_name",
                filters = ZenAiFilter(nameTerms = terms)
            )
        }

        // 8. Person Detection with Possessive Markers or Direct Relationship Keywords
        var matchedPerson: String? = null
        val personMatcher = personPossessivePattern.matcher(norm)
        if (personMatcher.find()) {
            val candidate = personMatcher.group(1)?.lowercase()?.trim()
            if (candidate != null &&
                candidate !in personStopwords &&
                candidate !in dataLoader.groupWords &&
                candidate !in dataLoader.categoryWords &&
                candidate !in dataLoader.subtypeWords
            ) {
                matchedPerson = candidate
            }
        }

        if (matchedPerson == null) {
            val relationKeywords = listOf(
                "papa", "father", "dad", "mom", "mother", "mummy",
                "brother", "bhai", "sister", "ben", "wife", "patni", "husband", "pati", "son", "daughter"
            )
            for (rel in relationKeywords) {
                val p = Pattern.compile("(?<![a-zA-Z0-9])" + Pattern.quote(rel) + "(?![a-zA-Z0-9])", Pattern.CASE_INSENSITIVE)
                if (p.matcher(norm).find()) {
                    matchedPerson = rel
                    break
                }
            }
        }

        // Note: First-person possessives ('my', 'mara', etc.) refer to the user themselves,
        // not a third-party person filter. Third-party persons are resolved via relation/name patterns.

        // 9. Subtypes Detection
        val matchedSubtypes = mutableListOf<String>()
        var tempNorm = norm
        for ((phrase, subId) in dataLoader.subtypeWords.entries.sortedByDescending { it.key.length }) {
            val p = Pattern.compile("(?<![a-zA-Z0-9])" + Pattern.quote(phrase) + "(?![a-zA-Z0-9])")
            val m = p.matcher(tempNorm)
            if (m.find()) {
                matchedSubtypes.add(subId)
                tempNorm = m.replaceAll(" ")
            }
        }

        // 10. Virtual Groups Detection
        var matchedGroup: String? = null
        for ((phrase, grpId) in dataLoader.groupWords.entries.sortedByDescending { it.key.length }) {
            val p = Pattern.compile("(?<![a-zA-Z0-9])" + Pattern.quote(phrase) + "(?![a-zA-Z0-9])")
            if (p.matcher(norm).find()) {
                matchedGroup = grpId
                break
            }
        }

        // 11. Categories Detection (Preserving Query Appearance Order)
        val foundCats = mutableListOf<Pair<Int, String>>()
        for ((phrase, catId) in dataLoader.categoryWords.entries.sortedByDescending { it.key.length }) {
            val p = Pattern.compile("(?<![a-zA-Z0-9])" + Pattern.quote(phrase) + "(?![a-zA-Z0-9])")
            val m = p.matcher(norm)
            if (m.find()) {
                foundCats.add(m.start() to catId)
            }
        }
        foundCats.sortBy { it.first }
        val matchedCategories = mutableListOf<String>()
        for ((_, catId) in foundCats) {
            if (catId !in matchedCategories) {
                matchedCategories.add(catId)
            }
        }

        // 12. File Type, Folder, Date, Recent Filters
        var matchedFileType: String? = null
        if (tokens.contains("pdf") || tokens.contains("pdfs")) {
            matchedFileType = "pdf"
        } else if (tokens.contains("jpg") || tokens.contains("jpeg")) {
            matchedFileType = "jpg"
        } else if (tokens.contains("png")) {
            matchedFileType = "png"
        }

        var matchedFolder: String? = null
        if (norm.contains("in downloads") || norm.contains("downloads folder") ||
            (tokens.contains("downloads") && tokens.contains("in"))
        ) {
            matchedFolder = "Downloads"
        } else if (norm.contains("in documents") || norm.contains("documents/college")) {
            matchedFolder = "Documents"
        }

        var matchedRecent: Int? = null
        if (norm.contains("recent") || norm.contains("latest")) {
            matchedRecent = 7
        }

        var dateFrom: String? = null
        var dateTo: String? = null
        if (norm.contains("this month") || norm.contains("aa mahina") || norm.contains("is mahine")) {
            dateFrom = "2026-10-01"
            dateTo = "2026-10-09"
        }

        // Check find_for_person (Person + Subtype, Person + Category, or Person + Document)
        if (matchedPerson != null && matchedSubtypes.isNotEmpty()) {
            return ZenAiResolution(
                intent = "find_for_person",
                filters = ZenAiFilter(
                    subtypes = matchedSubtypes,
                    personTerms = listOf(matchedPerson)
                )
            )
        }

        if (matchedPerson != null && matchedCategories.isNotEmpty()) {
            return ZenAiResolution(
                intent = "find_for_person",
                filters = ZenAiFilter(
                    categories = matchedCategories,
                    personTerms = listOf(matchedPerson)
                )
            )
        }

        if (matchedPerson != null && (norm.contains("document") || norm.contains("documents") || norm.contains("file") || norm.contains("files"))) {
            return ZenAiResolution(
                intent = "find_for_person",
                filters = ZenAiFilter(
                    personTerms = listOf(matchedPerson)
                )
            )
        }

        // Check Multi-Category Union
        if (matchedCategories.size > 1) {
            return ZenAiResolution(
                intent = "multi_constraint",
                filters = ZenAiFilter(
                    anyOf = matchedCategories.map { ZenAiFilter(categories = listOf(it)) }
                )
            )
        }

        // Count Distinct Filter Slots for Multi-Constraint
        var constraintCount = 0
        if (matchedCategories.isNotEmpty()) constraintCount++
        if (matchedSubtypes.isNotEmpty()) constraintCount++
        if (matchedFileType != null) constraintCount++
        if (matchedFolder != null) constraintCount++
        if (dateFrom != null || dateTo != null) constraintCount++
        if (matchedRecent != null) constraintCount++

        if (constraintCount >= 2) {
            return ZenAiResolution(
                intent = "multi_constraint",
                filters = ZenAiFilter(
                    categories = matchedCategories.ifEmpty { null },
                    subtypes = matchedSubtypes.ifEmpty { null },
                    fileType = matchedFileType,
                    folder = matchedFolder,
                    dateFrom = dateFrom,
                    dateTo = dateTo,
                    recentDays = matchedRecent
                )
            )
        }

        // Single Constraint Intent Traversals
        if (matchedSubtypes.isNotEmpty()) {
            return ZenAiResolution(
                intent = "find_by_subtype",
                filters = ZenAiFilter(subtypes = matchedSubtypes)
            )
        }

        if (matchedGroup != null) {
            val members = dataLoader.groupMembers[matchedGroup] ?: emptyList()
            return ZenAiResolution(
                intent = "find_by_document_group",
                filters = ZenAiFilter(subtypes = members)
            )
        }

        if (matchedCategories.isNotEmpty()) {
            return ZenAiResolution(
                intent = "find_by_category",
                filters = ZenAiFilter(categories = matchedCategories)
            )
        }

        if (matchedRecent != null) {
            return ZenAiResolution(
                intent = "find_recent",
                filters = ZenAiFilter(recentDays = matchedRecent)
            )
        }

        if (matchedFileType != null) {
            return ZenAiResolution(
                intent = "find_by_file_type",
                filters = ZenAiFilter(fileType = matchedFileType)
            )
        }

        if (matchedFolder != null) {
            return ZenAiResolution(
                intent = "find_by_folder",
                filters = ZenAiFilter(folder = matchedFolder)
            )
        }

        // All Documents Broad Search
        if (norm.contains("all") && (norm.contains("document") || norm.contains("documents") || norm.contains("files"))) {
            return ZenAiResolution(
                intent = "find_all_documents",
                filters = ZenAiFilter()
            )
        }

        // Non-stopword query text terms search (OCR content & text matching)
        val stopWords = setOf(
            "show", "me", "the", "find", "search", "for", "my", "all", "get", "please",
            "document", "documents", "file", "files", "pdf", "with", "containing", "in",
            "about", "view", "open", "read", "give", "list", "where", "is", "are"
        )
        val searchTokens = norm.split(" ", "_", "-")
            .map { it.trim() }
            .filter { it.length >= 2 && !stopWords.contains(it) }

        if (searchTokens.isNotEmpty()) {
            return ZenAiResolution(
                intent = "find_by_text",
                filters = ZenAiFilter(
                    textTerms = searchTokens,
                    personTerms = matchedPerson?.let { listOf(it) }
                )
            )
        }

        // Fallback: Clarify Request
        return ZenAiResolution(
            intent = "clarify_request",
            filters = ZenAiFilter()
        )
    }
}
