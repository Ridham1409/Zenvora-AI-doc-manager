package com.zenvora.app.core.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import com.zenvora.app.data.local.db.dao.DocumentDao
import com.zenvora.app.data.local.db.entity.DocumentEntity
import com.zenvora.app.data.local.storage.FileStorageManager
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class OcrAnalysisResult(
    val extractedText: String,
    val suggestedCategory: String,
    val suggestedTitle: String,
    val confidenceScore: Float,
    val textFile: File? = null
)

@Singleton
class OcrEngine @Inject constructor(
    @ApplicationContext private val context: Context,
    private val fileStorageManager: FileStorageManager,
    private val documentDao: DocumentDao,
    private val dispatchers: DispatcherProvider
) {

    private val latinRecognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    private val devanagariRecognizer by lazy {
        try {
            TextRecognition.getClient(
                com.google.mlkit.vision.text.devanagari.DevanagariTextRecognizerOptions.Builder().build()
            )
        } catch (_: Throwable) {
            null
        }
    }

    /**
     * Extracts text from an on-device image or PDF document and classifies it.
     */
    suspend fun analyzeDocument(sourceUri: Uri): Result<OcrAnalysisResult> = withContext(dispatchers.default) {
        runCatching {
            val mimeType = DocumentShareManager.resolveMimeType(sourceUri.toString())
            val fullTextBuilder = StringBuilder()

            if (mimeType == "application/pdf" || sourceUri.toString().endsWith(".pdf", ignoreCase = true)) {
                // Hybrid Page-by-Page Extraction: Digital text where available, ML Kit on-device OCR for scans/images
                val handle = openPdfHandle(sourceUri) ?: throw IllegalStateException("Cannot open PDF for OCR")
                var pdDoc: PDDocument? = null
                try {
                    pdDoc = try {
                        if (handle.tempFile != null && handle.tempFile.exists()) {
                            PDDocument.load(handle.tempFile)
                        } else {
                            openInputStreamSafe(context, sourceUri)?.use { stream -> PDDocument.load(stream) }
                        }
                    } catch (_: Exception) {
                        null
                    }

                    val stripper = pdDoc?.let { PDFTextStripper() }
                    val renderer = PdfRenderer(handle.pfd)
                    try {
                        val totalPages = renderer.pageCount
                        for (pageIdx in 0 until totalPages) {
                            val pageNumber = pageIdx + 1
                            var pageText = ""

                            // 1. Try fast digital selectable text extraction for this specific page
                            if (pdDoc != null && stripper != null && pageNumber <= pdDoc.numberOfPages) {
                                try {
                                    stripper.startPage = pageNumber
                                    stripper.endPage = pageNumber
                                    val digitalText = stripper.getText(pdDoc).trim()
                                    if (digitalText.length >= 20) {
                                        pageText = digitalText
                                    }
                                } catch (_: Exception) {}
                            }

                            // 2. If page has insufficient digital text (< 20 chars), render page and run ML Kit OCR
                            if (pageText.length < 20) {
                                val ocrText = renderer.openPage(pageIdx).use { page ->
                                    val width = (page.width * 1.5f).toInt().coerceIn(600, 1600)
                                    val scale = width.toFloat() / page.width.toFloat()
                                    val height = (page.height * scale).toInt()

                                    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                                    bitmap.eraseColor(Color.WHITE)
                                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)

                                    val recognized = recognizeBitmapText(bitmap)
                                    bitmap.recycle()
                                    recognized.trim()
                                }

                                pageText = when {
                                    pageText.isNotBlank() && ocrText.isNotBlank() -> "$pageText\n$ocrText".trim()
                                    ocrText.isNotBlank() -> ocrText
                                    else -> pageText
                                }
                            }

                            if (pageText.isNotBlank()) {
                                if (fullTextBuilder.isNotEmpty()) fullTextBuilder.append("\n\n--- Page $pageNumber ---\n\n")
                                fullTextBuilder.append(pageText)
                            }
                        }
                    } finally {
                        try { renderer.close() } catch (_: Exception) {}
                    }
                } finally {
                    try { pdDoc?.close() } catch (_: Exception) {}
                    try { handle.pfd.close() } catch (_: Exception) {}
                    handle.tempFile?.delete()
                }
            } else {
                // Image OCR
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(sourceUri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, bounds)
                }
                var sampleSize = 1
                while (bounds.outWidth / sampleSize > 2048 || bounds.outHeight / sampleSize > 2048) {
                    sampleSize *= 2
                }
                val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                val bitmap = context.contentResolver.openInputStream(sourceUri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, decodeOptions)
                } ?: throw IllegalStateException("Cannot decode image for OCR")

                val recognized = recognizeBitmapText(bitmap)
                bitmap.recycle()
                fullTextBuilder.append(recognized)
            }

            val extractedText = fullTextBuilder.toString().trim()
            val (category, confidence) = classifyText(extractedText)
            val smartTitle = generateSmartTitle(extractedText, category)

            // Save extracted text file to derived directory
            val outDir = fileStorageManager.derivedDir
            val safeTxtName = fileStorageManager.getCollisionSafeName(outDir, smartTitle.replace(".pdf", ""), ".txt")
            val textFile = File(outDir, safeTxtName)
            textFile.writeText(extractedText)

            OcrAnalysisResult(
                extractedText = extractedText,
                suggestedCategory = category,
                suggestedTitle = smartTitle,
                confidenceScore = confidence,
                textFile = textFile
            )
        }
    }

    suspend fun recognizeBitmapText(bitmap: Bitmap): String {
        val image = InputImage.fromBitmap(bitmap, 0)

        // 1. Run standard Latin recognizer with bounded timeout so UI/analyzers never stall
        val latinText = kotlinx.coroutines.withTimeoutOrNull(4_500L) {
            suspendCancellableCoroutine<String> { continuation ->
                latinRecognizer.process(image)
                    .addOnSuccessListener { visionText ->
                        if (continuation.isActive) continuation.resume(visionText.text)
                    }
                    .addOnFailureListener {
                        if (continuation.isActive) continuation.resume("")
                    }
            }
        } ?: ""

        // 2. Run Devanagari recognizer with tight timeout (never freeze if offline model isn't downloaded yet)
        val devClient = devanagariRecognizer
        val devanagariText = if (devClient != null) {
            kotlinx.coroutines.withTimeoutOrNull(2_500L) {
                suspendCancellableCoroutine<String> { continuation ->
                    devClient.process(image)
                        .addOnSuccessListener { visionText ->
                            if (continuation.isActive) continuation.resume(visionText.text)
                        }
                        .addOnFailureListener {
                            if (continuation.isActive) continuation.resume("")
                        }
                }
            } ?: ""
        } else ""

        // 3. Intelligent multilingual combination preserving UTF-8 Unicode
        return when {
            devanagariText.isBlank() -> latinText
            latinText.isBlank() -> devanagariText
            latinText == devanagariText -> latinText
            else -> {
                val hasDevanagari = devanagariText.any { it in '\u0900'..'\u097F' }
                if (hasDevanagari) {
                    val distinctLatinLines = latinText.lines().filter { line ->
                        line.isNotBlank() && line.any { it.isLetter() } && !devanagariText.contains(line.trim(), ignoreCase = true)
                    }
                    if (distinctLatinLines.isNotEmpty()) {
                        "$devanagariText\n\n${distinctLatinLines.joinToString("\n")}".trim()
                    } else {
                        devanagariText
                    }
                } else {
                    if (devanagariText.length > latinText.length) devanagariText else latinText
                }
            }
        }
    }

    companion object {
        fun classifyText(text: String): Pair<String, Float> {
            if (text.isBlank()) return Pair("other", 0.1f)
            val lower = text.lowercase(Locale.ROOT)

            val scores = mutableMapOf(
                "identity" to 0,
                "education" to 0,
                "finance" to 0,
                "business" to 0,
                "government" to 0,
                "certificate" to 0,
                "receipt" to 0,
                "medical" to 0
            )

            // Identity keywords
            val identityWords = listOf("passport", "driving licence", "driving license", "licence", "license", "aadhaar", "uidai", "pan card", "income tax department", "permanent account number", "voter", "election commission", "national id", "identity card", "date of birth", "dob", "father's name")
            identityWords.forEach { if (lower.contains(it)) scores["identity"] = scores["identity"]!! + 2 }

            // Education keywords
            val educationWords = listOf("university", "college", "institute", "school", "marksheet", "grade card", "transcript", "bachelor", "master", "degree", "diploma", "semester", "roll number", "examination", "cgpa", "percentage", "passed")
            educationWords.forEach { if (lower.contains(it)) scores["education"] = scores["education"]!! + 2 }

            // Finance keywords
            val financeWords = listOf("bank", "account number", "ifsc", "statement", "statement of account", "debit", "credit", "balance", "transaction", "tax invoice", "gstin", "invoice no", "salary", "payslip", "gross pay", "net pay", "investment")
            financeWords.forEach { if (lower.contains(it)) scores["finance"] = scores["finance"]!! + 2 }

            // Business keywords
            val businessWords = listOf("agreement", "contract", "memorandum", "mou", "non-disclosure", "nda", "partnership", "board resolution", "purchase order", "vendor", "client", "terms and conditions", "director", "incorporation")
            businessWords.forEach { if (lower.contains(it)) scores["business"] = scores["business"]!! + 2 }

            // Government keywords
            val govtWords = listOf("government of", "govt of", "ministry of", "department of", "gazette", "domicile certificate", "caste certificate", "revenue department", "official gazette", "state of", "republic of")
            govtWords.forEach { if (lower.contains(it)) scores["government"] = scores["government"]!! + 2 }

            // Certificate keywords
            val certWords = listOf("certificate of", "awarded to", "successfully completed", "appreciation", "excellence", "recognition", "certified that", "participation", "achievement")
            certWords.forEach { if (lower.contains(it)) scores["certificate"] = scores["certificate"]!! + 2 }

            // Receipt keywords
            val receiptWords = listOf("receipt", "subtotal", "total amount", "cashier", "pos", "store", "tax total", "bill to", "payment method", "change due", "thank you for shopping")
            receiptWords.forEach { if (lower.contains(it)) scores["receipt"] = scores["receipt"]!! + 2 }

            // Medical keywords
            val medicalWords = listOf("hospital", "clinic", "doctor", "dr.", "prescription", "diagnosis", "patient", "medical report", "laboratory", "blood test", "rx", "pharmacy", "dosage", "treatment", "pathology")
            medicalWords.forEach { if (lower.contains(it)) scores["medical"] = scores["medical"]!! + 2 }

            // Hindi / Devanagari Multilingual Keywords
            val hindiIdentity = listOf("आधार", "पहचान", "पासपोर्ट", "लाइसेंस", "मतदाता", "निर्वाचन", "पैन कार्ड", "जन्म तिथि")
            hindiIdentity.forEach { if (text.contains(it)) scores["identity"] = scores["identity"]!! + 3 }

            val hindiEdu = listOf("विश्वविद्यालय", "महाविद्यालय", "संस्थान", "विद्यालय", "अंकतालिका", "प्रमाणपत्र", "डिग्री", "डिप्लोमा")
            hindiEdu.forEach { if (text.contains(it)) scores["education"] = scores["education"]!! + 3 }

            val hindiFinance = listOf("बैंक", "खाता", "वेतन", "राशि", "रुपये", "ब्याज", "लेनदेन", "चालान")
            hindiFinance.forEach { if (text.contains(it)) scores["finance"] = scores["finance"]!! + 3 }

            val hindiMedical = listOf("अस्पताल", "चिकित्सा", "डॉक्टर", "दवा", "नुस्खा", "रोगी", "जांच रिपोर्ट")
            hindiMedical.forEach { if (text.contains(it)) scores["medical"] = scores["medical"]!! + 3 }

            val hindiGovt = listOf("भारत सरकार", "शासन", "मंत्रालय", "विभाग", "राजपत्र", "प्रमाण पत्र")
            hindiGovt.forEach { if (text.contains(it)) scores["government"] = scores["government"]!! + 3 }

            val hindiCert = listOf("प्रशंसा पत्र", "प्रमाणित", "सफलतापूर्वक", "उत्तीर्ण")
            hindiCert.forEach { if (text.contains(it)) scores["certificate"] = scores["certificate"]!! + 3 }

            val best = scores.maxByOrNull { it.value }
            val maxScore = best?.value ?: 0

            return if (best != null && maxScore > 0) {
                val confidence = (0.4f + (maxScore.toFloat() / 10f)).coerceIn(0.4f, 0.95f)
                Pair(best.key, confidence)
            } else {
                Pair("other", 0.2f)
            }
        }

        fun generateSmartTitle(text: String, category: String): String {
            val dateFormat = SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(Date())
            val lower = text.lowercase(Locale.ROOT)

            val specificName = when (category) {
                "identity" -> when {
                    lower.contains("passport") -> "Passport"
                    lower.contains("driving") || lower.contains("licence") || lower.contains("license") -> "Driving_License"
                    lower.contains("aadhaar") -> "Aadhaar_Card"
                    lower.contains("pan") -> "PAN_Card"
                    lower.contains("voter") -> "Voter_ID"
                    else -> "Identity_Document"
                }
                "education" -> when {
                    lower.contains("transcript") -> "Transcript"
                    lower.contains("marksheet") || lower.contains("grade") -> "Marksheet"
                    lower.contains("degree") -> "Degree_Certificate"
                    lower.contains("diploma") -> "Diploma"
                    else -> "Academic_Document"
                }
                "finance" -> when {
                    lower.contains("invoice") -> "Invoice"
                    lower.contains("salary") || lower.contains("payslip") -> "Salary_Slip"
                    lower.contains("bank") || lower.contains("statement") -> "Bank_Statement"
                    else -> "Financial_Document"
                }
                "receipt" -> "Receipt"
                "medical" -> when {
                    lower.contains("prescription") -> "Prescription"
                    lower.contains("report") || lower.contains("lab") -> "Medical_Report"
                    else -> "Medical_Record"
                }
                "certificate" -> "Certificate"
                "government" -> "Govt_Document"
                "business" -> "Business_Contract"
                else -> "Document"
            }

            return "${specificName}_$dateFormat"
        }

        fun openInputStreamSafe(context: Context, uri: Uri): java.io.InputStream? {
            return when (uri.scheme) {
                "content" -> try { context.contentResolver.openInputStream(uri) } catch (_: Exception) { null }
                "file" -> try { File(uri.path ?: "").inputStream() } catch (_: Exception) { null }
                else -> {
                    val f = File(uri.toString())
                    if (f.exists() && f.canRead()) try { f.inputStream() } catch (_: Exception) { null }
                    else try { context.contentResolver.openInputStream(uri) } catch (_: Exception) { null }
                }
            }
        }

        fun extractDirectPdfText(context: Context, uri: Uri): String {
            return try {
                openInputStreamSafe(context, uri)?.use { stream ->
                    val pdDoc = PDDocument.load(stream)
                    val stripper = PDFTextStripper().apply {
                        startPage = 1
                        endPage = pdDoc.numberOfPages
                    }
                    val text = stripper.getText(pdDoc).trim()
                    pdDoc.close()
                    text
                } ?: ""
            } catch (_: Exception) {
                ""
            }
        }

        fun extractDirectPdfTextFromFile(file: File): String {
            return try {
                if (!file.exists() || !file.canRead()) return ""
                val pdDoc = PDDocument.load(file)
                val stripper = PDFTextStripper().apply {
                    startPage = 1
                    endPage = pdDoc.numberOfPages
                }
                val text = stripper.getText(pdDoc).trim()
                pdDoc.close()
                text
            } catch (_: Exception) {
                ""
            }
        }
    }

    private data class PdfHandle(
        val pfd: ParcelFileDescriptor,
        val tempFile: File? = null
    )

    private fun openPdfHandle(uri: Uri): PdfHandle? {
        // 1. Direct file access (always seekable)
        if (uri.scheme == "file" || uri.scheme == null) {
            val file = File(uri.path ?: uri.toString())
            if (file.exists() && file.canRead()) {
                val pfd = try {
                    ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
                } catch (_: Exception) { null }
                if (pfd != null) return PdfHandle(pfd, null)
            }
        }

        // 2. Try direct contentResolver descriptor if seekable
        if (uri.scheme == "content") {
            try {
                val directPfd = context.contentResolver.openFileDescriptor(uri, "r")
                if (directPfd != null) {
                    try {
                        val testRenderer = PdfRenderer(directPfd)
                        testRenderer.close()
                        // Reopen fresh descriptor for actual sequential page rendering
                        val freshPfd = context.contentResolver.openFileDescriptor(uri, "r")
                        if (freshPfd != null) return PdfHandle(freshPfd, null)
                    } catch (_: Exception) {
                        try { directPfd.close() } catch (_: Exception) {}
                    }
                }
            } catch (_: Exception) {}
        }

        // 3. Fallback: stream into temporary cache file to guarantee seekable descriptor
        return try {
            val tempFile = File(context.cacheDir, "ocr_${UUID.randomUUID()}.pdf")
            openInputStreamSafe(context, uri)?.use { input ->
                tempFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            if (tempFile.exists() && tempFile.length() > 0) {
                val pfd = ParcelFileDescriptor.open(tempFile, ParcelFileDescriptor.MODE_READ_ONLY)
                PdfHandle(pfd, tempFile)
            } else {
                tempFile.delete()
                null
            }
        } catch (_: Exception) {
            null
        }
    }
}
