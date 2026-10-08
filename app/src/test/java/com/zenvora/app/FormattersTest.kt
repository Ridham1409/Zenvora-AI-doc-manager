package com.zenvora.app

import com.zenvora.app.core.util.Formatters
import org.junit.Assert.assertEquals
import org.junit.Test

class FormattersTest {

    @Test
    fun formatFileSize_zeroBytes_returnsZeroBytes() {
        assertEquals("0 B", Formatters.formatFileSize(0))
    }

    @Test
    fun formatFileSize_bytes_returnsCorrectFormat() {
        assertEquals("500 B", Formatters.formatFileSize(500))
    }

    @Test
    fun formatFileSize_kilobytes_returnsCorrectFormat() {
        assertEquals("2.0 KB", Formatters.formatFileSize(2048))
    }

    @Test
    fun formatFileSize_megabytes_returnsCorrectFormat() {
        assertEquals("1.5 MB", Formatters.formatFileSize((1.5 * 1024 * 1024).toLong()))
    }

    @Test
    fun formatMimeType_pdf_returnsPdfDocument() {
        assertEquals("PDF Document", Formatters.formatMimeType("application/pdf"))
    }

    @Test
    fun formatMimeType_jpeg_returnsJpegImage() {
        assertEquals("JPEG Image", Formatters.formatMimeType("image/jpeg"))
    }

    @Test
    fun formatMimeType_png_returnsPngImage() {
        assertEquals("PNG Image", Formatters.formatMimeType("image/png"))
    }

    @Test
    fun formatMimeType_other_returnsFallback() {
        assertEquals("Document", Formatters.formatMimeType("application/octet-stream"))
    }
}
