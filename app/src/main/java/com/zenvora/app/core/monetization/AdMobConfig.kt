package com.zenvora.app.core.monetization

/**
 * AdMob configuration for Zenvora.
 *
 * Monetization Architecture Principles:
 * 1. Ads-First: Monetization operates strictly through privacy-safe advertisements. Membership & subscriptions are postponed.
 * 2. Privacy-Isolated: Zero document contents, OCR text, filenames, or user metadata are ever shared with AdMob or any ad network.
 * 3. Test/Production Separation: Enforces Google test ad unit IDs during development and testing to prevent accidental policy violations.
 * 4. Non-Intrusive: Ads are forbidden on document viewing, scanning, PIN/auth, or AI assistant screens.
 */
object AdMobConfig {

    /**
     * Official Google Test App ID for development and verification.
     * https://developers.google.com/admob/android/test-ads
     */
    const val TEST_APP_ID = "ca-app-pub-3940256099942544~3347511713"

    /**
     * Official Google Test Banner Ad Unit ID.
     */
    const val TEST_BANNER_AD_UNIT_ID = "ca-app-pub-3940256099942544/6300978111"

    /**
     * Official Google Test Interstitial Ad Unit ID.
     */
    const val TEST_INTERSTITIAL_AD_UNIT_ID = "ca-app-pub-3940256099942544/1033173712"

    /**
     * Official Google Test Rewarded Ad Unit ID.
     */
    const val TEST_REWARDED_AD_UNIT_ID = "ca-app-pub-3940256099942544/5224354917"

    /**
     * Global monetization toggle. Allows instantly disabling ads remotely or locally if required.
     */
    var isAdsEnabled: Boolean = true

    /**
     * When true, only Google-provided test ad unit IDs are served.
     * Automatically true during debug builds, false during release builds.
     */
    var isTestMode: Boolean = com.zenvora.app.BuildConfig.DEBUG

    /**
     * Production Banner Ad Unit ID.
     */
    var productionBannerAdUnitId: String? = "ca-app-pub-1239078847658553/1359527086"

    /**
     * Production Interstitial Ad Unit ID.
     */
    var productionInterstitialAdUnitId: String? = "ca-app-pub-1239078847658553/4340079491"

    /**
     * Returns the active Banner Ad Unit ID, guaranteeing test unit safety unless explicitly configured for release.
     */
    fun getActiveBannerAdUnitId(): String {
        return if (isTestMode || productionBannerAdUnitId.isNullOrBlank()) {
            TEST_BANNER_AD_UNIT_ID
        } else {
            productionBannerAdUnitId!!
        }
    }

    /**
     * Returns the active Interstitial Ad Unit ID, guaranteeing test unit safety unless explicitly configured for release.
     */
    fun getActiveInterstitialAdUnitId(): String {
        return if (isTestMode || productionInterstitialAdUnitId.isNullOrBlank()) {
            TEST_INTERSTITIAL_AD_UNIT_ID
        } else {
            productionInterstitialAdUnitId!!
        }
    }
}

