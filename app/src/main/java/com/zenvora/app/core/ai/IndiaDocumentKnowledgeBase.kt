package com.zenvora.app.core.ai

import android.content.Context
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.Locale

data class IndiaDocCsvRow(
    val id: String,
    val category: String,
    val service: String,
    val scenario: String,
    val docGroup: String,
    val document: String,
    val requirement: String, // MANDATORY, MANDATORY_ONE_OF, CONDITIONAL, OPTIONAL, INFO, EXAM_DAY, COUNSELLING_STAGE, ENTERED_NOT_UPLOADED
    val conditionOrNotes: String,
    val formatOrSpec: String,
    val officialPortal: String
)

data class CsvServiceSummary(
    val category: String,
    val service: String,
    val shortLabel: String,
    val scenarios: List<String>,
    val officialPortal: String
)

data class GroundedChecklistItemSpec(
    val name: String,
    val description: String,
    val requirementType: RequirementType,
    val exampleKeywords: List<String>
)

/**
 * Official India Document Requirements Knowledge Base loaded directly from
 * assets/india_document_requirements.csv (236+ curated rules across Passport, DL,
 * Schengen Visa, GST, ITR, Udyam MSME, FSSAI, JEE Main, NEET UG, UPSC CSE, SSC CGL, GSEB SSC/HSC).
 */
object IndiaDocumentKnowledgeBase {

    @Volatile
    private var cachedRows: List<IndiaDocCsvRow>? = null

