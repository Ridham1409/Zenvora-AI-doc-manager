package com.zenvora.app.data.scan

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

enum class DocCategory { IDENTITY, EDUCATION, FINANCE, BUSINESS, CERTIFICATES, OTHER }

val DocCategory.categoryId: String
    get() = when (this) {
        DocCategory.IDENTITY -> "identity"
        DocCategory.EDUCATION -> "education"
        DocCategory.FINANCE -> "finance"
        DocCategory.BUSINESS -> "business"
        DocCategory.CERTIFICATES -> "certificates"
        DocCategory.OTHER -> "other"
    }

fun String.toDocCategory(): DocCategory = when (this.lowercase()) {
    "identity" -> DocCategory.IDENTITY
    "education" -> DocCategory.EDUCATION
    "finance", "receipt" -> DocCategory.FINANCE
    "business" -> DocCategory.BUSINESS
    "certificates", "certificate" -> DocCategory.CERTIFICATES
    else -> DocCategory.OTHER
}

/**
 * Privacy-respecting on-device Document Classifier with local learning capability.
 * Stores user-confirmed category corrections in local SharedPreferences without any cloud upload.
 */
@Singleton
class DocumentClassifier private constructor(
    private val context: Context?,
    @Suppress("UNUSED_PARAMETER") forTesting: Boolean
) {
    @Inject
    constructor(@ApplicationContext context: Context) : this(context, false)

    constructor() : this(null, true)

    private val prefs = context?.getSharedPreferences("zenvora_ai_corrections", Context.MODE_PRIVATE)

    /**
     * Records a user's confirmed document category correction locally on the device.
     * Extracts meaningful keyword stems from the document name to improve future classification.
     */
    fun recordUserCorrection(filename: String, targetCategory: String) {
        val prefs = this.prefs ?: return
        val sanitized = sanitize(filename)
        val tokens = sanitized.split(" ").filter { it.length >= 3 && it !in STOP_WORDS }
        val editor = prefs.edit()
        for (token in tokens) {
            editor.putString("learned_$token", targetCategory.lowercase())
        }
        editor.apply()
    }

    fun classifyByFilename(filename: String): Pair<DocCategory, Int> {
        val sanitized = sanitize(filename)

        // 1. Check local learned preferences first (user-confirmed signals)
        val tokens = sanitized.split(" ").filter { it.length >= 3 && it !in STOP_WORDS }
        for (token in tokens) {
            val learnedCat = prefs?.getString("learned_$token", null)
            if (learnedCat != null) {
                return Pair(learnedCat.toDocCategory(), 92)
            }
        }

        // 2. High-precision rule matching
        val rules = listOf(
            DocCategory.IDENTITY to listOf(
                "aadhaar", "aadhar", "adhar", "uidai", "driving licence", "driving license",
                "dl ", " dl.", "pan card", "pan ", "passport", "voter id", "voter card",
                "election card", "birth certificate", "ration card", "voterid", "adhaar", "identity card", "id card"
            ),
            DocCategory.EDUCATION to listOf(
                "marksheet", "mark sheet", "result", "semester", "admit card",
                "hall ticket", "degree", "diploma", "transcript", "gtu", "cbse",
                "ssc", "hsc", "10th", "12th", "sem ", "grade card", "bonafide",
                "leaving certificate", "school", "college", "university", "certificate of education"
            ),
            DocCategory.FINANCE to listOf(
                "invoice", "bill", "light bill", "bijli", "electricity", "gas bill", "water bill",
                "gst", "receipt", "salary", "itr", "income tax",
                "bank statement", "statement", "payslip", "pay slip", "form 16",
                "tds", "tax", "ledger", "balance sheet", "ca certificate"
            ),
            DocCategory.BUSINESS to listOf(
                "offer letter", "appointment", "contract", "nda", "agreement",
                "mou", "registration", "incorporation", "gst certificate",
                "shop act", "trade license", "udyam", "partnership", "trade agreement"
            ),
            DocCategory.CERTIFICATES to listOf(
                "certificate", "certify", "awarded", "completion", "achievement",
                "participation", "internship", "training", "appreciation"
            )
        )

        for ((category, keywords) in rules) {
            for (keyword in keywords) {
                if (sanitized.contains(keyword)) {
                    return Pair(category, 85)
                }
            }
        }

        return Pair(DocCategory.OTHER, 0)
    }

    private fun sanitize(input: String): String {
        return input.lowercase()
            .replace(".pdf", " ")
            .replace(".jpg", " ")
            .replace(".jpeg", " ")
            .replace(".png", " ")
            .replace("_", " ")
            .replace("-", " ")
            .replace(Regex("[^a-z0-9\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    companion object {
        private val STOP_WORDS = setOf("the", "and", "for", "with", "document", "file", "scan", "page", "copy", "pdf", "img", "image")
    }
}
