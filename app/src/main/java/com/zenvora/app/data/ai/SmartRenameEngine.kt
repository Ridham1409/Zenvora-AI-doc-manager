package com.zenvora.app.data.ai

import com.zenvora.app.data.local.db.entity.DocumentEntity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Result model representing a verifiable, on-device smart rename suggestion.
 */
data class SmartRenameSuggestion(
    val documentId: String,
    val currentName: String,
    val suggestedName: String,
    val detectedType: String,
    val detectedEntity: String?,
    val rationale: String
)

/**
 * 100% On-Device Smart Document Auto-Renaming Engine.
 * Extracts only genuinely supported document types and verified entity labels.
 * Produces clean, filesystem-safe filenames with extension preservation.
 * Never hallucinates or invents personal details.
 */
@Singleton
class SmartRenameEngine @Inject constructor() {

    fun suggestRename(document: DocumentEntity): SmartRenameSuggestion {
        val extension = document.displayName.substringAfterLast('.', "").let {
            if (it.isNotBlank()) ".$it" else ""
        }

        val text = document.extractedText ?: ""
        val lowerText = text.lowercase(Locale.ROOT)
        val lowerName = document.displayName.lowercase(Locale.ROOT)

        // 1. Detect Document Type
        val (docType, typeLabel) = detectDocumentType(lowerName, lowerText, document.categoryId)

        // 2. Detect Genuinely Present Entity or Person Name
        val detectedName = extractVerifiedEntityName(text)

        // 3. Assemble Clean, Filesystem-Safe Name
        val dateSuffix = SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(
            Date(document.createdAt.takeIf { it > 0 } ?: System.currentTimeMillis())
        )

        val candidateBaseName = when {
            detectedName != null -> "${docType}_${detectedName}"
            else -> "${docType}_$dateSuffix"
        }

        val sanitizedBase = sanitizeFilename(candidateBaseName)
        val finalSuggestedName = "$sanitizedBase$extension"

        val rationale = when {
            detectedName != null -> "Detected $typeLabel with verified holder name \"${detectedName.replace('_', ' ')}\" from document content."
            else -> "Identified $typeLabel from document content."
        }

        return SmartRenameSuggestion(
            documentId = document.id,
            currentName = document.displayName,
            suggestedName = finalSuggestedName,
            detectedType = typeLabel,
            detectedEntity = detectedName,
            rationale = rationale
        )
    }

    internal fun sanitizeFilename(name: String): String {
        return name
            .replace(Regex("[/\\\\?%*:|\"<>\\s]+"), "_")
            .replace(Regex("_+"), "_")
            .trim('_')
            .take(50)
            .ifBlank { "Document" }
    }