    fun loadRows(context: Context): List<IndiaDocCsvRow> {
        cachedRows?.let { return it }
        synchronized(this) {
            cachedRows?.let { return it }
            val parsed = mutableListOf<IndiaDocCsvRow>()
            try {
                context.assets.open("india_document_requirements.csv").use { stream ->
                    BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).useLines { lines ->
                        lines.drop(1).forEach { line ->
                            if (line.isBlank()) return@forEach
                            val cols = parseCsvLine(line)
                            if (cols.size >= 10) {
                                parsed.add(
                                    IndiaDocCsvRow(
                                        id = cols[0].trim(),
                                        category = cols[1].trim(),
                                        service = cols[2].trim(),
                                        scenario = cols[3].trim(),
                                        docGroup = cols[4].trim(),
                                        document = cols[5].trim(),
                                        requirement = cols[6].trim().uppercase(Locale.ROOT),
                                        conditionOrNotes = cols[7].trim(),
                                        formatOrSpec = cols[8].trim(),
                                        officialPortal = cols[9].trim()
                                    )
                                )
                            }
                        }
                    }
                }
            } catch (_: Exception) {
                // Safe empty fallback if called outside Android assets (e.g. JVM unit test)
            }
            cachedRows = parsed
            return parsed
        }
    }

    fun getServicesCatalog(context: Context): List<CsvServiceSummary> {
        val rows = loadRows(context)
        return rows
            .filter { !it.service.contains("GUJCET", ignoreCase = true) }
            .groupBy { it.service }
            .map { (serviceName, serviceRows) ->
                val first = serviceRows.first()
                val scenarios = serviceRows
                    .map { it.scenario }
                    .filter {
                        it.isNotBlank() &&
                            !it.equals("All", ignoreCase = true) &&
                            !it.contains("Scope note", ignoreCase = true) &&
                            !it.contains("Annexure reference", ignoreCase = true)
                    }
                    .distinct()
                CsvServiceSummary(
                    category = first.category,
                    service = serviceName,
                    shortLabel = shortenServiceLabel(serviceName),
                    scenarios = scenarios,
                    officialPortal = first.officialPortal
                )
            }
    }

    /**
     * Resolves a user query (e.g. "gst pvt ltd", "passport tatkaal", "neet", "driving licence renewal")
     * to the best matching CSV service + optional scenario.
     */
    fun findMatchingService(context: Context, query: String): Pair<String, String?>? {
        val q = query.lowercase(Locale.ROOT)
        val rows = loadRows(context)
        if (rows.isEmpty()) return null

        val serviceName = when {
            q.contains("passport") || q.contains("પાસપોર્ટ") -> "Passport (India)"
            q.contains("driving") || q.contains("licence") || q.contains("license") || q.contains("rto") || q.contains("dl") || q.contains("લાયસન્સ") -> "Driving Licence (India)"
            q.contains("visa") || q.contains("schengen") || q.contains("વીઝા") -> "Foreign Visa - Schengen (Indian applicant)"
            q.contains("gst") || q.contains("જીએસટી") -> "GST Registration"
            q.contains("itr") || q.contains("income tax") || q.contains("tax return") -> "Income Tax Return (ITR) filing"
            q.contains("udyam") || q.contains("msme") || q.contains("ઉદ્યમ") -> "Udyam (MSME) Registration"
            q.contains("fssai") || q.contains("food") -> "FSSAI Food Licence / Registration"
            Regex("\\bjee\\b").containsMatchIn(q) -> "JEE Main 2027 (Session 1, NTA)"
            Regex("\\bneet\\b").containsMatchIn(q) -> "NEET UG 2026 (NTA)"
            Regex("\\bupsc\\b").containsMatchIn(q) || q.contains("ias") || q.contains("civil services") -> "UPSC Civil Services Exam (CSE) 2026 cycle"
            q.contains("ssc cgl") || q.contains("staff selection") -> "SSC CGL 2026 (Staff Selection Commission)"
            q.contains("gseb") || Regex("\\bssc\\b").containsMatchIn(q) || Regex("\\bhsc\\b").containsMatchIn(q) || q.contains("10th") || q.contains("12th") ->
                "GSEB SSC (Class 10) & HSC (Class 12) - Gujarat Board 2027"
            else -> null
        } ?: return null

        val scenarios = rows.filter { it.service == serviceName }.map { it.scenario }.distinct()
        val matchedScenario = when {
            serviceName == "Passport (India)" && q.contains("tatkaal") -> scenarios.firstOrNull { it.contains("Tatkaal", ignoreCase = true) }
            serviceName == "Passport (India)" && (q.contains("renew") || q.contains("re-issue") || q.contains("reissue")) -> scenarios.firstOrNull { it.contains("Re-issue (renewal)", ignoreCase = true) }
            serviceName == "Passport (India)" && q.contains("minor") -> scenarios.firstOrNull { it.contains("Minor", ignoreCase = true) }
            serviceName == "Passport (India)" -> scenarios.firstOrNull { it.startsWith("Fresh (adult", ignoreCase = true) }
            serviceName == "Driving Licence (India)" && q.contains("renew") -> scenarios.firstOrNull { it.contains("renewal", ignoreCase = true) }
            serviceName == "Driving Licence (India)" && (q.contains("permanent") || q.contains("dl")) -> scenarios.firstOrNull { it.contains("Permanent", ignoreCase = true) }
            serviceName == "Driving Licence (India)" -> scenarios.firstOrNull { it.contains("Learner", ignoreCase = true) }
            serviceName == "GST Registration" && (q.contains("pvt") || q.contains("private") || q.contains("company")) -> scenarios.firstOrNull { it.contains("Private", ignoreCase = true) }
            serviceName == "GST Registration" && (q.contains("llp") || q.contains("partner")) -> scenarios.firstOrNull { it.contains("Partnership", ignoreCase = true) }
            serviceName == "GST Registration" && q.contains("rent") -> scenarios.firstOrNull { it.contains("RENTED", ignoreCase = true) }
            serviceName == "GST Registration" -> scenarios.firstOrNull { it.contains("Sole proprietorship", ignoreCase = true) }
            serviceName.startsWith("GSEB") && (q.contains("hsc") || q.contains("12th")) -> scenarios.firstOrNull { it.contains("HSC", ignoreCase = true) }
            serviceName.startsWith("GSEB") && (q.contains("ssc") || q.contains("10th")) -> scenarios.firstOrNull { it.contains("SSC", ignoreCase = true) }
            else -> scenarios.firstOrNull()
        }
        return serviceName to matchedScenario
    }

    /**
     * Builds a grounded, de-duplicated checklist for [service] (and optional [scenario]).
     * Automatically collapses MANDATORY_ONE_OF choices into clear bracketed examples, e.g.:
     * "Proof of present address (Aadhaar / Electricity bill / Water bill / Rent agreement / Bank passbook)"
     */
    fun buildChecklistItemsForService(
        context: Context,
        service: String,
        scenario: String? = null
    ): List<GroundedChecklistItemSpec> {
        val allRows = loadRows(context).filter { it.service == service }
        if (allRows.isEmpty()) return emptyList()

        val filtered = if (!scenario.isNullOrBlank()) {
            val specific = allRows.filter {
                it.scenario.equals(scenario, ignoreCase = true) ||
                    it.scenario.contains("All", ignoreCase = true) ||
                    it.scenario.contains("Fresh/Re-issue (all)", ignoreCase = true)
            }
            if (specific.isNotEmpty()) specific else allRows
        } else {
            allRows
        }

        // Skip pure informational rows or "entered only, no upload" rows from the checklist checkboxes
        val actionable = filtered.filter {
            it.requirement !in setOf("INFO", "ENTERED_NOT_UPLOADED")
        }

        val result = mutableListOf<GroundedChecklistItemSpec>()

        // Group by docGroup so "MANDATORY_ONE_OF" alternatives become 1 clear item with bracketed examples!
        val grouped = LinkedHashMap<String, MutableList<IndiaDocCsvRow>>()
        for (row in actionable) {
            val groupKey = if (row.requirement == "MANDATORY_ONE_OF" && row.docGroup.isNotBlank()) {
                "ONE_OF::${row.docGroup.lowercase(Locale.ROOT)}"
            } else {
                "SINGLE::${row.id}"
            }
            grouped.getOrPut(groupKey) { mutableListOf() }.add(row)
        }

        for ((key, groupRows) in grouped) {
            val first = groupRows.first()
            if (key.startsWith("ONE_OF::") && groupRows.size > 1) {
                val examples = groupRows
                    .map { simplifyExampleName(it.document) }
                    .distinct()
                    .take(5)
                val cleanGroupTitle = first.docGroup
                    .replace(Regex("\\s*\\(any one\\)", RegexOption.IGNORE_CASE), "")
                    .trim()
                val titleWithExamples = "$cleanGroupTitle (${examples.joinToString(" / ")})"
                val note = buildString {
                    append("Any ONE valid document required")
                    val extraNote = groupRows.mapNotNull { it.conditionOrNotes.takeIf(String::isNotBlank) }.firstOrNull()
                    if (!extraNote.isNullOrBlank()) append(" • $extraNote")
                    if (first.formatOrSpec.isNotBlank()) append(" [${first.formatOrSpec}]")
                }
                result.add(
                    GroundedChecklistItemSpec(
                        name = titleWithExamples,
                        description = note,
                        requirementType = RequirementType.MANDATORY,
                        exampleKeywords = groupRows.map { it.document.lowercase(Locale.ROOT) }
                    )
                )
            } else {
                val enrichedName = addBracketExamplesIfGeneric(first.document, service)
                val reqType = when (first.requirement) {
                    "OPTIONAL" -> RequirementType.OPTIONAL
                    else -> RequirementType.MANDATORY
                }
                val noteParts = mutableListOf<String>()
                if (first.requirement == "CONDITIONAL") noteParts.add("Conditional")
                if (first.requirement == "EXAM_DAY") noteParts.add("Carry on Exam Day")
                if (first.requirement == "COUNSELLING_STAGE") noteParts.add("Counselling / DV Stage")
                if (first.conditionOrNotes.isNotBlank()) noteParts.add(first.conditionOrNotes)
                if (first.formatOrSpec.isNotBlank()) noteParts.add("Spec: ${first.formatOrSpec}")

                result.add(
                    GroundedChecklistItemSpec(
                        name = enrichedName,
                        description = noteParts.joinToString(" • ").ifBlank { first.docGroup.ifBlank { "Required document" } },
                        requirementType = reqType,
                        exampleKeywords = listOf(first.document.lowercase(Locale.ROOT))
                    )
                )
            }
        }

        return result.distinctBy { it.name.lowercase(Locale.ROOT) }
    }

    /**
     * Generates a compact knowledge snippet from the CSV for Zen AI / OpenRouter prompts
     * so the AI gives 100% accurate India portal rules, specs, and bracketed examples.
     */
    fun buildAiContextSnippet(context: Context, query: String): String {
        val match = findMatchingService(context, query) ?: return ""
        val (service, scenario) = match
        val rows = loadRows(context).filter {
            it.service == service && (scenario == null || it.scenario == scenario || it.scenario.contains("All", ignoreCase = true))
        }.take(22)
        if (rows.isEmpty()) return ""

        val portal = rows.first().officialPortal
        val sb = StringBuilder()
        sb.appendLine("OFFICIAL INDIA REQUIREMENTS DATA FOR: $service (${scenario ?: "All"}) | Portal: $portal")
        for (r in rows) {
            sb.appendLine("- [${r.requirement}] ${r.docGroup}: ${r.document} | Notes: ${r.conditionOrNotes} | Spec: ${r.formatOrSpec}")
        }
        return sb.toString()
    }

    private fun addBracketExamplesIfGeneric(docName: String, service: String): String {
        if (docName.contains("(")) return docName
        val lower = docName.lowercase(Locale.ROOT)
        return when {
            lower == "address proof" || lower == "proof of address" || lower == "address proof of principal place of business" ->
                "$docName (Aadhaar / Electricity Bill / Water Bill / Rent Agreement / Bank Passbook)"
            lower == "age proof" || lower == "proof of age" || lower.contains("any one age proof") ->
                "$docName (Birth Certificate / 10th Marksheet / School Leaving Cert / Passport / PAN)"
            lower.contains("any one address proof") ->
                "$docName (Aadhaar / Passport / Voter ID / Electricity Bill / Rent Agreement)"
            lower.contains("identity proof") || lower == "valid photo id" ->
                "$docName (Aadhaar / PAN / Passport / Voter ID / Driving Licence)"
            lower.contains("category certificate") && !service.contains("Passport") ->
                "$docName (SC / ST / OBC-NCL / EWS)"
            else -> docName
        }
    }

    private fun simplifyExampleName(raw: String): String {
        return raw
            .replace("from Registrar of Births & Deaths / Municipal Corporation", "")
            .replace("(landline or postpaid mobile)", "")
            .replace("letter / card / e-Aadhaar", "")
            .replace("Election Commission photo identity card (EPIC)", "Voter ID (EPIC)")
            .replace("Election Photo Identity Card (EPIC)", "Voter ID (EPIC)")
            .replace("Photo passbook of a running bank account", "Bank Photo Passbook")
            .trim()
    }

    private fun shortenServiceLabel(service: String): String = when {
        service.startsWith("Passport") -> "Passport"
        service.startsWith("Driving Licence") -> "Driving Licence"
        service.startsWith("Foreign Visa") -> "Visa (Schengen)"
        service.startsWith("GST") -> "GST Registration"
        service.startsWith("Income Tax Return") -> "ITR Filing"
        service.startsWith("Udyam") -> "Udyam (MSME)"
        service.startsWith("FSSAI") -> "FSSAI Food Licence"
        service.startsWith("JEE Main") -> "JEE Main"
        service.startsWith("NEET UG") -> "NEET UG"
        service.startsWith("UPSC") -> "UPSC CSE"
        service.startsWith("SSC CGL") -> "SSC CGL"
        service.startsWith("GSEB") -> "SSC / HSC (Board)"
        else -> service
    }

    private fun parseCsvLine(line: String): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            if (inQuotes) {
                if (ch == '"') {
                    if (i + 1 < line.length && line[i + 1] == '"') {
                        current.append('"')
                        i++
                    } else {
                        inQuotes = false
                    }
                } else {
                    current.append(ch)
                }
            } else {
                when (ch) {
                    '"' -> inQuotes = true
                    ',' -> {
                        result.add(current.toString())
                        current.clear()
                    }
                    else -> current.append(ch)
                }
            }
            i++
        }
        result.add(current.toString())
        return result
    }
}
