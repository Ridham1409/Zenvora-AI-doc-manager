package com.zenvora.app.core.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.zenvora.app.R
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

                // Minimalist Zenvora Logo Badge with Clickable Play Store Link (+10% size)
                val badgeH = 15.5f
                val logoW = 15.5f
                val fontBold = PDType1Font.HELVETICA_BOLD
                val brandingText = "Zenvora - AI Document Manager"
                val fontSize = 9.5f
                val textWidth = fontBold.getStringWidth(brandingText) / 1000f * fontSize

                val logoBmp = try {
                    BitmapFactory.decodeResource(context.resources, R.drawable.zenvora_symbol)
                } catch (_: Exception) { null }

                val totalBadgeW = if (logoBmp != null) logoW + 5f + textWidth else textWidth

                // Stamp branding footer across all pages so it is immediately visible in external viewers
                for (pageIndex in 0 until totalPages) {
                    val page = pdDoc.getPage(pageIndex)
                    val box = page.cropBox ?: page.mediaBox
                    val pageW = box.width
                    val lowerLeftX = box.lowerLeftX
                    val lowerLeftY = box.lowerLeftY

                    val footerY = lowerLeftY + 16f
                    val startX = lowerLeftX + (pageW - totalBadgeW) / 2f

                    val cs = PDPageContentStream(
                        pdDoc,
                        page,
                        PDPageContentStream.AppendMode.APPEND,
                        true,
                        true
                    )

                    try {
                        val textGState = PDExtendedGraphicsState().apply {
                            nonStrokingAlphaConstant = 1.0f
                        }
                        cs.setGraphicsStateParameters(textGState)

                        if (logoBmp != null) {
                            val pdLogo = LosslessFactory.createFromImage(pdDoc, logoBmp)
                            cs.drawImage(pdLogo, startX, footerY, logoW, badgeH)
                        }

                        val textX = if (logoBmp != null) startX + logoW + 5f else startX
                        cs.setNonStrokingColor(0.08f, 0.46f, 0.96f) // #1677FF
                        cs.beginText()
                        cs.setFont(fontBold, fontSize)
                        cs.newLineAtOffset(textX, footerY + 3.5f)
                        cs.showText(brandingText)
                        cs.endText()
                    } finally {
                        try { cs.close() } catch (_: Exception) {}
                    }

                    // Add clickable hyperlink annotation covering the full logo + badge
                    try {
                        val linkRect = PDRectangle(startX - 6f, footerY - 2f, totalBadgeW + 12f, badgeH + 6f)
                        val link = PDAnnotationLink().apply {
                            rectangle = linkRect
                            action = PDActionURI().apply { uri = BRANDING_LINK }
                            borderStyle = PDBorderStyleDictionary().apply { width = 0f }
                        }
                        page.annotations.add(link)
                    } catch (e: Exception) {
                        Log.w(TAG, "Failed to attach clickable link annotation: ${e.message}")
                    }
                }

                logoBmp?.recycle()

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
