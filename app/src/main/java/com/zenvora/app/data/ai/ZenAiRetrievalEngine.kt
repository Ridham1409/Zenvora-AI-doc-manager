package com.zenvora.app.data.ai

import com.zenvora.app.core.ai.ChecklistProposal
import com.zenvora.app.core.ai.DocumentChecklistEngine
import com.zenvora.app.core.ai.DocumentQaEngine
import com.zenvora.app.core.ai.QaIntent
import com.zenvora.app.core.ai.RequirementType
import com.zenvora.app.core.ai.ZenAiDataLoader
import com.zenvora.app.core.ai.ZenAiDocItem
import com.zenvora.app.core.ai.ZenAiDocumentRetriever
import com.zenvora.app.core.ai.ZenAiFilter
import com.zenvora.app.core.ai.ZenAiIntentResolver
import com.zenvora.app.core.util.DispatcherProvider
import com.zenvora.app.data.local.db.dao.CategoryDao
import com.zenvora.app.data.local.db.dao.DocumentDao
import com.zenvora.app.data.local.db.dao.FolderDao
import com.zenvora.app.data.local.db.entity.DocumentEntity
import com.zenvora.app.data.local.db.entity.FolderEntity
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

data class ZenAiMatchedDoc(
    val document: DocumentEntity,
    val score: Float,
    val matchReason: String,
    val ocrSnippet: String? = null
)

data class ZenAiResponse(
    val query: String,
    val replyText: String,
    val matchedDocuments: List<ZenAiMatchedDoc>,
    val suggestedFollowUps: List<String>,
    val isUncertain: Boolean = false,
    val checklistProposal: ChecklistProposal? = null,
    val isCloudAiUsed: Boolean = false,
    val clarificationOptions: List<String> = emptyList()
)

/**
 * Advanced Document Intelligence & Retrieval Pipeline.
 * Integrates Document Taxonomy, OCR Classification Rules, Personal Document QA,
 * AI Document Checklists, and deterministic ranking with privacy-preserving cloud enhancement.
 */
