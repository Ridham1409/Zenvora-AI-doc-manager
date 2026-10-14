package com.zenvora.app

import com.zenvora.app.core.util.OcrEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OcrClassificationTest {

    @Test
    fun classifyText_identifiesIdentityDocuments() {
        val aadharSample = "Government of India Unique Identification Authority of India UIDAI Aadhaar 1234 5678 9012"
        val result = OcrEngine.classifyText(aadharSample)
        assertEquals("identity", result.first)
        assertTrue(result.second >= 0.70f)
    }

    @Test
    fun classifyText_identifiesFinanceDocuments() {
        val invoiceSample = "TAX INVOICE Total Amount Due: $450.00 Payment Receipt GSTIN Bank Account"
        val result = OcrEngine.classifyText(invoiceSample)
        assertEquals("finance", result.first)
        assertTrue(result.second >= 0.70f)
    }

    @Test
    fun classifyText_identifiesEducationDocuments() {
        val transcriptSample = "Gujarat Technological University Statement of Marks Semester Grade Point Average CGPA Result Pass"
        val result = OcrEngine.classifyText(transcriptSample)
        assertEquals("education", result.first)
        assertTrue(result.second >= 0.70f)
    }

    @Test
    fun classifyText_identifiesMedicalDocuments() {
        val medicalSample = "Apollo Hospital Patient Prescription Rx Tab Paracetamol 500mg Diagnosis Clinical Lab Report"
        val result = OcrEngine.classifyText(medicalSample)
        assertEquals("medical", result.first)
        assertTrue(result.second >= 0.70f)
    }

    @Test
    fun classifyText_identifiesCertificateDocuments() {
        val certSample = "This is to certify that completed course of appreciation Certificate of Completion Award"
        val result = OcrEngine.classifyText(certSample)
        assertEquals("certificate", result.first)
        assertTrue(result.second >= 0.70f)
    }

    @Test
    fun classifyText_fallsBackToOtherForGenericText() {
        val genericText = "Hello world quick brown fox jumps over lazy dog 12345."
        val result = OcrEngine.classifyText(genericText)
        assertEquals("other", result.first)
        assertTrue(result.second <= 0.50f)
    }

    @Test
    fun generateSmartTitle_formatsCategoryAndDate() {
        val title = OcrEngine.generateSmartTitle("Unique Identification Authority Aadhaar card sample text", "identity")
        assertTrue(title.startsWith("Aadhaar_Card_") || title.startsWith("Identity_Doc_"))
    }
}
