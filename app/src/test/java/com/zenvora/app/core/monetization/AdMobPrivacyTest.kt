package com.zenvora.app.core.monetization

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class AdMobPrivacyTest {

    @Test
    fun testAdMobConfigReturnsTestAdUnitsByDefault() {
        AdMobConfig.isTestMode = true
        assertEquals(
            AdMobConfig.TEST_BANNER_AD_UNIT_ID,
            AdMobConfig.getActiveBannerAdUnitId()
        )
        assertEquals(
            AdMobConfig.TEST_INTERSTITIAL_AD_UNIT_ID,
            AdMobConfig.getActiveInterstitialAdUnitId()
        )

        // When production release is active, new registered production ad unit IDs are returned
        AdMobConfig.isTestMode = false
        assertEquals(
            AdMobConfig.productionBannerHighAdUnitId,
            AdMobConfig.getActiveBannerAdUnitId()
        )
        assertEquals(
            AdMobConfig.productionInterstitialHighAdUnitId,
            AdMobConfig.getActiveInterstitialAdUnitId()
        )
        assertEquals(
            AdMobConfig.productionAppOpenHighAdUnitId,
            AdMobConfig.getActiveAppOpenAdUnitId()
        )
        AdMobConfig.isTestMode = true
    }

    @Test
    fun testAdPlacementPolicyForbidsSensitiveScreens() {
        assertFalse("PDF viewer must never display ads", AdPlacementPolicy.isAdAllowed("pdf_viewer"))
        assertFalse("PIN Auth must never display ads", AdPlacementPolicy.isAdAllowed("pin_auth"))
        assertFalse("PIN Setup must never display ads", AdPlacementPolicy.isAdAllowed("pin_setup"))
        assertFalse("Auth sign-in must never display ads", AdPlacementPolicy.isAdAllowed("auth_signin"))
        assertFalse("Auth phone must never display ads", AdPlacementPolicy.isAdAllowed("auth_phone"))
        assertFalse("Auth OTP must never display ads", AdPlacementPolicy.isAdAllowed("auth_otp"))
        assertFalse("Zen AI Chat must never display ads", AdPlacementPolicy.isAdAllowed("zen_ai_chat"))
        assertFalse("Document scanner must never display ads", AdPlacementPolicy.isAdAllowed("document_scanner"))
        assertFalse("Rename dialog must never display ads", AdPlacementPolicy.isAdAllowed("rename_dialog"))
        assertFalse("Backup & Restore must never display ads", AdPlacementPolicy.isAdAllowed("backup_restore"))
    }

    @Test
    fun testAdPlacementPolicyAllowsNeutralContext() {
        assertTrue("Neutral list screen can display safe ad", AdPlacementPolicy.isAdAllowed("settings_bottom"))
        assertTrue("Zen AI banner placement is allowed", AdPlacementPolicy.isAdAllowed("zen_ai_banner"))
        assertTrue("Folder created interstitial context is allowed", AdPlacementPolicy.isAdAllowed("folder_created"))
        assertTrue("Document imported interstitial context is allowed", AdPlacementPolicy.isAdAllowed("document_imported"))
        assertTrue("Search completed interstitial context is allowed", AdPlacementPolicy.isAdAllowed("search_completed"))
        assertTrue("Folder exit interstitial context is allowed", AdPlacementPolicy.isAdAllowed("folder_exit"))
    }

    @Test
    fun testAdPrivacyGuardSanitizesDocumentKeywords() {
        val unsafeKeywords = listOf(
            "finance",
            "invoice_august.pdf",
            "aadhaar_card_scanned",
            "tax return statement 2024 with full financial data",
            "technology",
            "productivity"
        )

        val sanitized = AdPrivacyGuard.sanitizeAdKeywords(unsafeKeywords)

        assertEquals(3, sanitized.size)
        assertTrue(sanitized.contains("finance"))
        assertTrue(sanitized.contains("technology"))
        assertTrue(sanitized.contains("productivity"))
        assertFalse("Must filter .pdf filename", sanitized.contains("invoice_august.pdf"))
        assertFalse("Must filter aadhaar", sanitized.contains("aadhaar_card_scanned"))
    }

    @Test
    fun testAdPrivacyGuardThrowsOnDocumentLeakage() {
        val leakingPayload = mapOf(
            "doc_id" to "12345",
            "source_uri" to "content://com.android.providers.media/documents/10"
        )

        try {
            AdPrivacyGuard.assertZeroDocumentLeakage(leakingPayload)
            fail("Should have thrown SecurityException when document metadata is passed to ads")
        } catch (e: SecurityException) {
            assertTrue(e.message!!.contains("document-related key"))
        }
    }

    @Test
    fun testInterstitialFrequencyManagerEnforces120sCooldown() {
        AdMobInterstitialManager.resetForTesting()
        AdMobConfig.isAdsEnabled = true

        // First opportunity: allowed
        assertTrue("First impression must be allowed", AdMobInterstitialManager.canShowInterstitial("document_imported"))

        // Record impression right now
        AdMobInterstitialManager.recordImpressionForTesting(System.currentTimeMillis())

        // Immediate next attempt: rejected due to 120s cooldown
        assertFalse("Attempt within 120s must be rejected", AdMobInterstitialManager.canShowInterstitial("document_imported"))

        // Forced attempt: bypasses cooldown
        assertTrue("Forced attempt should bypass cooldown", AdMobInterstitialManager.canShowInterstitial("document_imported", force = true))

        AdMobInterstitialManager.resetForTesting()
    }

    @Test
    fun testInterstitialFrequencyManagerEnforcesSessionCap() {
        AdMobInterstitialManager.resetForTesting()
        AdMobConfig.isAdsEnabled = true

        val now = System.currentTimeMillis()

        // Simulate impressions reaching MAX_INTERSTITIALS_PER_SESSION spread across the last 20 minutes
        repeat(AdMobInterstitialManager.MAX_INTERSTITIALS_PER_SESSION) { i ->
            AdMobInterstitialManager.recordImpressionForTesting(now - (25 - i * 2) * 60 * 1000L)
        }

        // Additional impression within rolling window -> must be rejected
        assertFalse("Ad past max session cap within 30-min rolling window must be rejected", AdMobInterstitialManager.canShowInterstitial("folder_created"))

        AdMobInterstitialManager.resetForTesting()
    }
}
