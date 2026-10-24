package com.zenvora.app.core.monetization

/**
 * AdMob configuration for Zenvora.
 *
 * Monetization Architecture Principles:
 * 1. 3-Tier Dynamic Waterfall: Maximizes eCPM and revenue by attempting High Floor -> Medium Floor -> All Prices.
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

    // Official Google Test Ad Unit IDs
    const val TEST_BANNER_AD_UNIT_ID = "ca-app-pub-3940256099942544/6300978111"
    const val TEST_INTERSTITIAL_AD_UNIT_ID = "ca-app-pub-3940256099942544/1033173712"
    const val TEST_REWARDED_AD_UNIT_ID = "ca-app-pub-3940256099942544/5224354917"
    const val TEST_APP_OPEN_AD_UNIT_ID = "ca-app-pub-3940256099942544/9257395921"
    const val TEST_NATIVE_AD_UNIT_ID = "ca-app-pub-3940256099942544/2247696110"

    var internalAdsEnabled: Boolean = true

    /**
     * Global monetization toggle. Allows instantly disabling ads remotely or locally if required.
     * Evaluates both the global toggle and user-specific remote override from Firestore.
     */
    var isAdsEnabled: Boolean
        get() = internalAdsEnabled && !com.zenvora.app.core.telemetry.UserTelemetryManager.isAdsDisabledForUser
        set(value) { internalAdsEnabled = value }

    /**
     * When true, only Google-provided test ad unit IDs are served.
     * Automatically true during debug builds, false during release builds.
     */
    var isTestMode: Boolean = com.zenvora.app.BuildConfig.DEBUG

    // ==========================================
    // 1. Interstitial Full-Screen Ad Waterfall
    // ==========================================
    var productionInterstitialHighAdUnitId: String? = "ca-app-pub-1239078847658553/6597251753"
    var productionInterstitialMediumAdUnitId: String? = "ca-app-pub-1239078847658553/7531059475"
    var productionInterstitialAllAdUnitId: String? = "ca-app-pub-1239078847658553/6575190127"

    // Legacy backwards-compatibility alias
    var productionInterstitialAdUnitId: String?
        get() = productionInterstitialHighAdUnitId
        set(value) { productionInterstitialHighAdUnitId = value }

    // ==========================================
    // 2. Banner Ad Waterfall
    // ==========================================
    var productionBannerHighAdUnitId: String? = "ca-app-pub-1239078847658553/7335618355"
    var productionBannerMediumAdUnitId: String? = "ca-app-pub-1239078847658553/9317204855"
    var productionBannerAllAdUnitId: String? = "ca-app-pub-1239078847658553/5184630567"

    // Legacy backwards-compatibility alias
    var productionBannerAdUnitId: String?
        get() = productionBannerHighAdUnitId
        set(value) { productionBannerHighAdUnitId = value }

    // ==========================================
    // 3. App Open Ad Waterfall
    // ==========================================
    var productionAppOpenHighAdUnitId: String? = "ca-app-pub-1239078847658553/3695756242"
    var productionAppOpenMediumAdUnitId: String? = "ca-app-pub-1239078847658553/2087161100"
    var productionAppOpenAllAdUnitId: String? = "ca-app-pub-1239078847658553/3600086158"

    // Legacy backwards-compatibility alias
    var productionAppOpenAdUnitId: String?
        get() = productionAppOpenHighAdUnitId
        set(value) { productionAppOpenHighAdUnitId = value }

    // ==========================================
    // 4. Native Advanced Ad Waterfall
    // ==========================================
    var productionNativeHighAdUnitId: String? = "ca-app-pub-1239078847658553/7607081097"
    var productionNativeMediumAdUnitId: String? = "ca-app-pub-1239078847658553/8157745431"
    var productionNativeAllAdUnitId: String? = "ca-app-pub-1239078847658553/6186188212"

    // ==========================================
    // 5. Rewarded Video Ad Waterfall
    // ==========================================
    var productionRewardedHighAdUnitId: String? = "ca-app-pub-1239078847658553/2286525558"
    var productionRewardedMediumAdUnitId: String? = "ca-app-pub-1239078847658553/3839280379"
    var productionRewardedAllAdUnitId: String? = "ca-app-pub-1239078847658553/5072470990"

    /**
     * Returns ordered waterfall tiers for Interstitial ads: High -> Medium -> All Prices.
     */
    fun getInterstitialWaterfallUnitIds(): List<String> {
        if (isTestMode) return listOf(TEST_INTERSTITIAL_AD_UNIT_ID)
        return listOfNotNull(
            productionInterstitialHighAdUnitId,
            productionInterstitialMediumAdUnitId,
            productionInterstitialAllAdUnitId
        ).distinct()
    }

    /**
     * Returns ordered waterfall tiers for Banner ads: High -> Medium -> All Prices.
     */
    fun getBannerWaterfallUnitIds(): List<String> {
        if (isTestMode) return listOf(TEST_BANNER_AD_UNIT_ID)
        return listOfNotNull(
            productionBannerHighAdUnitId,
            productionBannerMediumAdUnitId,
            productionBannerAllAdUnitId
        ).distinct()
    }

    /**
     * Returns ordered waterfall tiers for App Open ads: High -> Medium -> All Prices.
     */
    fun getAppOpenWaterfallUnitIds(): List<String> {
        if (isTestMode) return listOf(TEST_APP_OPEN_AD_UNIT_ID)
        return listOfNotNull(
            productionAppOpenHighAdUnitId,
            productionAppOpenMediumAdUnitId,
            productionAppOpenAllAdUnitId
        ).distinct()
    }

    /**
     * Returns ordered waterfall tiers for Native ads: High -> Medium -> All Prices.
     */
    fun getNativeWaterfallUnitIds(): List<String> {
        if (isTestMode) return listOf(TEST_NATIVE_AD_UNIT_ID)
        return listOfNotNull(
            productionNativeHighAdUnitId,
            productionNativeMediumAdUnitId,
            productionNativeAllAdUnitId
        ).distinct()
    }

    /**
     * Returns ordered waterfall tiers for Rewarded ads: High -> Medium -> All Prices.
     */
    fun getRewardedWaterfallUnitIds(): List<String> {
        if (isTestMode) return listOf(TEST_REWARDED_AD_UNIT_ID)
        return listOfNotNull(
            productionRewardedHighAdUnitId,
            productionRewardedMediumAdUnitId,
            productionRewardedAllAdUnitId
        ).distinct()
    }

    // Single-unit backwards-compatibility getters
    fun getActiveBannerAdUnitId(): String = getBannerWaterfallUnitIds().firstOrNull() ?: TEST_BANNER_AD_UNIT_ID
    fun getActiveInterstitialAdUnitId(): String = getInterstitialWaterfallUnitIds().firstOrNull() ?: TEST_INTERSTITIAL_AD_UNIT_ID
    fun getActiveAppOpenAdUnitId(): String = getAppOpenWaterfallUnitIds().firstOrNull() ?: TEST_APP_OPEN_AD_UNIT_ID
    fun getActiveNativeAdUnitId(): String = getNativeWaterfallUnitIds().firstOrNull() ?: TEST_NATIVE_AD_UNIT_ID
    fun getActiveRewardedAdUnitId(): String = getRewardedWaterfallUnitIds().firstOrNull() ?: TEST_REWARDED_AD_UNIT_ID
}
