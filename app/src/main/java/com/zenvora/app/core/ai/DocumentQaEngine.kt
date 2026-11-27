package com.zenvora.app.core.ai

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import com.zenvora.app.core.ai.model.StructuredDocumentData
import com.zenvora.app.core.ai.openrouter.OpenRouterClient
import com.zenvora.app.core.ai.openrouter.OpenRouterConfig
import com.zenvora.app.core.ai.openrouter.OpenRouterMessage
import com.zenvora.app.core.ai.openrouter.OpenRouterResult
import com.zenvora.app.core.util.DispatcherProvider
import com.zenvora.app.data.local.db.dao.DocumentDao
import com.zenvora.app.data.local.db.entity.DocumentEntity
import kotlinx.coroutines.withContext
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

sealed class QaIntent {
    data class QueryExpiryDate(val targetDocType: String) : QaIntent()
    data class QueryIssueDate(val targetDocType: String) : QaIntent()
    data class QueryReferenceNumber(val targetDocType: String) : QaIntent()
    data class QueryDocumentSearch(val queryTerms: List<String>) : QaIntent()
    data class QueryChecklist(val purpose: String, val jurisdiction: String? = null) : QaIntent()
    data class QueryRegulatoryRule(val query: String) : QaIntent()
    data class GeneralDocumentQuestion(val query: String) : QaIntent()
}

data class QaAnswer(
    val replyText: String,
    val sourceDocument: DocumentEntity? = null,
    val structuredData: StructuredDocumentData? = null,
    val candidateDocuments: List<DocumentEntity> = emptyList(),
    val needsClarification: Boolean = false,
    val clarificationOptions: List<String> = emptyList(),
    val suggestedFollowUps: List<String> = emptyList(),
    val isCloudAiUsed: Boolean = false
)

