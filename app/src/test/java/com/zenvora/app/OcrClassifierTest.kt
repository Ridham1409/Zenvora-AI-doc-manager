package com.zenvora.app

import com.zenvora.app.data.scan.DocCategory
import com.zenvora.app.data.scan.OcrClassifier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Unit tests validating OcrClassifier content-based classification logic,
 * text scoring algorithm, minimum length checks, and category decisions.
 */
class OcrClassifierTest {

    private lateinit var ocrClassifier: OcrClassifier

    @Before
    fun setUp() {
        ocrClassifier = OcrClassifier()
    }

    @Test
    fun `text shorter than 20 characters returns OTHER with 0 confidence`() {
        val shortTexts = listOf("", "abc", "invoice 102", "aadhaar card")
        for (text in shortTexts) {
            val (category, score) = ocrClassifier.classifyExtractedText(text)
            assertEquals("Expected OTHER for short text '$text'", DocCategory.OTHER, category)
            assertEquals(0, score)
        }
    }

    @Test
    fun `classifies identity document content correctly`() {
        val sampleOcrText = """
            GOVERNMENT OF INDIA
            UNIQUE IDENTIFICATION AUTHORITY OF INDIA
            Mera Aadhaar, Meri Pehchan
            Date of Birth: 15/08/1995
            Father's Name: Ram Sharma
        """.trimIndent()

        val (category, score) = ocrClassifier.classifyExtractedText(sampleOcrText)
        assertEquals(DocCategory.IDENTITY, category)
        assertTrue("Score should meet auto-import threshold (>= 60), got $score", score >= 60)
        assertTrue("Score should be capped at 95, got $score", score <= 95)
    }

    @Test
    fun `classifies education document content correctly`() {
        val sampleOcrText = """
            GUJARAT TECHNOLOGICAL UNIVERSITY
            Grade Card and Examination Result
            Roll Number: 190120107001
            Marks Obtained: 580/600
            Grade Point Average: 9.42
            Academic Year: 2023-2024
        """.trimIndent()

        val (category, score) = ocrClassifier.classifyExtractedText(sampleOcrText)
        assertEquals(DocCategory.EDUCATION, category)
        assertTrue("Score should meet auto-import threshold (>= 60), got $score", score >= 60)
        assertTrue("Score should be capped at 95, got $score", score <= 95)
    }

    @Test
    fun `classifies finance document content correctly`() {
        val sampleOcrText = """
            TAX INVOICE
            GSTIN: 24AAACH7409R1ZZ
            Total Amount: Rs 15,400.00
            CGST: 9%  SGST: 9%  IGST: 0%
            Bank of Baroda  Account Number: 123456789012  IFSC: BARB0KANKAR
        """.trimIndent()

        val (category, score) = ocrClassifier.classifyExtractedText(sampleOcrText)
        assertEquals(DocCategory.FINANCE, category)
        assertTrue("Score should meet auto-import threshold (>= 60), got $score", score >= 60)
        assertTrue("Score should be capped at 95, got $score", score <= 95)
    }

    @Test
    fun `classifies business document content correctly`() {
        val sampleOcrText = """
            THIS AGREEMENT is made between Party of the First Part
            and Party of the Second Part.
            WHEREAS the company has its Registered Office at Mumbai.
            CIN NO: U72200MH2020PTC123456
            Company Identification and terms and conditions.
        """.trimIndent()

        val (category, score) = ocrClassifier.classifyExtractedText(sampleOcrText)
        assertEquals(DocCategory.BUSINESS, category)
        assertTrue("Score should meet auto-import threshold (>= 60), got $score", score >= 60)
        assertTrue("Score should be capped at 95, got $score", score <= 95)
    }

    @Test
    fun `classifies certificate document content correctly`() {
        val sampleOcrText = """
            THIS IS TO CERTIFY that Ridham has successfully completed
            the Android Application Development Masterclass.
            Certificate of completion awarded to in recognition of excellence.
        """.trimIndent()

        val (category, score) = ocrClassifier.classifyExtractedText(sampleOcrText)
        assertEquals(DocCategory.CERTIFICATES, category)
        assertTrue("Score should meet auto-import threshold (>= 60), got $score", score >= 60)
        assertTrue("Score should be capped at 95, got $score", score <= 95)
    }

    @Test
    fun `unrelated content returns OTHER with 0 confidence`() {
        val sampleText = "The quick brown fox jumps over the lazy dog repeatedly on a bright sunny afternoon in the forest."
        val (category, score) = ocrClassifier.classifyExtractedText(sampleText)
        assertEquals(DocCategory.OTHER, category)
        assertEquals(0, score)
    }
}
