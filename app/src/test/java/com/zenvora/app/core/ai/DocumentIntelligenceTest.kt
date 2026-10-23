package com.zenvora.app.core.ai

import com.zenvora.app.core.ai.openrouter.OpenRouterConfig
import com.zenvora.app.core.util.DispatcherProvider
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class DocumentIntelligenceTest {

    private lateinit var config: OpenRouterConfig
    private val testDispatchers = object : DispatcherProvider {
        override val main: CoroutineDispatcher = Dispatchers.Unconfined
        override val io: CoroutineDispatcher = Dispatchers.Unconfined
        override val default: CoroutineDispatcher = Dispatchers.Unconfined
        override val unconfined: CoroutineDispatcher = Dispatchers.Unconfined
    }

    @Before
    fun setUp() {
        config = OpenRouterConfig()
    }

    @Test
    fun testOpenRouterConfigKeyRedaction() {
        config.setCustomApiKey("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")
        val redacted = config.redactedKey()

        assertTrue("Redacted key must start with prefix", redacted.startsWith("sk-or-v1-99"))
        assertTrue("Redacted key must end with last 4 chars", redacted.endsWith("c344"))
        assertTrue("Redacted key must contain ellipsis", redacted.contains("..."))
        assertFalse("Redacted key must not expose full entropy", redacted.contains("5d7ebde495947d9031fdc261bc4a96d660c1ea63ced1b20"))
    }

    @Test
    fun testOpenRouterConfigDefaults() {
        assertEquals("google/gemini-2.0-flash-001", config.model)
        assertEquals("meta-llama/llama-3.3-70b-instruct", config.fallbackModel)
        assertEquals("https://openrouter.ai/api/v1", config.apiBaseUrl)
    }

    @Test
    fun testDrivingLicenceFieldExtractionAndDateDisambiguation() {
        val ocrText = """
            UNION OF INDIA DRIVING LICENCE
            TRANSPORT DEPARTMENT GUJARAT
            Licence No: DL-0420110012345
            Name: RIDHAM BHAVNAGARIYA
            DOB: 12/05/1990
            Date of Issue: 10/01/2018
            Valid Till: 15/08/2028
            Authorised to Drive: LMV, MCWG
        """.trimIndent()

        val dummyClient = com.zenvora.app.core.ai.openrouter.OpenRouterClient(config, testDispatchers)
        val engine = DocumentIntelligenceEngine(dummyClient, config, testDispatchers)

        val extracted = engine.extractLocalFields(
            documentId = "doc_dl_1",
            displayName = "Driving_Licence_2024.pdf",
            ocrText = ocrText
        )

        assertEquals("Driving Licence", extracted.documentType)
        assertEquals("DL-0420110012345", extracted.referenceNumber)
        assertEquals("12/05/1990", extracted.dateOfBirth)
        assertEquals("10/01/2018", extracted.issueDate)
        assertEquals("15/08/2028", extracted.expiryDate)
        assertTrue("Must have verified expiry date", extracted.hasVerifiedExpiryDate)

        // Strict Guarantee: DOB or Issue Date must NEVER be mistakenly assigned to expiry date!
        org.junit.Assert.assertNotEquals(extracted.dateOfBirth, extracted.expiryDate)
        org.junit.Assert.assertNotEquals(extracted.issueDate, extracted.expiryDate)
    }

    @Test
    fun testMissingExpiryDateReturnsNull() {
        val ocrText = """
            GOVERNMENT OF INDIA
            UNIQUE IDENTIFICATION AUTHORITY OF INDIA
            Mera Aadhaar, Meri Pehchan
            Aadhaar No: 9876 5432 1098
            Name: Ridham Bhavnagariya
            DOB: 12/05/1990
            Gender: Male
            Issue Date: 05/06/2016
        """.trimIndent()

        val dummyClient = com.zenvora.app.core.ai.openrouter.OpenRouterClient(config, testDispatchers)
        val engine = DocumentIntelligenceEngine(dummyClient, config, testDispatchers)

        val extracted = engine.extractLocalFields(
            documentId = "doc_aadhaar_1",
            displayName = "Aadhaar_Card.pdf",
            ocrText = ocrText
        )

        assertEquals("Aadhaar Card", extracted.documentType)
        assertEquals("9876 5432 1098", extracted.referenceNumber)
        assertEquals("12/05/1990", extracted.dateOfBirth)
        assertEquals("05/06/2016", extracted.issueDate)
        assertNull("Expiry date must be null when not present", extracted.expiryDate)
        assertFalse("Must not report verified expiry date", extracted.hasVerifiedExpiryDate)
    }

    @Test
    fun testPanCardExtraction() {
        val ocrText = """
            INCOME TAX DEPARTMENT
            GOVT. OF INDIA
            Permanent Account Number
            ABCDE1234F
            Name: RIDHAM BHAVNAGARIYA
            Father's Name: SURESHBHAI
            Date of Birth: 12/05/1990
        """.trimIndent()

        val dummyClient = com.zenvora.app.core.ai.openrouter.OpenRouterClient(config, testDispatchers)
        val engine = DocumentIntelligenceEngine(dummyClient, config, testDispatchers)

        val extracted = engine.extractLocalFields(
            documentId = "doc_pan_1",
            displayName = "PAN_Card.pdf",
            ocrText = ocrText
        )

        assertEquals("PAN Card", extracted.documentType)
        assertEquals("ABCDE1234F", extracted.referenceNumber)
        assertNull("PAN cards do not expire", extracted.expiryDate)
    }

    @Test
    fun testMultilingualIntentAndLanguageDetection() {
        // Instantiate a mock DocumentDao for QA Engine tests
        val mockDocumentDao = object : com.zenvora.app.data.local.db.dao.DocumentDao {
            override fun getAllDocuments(): kotlinx.coroutines.flow.Flow<List<com.zenvora.app.data.local.db.entity.DocumentEntity>> = kotlinx.coroutines.flow.flowOf(emptyList())
            override suspend fun getAllDocumentsSync(): List<com.zenvora.app.data.local.db.entity.DocumentEntity> = emptyList()
            override fun getFavoriteDocuments(): kotlinx.coroutines.flow.Flow<List<com.zenvora.app.data.local.db.entity.DocumentEntity>> = kotlinx.coroutines.flow.flowOf(emptyList())
            override fun getDocumentsByCategory(categoryId: String): kotlinx.coroutines.flow.Flow<List<com.zenvora.app.data.local.db.entity.DocumentEntity>> = kotlinx.coroutines.flow.flowOf(emptyList())
            override suspend fun getDocumentById(id: String): com.zenvora.app.data.local.db.entity.DocumentEntity? = null
            override fun observeDocumentById(id: String): kotlinx.coroutines.flow.Flow<com.zenvora.app.data.local.db.entity.DocumentEntity?> = kotlinx.coroutines.flow.flowOf(null)
            override suspend fun getDocumentByUri(uriString: String): com.zenvora.app.data.local.db.entity.DocumentEntity? = null
            override suspend fun getDocumentByContentHash(contentHash: String): com.zenvora.app.data.local.db.entity.DocumentEntity? = null
            override suspend fun countDocumentsByUri(uriString: String): Int = 0
            override suspend fun getDocumentsByIds(ids: List<String>): List<com.zenvora.app.data.local.db.entity.DocumentEntity> = emptyList()
            override suspend fun insertDocument(document: com.zenvora.app.data.local.db.entity.DocumentEntity) {}
            override suspend fun updateDocument(document: com.zenvora.app.data.local.db.entity.DocumentEntity) {}
            override suspend fun setFavorite(id: String, isFavorite: Boolean) {}
            override suspend fun updateCategory(id: String, categoryId: String) {}
            override suspend fun updateFolder(id: String, folderId: String?, timestamp: Long) {}
            override suspend fun updateTitle(id: String, newTitle: String, timestamp: Long) {}
            override suspend fun updateExtractedText(id: String, extractedText: String?, timestamp: Long) {}
            override suspend fun deleteDocument(document: com.zenvora.app.data.local.db.entity.DocumentEntity) {}
            override suspend fun deleteDocumentById(id: String) {}
            override suspend fun deleteDocumentsByIds(ids: List<String>) {}
            override suspend fun updateStorageInfo(id: String, localCopyPath: String?, storageType: String, originalUriString: String?, uriString: String, timestamp: Long) {}
            override suspend fun countDocumentsByOriginalUri(uriString: String): Int = 0
            override suspend fun getDocumentsWithoutLocalCopy(): List<com.zenvora.app.data.local.db.entity.DocumentEntity> = emptyList()
        }

        val dummyClient = com.zenvora.app.core.ai.openrouter.OpenRouterClient(config, testDispatchers)
        val engine = DocumentIntelligenceEngine(dummyClient, config, testDispatchers)
        val qaEngine = DocumentQaEngine(mockDocumentDao, engine, dummyClient, config, testDispatchers)

        // 1. English
        val engQuery = "What is my expiry date of my license?"
        assertEquals(DetectedLanguage.ENGLISH, qaEngine.detectLanguage(engQuery))
        val engIntent = qaEngine.parseIntent(engQuery)
        assertTrue(engIntent is QaIntent.QueryExpiryDate)
        assertEquals("Driving Licence", (engIntent as QaIntent.QueryExpiryDate).targetDocType)

        // 2. Gujarati Script
        val gujQuery = "મારું લાયસન્સ ક્યારે expire થાય છે?"
        assertEquals(DetectedLanguage.GUJARATI, qaEngine.detectLanguage(gujQuery))
        val gujIntent = qaEngine.parseIntent(gujQuery)
        assertTrue(gujIntent is QaIntent.QueryExpiryDate)
        assertEquals("Driving Licence", (gujIntent as QaIntent.QueryExpiryDate).targetDocType)

        // 3. Roman Gujarati
        val romanGujQuery = "Mara licence ni expiry date su che?"
        assertEquals(DetectedLanguage.ROMAN_GUJARATI, qaEngine.detectLanguage(romanGujQuery))
        val romanGujIntent = qaEngine.parseIntent(romanGujQuery)
        assertTrue(romanGujIntent is QaIntent.QueryExpiryDate)
        assertEquals("Driving Licence", (romanGujIntent as QaIntent.QueryExpiryDate).targetDocType)

        // 4. Hindi
        val hindiQuery = "मेरा लाइसेंस कब एक्सपायर होगा?"
        assertEquals(DetectedLanguage.HINDI, qaEngine.detectLanguage(hindiQuery))
        val hindiIntent = qaEngine.parseIntent(hindiQuery)
        assertTrue(hindiIntent is QaIntent.QueryExpiryDate)
        assertEquals("Driving Licence", (hindiIntent as QaIntent.QueryExpiryDate).targetDocType)
    }

    @Test
    fun testChecklistDetection() {
        val q1 = "I am going to apply for a driving licence. What documents should I take?"
        assertTrue("Checklist query should be detected", DocumentChecklistEngine.isChecklistQuery(q1))

        val q2 = "Documents needed for passport application"
        assertTrue("Checklist query should be detected", DocumentChecklistEngine.isChecklistQuery(q2))

        val q3 = "ડ્રાઇવિંગ લાયસન્સ માટે કયા કાગળો જોઈએ?"
        assertTrue("Gujarati checklist query should be detected", DocumentChecklistEngine.isChecklistQuery(q3))

        val q4 = "Show my certificates"
        assertFalse("General search should not be treated as checklist", DocumentChecklistEngine.isChecklistQuery(q4))
    }
}