    internal fun detectDocumentType(nameLower: String, textLower: String, categoryId: String): Pair<String, String> {
        return when {
            // Specific institution bank statements / passbooks
            textLower.contains("state bank of india") || textLower.contains("sbi passbook") || (nameLower.contains("sbi") && (textLower.contains("account") || nameLower.contains("statement") || nameLower.contains("passbook"))) ->
                Pair("SBI_Bank_Statement", "SBI Bank Statement")
            textLower.contains("hdfc bank") || (nameLower.contains("hdfc") && (textLower.contains("account") || nameLower.contains("statement"))) ->
                Pair("HDFC_Bank_Statement", "HDFC Bank Statement")
            textLower.contains("icici bank") || (nameLower.contains("icici") && (textLower.contains("account") || nameLower.contains("statement"))) ->
                Pair("ICICI_Bank_Statement", "ICICI Bank Statement")
            textLower.contains("axis bank") || (nameLower.contains("axis") && (textLower.contains("account") || nameLower.contains("statement"))) ->
                Pair("Axis_Bank_Statement", "Axis Bank Statement")
            textLower.contains("punjab national bank") || textLower.contains("pnb bank") || (nameLower.contains("pnb") && (textLower.contains("account") || nameLower.contains("statement"))) ->
                Pair("PNB_Bank_Statement", "PNB Bank Statement")
            textLower.contains("bank of baroda") || (nameLower.contains("bob") && (textLower.contains("account") || nameLower.contains("statement"))) ->
                Pair("BoB_Bank_Statement", "Bank of Baroda Statement")

            // Life & Health Insurance
            textLower.contains("life insurance corporation") || textLower.contains("lic of india") || nameLower.contains("lic") ->
                Pair("LIC_Insurance_Policy", "LIC Insurance Policy")
            textLower.contains("insurance policy") || textLower.contains("policy schedule") || nameLower.contains("insurance") || textLower.contains("premium paid") ->
                Pair("Insurance_Policy", "Insurance Policy")

            // Education Fee Receipts
            textLower.contains("college fee") || textLower.contains("tuition fee") || (nameLower.contains("fee") && (nameLower.contains("college") || textLower.contains("university") || textLower.contains("semester"))) ->
                Pair("College_Fee_Receipt", "College Fee Receipt")
            textLower.contains("school fee") || (nameLower.contains("school") && nameLower.contains("fee")) ->
                Pair("School_Fee_Receipt", "School Fee Receipt")

            // Registration & Vehicle RC
            textLower.contains("certificate of registration") || textLower.contains("rc book") || textLower.contains("registration certificate") || textLower.contains("motor vehicles act") || nameLower.contains("rc_book") ->
                Pair("Vehicle_RC_Book", "Vehicle RC Book")

            // Rent / Lease Agreement
            textLower.contains("rent agreement") || textLower.contains("tenancy agreement") || textLower.contains("lease agreement") || textLower.contains("leave and license") || nameLower.contains("rent") ->
                Pair("Rent_Agreement", "Rent Agreement")

            // Certificates: Birth & Income
            textLower.contains("birth certificate") || (textLower.contains("date of birth") && textLower.contains("municipal corporation")) || nameLower.contains("birth_cert") ->
                Pair("Birth_Certificate", "Birth Certificate")
            textLower.contains("income certificate") || textLower.contains("tahsildar") || (textLower.contains("annual income") && textLower.contains("revenue department")) || nameLower.contains("income_cert") ->
                Pair("Income_Certificate", "Income Certificate")

            // Standard Identity & Education Documents
            textLower.contains("driving licence") || textLower.contains("driving license") || nameLower.contains("driving") || nameLower.contains("licence") || nameLower.contains("license") || nameLower.contains("dl") ->
                Pair("Driving_Licence", "Driving Licence")
            textLower.contains("passport") || nameLower.contains("passport") ->
                Pair("Passport", "Passport")
            textLower.contains("aadhaar") || textLower.contains("uidai") || nameLower.contains("aadhaar") || nameLower.contains("aadhar") ->
                Pair("Aadhaar_Card", "Aadhaar Card")
            textLower.contains("income tax department") || textLower.contains("pan card") || textLower.contains("permanent account number") || nameLower.contains("pan") ->
                Pair("PAN_Card", "PAN Card")
            textLower.contains("voter") || textLower.contains("election commission") || nameLower.contains("voter") ->
                Pair("Voter_ID", "Voter ID")
            textLower.contains("marksheet") || textLower.contains("grade card") || textLower.contains("statement of marks") || nameLower.contains("marksheet") ->
                Pair("Marksheet", "Marksheet")
            textLower.contains("degree certificate") || textLower.contains("bachelor") || textLower.contains("master") || nameLower.contains("degree") ->
                Pair("Degree_Certificate", "Degree Certificate")
            textLower.contains("electricity bill") || textLower.contains("torrent power") || textLower.contains("bijli bill") || textLower.contains("power corporation") || nameLower.contains("electricity") || nameLower.contains("bill") ->
                Pair("Electricity_Bill", "Electricity Bill")
            textLower.contains("tax invoice") || textLower.contains("invoice no") || textLower.contains("gstin") || nameLower.contains("invoice") ->
                Pair("Invoice", "Invoice")
            textLower.contains("salary slip") || textLower.contains("payslip") || textLower.contains("gross pay") || nameLower.contains("salary") || nameLower.contains("payslip") ->
                Pair("Salary_Slip", "Salary Slip")
            textLower.contains("bank statement") || textLower.contains("account statement") || nameLower.contains("statement") ->
                Pair("Bank_Statement", "Bank Statement")
            textLower.contains("prescription") || textLower.contains("doctor") || textLower.contains("hospital") || textLower.contains("clinic") ->
                Pair("Medical_Record", "Medical Record")
            textLower.contains("certificate of") || textLower.contains("certify that") || textLower.contains("appreciation") || nameLower.contains("certificate") ->
                Pair("Certificate", "Certificate")
            categoryId == "identity" -> Pair("Identity_Document", "Identity Document")
            categoryId == "education" -> Pair("Academic_Document", "Academic Document")
            categoryId == "finance" -> Pair("Financial_Document", "Financial Document")
            categoryId == "medical" -> Pair("Medical_Document", "Medical Document")
            else -> Pair("Document", "Document")
        }
    }

    internal fun extractVerifiedEntityName(text: String): String? {
        if (text.isBlank()) return null

        val patterns = listOf(
            Regex("(?i)(?:Name[ \\t]*[:\\-]|Name[ \\t]+of[ \\t]+Holder[ \\t]*[:\\-]|Issued[ \\t]+to[ \\t]*[:\\-]|Customer[ \\t]+Name[ \\t]*[:\\-])[ \\t]*([A-Za-z]{2,20}(?:[ \\t]+[A-Za-z]{2,20}){0,2})"),
            Regex("(?i)(?:This[ \\t]+is[ \\t]+to[ \\t]+certify[ \\t]+that)[ \\t]+([A-Za-z]{2,20}(?:[ \\t]+[A-Za-z]{2,20}){0,2})")
        )

        for (pattern in patterns) {
            val match = pattern.find(text)
            if (match != null && match.groupValues.size > 1) {
                val candidate = match.groupValues[1].trim()
                val lowerCandidate = candidate.lowercase(Locale.ROOT)
                val blacklist = listOf("department", "government", "signature", "authority", "republic", "officer", "limited", "company", "india", "date", "address", "holder")
                if (candidate.length in 3..35 && blacklist.none { lowerCandidate.contains(it) }) {
                    return candidate.split(" ").filter { it.isNotBlank() }.joinToString("_") { word ->
                        word.lowercase(Locale.ROOT).replaceFirstChar { it.uppercase() }
                    }
                }
            }
        }
        return null
    }
}