@Singleton
class ZenAiRetrievalEngine @Inject constructor(
    private val documentDao: DocumentDao,
    private val categoryDao: CategoryDao,
    private val folderDao: FolderDao,
    private val resolver: ZenAiIntentResolver,
    private val retriever: ZenAiDocumentRetriever,
    private val dataLoader: ZenAiDataLoader,
    private val qaEngine: DocumentQaEngine?,
    private val checklistEngine: DocumentChecklistEngine?,
    private val dispatchers: DispatcherProvider
) {

    constructor(
        documentDao: DocumentDao,
        categoryDao: CategoryDao,
        folderDao: FolderDao,
        resolver: ZenAiIntentResolver,
        retriever: ZenAiDocumentRetriever,
        dataLoader: ZenAiDataLoader,
        dispatchers: DispatcherProvider
    ) : this(
        documentDao = documentDao,
        categoryDao = categoryDao,
        folderDao = folderDao,
        resolver = resolver,
        retriever = retriever,
        dataLoader = dataLoader,
        qaEngine = null,
        checklistEngine = null,
        dispatchers = dispatchers
    )

    fun preWarm() {
        try {
            dataLoader.ensureLoadedWithDefaults()
        } catch (_: Exception) {
            // Safe fallback
        }
    }

    suspend fun query(userQuery: String, scopedDocument: DocumentEntity? = null): ZenAiResponse = withContext(dispatchers.default) {
        val rawQuery = userQuery.trim()
        if (rawQuery.isBlank()) {
            return@withContext ZenAiResponse(
                query = userQuery,
                replyText = if (scopedDocument != null) {
                    "Ask me anything about \"${scopedDocument.displayName}\", such as key dates, reference numbers, or a summary."
                } else {
                    "How can I help you find your documents today? Try asking for your licence, marksheets, or bills."
                },
                matchedDocuments = if (scopedDocument != null) listOf(
                    ZenAiMatchedDoc(
                        document = scopedDocument,
                        score = 100f,
                        matchReason = "Active opened document",
                        ocrSnippet = scopedDocument.extractedText?.take(150)
                    )
                ) else emptyList(),
                suggestedFollowUps = if (scopedDocument != null) {
                    listOf("Summarize this document", "What is the document number?", "What is the expiry date?")
                } else {
                    listOf(
                        "Show my identity documents",
                        "Show all my certificates",
                        "Show recent documents",
                        "Show my bank documents"
                    )
                }
            )
        }

        // Strict Document Scoping: When opened from a specific document, scope context ONLY to that document!
        if (scopedDocument != null) {
            if (qaEngine != null) {
                val qaAnswer = qaEngine.answerQuestion(rawQuery, scopedDocument = scopedDocument)
                return@withContext ZenAiResponse(
                    query = userQuery,
                    replyText = qaAnswer.replyText,
                    matchedDocuments = listOf(
                        ZenAiMatchedDoc(
                            document = scopedDocument,
                            score = 100f,
                            matchReason = "Active opened document",
                            ocrSnippet = scopedDocument.extractedText?.take(150)
                        )
                    ),
                    suggestedFollowUps = qaAnswer.suggestedFollowUps,
                    isUncertain = qaAnswer.needsClarification,
                    isCloudAiUsed = qaAnswer.isCloudAiUsed
                )
            }
        }

        val normalizedQuery = rawQuery.lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()

        val isCloud = qaEngine?.isCloudConfigured == true

        // 1. Check conversational intents (Greetings, Capabilities, Time, Date, Privacy)
        if (!isCloud) {
            val conversationalResponse = checkConversationalIntent(rawQuery, normalizedQuery)
            if (conversationalResponse != null) {
                return@withContext conversationalResponse
            }
        }

        // 2. Check Document Checklist Intent (e.g. "I am applying for driving licence, what documents do I need?")
        if (checklistEngine != null && checklistEngine.isChecklistQuery(rawQuery)) {
            val proposal = checklistEngine.generateChecklist(rawQuery)
            val replyText = proposal.customAiResponseText ?: run {
                val replyBuilder = StringBuilder()
                replyBuilder.append("📋 **${proposal.title}** (${proposal.jurisdiction})\n\n")
                replyBuilder.append("Required documents:\n")
                proposal.items.forEach { item ->
                    val statusEmoji = if (item.isPresentInLibrary) "✅" else "⚠️"
                    val reqTag = if (item.requirementType == RequirementType.MANDATORY) "[Mandatory]" else "[Optional]"
                    replyBuilder.append("$statusEmoji **${item.name}** $reqTag\n")
                    if (item.isPresentInLibrary && item.matchedDocument != null) {
                        replyBuilder.append("   └ Available in library: “${item.matchedDocument.displayName}”\n")
                    } else {
                        replyBuilder.append("   └ Missing from library\n")
                    }
                }
                if (proposal.matchingDocumentsToCopy.isNotEmpty()) {
                    replyBuilder.append("\nWould you like me to create a folder named “${proposal.suggestedFolderName}” and copy ${proposal.matchingDocumentsToCopy.size} matching document(s) into it? Your originals will be preserved.")
                }
                replyBuilder.toString().trim()
            }

            val matchedDocs = proposal.matchingDocumentsToCopy.map { doc ->
                ZenAiMatchedDoc(
                    document = doc,
                    score = 100f,
                    matchReason = "Checklist match for ${proposal.purpose}",
                    ocrSnippet = doc.extractedText?.take(100)
                )
            }

            return@withContext ZenAiResponse(
                query = userQuery,
                replyText = replyText,
                matchedDocuments = matchedDocs,
                suggestedFollowUps = if (proposal.matchingDocumentsToCopy.isNotEmpty()) {
                    listOf("Confirm & Copy to Folder", "Check missing documents")
                } else {
                    listOf("Scan missing document", "Import document")
                },
                checklistProposal = proposal,
                isCloudAiUsed = proposal.customAiResponseText != null
            )
        }

        val allDocs = documentDao.getAllDocumentsSync()

        // 3. Check Personal Document Question Answering (e.g. Expiry Date, Issue Date, Ref No, or Cloud AI QA)
        if (qaEngine != null) {
            val parsedQaIntent = qaEngine.parseIntent(rawQuery)
            val hasQuestionIndicator = rawQuery.contains("?") ||
                    rawQuery.lowercase(Locale.ROOT).split(Regex("\\s+")).any {
                        it in listOf("what", "when", "how", "who", "where", "kya", "kab", "kare", "su", "su?", "kya?", "date", "expiry", "expire", "validity")
                    }
            val isExplicitQuestion = parsedQaIntent !is QaIntent.GeneralDocumentQuestion ||
                    hasQuestionIndicator ||
                    (isCloud && (allDocs.isEmpty() || isConversationalOrGeneralQuery(normalizedQuery)))

            if (isExplicitQuestion) {
                val qaAnswer = qaEngine.answerQuestion(rawQuery)
                val matchedDocs = if (qaAnswer.sourceDocument != null) {
                    listOf(
                        ZenAiMatchedDoc(
                            document = qaAnswer.sourceDocument,
                            score = 100f,
                            matchReason = "Source document for answer",
                            ocrSnippet = qaAnswer.structuredData?.expiryDate?.let { "Expiry: $it" }
                                ?: qaAnswer.sourceDocument.extractedText?.take(120)
                        )
                    )
                } else {
                    qaAnswer.candidateDocuments.map { doc ->
                        ZenAiMatchedDoc(
                            document = doc,
                            score = 90f,
                            matchReason = "Matching candidate document",
                            ocrSnippet = doc.extractedText?.take(120)
                        )
                    }
                }

                return@withContext ZenAiResponse(
                    query = userQuery,
                    replyText = qaAnswer.replyText,
                    matchedDocuments = matchedDocs,
                    suggestedFollowUps = if (qaAnswer.suggestedFollowUps.isNotEmpty()) {
                        qaAnswer.suggestedFollowUps
                    } else if (qaAnswer.sourceDocument != null) {
                        listOf("Open ${qaAnswer.sourceDocument.displayName}")
                    } else {
                        listOf("Scan a document", "Import document")
                    },
                    isUncertain = qaAnswer.needsClarification,
                    isCloudAiUsed = qaAnswer.isCloudAiUsed,
                    clarificationOptions = qaAnswer.clarificationOptions
                )
            }
        }
        if (allDocs.isEmpty()) {
            return@withContext ZenAiResponse(
                query = userQuery,
                replyText = "Your document library is currently empty. Please import or scan documents first, and I will index and organize them for you.",
                matchedDocuments = emptyList(),
                suggestedFollowUps = emptyList()
            )
        }

        // 2. Resolve Intent using rule-based offline resolver
        val resolution = resolver.resolve(rawQuery)

        val allFolders = try { folderDao.getAllFoldersSync() } catch (_: Exception) { emptyList() }
        val folderMap = allFolders.associateBy { it.id }

        // 3. Map Room DocumentEntity instances to ZenAiDocItem
        val docMap = allDocs.associateBy { it.id }
        val candidateDocItems = allDocs.map { toZenAiDocItem(it, folderMap) }

        // 4. Retrieve documents using Hard Category Isolation and Deterministic 7-Level Ranking
        val retrievalResult = retriever.retrieve(resolution, candidateDocItems)

        // 5. Map retrieved results back to ZenAiMatchedDoc for UI rendering
        val matchedDocs = retrievalResult.documents.mapNotNull { docItem ->
            val originalEntity = docMap[docItem.id] ?: return@mapNotNull null
            val matchReason = buildMatchReason(resolution.intent, docItem, resolution.filters)
            val snippet = if (!originalEntity.extractedText.isNullOrBlank()) {
                val searchToken = resolution.filters.textTerms?.firstOrNull()
                    ?: resolution.filters.nameTerms?.firstOrNull()
                if (searchToken != null) {
                    extractOcrSnippet(originalEntity.extractedText, searchToken)
                } else {
                    originalEntity.extractedText.take(120).trim() + "…"
                }
            } else null

            ZenAiMatchedDoc(
                document = originalEntity,
                score = 100f,
                matchReason = matchReason,
                ocrSnippet = snippet
            )
        }

        ZenAiResponse(
            query = userQuery,
            replyText = retrievalResult.replyText,
            matchedDocuments = matchedDocs,
            suggestedFollowUps = retrievalResult.suggestedFollowUps,
            isUncertain = retrievalResult.isUncertain
        )
    }

    private fun toZenAiDocItem(doc: DocumentEntity, folderMap: Map<String, FolderEntity> = emptyMap()): ZenAiDocItem {
        val fileType = when {
            doc.mimeType.contains("pdf", ignoreCase = true) || doc.displayName.endsWith(".pdf", ignoreCase = true) -> "pdf"
            doc.mimeType.contains("png", ignoreCase = true) || doc.displayName.endsWith(".png", ignoreCase = true) -> "png"
            else -> "jpg"
        }

        val dateStr = try {
            Instant.ofEpochMilli(if (doc.modifiedAt > 0) doc.modifiedAt else doc.createdAt)
                .atZone(ZoneId.systemDefault())
                .toLocalDate()
                .toString()
        } catch (e: Exception) {
            "2026-10-01"
        }

        // Infer subtype from displayName if possible
        val normName = doc.displayName.lowercase()
        var sub = "unclassified"
        for ((phrase, subId) in dataLoader.subtypeWords) {
            if (normName.contains(phrase)) {
                val parts = subId.split(".")
                if (parts.size == 2) {
                    sub = parts[1]
                    break
                }
            }
        }

        val folderName = doc.folderId?.let { folderMap[it]?.name } ?: "Documents"

        // Determine person hint from folder name, document displayName, or root placement
        val personHint = run {
            val lowerFolder = folderName.lowercase()
            val lowerName = normName
            when {
                lowerFolder.contains("papa") || lowerName.contains("papa") -> "papa"
                lowerFolder.contains("father") || lowerName.contains("father") -> "father"
                lowerFolder.contains("mom") || lowerName.contains("mom") ||
                lowerFolder.contains("mother") || lowerName.contains("mother") ||
                lowerFolder.contains("mummy") || lowerName.contains("mummy") -> "mom"
                lowerFolder.contains("brother") || lowerName.contains("brother") ||
                lowerFolder.contains("bhai") || lowerName.contains("bhai") -> "brother"
                lowerFolder.contains("sister") || lowerName.contains("sister") ||
                lowerFolder.contains("ben") || lowerName.contains("ben") -> "sister"
                lowerFolder.contains("wife") || lowerName.contains("wife") ||
                lowerFolder.contains("patni") || lowerName.contains("patni") -> "wife"
                lowerFolder.contains("husband") || lowerName.contains("husband") ||
                lowerFolder.contains("pati") || lowerName.contains("pati") -> "husband"
                lowerFolder.contains("personal") || lowerFolder.contains("me") || lowerFolder.contains("my") -> "self"
                doc.folderId == null -> "self"
                else -> lowerFolder
            }
        }

        return ZenAiDocItem(
            id = doc.id,
            filename = doc.displayName,
            category = doc.categoryId,
            subtype = sub,
            folder = folderName,
            fileType = fileType,
            modifiedAt = dateStr,
            ocrText = doc.extractedText ?: "",
            favorite = doc.isFavorite,
            needsReview = doc.processingStatus.equals("NEEDS_REVIEW", ignoreCase = true) || doc.categoryId == "other",
            personHint = personHint,
            classificationSource = "filename"
        )
    }

    private fun buildMatchReason(intent: String, doc: ZenAiDocItem, filters: ZenAiFilter): String {
        return when (intent) {
            "find_by_subtype" -> "Subtype: ${doc.subtype.replace('_', ' ').replaceFirstChar { it.uppercase() }}"
            "find_by_category" -> "Category: ${doc.category.replaceFirstChar { it.uppercase() }}"
            "find_by_document_group" -> "Group match: ${doc.subtype.replace('_', ' ').replaceFirstChar { it.uppercase() }}"
            "find_for_person" -> "Person matched for ${doc.subtype.replace('_', ' ')}"
            "find_by_name" -> "Filename matches terms"
            "find_by_text" -> "OCR content contains keyword"
            "find_favorites" -> "Starred favorite"
            "find_recent" -> "Recently modified"
            "find_needs_review" -> "Flagged for review"
            "find_by_folder" -> "Located in folder ${doc.folder}"
            "find_by_file_type" -> "${doc.fileType.uppercase()} file"
            else -> "Category: ${doc.category.replaceFirstChar { it.uppercase() }}"
        }
    }

    private fun extractOcrSnippet(fullText: String, keyword: String): String {
        val index = fullText.indexOf(keyword, ignoreCase = true)
        if (index == -1) {
            return fullText.take(120).trim() + "…"
        }
        val start = (index - 40).coerceAtLeast(0)
        val end = (index + keyword.length + 50).coerceAtMost(fullText.length)
        val snippet = fullText.substring(start, end).replace("\n", " ").trim()
        val prefix = if (start > 0) "…" else ""
        val suffix = if (end < fullText.length) "…" else ""
        return "$prefix$snippet$suffix"
    }

    private fun isConversationalOrGeneralQuery(normalizedQuery: String): Boolean {
        val q = normalizedQuery.trim()
        val tokens = q.split(Regex("\\s+"))
        val greetingWords = listOf("hello", "hi", "hey", "namaste", "kem", "cho", "kemcho", "kem6o", "su", "good", "morning", "afternoon", "evening", "greetings")
        val conversationalPhrases = listOf("who are you", "what can you do", "help", "how are you", "api", "openrouter", "xpeartz", "expert", "experts", "zen", "tame", "kon")
        return tokens.any { it in greetingWords } || conversationalPhrases.any { q.contains(it) }
    }

    internal fun checkConversationalIntent(rawQuery: String, normalizedQuery: String): ZenAiResponse? {
        val q = normalizedQuery.trim()

        // 1. Greetings
        if (q in listOf("hello", "hi", "hey", "namaste", "kem cho", "good morning", "good afternoon", "good evening", "greetings") ||
            q.startsWith("hello ") || q.startsWith("hi ") || q.startsWith("hey ")
        ) {
            return ZenAiResponse(
                query = rawQuery,
                replyText = "Hi! How can I help you with your documents?",
                matchedDocuments = emptyList(),
                suggestedFollowUps = listOf(
                    "Show my identity documents",
                    "Show my recent documents",
                    "What can you do?"
                ),
                isUncertain = false
            )
        }

        // 2. Capabilities & Help
        if (q.contains("what can you do") || q.contains("what do you do") || q.contains("who are you") ||
            q == "help" || q == "capabilities" || q == "features" || q.contains("how can you help") || q.contains("how to use")
        ) {
            return ZenAiResponse(
                query = rawQuery,
                replyText = "I can help you find, search, and organize your documents on this device:\n" +
                        "• Find files by category (Identity, Education, Finance, Business, Certificates, Other)\n" +
                        "• Search by specific subtype (Driving license, PAN card, Marksheet, Passbook)\n" +
                        "• Search by text content inside documents\n" +
                        "• View your latest files (e.g. \"Show recent documents\")\n\n" +
                        "Your document scans and files stay private on your device.",
                matchedDocuments = emptyList(),
                suggestedFollowUps = listOf(
                    "Show my identity documents",
                    "Show recent documents",
                    "Show bank documents"
                ),
                isUncertain = false
            )
        }

        // 3. Local Date
        if ((q.contains("date") && (q.contains("today") || q.contains("current") || q.contains("what") || q.contains("tell"))) ||
            q == "date" || q.contains("todays date") || q.contains("today s date")
        ) {
            val dateStr = java.text.SimpleDateFormat("EEEE, MMMM d, yyyy", Locale.getDefault()).format(java.util.Date())
            return ZenAiResponse(
                query = rawQuery,
                replyText = "Today's date is $dateStr.",
                matchedDocuments = emptyList(),
                suggestedFollowUps = listOf(
                    "Show my recent documents",
                    "What time is it?",
                    "Show my certificates"
                ),
                isUncertain = false
            )
        }

        // 4. Local Time
        if ((q.contains("time") && (q.contains("what") || q.contains("current") || q.contains("tell") || q.contains("now"))) ||
            q == "time" || q.contains("whats the time") || q.contains("what s the time")
        ) {
            val timeStr = java.text.SimpleDateFormat("h:mm a", Locale.getDefault()).format(java.util.Date())
            return ZenAiResponse(
                query = rawQuery,
                replyText = "The current time is $timeStr.",
                matchedDocuments = emptyList(),
                suggestedFollowUps = listOf(
                    "Show my recent documents",
                    "What is today's date?",
                    "Show my identity documents"
                ),
                isUncertain = false
            )
        }

        // 5. Privacy & Offline status
        if (q.contains("privacy") || q.contains("is this private") || q.contains("is my data safe") ||
            q.contains("where are files stored") || q.contains("is it offline")
        ) {
            return ZenAiResponse(
                query = rawQuery,
                replyText = "Zenvora prioritizes your privacy. Your documents and files are stored privately on your device and are never sold or shared without your permission.",
                matchedDocuments = emptyList(),
                suggestedFollowUps = listOf(
                    "Show my identity documents",
                    "Show my recent documents",
                    "What can you do?"
                ),
                isUncertain = false
            )
        }

        return null
    }
}
