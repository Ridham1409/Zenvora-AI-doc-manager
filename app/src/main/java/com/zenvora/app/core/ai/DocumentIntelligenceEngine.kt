package com.zenvora.app.core.ai

import com.zenvora.app.core.ai.model.StructuredDocumentData
import com.zenvora.app.core.ai.openrouter.OpenRouterClient
import com.zenvora.app.core.ai.openrouter.OpenRouterConfig
import com.zenvora.app.core.ai.openrouter.OpenRouterMessage
import com.zenvora.app.core.ai.openrouter.OpenRouterResult
import com.zenvora.app.core.util.DispatcherProvider
import com.zenvora.app.data.local.db.entity.DocumentEntity
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.util.Locale
import java.util.regex.Pattern
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Intelligent Document Classification and Structured Field Extraction Engine.
 *
 * Implements a hybrid architecture:
 * 1. Offline Deterministic Parser: Fast, zero-network regex & context-window date disambiguation
 *    (strictly separating DOB vs Issue Date vs Expiry Date).
 * 2. Cloud AI Extractor (OpenRouter): When configured and online, enhances extraction accuracy
 *    while preserving privacy by sending ONLY relevant OCR text snippets.
 */
@Singleton
class DocumentIntelligenceEngine @Inject constructor(
    private val openRouterClient: OpenRouterClient,
    private val openRouterConfig: OpenRouterConfig,
    private val dispatchers: DispatcherProvider
) {

    // Common Date Patterns (e.g. 15/08/2028, 15-08-2028, 15 Aug 2028, 2028-08-15)
    private val DATE_REGEX = Pattern.compile(
        "\\b(?:(\\d{1,2}[/-]\\d{1,2}[/-]\\d{2,4})|(\\d{1,2}\\s+(?:Jan|Feb|Mar|Apr|May|Jun|Jul|Aug|Sep|Oct|Nov|Dec)[a-z]*\\s+\\d{2,4})|(\\d{4}[/-]\\d{1,2}[/-]\\d{1,2}))\\b",
        Pattern.CASE_INSENSITIVE
    )

    private val DL_NUMBER_REGEX = Pattern.compile(
        "\\b([A-Z]{2}[- ]?[0-9]{2}[- ]?(?:19|20)?[0-9]{7,11})\\b",
        Pattern.CASE_INSENSITIVE
    )

    private val PAN_REGEX = Pattern.compile(
        "\\b([A-Z]{5}[0-9]{4}[A-Z])\\b",
        Pattern.CASE_INSENSITIVE
    )

    private val AADHAAR_REGEX = Pattern.compile(
        "\\b(\\d{4}\\s+\\d{4}\\s+\\d{4}|[X\\d]{4}\\s+[X\\d]{4}\\s+\\d{4})\\b",
        Pattern.CASE_INSENSITIVE
    )

    private val PASSPORT_REGEX = Pattern.compile(
        "\\b([A-Z][0-9]{7})\\b"
    )

    /**
     * Extracts structured metadata from a document entity.
     * Uses local deterministic analysis as immediate baseline, and optionally refines via OpenRouter.
     */
    suspend fun extractStructuredData(
        document: DocumentEntity,
        useCloudAiIfAvailable: Boolean = true
    ): StructuredDocumentData = withContext(dispatchers.default) {
        val ocrText = document.extractedText?.trim() ?: ""

        // 1. Run Baseline Local Deterministic Extraction
        val localExtraction = extractLocalFields(document.id, document.displayName, ocrText)

        // 2. If Cloud AI is available and requested, attempt refinement
        if (useCloudAiIfAvailable && openRouterConfig.isConfigured && ocrText.length >= 30) {
            val cloudExtraction = extractWithOpenRouter(document.id, document.displayName, ocrText)
            if (cloudExtraction != null) {
                return@withContext cloudExtraction
            }
        }

        localExtraction
    }

    /**
     * Deterministic, zero-network field extraction with rigorous date-context disambiguation.
     */
    fun extractLocalFields(
        documentId: String,
        displayName: String,
        ocrText: String
    ): StructuredDocumentData {
        if (ocrText.isBlank()) {
            val inferredType = inferTypeFromFilename(displayName)
            return StructuredDocumentData(
                sourceDocumentId = documentId,
                documentType = inferredType,
                documentTitle = displayName,
                extractionConfidence = if (inferredType != null) 0.4f else 0.0f,
                ocrExtractionStatus = "EMPTY"
            )
        }

        val lowerText = ocrText.lowercase(Locale.ROOT)
        val lowerName = displayName.lowercase(Locale.ROOT)

        // 1. Identify Document Type
        val docType = when {
            lowerText.contains("driving licence") || lowerText.contains("driving license") ||
                    lowerText.contains("union of india driving licence") || lowerText.contains("form 7") ||
                    lowerName.contains("licence") || lowerName.contains("license") || lowerName.contains("dl") -> "Driving Licence"

            lowerText.contains("unique identification authority of india") || lowerText.contains("aadhaar") ||
                    lowerText.contains("uidai") || lowerText.contains("mera aadhaar") ||
                    lowerName.contains("aadhaar") || lowerName.contains("aadhar") -> "Aadhaar Card"

            lowerText.contains("income tax department") || lowerText.contains("permanent account number") ||
                    lowerText.contains("pan card") || lowerName.contains("pan") -> "PAN Card"

            lowerText.contains("passport") || lowerText.contains("republic of india") && lowerText.contains("type p") ||
                    lowerName.contains("passport") -> "Passport"

            lowerText.contains("electricity") || lowerText.contains("power distribution") ||
                    lowerText.contains("meter no") || lowerText.contains("consumer no") ||
                    lowerName.contains("electricity") || lowerName.contains("light bill") -> "Electricity Bill"

            lowerText.contains("marksheet") || lowerText.contains("statement of marks") ||
                    lowerText.contains("board of secondary") || lowerText.contains("degree") ||
                    lowerName.contains("marksheet") || lowerName.contains("certificate") -> "Marksheet / Certificate"

            lowerText.contains("insurance") || lowerText.contains("policy") ||
                    lowerName.contains("insurance") || lowerName.contains("policy") -> "Insurance Policy"

            else -> inferTypeFromFilename(displayName)
        }

        // 2. Extract Reference Numbers
        var referenceNumber: String? = null
        when (docType) {
            "Driving Licence" -> {
                val dlMatcher = DL_NUMBER_REGEX.matcher(ocrText)
                if (dlMatcher.find()) {
                    referenceNumber = dlMatcher.group(1)?.trim()
                }
            }
            "PAN Card" -> {
                val panMatcher = PAN_REGEX.matcher(ocrText)
                if (panMatcher.find()) {
                    referenceNumber = panMatcher.group(1)?.trim()
                }
            }
            "Aadhaar Card" -> {
                val aadhaarMatcher = AADHAAR_REGEX.matcher(ocrText)
                if (aadhaarMatcher.find()) {
                    referenceNumber = aadhaarMatcher.group(1)?.trim()
                }
            }
            "Passport" -> {
                val passportMatcher = PASSPORT_REGEX.matcher(ocrText)
                if (passportMatcher.find()) {
                    referenceNumber = passportMatcher.group(1)?.trim()
                }
            }
        }

        // 3. Date Disambiguation (DOB vs Issue Date vs Expiry Date)
        var dob: String? = null
        var issueDate: String? = null
        var expiryDate: String? = null

        val lines = ocrText.split("\n", "\r\n")
        for (i in lines.indices) {
            val line = lines[i]
            val lowerLine = line.lowercase(Locale.ROOT)
            val matcher = DATE_REGEX.matcher(line)

            while (matcher.find()) {
                val foundDate = matcher.group(0)?.trim() ?: continue
                val contextBefore = lowerLine.substring(0, matcher.start()).trim()
                val surroundingContext = buildSurroundingContext(lines, i)

                when {
                    // 1. Same-line context (highest priority & accuracy)
                    isDobContext(contextBefore) -> {
                        if (dob == null) dob = foundDate
                    }
                    isExpiryContext(contextBefore) -> {
                        if (expiryDate == null) expiryDate = foundDate
                    }
                    isIssueContext(contextBefore) -> {
                        if (issueDate == null) issueDate = foundDate
                    }
                    // 2. Multi-line surrounding context fallback
                    isDobContext(surroundingContext) -> {
                        if (dob == null) dob = foundDate
                    }
                    isExpiryContext(surroundingContext) -> {
                        if (expiryDate == null) expiryDate = foundDate
                    }
                    isIssueContext(surroundingContext) -> {
                        if (issueDate == null) issueDate = foundDate
                    }
                }
            }
        }

        // 4. Extract Person Name
        val personName = extractPersonName(lines)

        val confidence = when {
            docType != null && referenceNumber != null && (expiryDate != null || issueDate != null) -> 0.95f
            docType != null && (referenceNumber != null || expiryDate != null) -> 0.85f
            docType != null -> 0.70f
            else -> 0.40f
        }

        return StructuredDocumentData(
            sourceDocumentId = documentId,
            documentType = docType,
            documentTitle = displayName,
            documentDate = issueDate ?: expiryDate,
            personOrOrgName = personName,
            dateOfBirth = dob,
            issueDate = issueDate,
            expiryDate = expiryDate,
            referenceNumber = referenceNumber,
            extractionConfidence = confidence,
            ocrExtractionStatus = "COMPLETED",
            rawTextSnippet = ocrText.take(200)
        )
    }

    private suspend fun extractWithOpenRouter(
        documentId: String,
        displayName: String,
        ocrText: String
    ): StructuredDocumentData? = withContext(dispatchers.io) {
        try {
            // Privacy protection: Send only the first 2,000 characters of OCR text (sufficient for metadata)
            val textSample = ocrText.take(2000)

            val systemPrompt = """
                You are a strict, factual document data extraction assistant for an Android document manager.
                Analyze the following OCR text and extract structured fields into JSON format.
                
                Expected JSON structure:
                {
                  "documentType": string or null,
                  "documentTitle": string or null,
                  "personOrOrgName": string or null,
                  "dateOfBirth": string or null,
                  "issueDate": string or null,
                  "expiryDate": string or null,
                  "referenceNumber": string or null,
                  "confidence": float between 0.0 and 1.0
                }
                
                CRITICAL INSTRUCTIONS:
                1. Only extract fields explicitly stated in the text. DO NOT INVENT OR GUESS VALUES.
                2. Disambiguate dates strictly:
                   - "dateOfBirth" = DOB, Date of Birth, Janma Tarikh.
                   - "issueDate" = Date of Issue, Issued on, DOI.
                   - "expiryDate" = Valid Till, Valid Upto, Expiry Date, Expires, Validity.
                3. NEVER treat an issue date or date of birth as an expiry date!
                4. If expiry date is not explicitly found, set "expiryDate": null.
                5. Return ONLY a single JSON object.
            """.trimIndent()

            val userPrompt = "Document Filename: $displayName\n\nOCR Extracted Text:\n$textSample"

            val result = openRouterClient.chatCompletion(
                messages = listOf(
                    OpenRouterMessage(role = "system", content = systemPrompt),
                    OpenRouterMessage(role = "user", content = userPrompt)
                ),
                temperature = 0.1,
                jsonMode = true
            )

            if (result is OpenRouterResult.Success) {
                val content = result.data.content
                val json = parseJsonSafe(content) ?: return@withContext null

                val docType = json.optString("documentType").takeIf { it.isNotBlank() && it != "null" }
                val person = json.optString("personOrOrgName").takeIf { it.isNotBlank() && it != "null" }
                val dob = json.optString("dateOfBirth").takeIf { it.isNotBlank() && it != "null" }
                val issue = json.optString("issueDate").takeIf { it.isNotBlank() && it != "null" }
                val expiry = json.optString("expiryDate").takeIf { it.isNotBlank() && it != "null" }
                val refNum = json.optString("referenceNumber").takeIf { it.isNotBlank() && it != "null" }
                val conf = json.optDouble("confidence", 0.85).toFloat()

                return@withContext StructuredDocumentData(
                    sourceDocumentId = documentId,
                    documentType = docType ?: inferTypeFromFilename(displayName),
                    documentTitle = displayName,
                    documentDate = issue ?: expiry,
                    personOrOrgName = person,
                    dateOfBirth = dob,
                    issueDate = issue,
                    expiryDate = expiry,
                    referenceNumber = refNum,
                    extractionConfidence = conf.coerceIn(0f, 1f),
                    ocrExtractionStatus = "COMPLETED",
                    rawTextSnippet = textSample.take(200)
                )
            }
        } catch (_: Exception) {
            // Safe fallback to local extraction on any network or parsing error
        }
        null
    }

    private fun parseJsonSafe(content: String): JSONObject? {
        return try {
            val clean = content.trim()
            val start = clean.indexOf('{')
            val end = clean.lastIndexOf('}')
            if (start >= 0 && end > start) {
                JSONObject(clean.substring(start, end + 1))
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun isDobContext(text: String): Boolean {
        val t = text.lowercase(Locale.ROOT)
        return t.contains("dob") || t.contains("date of birth") || t.contains("d.o.b") ||
                t.contains("d o b") || t.contains("birth date") || t.contains("janm")
    }

    private fun isExpiryContext(text: String): Boolean {
        val t = text.lowercase(Locale.ROOT)
        return t.contains("valid till") || t.contains("valid upto") || t.contains("valid up to") ||
                t.contains("valid to") || t.contains("valid until") || t.contains("valid thru") ||
                t.contains("validity") || t.contains("expiry") || t.contains("expires") ||
                t.contains("date of expiry") || t.contains("exp date") || t.contains("exp.") ||
                t.contains("doe") || t.contains("nt valid") || t.contains("tr valid") ||
                t.contains("valid through") || t.contains("due date") || t.contains("last date") ||
                t.contains("renew by") || t.contains("renewal date")
    }

    private fun isIssueContext(text: String): Boolean {
        val t = text.lowercase(Locale.ROOT)
        return t.contains("issue date") || t.contains("date of issue") || t.contains("issued on") ||
                t.contains("doi") || t.contains("d.o.i") || t.contains("issued") || t.contains("issuing")
    }

    private fun buildSurroundingContext(lines: List<String>, index: Int): String {
        val start = (index - 1).coerceAtLeast(0)
        val end = (index + 1).coerceAtMost(lines.size - 1)
        return lines.subList(start, end + 1).joinToString(" ").lowercase(Locale.ROOT)
    }

    private fun extractPersonName(lines: List<String>): String? {
        val namePrefixes = listOf("name:", "name of holder:", "holder name:", "mr.", "mrs.", "ms.")
        for (line in lines) {
            val lower = line.lowercase(Locale.ROOT).trim()
            for (prefix in namePrefixes) {
                if (lower.startsWith(prefix)) {
                    val candidate = line.substring(prefix.length).trim()
                    if (candidate.length in 3..40 && candidate.none { it.isDigit() }) {
                        return candidate
                    }
                }
            }
        }
        return null
    }

    private fun inferTypeFromFilename(filename: String): String? {
        val lower = filename.lowercase(Locale.ROOT)
        return when {
            lower.contains("licence") || lower.contains("license") || lower.contains("dl") -> "Driving Licence"
            lower.contains("aadhaar") || lower.contains("aadhar") -> "Aadhaar Card"
            lower.contains("pan") -> "PAN Card"
            lower.contains("passport") -> "Passport"
            lower.contains("electricity") || lower.contains("bill") -> "Electricity Bill"
            lower.contains("marksheet") || lower.contains("certificate") -> "Marksheet / Certificate"
            lower.contains("insurance") || lower.contains("policy") -> "Insurance Policy"
            else -> null
        }
    }

    companion object {
        private val EXPIRY_DATE_FORMATS = listOf(
            "dd/MM/yyyy", "dd-MM-yyyy", "dd/MM/yy", "dd-MM-yy",
            "yyyy-MM-dd", "yyyy/MM/dd",
            "dd MMM yyyy", "dd MMMM yyyy", "dd MMM yy",
            "MM/yyyy", "MM-yyyy"
        )

        /**
         * Parses an extracted date string into epoch milliseconds normalized to 9:00 AM local time.
         * Returns null if unparseable or outside realistic document validity range (2020..2060).
         */
        fun parseExpiryDateToEpochMs(rawDate: String?): Long? {
            val cleaned = rawDate?.trim()?.replace(Regex("\\s+"), " ") ?: return null
            if (cleaned.isBlank()) return null

            for (pattern in EXPIRY_DATE_FORMATS) {
                try {
                    val sdf = java.text.SimpleDateFormat(pattern, Locale.ENGLISH).apply {
                        isLenient = false
                    }
                    val parsed = sdf.parse(cleaned) ?: continue
                    val cal = java.util.Calendar.getInstance().apply {
                        time = parsed
                        val year = get(java.util.Calendar.YEAR)
                        if (year < 100) set(java.util.Calendar.YEAR, 2000 + year)
                        set(java.util.Calendar.HOUR_OF_DAY, 9)
                        set(java.util.Calendar.MINUTE, 0)
                        set(java.util.Calendar.SECOND, 0)
                        set(java.util.Calendar.MILLISECOND, 0)
                    }
                    val year = cal.get(java.util.Calendar.YEAR)
                    if (year in 2020..2060) {
                        return cal.timeInMillis
                    }
                } catch (_: Exception) {}
            }
            return null
        }

        fun inferReminderType(docType: String?, displayName: String, ocrText: String): String {
            val combined = "${docType.orEmpty()} $displayName $ocrText".lowercase(Locale.ROOT)
            return when {
                combined.contains("driving") || combined.contains("licence") || combined.contains("license") -> "DRIVING_LICENSE"
                combined.contains("passport") -> "PASSPORT"
                combined.contains("puc") || combined.contains("pollution") || combined.contains("emission") -> "PUC"
                combined.contains("insurance") || combined.contains("policy") -> "INSURANCE"
                combined.contains("visa") -> "VISA"
                else -> "CUSTOM"
            }
        }
    }
}
