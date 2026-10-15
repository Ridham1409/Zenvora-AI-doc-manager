package com.zenvora.app.core.util

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Article
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.automirrored.filled.TextSnippet
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Slideshow
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Categorization of document formats for consistent icon and badge presentation.
 */
enum class DocumentKind {
    PDF,
    IMAGE,
    WORD,
    TEXT,
    SPREADSHEET,
    PRESENTATION,
    ARCHIVE,
    OTHER
}

/**
 * Styling tokens for document fallback badges and icons.
 */
data class DocumentTypeStyle(
    val kind: DocumentKind,
    val icon: ImageVector,
    val badgeText: String,
    val accentColor: Color,
    val darkContainerColor: Color,
    val lightContainerColor: Color
)

/**
 * Helper utility to resolve document types, icons, and theme-aware colors
 * across all document lists, cards, and detail screens.
 */
object DocumentTypeHelper {

    fun resolveKind(mimeType: String?, displayName: String?): DocumentKind {
        val mime = (mimeType ?: "").lowercase()
        val name = (displayName ?: "").lowercase()

        return when {
            mime.contains("pdf") || name.endsWith(".pdf") -> DocumentKind.PDF
            mime.startsWith("image/") ||
                    name.endsWith(".jpg") || name.endsWith(".jpeg") ||
                    name.endsWith(".png") || name.endsWith(".webp") ||
                    name.endsWith(".heic") || name.endsWith(".bmp") ||
                    name.endsWith(".gif") || name.endsWith(".tiff") -> DocumentKind.IMAGE
            mime.contains("msword") ||
                    mime.contains("wordprocessingml") ||
                    name.endsWith(".doc") || name.endsWith(".docx") ||
                    name.endsWith(".odt") || name.endsWith(".rtf") -> DocumentKind.WORD
            mime.startsWith("text/") ||
                    name.endsWith(".txt") || name.endsWith(".md") ||
                    name.endsWith(".json") || name.endsWith(".xml") ||
                    name.endsWith(".csv") || name.endsWith(".log") -> DocumentKind.TEXT
            mime.contains("ms-excel") ||
                    mime.contains("spreadsheetml") ||
                    name.endsWith(".xls") || name.endsWith(".xlsx") ||
                    name.endsWith(".ods") -> DocumentKind.SPREADSHEET
            mime.contains("ms-powerpoint") ||
                    mime.contains("presentationml") ||
                    name.endsWith(".ppt") || name.endsWith(".pptx") ||
                    name.endsWith(".odp") -> DocumentKind.PRESENTATION
            mime.contains("zip") || mime.contains("tar") || mime.contains("compressed") ||
                    mime.contains("7z") || mime.contains("rar") ||
                    name.endsWith(".zip") || name.endsWith(".rar") ||
                    name.endsWith(".7z") || name.endsWith(".tar") ||
                    name.endsWith(".gz") -> DocumentKind.ARCHIVE
            else -> DocumentKind.OTHER
        }
    }

    fun getStyle(kind: DocumentKind): DocumentTypeStyle {
        return when (kind) {
            DocumentKind.PDF -> DocumentTypeStyle(
                kind = kind,
                icon = Icons.Default.PictureAsPdf,
                badgeText = "PDF",
                accentColor = Color(0xFFDC2626), // Red-600
                darkContainerColor = Color(0xFF2C1515),
                lightContainerColor = Color(0xFFFEE2E2)
            )
            DocumentKind.IMAGE -> DocumentTypeStyle(
                kind = kind,
                icon = Icons.Default.Image,
                badgeText = "IMG",
                accentColor = Color(0xFF0D9488), // Teal-600
                darkContainerColor = Color(0xFF0F2624),
                lightContainerColor = Color(0xFFCCFBF1)
            )
            DocumentKind.WORD -> DocumentTypeStyle(
                kind = kind,
                icon = Icons.AutoMirrored.Filled.Article,
                badgeText = "DOC",
                accentColor = Color(0xFF2563EB), // Blue-600
                darkContainerColor = Color(0xFF131F38),
                lightContainerColor = Color(0xFFDBEAFE)
            )
            DocumentKind.TEXT -> DocumentTypeStyle(
                kind = kind,
                icon = Icons.AutoMirrored.Filled.TextSnippet,
                badgeText = "TXT",
                accentColor = Color(0xFF475569), // Slate-600
                darkContainerColor = Color(0xFF1E242E),
                lightContainerColor = Color(0xFFF1F5F9)
            )
            DocumentKind.SPREADSHEET -> DocumentTypeStyle(
                kind = kind,
                icon = Icons.Default.TableChart,
                badgeText = "XLS",
                accentColor = Color(0xFF16A34A), // Green-600
                darkContainerColor = Color(0xFF10281A),
                lightContainerColor = Color(0xFFDCFCE7)
            )
            DocumentKind.PRESENTATION -> DocumentTypeStyle(
                kind = kind,
                icon = Icons.Default.Slideshow,
                badgeText = "PPT",
                accentColor = Color(0xFFEA580C), // Orange-600
                darkContainerColor = Color(0xFF2E1A11),
                lightContainerColor = Color(0xFFFFEDD5)
            )
            DocumentKind.ARCHIVE -> DocumentTypeStyle(
                kind = kind,
                icon = Icons.Default.FolderZip,
                badgeText = "ZIP",
                accentColor = Color(0xFF9333EA), // Purple-600
                darkContainerColor = Color(0xFF231433),
                lightContainerColor = Color(0xFFF3E8FF)
            )
            DocumentKind.OTHER -> DocumentTypeStyle(
                kind = kind,
                icon = Icons.AutoMirrored.Filled.InsertDriveFile,
                badgeText = "FILE",
                accentColor = Color(0xFF64748B), // Slate-500
                darkContainerColor = Color(0xFF1A202C),
                lightContainerColor = Color(0xFFE2E8F0)
            )
        }
    }
}
