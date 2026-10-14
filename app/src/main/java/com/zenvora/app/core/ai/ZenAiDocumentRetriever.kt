package com.zenvora.app.core.ai

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 100% On-Device Document Filtering, Category-Isolated Retrieval,
 * Deterministic Ranking, and Template Response Generation.
 */
@Singleton
class ZenAiDocumentRetriever @Inject constructor(
    private val dataLoader: ZenAiDataLoader
) {

    private var customReferenceDate: LocalDate? = null

    var referenceDate: LocalDate
        get() = customReferenceDate ?: getSafeToday()
        set(value) {
            customReferenceDate = value
        }

    private fun getSafeToday(): LocalDate {
        return try {
            LocalDate.now()
        } catch (_: Exception) {
            try {
                LocalDate.now(java.time.ZoneId.of("UTC"))
            } catch (_: Exception) {
                LocalDate.of(2026, 1, 1)
            }
        }
    }

    fun matchesFilter(doc: ZenAiDocItem, filter: ZenAiFilter): Boolean {
        if (!filter.anyOf.isNullOrEmpty()) {
            return filter.anyOf.any { matchesFilter(doc, it) }
        }

        // Hard Category Isolation
        if (!filter.categories.isNullOrEmpty()) {
            if (doc.category !in filter.categories) return false
        }

        // Subtypes Isolation
        if (!filter.subtypes.isNullOrEmpty()) {
            val fullSubtype = "${doc.category}.${doc.subtype}"
            if (fullSubtype !in filter.subtypes) return false
        }

        // File Type Filter
        if (filter.fileType != null) {
            if (!doc.fileType.equals(filter.fileType, ignoreCase = true)) return false
        }

        // Folder Filter
        if (filter.folder != null) {
            val inFolder = doc.folder.equals(filter.folder, ignoreCase = true) ||
                    doc.folder.startsWith("${filter.folder}/", ignoreCase = true)
            if (!inFolder) return false
        }

        // Date Range Filters
        val docDate = try {
            LocalDate.parse(doc.modifiedAt)
        } catch (e: Exception) {
            null
        }

        if (filter.dateFrom != null && docDate != null) {
            val fromDate = try { LocalDate.parse(filter.dateFrom) } catch (_: Exception) { null }
            if (fromDate != null && docDate.isBefore(fromDate)) return false
        }

        if (filter.dateTo != null && docDate != null) {
            val toDate = try { LocalDate.parse(filter.dateTo) } catch (_: Exception) { null }
            if (toDate != null && docDate.isAfter(toDate)) return false
        }

        // Recent Days Window
        if (filter.recentDays != null && docDate != null) {
            val diff = ChronoUnit.DAYS.between(docDate, referenceDate)
            if (diff < 0 || diff > filter.recentDays) return false
        }

        // Favorite Filter
        if (filter.favorite != null) {
            if (doc.favorite != filter.favorite) return false
        }

        // Needs Review Filter
        if (filter.needsReview != null) {
            if (doc.needsReview != filter.needsReview) return false
        }

        // Filename Normalized Terms
        val normName = doc.filename.lowercase().replace("_", " ")
        if (!filter.nameTerms.isNullOrEmpty()) {
            for (term in filter.nameTerms) {
                if (!normName.contains(term.lowercase())) return false
            }
        }

        // OCR Text Terms (checked in OCR text or filename for resilient retrieval)
        val normOcr = doc.ocrText.lowercase()
        if (!filter.textTerms.isNullOrEmpty()) {
            val hasHit = filter.textTerms.any { term ->
                val t = term.lowercase()
                normOcr.contains(t) || normName.contains(t)
            }
            if (!hasHit) return false
        }

        // Person Terms (Checked in normalized filename, OCR text, folder name, or personHint)
        if (!filter.personTerms.isNullOrEmpty()) {
            for (term in filter.personTerms) {
                val t = term.lowercase()
                val found = if (t == "my" || t == "self" || t == "mine") {
                    // "My" documents: folder is NOT another person's folder
                    val otherPersonFolder = listOf("papa", "father", "dad", "mom", "mother", "mummy", "brother", "bhai", "sister", "ben", "wife", "patni", "husband", "pati")
                        .any { doc.folder.lowercase().contains(it) }
                    !otherPersonFolder
                } else {
                    normName.contains(t) || normOcr.contains(t) || doc.folder.lowercase().contains(t) || (doc.personHint?.lowercase()?.contains(t) == true)
                }
                if (!found) return false
            }
        }

        return true
    }

    /**
     * Executes retrieval over the candidate document set according to resolution and hard filters.
     */
    fun retrieve(
        resolution: ZenAiResolution,
        candidateDocs: List<ZenAiDocItem>
    ): ZenAiRetrievalResult {
        dataLoader.ensureLoadedWithDefaults()

        when (resolution.intent) {
            "unsupported_domain_request" -> {
                val domain = resolution.matchedDomain ?: "The requested"
                val reply = "${domain.replaceFirstChar { it.uppercase() }} documents are not part of our supported categories. " +
                        "Zen AI currently organizes documents into Identity, Education, Finance, Business, Certificates, and Other. " +
                        "You can search by text or filename instead."
                return ZenAiRetrievalResult(
                    intent = resolution.intent,
                    documents = emptyList(),
                    replyText = reply,
                    suggestedFollowUps = listOf(
                        "Search text in documents",
                        "Show all my documents",
                        "Show recent documents"
                    )
                )
            }

            "explain_category" -> {
                val reply = "Bank passbooks and bank statements are categorized under Finance because they record banking transactions and financial history. " +
                        "Although a passbook often displays your name, address, or Aadhaar number, its primary purpose is a financial record. " +
                        "Aadhaar cards, PAN cards, and driving licenses remain strictly categorized under Identity."
                return ZenAiRetrievalResult(
                    intent = resolution.intent,
                    documents = emptyList(),
                    replyText = reply,
                    suggestedFollowUps = listOf(
                        "Show my identity documents",
                        "Show bank documents",
                        "Show tax documents"
                    )
                )
            }

            "clarify_request" -> {
                val reply = "Could you please specify which category or document you are looking for? " +
                        "You can ask for Identity proofs, Education marksheets, Bank documents, Tax records, or search by text."
                return ZenAiRetrievalResult(
                    intent = resolution.intent,
                    documents = emptyList(),
                    replyText = reply,
                    suggestedFollowUps = listOf(
                        "Show my identity documents",
                        "Show my bank documents",
                        "Show recent documents",
                        "Show all my documents"
                    )
                )
            }

            "count_documents" -> {
                val total = candidateDocs.size
                val reply = "You have $total document${if (total != 1) "s" else ""} in your library."
                val sorted = candidateDocs.sortedWith(
                    compareByDescending<ZenAiDocItem> { it.modifiedAt }.thenBy { it.filename.lowercase() }
                )
                return ZenAiRetrievalResult(
                    intent = resolution.intent,
                    documents = sorted,
                    replyText = reply,
                    suggestedFollowUps = listOf(
                        "Show my identity documents",
                        "Show recent documents",
                        "Show documents that need review"
                    )
                )
            }

            "find_all_documents" -> {
                val sorted = candidateDocs.sortedWith(
                    compareByDescending<ZenAiDocItem> { it.modifiedAt }.thenBy { it.filename.lowercase() }
                )
                val reply = "Here are all ${sorted.size} documents currently stored on your device, organized by recent updates."
                return ZenAiRetrievalResult(
                    intent = resolution.intent,
                    documents = sorted,
                    replyText = reply,
                    suggestedFollowUps = listOf(
                        "Show my identity documents",
                        "Show my favorites",
                        "Show recent documents"
                    )
                )
            }

            else -> {
                // Filter matching documents with hard category isolation
                val matched = candidateDocs.filter { doc ->
                    matchesFilter(doc, resolution.filters)
                }

                // Deterministic 7-Level Ranking:
                // 1. Exact subtype match
                // 2. Filename term hits
                // 3. OCR term hits
                // 4. Folder match
                // 5. Favorite first
                // 6. Modified date descending
                // 7. Filename ascending
                val sorted = matched.sortedWith(
                    compareByDescending<ZenAiDocItem> { doc ->
                        val persons = resolution.filters.personTerms
                        if (!persons.isNullOrEmpty()) {
                            val target = persons.first().lowercase()
                            if (target == "my" || target == "self" || target == "mine") {
                                if (doc.folder.equals("Documents", ignoreCase = true) || doc.personHint == "self") 2 else 1
                            } else {
                                if (doc.folder.lowercase().contains(target) || doc.personHint?.lowercase()?.contains(target) == true) 3
                                else if (doc.filename.lowercase().contains(target)) 2
                                else 1
                            }
                        } else 0
                    }.thenByDescending { doc ->
                        val sub = resolution.filters.subtypes
                        if (sub != null && "${doc.category}.${doc.subtype}" in sub) 1 else 0
                    }.thenByDescending { doc ->
                        val terms = resolution.filters.nameTerms
                        if (terms != null) {
                            val normName = doc.filename.lowercase().replace("_", " ")
                            terms.count { normName.contains(it) }
                        } else 0
                    }.thenByDescending { doc ->
                        val terms = resolution.filters.textTerms
                        if (terms != null) {
                            val normOcr = doc.ocrText.lowercase()
                            val normName = doc.filename.lowercase()
                            terms.count { normOcr.contains(it) || normName.contains(it) }
                        } else 0
                    }.thenByDescending { doc ->
                        val folder = resolution.filters.folder
                        if (folder != null && doc.folder.equals(folder, ignoreCase = true)) 1 else 0
                    }.thenByDescending { doc ->
                        doc.modifiedAt
                    }.thenByDescending { doc ->
                        if (doc.favorite) 1 else 0
                    }.thenBy { doc ->
                        doc.filename.lowercase()
                    }
                )

                val reply = if (sorted.isEmpty()) {
                    "No documents found matching your query."
                } else {
                    "Found ${sorted.size} document${if (sorted.size != 1) "s" else ""} matching your request."
                }

                return ZenAiRetrievalResult(
                    intent = resolution.intent,
                    documents = sorted,
                    replyText = reply,
                    suggestedFollowUps = if (sorted.isEmpty()) {
                        listOf(
                            "Show all my documents",
                            "Show recent documents",
                            "Show documents that need review"
                        )
                    } else {
                        listOf(
                            "Show recent documents",
                            "Show all my documents"
                        )
                    }
                )
            }
        }
    }
}
