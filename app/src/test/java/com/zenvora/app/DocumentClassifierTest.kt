package com.zenvora.app

import com.zenvora.app.data.scan.DocCategory
import com.zenvora.app.data.scan.DocumentClassifier
import com.zenvora.app.data.scan.categoryId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Unit tests validating DocumentClassifier logic, keyword matches,
 * confidence score thresholds, and category mapping.
 */
class DocumentClassifierTest {

    private lateinit var classifier: DocumentClassifier

    @Before
    fun setUp() {
        classifier = DocumentClassifier()
    }

    @Test
    fun `classifies identity documents with 85 confidence`() {
        val filenames = listOf(
            "my_aadhaar_card.pdf",
            "aadhar_front.jpg",
            "adhar_scan.png",
            "driving licence copy.pdf",
            "driving license_valid.pdf",
            "scan_dl 2024.pdf",
            "pan card_scan.pdf",
            "pan _verified.pdf",
            "passport_photo.jpg",
            "voter id_card.pdf",
            "voter card_download.pdf",
            "birth certificate_original.pdf",
            "ration card_family.pdf",
            "voterid_online.pdf",
            "adhaar_card_new.pdf"
        )

        for (filename in filenames) {
            val (category, confidence) = classifier.classifyByFilename(filename)
            assertEquals("Expected IDENTITY for $filename", DocCategory.IDENTITY, category)
            assertEquals("Expected confidence 85 for $filename", 85, confidence)
            assertTrue("Should meet or exceed auto-import threshold", confidence >= 60)
        }
    }

    @Test
    fun `classifies education documents with 85 confidence`() {
        val filenames = listOf(
            "10th_marksheet.pdf",
            "btech_mark sheet.pdf",
            "semester_4_result.pdf",
            "final_semester_grade.pdf",
            "admit card_gate.pdf",
            "hall ticket_2024.pdf",
            "degree_convocation.pdf",
            "diploma_final.pdf",
            "official_transcript.pdf",
            "gtu_grade_card.pdf",
            "cbse_12th_board.pdf",
            "ssc_certificate.pdf",
            "hsc_results.pdf",
            "sem 5_marks.pdf",
            "grade card_consolidated.pdf",
            "bonafide_letter.pdf",
            "leaving certificate_college.pdf",
            "school_leaving.pdf",
            "college_id.pdf",
            "university_transcripts.pdf"
        )

        for (filename in filenames) {
            val (category, confidence) = classifier.classifyByFilename(filename)
            assertEquals("Expected EDUCATION for $filename", DocCategory.EDUCATION, category)
            assertEquals("Expected confidence 85 for $filename", 85, confidence)
            assertTrue("Should meet or exceed auto-import threshold", confidence >= 60)
        }
    }

    @Test
    fun `classifies finance documents with 85 confidence`() {
        val filenames = listOf(
            "aws_invoice_october.pdf",
            "electricity_bill 2024.pdf",
            "gst_challan.pdf",
            "payment_receipt_102.pdf",
            "salary_slip.pdf",
            "itr_v_acknowledgement.pdf",
            "income tax_return_ay24.pdf",
            "bank statement_hdfc.pdf",
            "hdfc_statement_mar.pdf",
            "payslip_august.pdf",
            "pay slip_september.pdf",
            "form 16_part_a.pdf",
            "tds_summary.pdf",
            "tax_payment.pdf",
            "general_ledger.pdf",
            "balance sheet_fy24.pdf",
            "ca certificate_networth.pdf"
        )

        for (filename in filenames) {
            val (category, confidence) = classifier.classifyByFilename(filename)
            assertEquals("Expected FINANCE for $filename", DocCategory.FINANCE, category)
            assertEquals("Expected confidence 85 for $filename", 85, confidence)
            assertTrue("Should meet or exceed auto-import threshold", confidence >= 60)
        }
    }

    @Test
    fun `classifies business documents with 85 confidence`() {
        val filenames = listOf(
            "offer letter_signed.pdf",
            "appointment_letter_zenvora.pdf",
            "client_contract_2024.pdf",
            "mutual_nda_draft.pdf",
            "partnership_agreement.pdf",
            "mou_collaboration.pdf",
            "company_registration.pdf",
            "certificate_of_incorporation.pdf",
            "consulting_agreement_v2.pdf",
            "shop act_license.pdf",
            "trade license_corp.pdf",
            "udyam_msme_cert.pdf"
        )

        for (filename in filenames) {
            val (category, confidence) = classifier.classifyByFilename(filename)
            assertEquals("Expected BUSINESS for $filename", DocCategory.BUSINESS, category)
            assertEquals("Expected confidence 85 for $filename", 85, confidence)
            assertTrue("Should meet or exceed auto-import threshold", confidence >= 60)
        }
    }

    @Test
    fun `classifies certificate documents with 85 confidence`() {
        val filenames = listOf(
            "android_certificate.pdf",
            "to_certify_completion.pdf",
            "awarded_distinction.pdf",
            "course_completion.pdf",
            "achievement_hackathon.pdf",
            "participation_certificate.pdf",
            "internship_experience.pdf",
            "corporate_training.pdf"
        )

        for (filename in filenames) {
            val (category, confidence) = classifier.classifyByFilename(filename)
            assertEquals("Expected CERTIFICATES for $filename", DocCategory.CERTIFICATES, category)
            assertEquals("Expected confidence 85 for $filename", 85, confidence)
            assertTrue("Should meet or exceed auto-import threshold", confidence >= 60)
        }
    }

    @Test
    fun `unmatched filenames classify as OTHER with 0 confidence`() {
        val filenames = listOf(
            "random_notes.pdf",
            "snapshot_10294.png",
            "recipe_chocolate_cake.jpg",
            "IMG_20241009_123456.jpg",
            "unnamed_document.pdf"
        )

        for (filename in filenames) {
            val (category, confidence) = classifier.classifyByFilename(filename)
            assertEquals("Expected OTHER for $filename", DocCategory.OTHER, category)
            assertEquals("Expected confidence 0 for $filename", 0, confidence)
            assertTrue("Should NOT meet auto-import threshold and go to needs review", confidence < 60)
        }
    }

    @Test
    fun `category id mapping produces valid database category keys`() {
        assertEquals("identity", DocCategory.IDENTITY.categoryId)
        assertEquals("education", DocCategory.EDUCATION.categoryId)
        assertEquals("finance", DocCategory.FINANCE.categoryId)
        assertEquals("business", DocCategory.BUSINESS.categoryId)
        assertEquals("certificates", DocCategory.CERTIFICATES.categoryId)
        assertEquals("other", DocCategory.OTHER.categoryId)
    }
}
