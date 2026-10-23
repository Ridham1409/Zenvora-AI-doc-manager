package com.zenvora.app.core.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.util.Log
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import com.tom_roush.pdfbox.pdmodel.graphics.color.PDColor
import com.tom_roush.pdfbox.pdmodel.graphics.color.PDDeviceRGB
import com.tom_roush.pdfbox.pdmodel.graphics.image.LosslessFactory
import com.tom_roush.pdfbox.pdmodel.graphics.state.PDExtendedGraphicsState
import com.tom_roush.pdfbox.pdmodel.interactive.action.PDActionURI
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotationLink
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDBorderStyleDictionary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream

/**
 * Handles adding clean, minimal Zenvora branding to shared PDF copies.
 *
 * Strict Rules:
 * - NEVER modifies or overwrites the user's original PDF document.
 * - Always creates a temporary copy in cacheDir/shared_exports.
 * - Includes "Shared with Zenvora" and official app link "play.google.com/store/apps/details?id=com.xpeartz.zenvora".
 * - If PDF is password-protected or cannot be safely modified, returns the original file gracefully.
 * - Never adds multiple duplicate branding footers on repeat shares.
 */
object PdfBrandingManager {

    private const val TAG = "PdfBrandingManager"
    const val BRANDING_TEXT = "Scanned with Zenvora"
    const val BRANDING_LINK = "https://play.google.com/store/apps/details?id=com.xpeartz.zenvora"

    /**
     * Creates a branded temporary copy of the PDF for sharing.
     * If the source is not a PDF, is password-protected, or fails safely,
     * returns null so the caller falls back to sharing the unbranded file.
     */
    suspend fun createBrandedPdfCopy(
        context: Context,
        sourceUriString: String,
        displayName: String
    ): File? = withContext(Dispatchers.IO) {
        val shareDir = File(context.cacheDir, "shared_exports").apply { mkdirs() }

        // Housekeeping: clean temporary share files older than 30 minutes
        try {
            val now = System.currentTimeMillis()
            shareDir.listFiles()?.forEach { f ->
                if (now - f.lastModified() > 1800_000L || f.name.startsWith("temp_brand_")) {
                    f.delete()
                }
            }
        } catch (_: Exception) {}

        val safeBaseName = displayName.substringBeforeLast(".").ifBlank { "Document" }
        val outputFile = File(shareDir, "${safeBaseName}_Shared_${System.currentTimeMillis()}.pdf")
        val tempRawCopy = File(shareDir, "temp_brand_${System.currentTimeMillis()}.pdf")

        try {
            // Copy source stream to temp working file
            val srcUri = Uri.parse(sourceUriString)
            val inputStream = openInputStream(context, srcUri) ?: return@withContext null

            inputStream.use { inStream ->
                FileOutputStream(tempRawCopy).use { outStream ->
                    inStream.copyTo(outStream)
                }
            }

            if (!tempRawCopy.exists() || tempRawCopy.length() == 0L) {
                tempRawCopy.delete()
                return@withContext null
            }

            // Load and inspect PDF with PDFBox
            val pdDoc = runCatching { PDDocument.load(tempRawCopy) }.getOrNull()
            if (pdDoc == null) {
                tempRawCopy.delete()
                return@withContext null
            }

            try {
                // If encrypted, we cannot safely modify without password. Fall back safely.
                if (pdDoc.isEncrypted) {
                    Log.i(TAG, "Document is encrypted. Returning null for safe unbranded fallback.")
                    return@withContext null
                }

                val totalPages = pdDoc.numberOfPages
                if (totalPages <= 0) {
                    return@withContext null
                }

                // Append minimal, elegant Zenvora branding footer on the last page
                val lastPage = pdDoc.getPage(totalPages - 1)
                val mediaBox = lastPage.mediaBox
                val pageW = mediaBox.width
                val pageH = mediaBox.height

                // Draw clean branding text without any background box, with clickable Play Store link
                val footerH = 20f
                val footerY = 8f

                val cs = PDPageContentStream(
                    pdDoc,
                    lastPage,
                    PDPageContentStream.AppendMode.APPEND,
                    true,
                    true
                )

                val fontBold = PDType1Font.HELVETICA_BOLD
                val brandingText = BRANDING_TEXT
                val fontSize = 9.0f

                val textWidth = fontBold.getStringWidth(brandingText) / 1000f * fontSize
                val startX = (pageW - textWidth) / 2f
                val textY = footerY + 5f

                try {
                    // Reset graphics state for clean crisp text (no background box)
                    val textGState = PDExtendedGraphicsState().apply {
                        nonStrokingAlphaConstant = 1.0f
                    }
                    cs.setGraphicsStateParameters(textGState)

                    // Draw "Scanned with Zenvora" in Royal Accent Blue (#1677FF)
                    cs.setNonStrokingColor(0.08f, 0.46f, 0.96f)
                    cs.beginText()
                    cs.setFont(fontBold, fontSize)
                    cs.newLineAtOffset(startX, textY)
                    cs.showText(brandingText)
                    cs.endText()
                } finally {
                    try { cs.close() } catch (_: Exception) {}
                }

                // Add genuine clickable hyperlink annotation pointing directly to Google Play Store
                try {
                    val linkRect = PDRectangle(startX - 4f, textY - 2f, textWidth + 8f, fontSize + 4f)
                    val link = PDAnnotationLink().apply {
                        rectangle = linkRect
                        action = PDActionURI().apply { uri = BRANDING_LINK }
                        borderStyle = PDBorderStyleDictionary().apply { width = 0f }
                    }
                    lastPage.annotations.add(link)
                } catch (e: Exception) {
                    Log.w(TAG, "Failed to attach clickable link annotation: ${e.message}")
                }

                // Save branded copy
                pdDoc.save(outputFile)
            } finally {
                try { pdDoc.close() } catch (_: Exception) {}
                tempRawCopy.delete()
            }

            if (outputFile.exists() && outputFile.length() > 0L) {
                outputFile
            } else {
                null
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to apply branding to PDF: ${e.message}. Safe fallback active.")
            try { tempRawCopy.delete() } catch (_: Exception) {}
            try { outputFile.delete() } catch (_: Exception) {}
            null
        }
    }

    private fun openInputStream(context: Context, uri: Uri): InputStream? {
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
}