@Singleton
class DocumentQaEngine private constructor(
    private val documentDao: DocumentDao,
    private val intelligenceEngine: DocumentIntelligenceEngine,
    private val openRouterClient: OpenRouterClient,
    private val openRouterConfig: OpenRouterConfig,
    private val dispatchers: DispatcherProvider,
    private val context: Context?,
    @Suppress("UNUSED_PARAMETER") dummy: Unit = Unit
) {
    @Inject
    constructor(
        documentDao: DocumentDao,
        intelligenceEngine: DocumentIntelligenceEngine,
        openRouterClient: OpenRouterClient,
        openRouterConfig: OpenRouterConfig,
        dispatchers: DispatcherProvider,
        @ApplicationContext context: Context
    ) : this(documentDao, intelligenceEngine, openRouterClient, openRouterConfig, dispatchers, context, Unit)

    constructor(
        documentDao: DocumentDao,
        intelligenceEngine: DocumentIntelligenceEngine,
        openRouterClient: OpenRouterClient,
        openRouterConfig: OpenRouterConfig,
        dispatchers: DispatcherProvider
    ) : this(documentDao, intelligenceEngine, openRouterClient, openRouterConfig, dispatchers, null, Unit)

    /**
     * Answers a natural-language question grounded in the user's local documents.
     */
    suspend fun answerQuestion(userQuery: String, scopedDocument: DocumentEntity? = null): QaAnswer = withContext(dispatchers.default) {
        val rawQuery = userQuery.trim()
        val detectedLanguage = detectLanguage(rawQuery)
        val intent = parseIntent(rawQuery)

        if (scopedDocument != null) {
            return@withContext handleScopedDocumentQuestion(rawQuery, detectedLanguage, scopedDocument, intent)
        }

        when (intent) {
            is QaIntent.QueryExpiryDate -> handleExpiryDateQuery(intent.targetDocType, detectedLanguage, rawQuery)
            is QaIntent.QueryIssueDate -> handleIssueDateQuery(intent.targetDocType, detectedLanguage, rawQuery)
            is QaIntent.QueryReferenceNumber -> handleReferenceNumberQuery(intent.targetDocType, detectedLanguage, rawQuery)
            is QaIntent.QueryRegulatoryRule -> handleRegulatoryRule(intent.query, detectedLanguage)
            is QaIntent.GeneralDocumentQuestion -> handleGeneralQuestion(rawQuery, detectedLanguage)
            else -> handleGeneralQuestion(rawQuery, detectedLanguage)
        }
    }

    private suspend fun handleScopedDocumentQuestion(
        rawQuery: String,
        language: DetectedLanguage,
        doc: DocumentEntity,
        intent: QaIntent
    ): QaAnswer = withContext(dispatchers.default) {
        val docText = doc.extractedText ?: ""
        val structured = intelligenceEngine.extractStructuredData(doc, useCloudAiIfAvailable = true)

        // 1. If asking specifically for Expiry Date
        if (intent is QaIntent.QueryExpiryDate || rawQuery.contains("expiry", ignoreCase = true) || rawQuery.contains("validity", ignoreCase = true) || rawQuery.contains("expire", ignoreCase = true)) {
            val exp = structured.expiryDate ?: Regex("""(?i)(?:valid\s+(?:till|to|thru|upto)|expiry|expires|validity)[:\s]*([0-9]{1,2}[/-][0-9]{1,2}[/-][0-9]{2,4}|[0-9]{1,2}\s+[A-Za-z]{3,9}\s+[0-9]{4})""")
                .find(docText)?.groupValues?.get(1)
            val reply = if (!exp.isNullOrBlank()) {
                when (language) {
                    DetectedLanguage.GUJARATI -> "${doc.displayName} ની સમાપ્તિ તારીખ **$exp** છે."
                    DetectedLanguage.ROMAN_GUJARATI -> "${doc.displayName} ni expiry date **$exp** che."
                    DetectedLanguage.HINDI -> "${doc.displayName} की समाप्ति तिथि **$exp** है।"
                    DetectedLanguage.ENGLISH -> "The expiry date for **${doc.displayName}** is **$exp**."
                }
            } else {
                when (language) {
                    DetectedLanguage.GUJARATI -> "${doc.displayName} માં કોઈ સમાપ્તિ તારીખ મળી નથી."
                    DetectedLanguage.ROMAN_GUJARATI -> "${doc.displayName} ma koi expiry date nathi mali."
                    DetectedLanguage.HINDI -> "${doc.displayName} में कोई समाप्ति तिथि नहीं मिली।"
                    DetectedLanguage.ENGLISH -> "No expiry date was specified or found in **${doc.displayName}**."
                }
            }
            return@withContext QaAnswer(
                replyText = reply,
                sourceDocument = doc,
                candidateDocuments = listOf(doc),
                structuredData = structured,
                suggestedFollowUps = listOf("Summarize this document", "What is the document number?")
            )
        }

        // 2. If asking specifically for Reference / ID / Number
        if (intent is QaIntent.QueryReferenceNumber || rawQuery.contains("number", ignoreCase = true) || rawQuery.contains("id", ignoreCase = true) || rawQuery.contains("pan", ignoreCase = true) || rawQuery.contains("aadhaar", ignoreCase = true)) {
            val ref = structured.referenceNumber ?: Regex("""(?i)(?:number|no\.?|id|pan|licence|license|reg)[:\s]*([A-Z0-9/-]{5,20})""")
                .find(docText)?.groupValues?.get(1)
            val reply = if (!ref.isNullOrBlank()) {
                "The reference / ID number for **${doc.displayName}** is **$ref**."
            } else {
                "No reference or ID number was detected in **${doc.displayName}**."
            }
            return@withContext QaAnswer(
                replyText = reply,
                sourceDocument = doc,
                candidateDocuments = listOf(doc),
                structuredData = structured,
                suggestedFollowUps = listOf("Summarize this document", "What is the expiry date?")
            )
        }

        // 3. General Question / Summary strictly scoped to this single document
        if (openRouterConfig.isConfigured) {
            val langPrompt = when (language) {
                DetectedLanguage.GUJARATI -> "Gujarati (ગુજરાતી)"
                DetectedLanguage.ROMAN_GUJARATI -> "Roman Gujarati (Gujlish)"
                DetectedLanguage.HINDI -> "Hindi (हिंदी)"
                DetectedLanguage.ENGLISH -> "English"
            }

            val textSnippet = if (docText.isNotBlank()) docText.take(6000) else "No text extracted from document."

            val systemPrompt = """
                You are Xpeartz, the AI document assistant for Zenvora.
                Respond naturally, politely, and helpfully.
                Current response language target: $langPrompt.
                
                CRITICAL SCOPE & PRIVACY RULE:
                You are strictly answering questions about ONE opened document: "${doc.displayName}" (Category: ${doc.categoryId}).
                You must NEVER mention, speculate about, or search other files in the user's library.
                Use ONLY the document content provided below:
                ---
                $textSnippet
                ---
                Instructions:
                1. If user asks to summarize, give a concise, well-structured bullet-point summary of this document.
                2. If user asks any question, answer strictly from this document's text.
                3. If the answer or requested information is NOT in this document, politely state that this information is not found in "${doc.displayName}".
            """.trimIndent()

            val result = openRouterClient.chatCompletion(
                messages = listOf(
                    OpenRouterMessage(role = "system", content = systemPrompt),
                    OpenRouterMessage(role = "user", content = rawQuery)
                ),
                temperature = 0.2
            )

            if (result is OpenRouterResult.Success) {
                return@withContext QaAnswer(
                    replyText = result.data.content,
                    sourceDocument = doc,
                    candidateDocuments = listOf(doc),
                    isCloudAiUsed = true,
                    suggestedFollowUps = listOf("Summarize document", "Check key dates")
                )
            }
        }

        // Offline Scoped Fallback
        val lowerText = docText.lowercase(Locale.ROOT)
        val queryTokens = rawQuery.lowercase(Locale.ROOT)
            .split(Regex("\\s+"))
            .filter { it.length >= 3 && it !in setOf("what", "when", "how", "this", "that", "the", "for", "and", "give", "show", "tell", "from", "with", "document") }

        if (rawQuery.contains("summarize", ignoreCase = true) || rawQuery.contains("summary", ignoreCase = true) || rawQuery.contains("about", ignoreCase = true)) {
            val summaryText = if (docText.isNotBlank()) {
                val lines = docText.lines().filter { it.isNotBlank() }.take(8)
                "📄 **Summary for ${doc.displayName}**:\n\n" + lines.joinToString("\n") { "• $it" }
            } else {
                "📄 **${doc.displayName}** is stored in your library (Category: ${doc.categoryId}). No digital text could be extracted."
            }
            return@withContext QaAnswer(
                replyText = summaryText,
                sourceDocument = doc,
                candidateDocuments = listOf(doc),
                suggestedFollowUps = listOf("Check expiry date", "Check reference number")
            )
        }

        val matchingSentences = if (queryTokens.isEmpty() || docText.isBlank()) emptyList() else {
            docText.split(Regex("(?<=[.!?\\n])\\s+"))
                .filter { sentence -> queryTokens.any { token -> sentence.contains(token, ignoreCase = true) } }
                .take(3)
        }

        val reply = if (matchingSentences.isNotEmpty()) {
            "From **${doc.displayName}**:\n\n" + matchingSentences.joinToString("\n\n") { "“${it.trim()}”" }
        } else {
            "I couldn't find information regarding “$rawQuery” in **${doc.displayName}**."
        }

        QaAnswer(
            replyText = reply,
            sourceDocument = doc,
            candidateDocuments = listOf(doc),
            suggestedFollowUps = listOf("Summarize this document", "Check expiry date")
        )
    }

    suspend fun handleExpiryDateQuery(
        targetDocType: String,
        language: DetectedLanguage,
        userQuery: String = ""
    ): QaAnswer = withContext(dispatchers.default) {
        val matchingDocs = findMatchingDocuments(targetDocType, userQuery)

        if (matchingDocs.isEmpty()) {
            val reply = when (language) {
                DetectedLanguage.GUJARATI -> "તમારી લાઇબ્રેરીમાં કોઈ $targetDocType મળ્યું નથી. કૃપા કરીને પહેલા તમારો દસ્તાવેજ સ્કેન અથવા ઇમ્પોર્ટ કરો."
                DetectedLanguage.ROMAN_GUJARATI -> "Tamari library ma koi $targetDocType maliyu nathi. Krupya kari ne pehla tamaro document scan athva import karo."
                DetectedLanguage.HINDI -> "आपकी लाइब्रेरी में कोई $targetDocType नहीं मिला। कृपया पहले अपना दस्तावेज़ स्कैन या आयात करें।"
                DetectedLanguage.ENGLISH -> "I couldn't find your $targetDocType in your library."
            }
            return@withContext QaAnswer(
                replyText = reply,
                suggestedFollowUps = listOf("Scan a document", "Import document")
            )
        }

        // If multiple documents found, inspect ALL of them and provide immediate answers directly!
        if (matchingDocs.size > 1) {
            val resultsWithDates = matchingDocs.map { doc ->
                val structured = intelligenceEngine.extractStructuredData(doc, useCloudAiIfAvailable = true)
                val ocrText = doc.extractedText ?: ""
                val ocrExp = structured.expiryDate ?: Regex("""(?i)(?:valid\s+(?:till|to|thru|upto)|expiry|expires|validity)[:\s]*([0-9]{1,2}[/-][0-9]{1,2}[/-][0-9]{2,4}|[0-9]{1,2}\s+[A-Za-z]{3,9}\s+[0-9]{4})""")
                    .find(ocrText)?.groupValues?.get(1)
                Triple(doc, structured, ocrExp)
            }

            val sb = StringBuilder()
            when (language) {
                DetectedLanguage.GUJARATI -> sb.append("મને તમારી લાઇબ્રેરીમાં ${matchingDocs.size} $targetDocType મળ્યા છે:\n\n")
                DetectedLanguage.ROMAN_GUJARATI -> sb.append("Mane tamari library ma ${matchingDocs.size} $targetDocType malya che:\n\n")
                DetectedLanguage.HINDI -> sb.append("आपकी लाइब्रेरी में ${matchingDocs.size} $targetDocType मिले हैं:\n\n")
                DetectedLanguage.ENGLISH -> sb.append("Here are the expiry details for your $targetDocType documents:\n\n")
            }

            for ((doc, structured, expDate) in resultsWithDates) {
                val expFormatted = if (!expDate.isNullOrBlank()) "**$expDate**" else "Not specified / Valid"
                val refInfo = if (!structured.referenceNumber.isNullOrBlank()) " (${structured.referenceNumber})" else ""
                sb.append("• **${doc.displayName}**$refInfo: $expFormatted\n")
            }

            val bestSource = resultsWithDates.firstOrNull { it.third != null }?.first ?: matchingDocs.first()

            return@withContext QaAnswer(
                replyText = sb.toString().trimEnd(),
                sourceDocument = bestSource,
                candidateDocuments = matchingDocs,
                needsClarification = false,
                clarificationOptions = matchingDocs.map { it.displayName },
                suggestedFollowUps = matchingDocs.map { "Open ${it.displayName}" }
            )
        }

        // Exactly one matching document found
        val singleDoc = matchingDocs.first()
        val structured = intelligenceEngine.extractStructuredData(singleDoc, useCloudAiIfAvailable = true)
        val ocrFallbackExpiry = if (structured.hasVerifiedExpiryDate) structured.expiryDate else {
            val text = singleDoc.extractedText ?: ""
            Regex("""(?i)(?:valid\s+(?:till|to|thru|upto)|expiry|expires|validity)[:\s]*([0-9]{1,2}[/-][0-9]{1,2}[/-][0-9]{2,4}|[0-9]{1,2}\s+[A-Za-z]{3,9}\s+[0-9]{4})""")
                .find(text)?.groupValues?.get(1)
        }

        if (!ocrFallbackExpiry.isNullOrBlank()) {
            val expiry = ocrFallbackExpiry
            val refInfo = if (!structured.referenceNumber.isNullOrBlank()) " (${structured.referenceNumber})" else ""
            val reply = when (language) {
                DetectedLanguage.GUJARATI -> "તમારું $targetDocType$refInfo **${formatDateNatural(expiry)}** ના રોજ expire થાય છે."
                DetectedLanguage.ROMAN_GUJARATI -> "Tamaru $targetDocType$refInfo **$expiry** na rooj expire thay che."
                DetectedLanguage.HINDI -> "आपका $targetDocType$refInfo **${formatDateNatural(expiry)}** को समाप्त (expire) होगा।"
                DetectedLanguage.ENGLISH -> "Your $targetDocType$refInfo expires on **$expiry**."
            }

            return@withContext QaAnswer(
                replyText = reply,
                sourceDocument = singleDoc,
                structuredData = structured,
                suggestedFollowUps = listOf("Open document", "Show document details", "Check issue date")
            )
        } else {
            // Document found, but expiry date could not be verified
            val reply = when (language) {
                DetectedLanguage.GUJARATI -> "મને તમારું $targetDocType (“${singleDoc.displayName}”) મળ્યું, પરંતુ તેમાં કોઈ માન્ય એક્સપાયરી ડેટ મળી નથી."
                DetectedLanguage.ROMAN_GUJARATI -> "Mane tamaru $targetDocType (“${singleDoc.displayName}”) maliyu, parantu tema koi valid expiry date mali nathi."
                DetectedLanguage.HINDI -> "मुझे आपका $targetDocType (“${singleDoc.displayName}”) मिला, लेकिन इसमें कोई समाप्ति तिथि (expiry date) नहीं मिली।"
                DetectedLanguage.ENGLISH -> "I found your $targetDocType (“${singleDoc.displayName}”), but an expiry date could not be found or verified in the document."
            }

            return@withContext QaAnswer(
                replyText = reply,
                sourceDocument = singleDoc,
                structuredData = structured,
                suggestedFollowUps = listOf("Open document", "Re-scan with higher resolution")
            )
        }
    }

    private suspend fun handleIssueDateQuery(
        targetDocType: String,
        language: DetectedLanguage,
        userQuery: String = ""
    ): QaAnswer = withContext(dispatchers.default) {
        val matchingDocs = findMatchingDocuments(targetDocType, userQuery)
        if (matchingDocs.isEmpty()) {
            val reply = when (language) {
                DetectedLanguage.GUJARATI -> "તમારી લાઇબ્રેરીમાં આ દસ્તાવેજ મળ્યો નથી."
                DetectedLanguage.ROMAN_GUJARATI -> "Tamari library ma aa document maliyu nathi."
                DetectedLanguage.HINDI -> "आपकी लाइब्रेरी में यह दस्तावेज़ नहीं मिला।"
                DetectedLanguage.ENGLISH -> "I couldn't find this document in your library."
            }
            return@withContext QaAnswer(replyText = reply)
        }
        val singleDoc = matchingDocs.first()
        val structured = intelligenceEngine.extractStructuredData(singleDoc, useCloudAiIfAvailable = true)

        if (!structured.issueDate.isNullOrBlank()) {
            val reply = when (language) {
                DetectedLanguage.GUJARATI -> "તમારું $targetDocType ${structured.issueDate} ના રોજ ઇશ્યુ થયું હતું."
                DetectedLanguage.ROMAN_GUJARATI -> "Tamaru $targetDocType ${structured.issueDate} na rooj issue thayu hatu."
                DetectedLanguage.HINDI -> "आपका $targetDocType ${structured.issueDate} को जारी किया गया था।"
                DetectedLanguage.ENGLISH -> "Your $targetDocType was issued on ${structured.issueDate}."
            }
            QaAnswer(replyText = reply, sourceDocument = singleDoc, structuredData = structured)
        } else {
            QaAnswer(
                replyText = "I found your $targetDocType, but an issue date was not detected.",
                sourceDocument = singleDoc,
                structuredData = structured
            )
        }
    }

    private suspend fun handleReferenceNumberQuery(
        targetDocType: String,
        language: DetectedLanguage,
        userQuery: String = ""
    ): QaAnswer = withContext(dispatchers.default) {
        val matchingDocs = findMatchingDocuments(targetDocType, userQuery)
        if (matchingDocs.isEmpty()) {
            val reply = when (language) {
                DetectedLanguage.GUJARATI -> "તમારી લાઇબ્રેરીમાં આ દસ્તાવેજ મળ્યો નથી."
                DetectedLanguage.ROMAN_GUJARATI -> "Tamari library ma aa document maliyu nathi."
                DetectedLanguage.HINDI -> "आपकी लाइब्रेरी में यह दस्तावेज़ नहीं मिला।"
                DetectedLanguage.ENGLISH -> "I couldn't find this document in your library."
            }
            return@withContext QaAnswer(replyText = reply)
        }
        val singleDoc = matchingDocs.first()
        val structured = intelligenceEngine.extractStructuredData(singleDoc, useCloudAiIfAvailable = true)

        if (!structured.referenceNumber.isNullOrBlank()) {
            val reply = when (language) {
                DetectedLanguage.GUJARATI -> "તમારો $targetDocType નંબર ${structured.referenceNumber} છે."
                DetectedLanguage.ROMAN_GUJARATI -> "Tamaro $targetDocType number ${structured.referenceNumber} che."
                DetectedLanguage.HINDI -> "आपका $targetDocType नंबर ${structured.referenceNumber} है।"
                DetectedLanguage.ENGLISH -> "Your $targetDocType number is ${structured.referenceNumber}."
            }
            QaAnswer(replyText = reply, sourceDocument = singleDoc, structuredData = structured)
        } else {
            QaAnswer(
                replyText = "I found your $targetDocType, but the reference number could not be read clearly.",
                sourceDocument = singleDoc,
                structuredData = structured
            )
        }
    }

    val isCloudConfigured: Boolean
        get() = openRouterConfig.isConfigured

    private suspend fun handleGeneralQuestion(
        query: String,
        language: DetectedLanguage
    ): QaAnswer = withContext(dispatchers.default) {
        val rawAllDocs = documentDao.getAllDocumentsSync()
        val allDocs = filterByPerson(rawAllDocs, query)

        // 1. If OpenRouter is configured, leverage the LLM for natural, conversational intelligence
        if (openRouterConfig.isConfigured) {
            val docsSummary = if (allDocs.isNotEmpty()) {
                allDocs.take(15).joinToString("\n") { d ->
                    "- ${d.displayName} (Category: ${d.categoryId}): ${(d.extractedText ?: "").take(200)}"
                }
            } else {
                "No documents currently in library."
            }

            val langPrompt = when (language) {
                DetectedLanguage.GUJARATI -> "Gujarati (ગુજરાતી)"
                DetectedLanguage.ROMAN_GUJARATI -> "Roman Gujarati (Gujlish)"
                DetectedLanguage.HINDI -> "Hindi (हिंदी)"
                DetectedLanguage.ENGLISH -> "English"
            }

            val csvReference = context?.let { IndiaDocumentKnowledgeBase.buildAiContextSnippet(it, query) }.orEmpty()
            val systemPrompt = """
                You are Xpeartz (by Xpeartz Technologies), the intelligent AI document manager assistant for the Zenvora app.
                Respond naturally, politely, and helpfully.
                
                CRITICAL LANGUAGE INSTRUCTION:
                If the user writes in English, you MUST respond 100% in English. Never use Gujarati or Hindi unless the user specifically asks in that language.
                Current response language target: $langPrompt.
                
                VISUAL SUPERIORITY & FORMATTING:
                - Use clear section headers, clean spacing, and bullet points.
                - Keep text crisp, avoiding overwhelming paragraphs.
                - Highlight key dates, document names, and numbers in bold.
                
                User Documents in Library (User: Ridham):
                $docsSummary
                ${if (csvReference.isNotBlank()) "\n$csvReference\n" else ""}
                Instructions:
                1. If user greets or asks general questions (e.g. hello, hey, who are you), reply warmly as Xpeartz.
                2. If user asks about their documents, licenses, bills, or expiry dates, provide direct answers using the documents listed above.
                3. If user asks for "my" document or documents, strictly use Ridham's personal documents, NOT documents belonging to family members (Papa, Mummy, Sister) unless specifically requested.
                4. If user asks what documents are needed for any application (driving licence, passport, visa, GST, ITR, Udyam, FSSAI, JEE, NEET, UPSC, SSC, HSC, etc.), provide a clear, accurate checklist grounded in the official reference data above, ALWAYS showing accepted alternatives in brackets (e.g., Address Proof: Aadhaar / Electricity Bill / Rent Agreement).
                5. If a document is NOT found in the library above, clearly state so without fabricating details.
            """.trimIndent()

            val result = openRouterClient.chatCompletion(
                messages = listOf(
                    OpenRouterMessage(role = "system", content = systemPrompt),
                    OpenRouterMessage(role = "user", content = query)
                ),
                temperature = 0.3
            )

            if (result is OpenRouterResult.Success) {
                val matchedDoc = allDocs.firstOrNull { doc ->
                    result.data.content.contains(doc.displayName, ignoreCase = true)
                }
                return@withContext QaAnswer(
                    replyText = result.data.content,
                    sourceDocument = matchedDoc,
                    isCloudAiUsed = true,
                    suggestedFollowUps = listOf("Find my licence", "Documents for driving licence", "Show my documents")
                )
            }
        }

        // 2. Offline Fallback
        if (allDocs.isEmpty()) {
            val emptyMsg = when (language) {
                DetectedLanguage.GUJARATI -> "તમારી લાઇબ્રેરી ખાલી છે. પ્રશ્નો પૂછવા માટે પહેલાં દસ્તાવેજો સ્કેન અથવા ઇમ્પોર્ટ કરો."
                DetectedLanguage.ROMAN_GUJARATI -> "Tamari library khali che. Questions puchva mate pehla documents scan athva import karo."
                DetectedLanguage.HINDI -> "आपकी लाइब्रेरी खाली है। सवाल पूछने के लिए पहले दस्तावेज़ स्कैन या आयात करें।"
                DetectedLanguage.ENGLISH -> "Your document library is empty. Please scan or import documents first."
            }
            return@withContext QaAnswer(replyText = emptyMsg)
        }

        // Substantive keyword matching (excluding generic stopwords to avoid false matches)
        val stopWords = setOf(
            "how", "many", "days", "can", "use", "my", "in", "india", "the", "a", "an", "what",
            "is", "for", "to", "of", "and", "or", "me", "give", "show", "get", "your", "this", "that", "there"
        )
        val substantiveTokens = query.lowercase(Locale.ROOT)
            .split(Regex("\\s+"))
            .filter { it.length >= 3 && it !in stopWords }

        val scoredDocs = if (substantiveTokens.isEmpty()) emptyList() else {
            allDocs.map { doc ->
                val title = doc.displayName.lowercase(Locale.ROOT)
                val text = (doc.extractedText ?: "").lowercase(Locale.ROOT)
                val titleMatches = substantiveTokens.count { title.contains(it) }
                val textMatches = substantiveTokens.count { text.contains(it) }
                val totalScore = (titleMatches * 4) + textMatches
                doc to totalScore
            }.filter { it.second >= 2 }
                .sortedByDescending { it.second }
        }

        val bestDoc = scoredDocs.firstOrNull()?.first

        if (bestDoc != null) {
            val reply = when (language) {
                DetectedLanguage.GUJARATI -> "તમારી લાઇબ્રેરીમાંથી “${bestDoc.displayName}” મળ્યું છે. તમે નીચે ક્લિક કરીને તેને ખોલી શકો છો."
                DetectedLanguage.ROMAN_GUJARATI -> "Tamari library mathi “${bestDoc.displayName}” maliyu che. Tame niche click kari ne open kari sako cho."
                DetectedLanguage.HINDI -> "आपकी लाइब्रेरी में “${bestDoc.displayName}” मिला है। आप नीचे टैप करके इसे देख सकते हैं।"
                DetectedLanguage.ENGLISH -> "I found “${bestDoc.displayName}” in your library. You can view and open it below:"
            }
            QaAnswer(
                replyText = reply,
                sourceDocument = bestDoc,
                isCloudAiUsed = false
            )
        } else {
            val notFound = when (language) {
                DetectedLanguage.GUJARATI -> "તમારી લાઇબ્રેરીમાં આ અંગે કોઈ ચોક્કસ દસ્તાવેજ મળ્યો નથી. જો તમારી પાસે આ દસ્તાવેજ હોય તો તમે તેને સ્કેન અથવા ઇમ્પોર્ટ કરી શકો છો."
                DetectedLanguage.ROMAN_GUJARATI -> "Tamari library ma aa ange koi document maliyu nathi. Tame scan athva import kari sako cho."
                DetectedLanguage.HINDI -> "आपकी लाइब्रेरी में इससे संबंधित कोई दस्तावेज़ नहीं मिला। आप इसे स्कैन या आयात कर सकते हैं।"
                DetectedLanguage.ENGLISH -> "I couldn't find a matching document for that in your library. If you have this document, you can scan or import it."
            }
            QaAnswer(replyText = notFound)
        }
    }

    /**
     * Authoritative answers for Indian statutory rules, validity durations, and legal requirements.
     * Prevents false OCR fallbacks when users ask general government / legal questions.
     */
    private suspend fun handleRegulatoryRule(
        rawQuery: String,
        language: DetectedLanguage
    ): QaAnswer = withContext(dispatchers.default) {
        val q = rawQuery.lowercase(Locale.ROOT)
        val allDocs = documentDao.getAllDocumentsSync()

        when {
            // Learner's License Validity & Rules
            q.contains("learning") || q.contains("learner") || q.contains("લર્નિંગ") -> {
                val userLlDoc = allDocs.firstOrNull {
                    val name = it.displayName.lowercase(Locale.ROOT)
                    name.contains("learner") || name.contains("learning")
                }
                val docAddon = if (userLlDoc != null) {
                    if (language == DetectedLanguage.GUJARATI) {
                        "\n\n📂 **તમારી લાઇબ્રેરીમાં:**\nતમારી પાસે “${userLlDoc.displayName}” સેવ છે."
                    } else {
                        "\n\n📂 **Found in your library:**\n“${userLlDoc.displayName}” is available in your documents."
                    }
                } else ""

                val reply = if (language == DetectedLanguage.GUJARATI) {
                    """
                    ભારતમાં **મોટર વ્હીકલ એક્ટ 1988 (કલમ 8)** મુજબ **લર્નિંગ લાયસન્સ (Learner's Licence)** ઇશ્યુ થયાની તારીખથી **૬ મહિના (૧૮૦ દિવસ)** સુધી માન્ય (valid) રહે છે.

                    📌 **મહત્વના નિયમો:**
                    • લર્નિંગ લાયસન્સ નીકળ્યાના **૩૦ દિવસ** પછી તમે પાકા ડ્રાઇવિંગ લાયસન્સ માટે RTO ટેસ્ટ આપી શકો છો.
                    • ૧૮૦ દિવસ પૂરા થાય તે પહેલાં તમારે પાકું લાયસન્સ મેળવી લેવું પડે છે, અન્યથા નવું લર્નિંગ લાયસન્સ કઢાવવું પડશે.
                    • વાહન ચલાવતી વખતે આગળ અને પાછળ લાલ રંગનો **'L'** સિમ્બોલ લગાવવો અને સાથે પાકું લાયસન્સ ધરાવનાર વ્યક્તિ હોવી ફરજિયાત છે.$docAddon
                    """.trimIndent()
                } else {
                    """
                    Under **Section 8 of the Motor Vehicles Act, 1988**, a **Learner's Licence (LL)** in India is valid for **6 months (180 days)** from the date of issue across all states.

                    📌 **Key Rules & Timelines:**
                    • **Waiting Period:** You can apply and appear for the permanent Driving Licence driving test after **30 days** of holding your learner's licence.
                    • **Expiry:** You must pass the driving test and obtain your permanent DL before the **180 days** lapse; otherwise, you must apply for a fresh learner's licence.
                    • **Mandatory Rule:** You must display a red **'L'** plate on the front and rear of your vehicle and drive accompanied by a permanent driving licence holder.$docAddon
                    """.trimIndent()
                }
                QaAnswer(replyText = reply, sourceDocument = userLlDoc)
            }

            // Permanent Driving License
            q.contains("driving") || q.contains("dl") || q.contains("વાહન") || q.contains("ડ્રાઇવિંગ") -> {
                val userDl = allDocs.firstOrNull {
                    val name = it.displayName.lowercase(Locale.ROOT)
                    (name.contains("dl") || name.contains("driving")) && !name.contains("learning") && !name.contains("learner")
                }
                val reply = if (language == DetectedLanguage.GUJARATI) {
                    """
                    ભારતમાં **ડ્રાઇવિંગ લાયસન્સની વેલિડિટી**:
                    • **ખાનગી વાહનો (LMV/બાઇક):** ૨૦ વર્ષ માટે અથવા ૪૦ વર્ષની ઉંમર થાય ત્યાં સુધી (જે પહેલાં આવે તે).
                    • ૪૦ થી ૫૦ વર્ષની ઉંમરે: ૧૦ વર્ષ માટે રિન્યૂ થાય છે.
                    • ૫૦ થી ૫૫ વર્ષે: ૬૦ વર્ષની ઉંમર સુધી.
                    • ૫૫ વર્ષથી વધુ ઉંમરે: દર ૫ વર્ષે રિન્યૂ કરાવવું પડે છે.
                    • **કમર્શિયલ / ટ્રાન્સપોર્ટ વાહનો:** ૫ વર્ષ માટે માન્ય રહે છે.
                    """.trimIndent()
                } else {
                    """
                    In India, the validity of a **Permanent Driving Licence (DL)** is as follows:
                    • **Private Vehicles (Non-Transport LMV / Two-Wheelers):** Valid for **20 years** from issue or until you attain **40 years of age** (whichever is earlier).
                    • **Age 40 to 50:** Renewed for **10 years**.
                    • **Age 50 to 55:** Valid up to age **60**.
                    • **Above Age 55:** Renewed every **5 years** with medical Form 1A.
                    • **Transport / Commercial Vehicles:** Valid for **5 years**.
                    """.trimIndent()
                }
                QaAnswer(replyText = reply, sourceDocument = userDl)
            }

            // Passport
            q.contains("passport") || q.contains("પાસપોર્ટ") -> {
                val reply = if (language == DetectedLanguage.GUJARATI) {
                    """
                    ભારતમાં **પાસપોર્ટની વેલિડિટી**:
                    • **પુખ્ત વયના નાગરિકો (૧૮+):** **૧૦ વર્ષ** માટે માન્ય રહે છે.
                    • **સગીર (૧૮ વર્ષથી નાની ઉંમર):** **૫ વર્ષ** અથવા ૧૮ વર્ષની ઉંમર થાય ત્યાં સુધી.
                    • પાસપોર્ટ એક્સપાયર થવાના **૧ વર્ષ પહેલાં** તમે રિન્યુઅલ માટે અરજી કરી શકો છો.
                    """.trimIndent()
                } else {
                    """
                    In India, **Indian Passport Validity** rules are:
                    • **Adults (Age 18+):** Valid for **10 years** from the date of issue.
                    • **Minors (Under 18):** Valid for **5 years** or until attaining 18 years of age (whichever is earlier).
                    • **Renewal Window:** You can apply for passport re-issue/renewal up to **1 year before** the expiry date.
                    """.trimIndent()
                }
                QaAnswer(replyText = reply)
            }

            // Cheque
            q.contains("cheque") || q.contains("check") || q.contains("ચેક") -> {
                val reply = if (language == DetectedLanguage.GUJARATI) {
                    "રિઝર્વ બેંક ઓફ ઇન્ડિયા (RBI) ના નિયમ મુજબ ભારતમાં તમામ બેંકોના **ચેક (Cheque)** ચેક પર લખેલી તારીખથી **૩ મહિના (૯૦ દિવસ)** સુધી માન્ય રહે છે."
                } else {
                    "Under Reserve Bank of India (RBI) regulations, all **Bank Cheques** in India are valid for **3 months (90 days)** from the date mentioned on the cheque."
                }
                QaAnswer(replyText = reply)
            }

            else -> handleGeneralQuestion(rawQuery, language)
        }
    }

    private fun filterByPerson(docs: List<DocumentEntity>, query: String): List<DocumentEntity> {
        if (query.isBlank()) return docs
        val q = query.lowercase(Locale.ROOT)
        val isPapaQuery = q.contains("papa") || q.contains("father") || q.contains("dad") || q.contains("પપ્પા") || q.contains("પિતા")
        val isMummyQuery = q.contains("mummy") || q.contains("mother") || q.contains("anjuben") || q.contains("mom") || q.contains("મમ્મી") || q.contains("માતા")
        val isSisterQuery = q.contains("sister") || q.contains("shailja") || q.contains("બેન") || q.contains("બહેન")

        if (isPapaQuery) {
            val papaDocs = docs.filter { doc ->
                val name = doc.displayName.lowercase(Locale.ROOT)
                val folder = (doc.folderId ?: "").lowercase(Locale.ROOT)
                name.contains("papa") || name.contains("father") || folder.contains("papa")
            }
            if (papaDocs.isNotEmpty()) return papaDocs
        }

        if (isMummyQuery) {
            val mummyDocs = docs.filter { doc ->
                val name = doc.displayName.lowercase(Locale.ROOT)
                val folder = (doc.folderId ?: "").lowercase(Locale.ROOT)
                name.contains("anjuben") || name.contains("mummy") || name.contains("mother") || folder.contains("mummy")
            }
            if (mummyDocs.isNotEmpty()) return mummyDocs
        }

        if (isSisterQuery) {
            val sisterDocs = docs.filter { doc ->
                val name = doc.displayName.lowercase(Locale.ROOT)
                val folder = (doc.folderId ?: "").lowercase(Locale.ROOT)
                name.contains("shailja") || name.contains("sister") || folder.contains("shailja")
            }
            if (sisterDocs.isNotEmpty()) return sisterDocs
        }

        // If asking for "my" or by default for personal queries: strictly prioritize Ridham and exclude family members
        val familyKeywords = listOf("papa", "father", "anjuben", "mummy", "mother", "shailja", "sister")
        val myDocs = docs.filter { doc ->
            val name = doc.displayName.lowercase(Locale.ROOT)
            val folder = (doc.folderId ?: "").lowercase(Locale.ROOT)
            familyKeywords.none { name.contains(it) || folder.contains(it) }
        }

        return if (myDocs.isNotEmpty()) myDocs else docs
    }

    private suspend fun findMatchingDocuments(targetDocType: String, userQuery: String = ""): List<DocumentEntity> {
        val allDocs = documentDao.getAllDocumentsSync()
        val targetLower = targetDocType.lowercase(Locale.ROOT)

        val typeFiltered = allDocs.filter { doc ->
            val name = doc.displayName.lowercase(Locale.ROOT)
            val text = (doc.extractedText ?: "").lowercase(Locale.ROOT)

            when (targetLower) {
                "driving licence", "driving license", "licence", "license" -> {
                    name.contains("licence") || name.contains("license") || name.contains("dl") ||
                            text.contains("driving licence") || text.contains("driving license") || text.contains("form 7")
                }
                "pan card", "pan" -> {
                    name.contains("pan") || text.contains("permanent account number") || text.contains("income tax department")
                }
                "aadhaar card", "aadhaar", "aadhar" -> {
                    name.contains("aadhaar") || name.contains("aadhar") || text.contains("uidai") || text.contains("aadhaar")
                }
                "passport" -> {
                    name.contains("passport") || text.contains("republic of india") && text.contains("passport")
                }
                "electricity bill", "light bill" -> {
                    name.contains("electricity") || name.contains("light") || text.contains("electricity") || text.contains("consumer no")
                }
                else -> {
                    name.contains(targetLower) || text.contains(targetLower)
                }
            }
        }

        return filterByPerson(typeFiltered, userQuery)
    }

    fun parseIntent(query: String): QaIntent {
        val q = query.lowercase(Locale.ROOT)

        // Statutory & Regulatory Rule Queries (Government rules, Validity timelines, Legal periods)
        val isRuleOrValidityQuery = (q.contains("how many days") || q.contains("how long") || q.contains("validity") ||
                q.contains("rule") || q.contains("valid for") || q.contains("expire in") || q.contains("ketla divas") ||
                q.contains("ketla samay") || q.contains("ketla mahina") || q.contains("kitne din") || q.contains("kitne saal") ||
                q.contains("minimum age") || q.contains("age limit") || q.contains("eligibility") || q.contains("use my") || q.contains("can use")) &&
                (q.contains("license") || q.contains("licence") || q.contains("learning") || q.contains("learner") ||
                        q.contains("passport") || q.contains("cheque") || q.contains("check") || q.contains("pan") || q.contains("aadhaar") ||
                        q.contains("income certificate") || q.contains("ews") || q.contains("obc") || q.contains("ncl") ||
                        q.contains("લાયસન્સ") || q.contains("લર્નિંગ") || q.contains("પાસપોર્ટ") || q.contains("ચેક"))

        if (isRuleOrValidityQuery) {
            return QaIntent.QueryRegulatoryRule(query)
        }

        // Expiry Date Queries (Multilingual: English, Gujarati, Roman Gujarati, Hindi)
        val isExpiryQuery = q.contains("expiry") || q.contains("expire") || q.contains("valid till") ||
                q.contains("valid upto") || q.contains("validity") ||
                q.contains("ક્યારે expire") || q.contains("એક્સપાયરી") || q.contains("expire થાય") ||
                q.contains("kab expire") || q.contains("samapt") || q.contains("exp date") ||
                q.contains("एक्सपायर") || q.contains("एक्सपायरी") || q.contains("समाप्त")

        // Issue Date Queries
        val isIssueQuery = q.contains("issue date") || q.contains("issued on") || q.contains("kare issue") ||
                q.contains("kab issue") || q.contains("date of issue") || q.contains("doi")

        // Reference Number Queries
        val isRefQuery = q.contains("number") || q.contains("no.") || q.contains("નંબર") || q.contains("namber")

        val targetType = when {
            q.contains("licence") || q.contains("license") || q.contains("લાયસન્સ") || q.contains("લાઇસન્સ") || q.contains("लाइसेंस") || q.contains("dl") -> "Driving Licence"
            q.contains("pan") || q.contains("પાન") || q.contains("पैन") -> "PAN Card"
            q.contains("aadhaar") || q.contains("aadhar") || q.contains("આધાર") || q.contains("आधार") -> "Aadhaar Card"
            q.contains("passport") || q.contains("પાસપોર્ટ") || q.contains("पासपोर्ट") -> "Passport"
            q.contains("electricity") || q.contains("light bill") || q.contains("લાઇટ બિલ") || q.contains("बिजली") || q.contains("bijli") -> "Electricity Bill"
            else -> "Document"
        }

        return when {
            isExpiryQuery -> QaIntent.QueryExpiryDate(targetType)
            isIssueQuery -> QaIntent.QueryIssueDate(targetType)
            isRefQuery -> QaIntent.QueryReferenceNumber(targetType)
            else -> QaIntent.GeneralDocumentQuestion(query)
        }
    }

    fun detectLanguage(query: String): DetectedLanguage {
        val hasGujaratiChar = query.any { it in '\u0A80'..'\u0AFF' }
        if (hasGujaratiChar) return DetectedLanguage.GUJARATI

        val hasDevanagariChar = query.any { it in '\u0900'..'\u097F' }
        if (hasDevanagariChar) return DetectedLanguage.HINDI

        val lower = query.lowercase(Locale.ROOT)
        // Roman Gujarati detection (e.g., "mara", "tamaru", "che", "su", "kya", "mate", "joie")
        val romanGujaratiTokens = listOf("mara", "maru", "tamaru", "che", "su", "kya", "mate", "joiye", "kare", "thay", "aave")
        val isRomanGujarati = romanGujaratiTokens.any { lower.split(Regex("\\s+")).contains(it) }
        if (isRomanGujarati) return DetectedLanguage.ROMAN_GUJARATI

        // Roman Hindi detection (e.g. "mera", "meri", "kab", "hoga", "kya", "chahiye")
        val romanHindiTokens = listOf("mera", "meri", "kab", "hoga", "chahiye", "kaise", "batao")
        val isRomanHindi = romanHindiTokens.any { lower.split(Regex("\\s+")).contains(it) }
        if (isRomanHindi) return DetectedLanguage.HINDI

        return DetectedLanguage.ENGLISH
    }

    private fun formatDateNatural(rawDate: String): String {
        return rawDate // e.g. "15 August 2028" or "15/08/2028"
    }
}

enum class DetectedLanguage {
    ENGLISH,
    GUJARATI,
    ROMAN_GUJARATI,
    HINDI
}
