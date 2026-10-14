package com.zenvora.app.core.ai

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

/**
 * Automated test suite executing all 33 test cases from `zen_ai_retrieval_test_cases.json`.
 * Validates:
 * 1. Exact expected intent resolution.
 * 2. Strict category isolation (e.g. Aadhaar in bank passbook OCR text never leaks into Identity).
 * 3. Exact expected document IDs and deterministic ordering.
 * 4. Zero tolerance for `must_not_include` document ID leakage.
 */
class ZenAiRetrievalTest {

    private lateinit var dataLoader: ZenAiDataLoader
    private lateinit var resolver: ZenAiIntentResolver
    private lateinit var retriever: ZenAiDocumentRetriever
    private lateinit var fixtureDocs: Map<String, ZenAiDocItem>
    private lateinit var testCasesJson: JSONObject

    @Before
    fun setUp() {
        val taxStream = javaClass.getResourceAsStream("/app_taxonomy.json")
            ?: javaClass.classLoader!!.getResourceAsStream("app_taxonomy.json")!!
        val intentsStream = javaClass.getResourceAsStream("/zen_ai_intents.json")
            ?: javaClass.classLoader!!.getResourceAsStream("zen_ai_intents.json")!!

        dataLoader = ZenAiDataLoader()
        dataLoader.loadFromStreams(taxStream, intentsStream)

        resolver = ZenAiIntentResolver(dataLoader)
        retriever = ZenAiDocumentRetriever(dataLoader)

        val tcStream = javaClass.getResourceAsStream("/zen_ai_retrieval_test_cases.json")
            ?: javaClass.classLoader!!.getResourceAsStream("zen_ai_retrieval_test_cases.json")!!
        val tcStr = tcStream.bufferedReader().use { it.readText() }
        testCasesJson = JSONObject(tcStr)

        val refDateStr = testCasesJson.getString("reference_date")
        retriever.referenceDate = LocalDate.parse(refDateStr)

        // Parse fixture documents
        val fixturesArr = testCasesJson.getJSONArray("fixture_documents")
        val docsMap = mutableMapOf<String, ZenAiDocItem>()
        for (i in 0 until fixturesArr.length()) {
            val d = fixturesArr.getJSONObject(i)
            val docItem = ZenAiDocItem(
                id = d.getString("id"),
                filename = d.getString("filename"),
                category = d.getString("category"),
                subtype = d.getString("subtype"),
                folder = d.getString("folder"),
                fileType = d.getString("file_type"),
                modifiedAt = d.getString("modified_at"),
                ocrText = d.getString("ocr_text"),
                favorite = d.optBoolean("favorite", false),
                needsReview = d.optBoolean("needs_review", false),
                personHint = d.optString("person_hint", null),
                classificationSource = d.optString("classification_source", "none")
            )
            docsMap[docItem.id] = docItem
        }
        fixtureDocs = docsMap
    }

    @Test
    fun executeAll33ZenAiRetrievalTestCases() {
        val casesArr = testCasesJson.getJSONArray("test_cases")
        assertEquals("Must contain 33 test cases", 33, casesArr.length())

        var passedCount = 0

        for (i in 0 until casesArr.length()) {
            val tc = casesArr.getJSONObject(i)
            val testId = tc.getString("test_id")
            val query = tc.getString("query")
            val expIntent = tc.getString("expected_intent")
            val isOrdered = tc.optBoolean("ordered", false)

            val mustNotInclude = mutableListOf<String>()
            val mniArr = tc.optJSONArray("must_not_include")
            if (mniArr != null) {
                for (j in 0 until mniArr.length()) {
                    mustNotInclude.add(mniArr.getString(j))
                }
            }

            // Pool of fixture documents (either subset or all)
            val poolIds = mutableListOf<String>()
            val subsetArr = tc.optJSONArray("fixture_subset")
            if (subsetArr != null) {
                for (j in 0 until subsetArr.length()) {
                    poolIds.add(subsetArr.getString(j))
                }
            } else {
                poolIds.addAll(fixtureDocs.keys)
            }
            val poolDocs = poolIds.mapNotNull { fixtureDocs[it] }

            // 1. Resolve Intent
            val resolution = resolver.resolve(query)
            assertEquals(
                "[$testId] Query '$query' failed intent resolution",
                expIntent,
                resolution.intent
            )

            // 2. Retrieve Documents
            val result = retriever.retrieve(resolution, poolDocs)
            val gotIds = result.documents.map { it.id }

            // 3. Verify zero leakage of must_not_include
            for (forbiddenId in mustNotInclude) {
                assertFalse(
                    "[$testId] Violates hard category isolation: Contains forbidden document '$forbiddenId'",
                    gotIds.contains(forbiddenId)
                )
            }

            // 4. Verify Expected Result IDs
            if (tc.isNull("expected_result_ids")) {
                assertTrue(
                    "[$testId] Expected empty/null result for query '$query', but got $gotIds",
                    gotIds.isEmpty() || resolution.intent in listOf("unsupported_domain_request", "explain_category", "clarify_request")
                )
            } else {
                val expObj = tc.get("expected_result_ids")
                if (expObj is String && expObj == "ALL") {
                    val expectedAll = poolDocs.sortedByDescending { it.modifiedAt }.map { it.id }
                    assertEquals("[$testId] Expected ALL pool documents", expectedAll, gotIds)
                } else if (expObj is org.json.JSONArray) {
                    val expectedList = mutableListOf<String>()
                    for (j in 0 until expObj.length()) {
                        expectedList.add(expObj.getString(j))
                    }

                    if (isOrdered) {
                        assertEquals(
                            "[$testId] Expected exact ordered IDs",
                            expectedList,
                            gotIds
                        )
                    } else {
                        assertEquals(
                            "[$testId] Expected ID set match",
                            expectedList.toSet(),
                            gotIds.toSet()
                        )
                    }
                }
            }

            passedCount++
        }

        assertEquals("All 33 Zen AI retrieval test cases must pass", 33, passedCount)
    }

    @Test
    fun verifyHardCategoryIsolation_passbookAadhaarNeverReturnedForIdentity() {
        // Critical test T28 requirement:
        // A passbook printing "Aadhaar" in OCR text must NEVER be returned for an Identity search.
        val passbookOnlyPool = listOf(
            fixtureDocs["D04"]!!, // SBI_Passbook_Page1.jpg with OCR containing "aadhaar"
            fixtureDocs["D05"]!!  // Bank_Statement_Sep.pdf
        )

        val resolution = resolver.resolve("Show my identity documents")
        assertEquals("find_by_category", resolution.intent)

        val result = retriever.retrieve(resolution, passbookOnlyPool)
        assertTrue(
            "Hard category isolation failed: Passbook containing Aadhaar OCR was returned for Identity category!",
            result.documents.isEmpty()
        )
    }
}
