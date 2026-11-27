package com.zenvora.app.data.scan

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * On-device OCR document content classifier powered by Google ML Kit.
 * Extracts text from the first page of PDFs and images and assigns categories
 * with confidence scores (0-95).
 */
@Singleton
class OcrClassifier(
    private val context: Context?,
    @Suppress("UNUSED_PARAMETER") dummy: Unit = Unit
) {
    @Inject
    constructor(@ApplicationContext context: Context) : this(context, Unit)

    /** Secondary constructor for unit testing */
    constructor() : this(null, Unit)

    suspend fun classifyByContent(filePath: String): Pair<DocCategory, Int> {
        val text = extractText(filePath).lowercase()
        return classifyExtractedText(text)
    }

    suspend fun classifyAndExtractText(filePath: String): Triple<DocCategory, Int, String> {
        val text = extractText(filePath)
        val (cat, conf) = classifyExtractedText(text.lowercase())
        return Triple(cat, conf, text)
    }

    /**
     * Internal rule-matching engine for extracted OCR text.
     */
    fun classifyExtractedText(text: String): Pair<DocCategory, Int> {
        val lowerText = text.lowercase()
        if (lowerText.length < 20) return Pair(DocCategory.OTHER, 0)

        val contentRules = listOf(
            DocCategory.IDENTITY to listOf(
                "government of india", "republic of india", "ministry of road",
                "transport authority", "unique identification", "uidai",
                "income tax department", "permanent account", "election commission",
                "date of birth", "d.o.b", "father's name", "mother's name"
            ),
            DocCategory.EDUCATION to listOf(
                "gujarat technological university", "roll number", "roll no",
                "examination result", "marks obtained", "grade point average",
                "this is to certify", "successfully completed", "academic year",
                "subject code", "theory marks", "practical marks"
            ),
            DocCategory.FINANCE to listOf(
                "gstin", "tax invoice", "total amount", "cgst", "sgst", "igst",
                "assessment year", "total income", "bank of", "account number",
                "ifsc", "salary for the month", "basic pay", "gross salary"
            ),
            DocCategory.BUSINESS to listOf(
                "this agreement", "party of the first part", "whereas",
                "terms and conditions", "hereby appointed", "cin no",
                "company identification", "registered office"
            ),
            DocCategory.CERTIFICATES to listOf(
                "this is to certify", "awarded to", "in recognition of",
                "has successfully completed", "certificate of completion",
                "certificate of participation"
            )
        )

        var bestCategory = DocCategory.OTHER
        var bestScore = 0

        for ((category, keywords) in contentRules) {
            val score = keywords.count { lowerText.contains(it) } * 20
            if (score > bestScore) {
                bestScore = score
                bestCategory = category
            }
        }

        return Pair(bestCategory, minOf(bestScore, 95))
    }

    private suspend fun extractText(filePath: String): String {
        return withContext(Dispatchers.IO) {
            when {
                filePath.endsWith(".pdf", ignoreCase = true) -> extractFromPdf(filePath)
                else -> extractFromImage(filePath)
            }
        }
    }

    private fun extractFromPdf(path: String): String {
        return try {
            val file = File(path)
            if (!file.exists() || !file.canRead()) return ""

            // Prefer fast selectable text extraction via PDFTextStripper before falling back to bitmap OCR
            val direct = try {
                val pdDoc = PDDocument.load(file)
                val stripper = PDFTextStripper().apply {
                    startPage = 1
                    endPage = pdDoc.numberOfPages.coerceAtMost(2)
                }
                val t = stripper.getText(pdDoc).trim()
                pdDoc.close()
                t
            } catch (_: Exception) {
                ""
            }

            if (direct.isNotBlank() && direct.length >= 20) {
                return direct
            }

            val fd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            val renderer = PdfRenderer(fd)
            if (renderer.pageCount == 0) {
                renderer.close()
                fd.close()
                return ""
            }
            val page = renderer.openPage(0)
            val bitmap = Bitmap.createBitmap(page.width * 2, page.height * 2, Bitmap.Config.ARGB_8888)
            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            page.close()
            renderer.close()
            fd.close()
            runMlKit(bitmap)
        } catch (_: Exception) {
            ""
        }
    }

    private fun extractFromImage(path: String): String {
        return try {
            val bitmap = BitmapFactory.decodeFile(path) ?: return ""
            runMlKit(bitmap)
        } catch (_: Exception) {
            ""
        }
    }

    private fun runMlKit(bitmap: Bitmap): String {
        var result = ""
        val latch = CountDownLatch(1)
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        recognizer.process(InputImage.fromBitmap(bitmap, 0))
            .addOnSuccessListener { visionText ->
                result = visionText.text
                latch.countDown()
            }
            .addOnFailureListener { latch.countDown() }
        latch.await(10, TimeUnit.SECONDS)
        return result
    }
}
