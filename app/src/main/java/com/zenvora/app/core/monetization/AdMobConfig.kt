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

    @Volatile var globalAdsEnabled: Boolean = true
        private set
    @Volatile var bannerAdsEnabled: Boolean = true
        private set
    @Volatile var interstitialAdsEnabled: Boolean = true
        private set
    @Volatile var rewardedAdsEnabled: Boolean = true
        private set
    @Volatile var appOpenAdsEnabled: Boolean = true
        private set
    @Volatile var nativeAdsEnabled: Boolean = true
        private set
    @Volatile var folderExitAdsEnabled: Boolean = false
        private set
    @Volatile var checklistItemAdsEnabled: Boolean = false
        private set
    @Volatile var folderCreateAdsEnabled: Boolean = true
        private set
    @Volatile var documentImportAdsEnabled: Boolean = true
        private set
    @Volatile var currentAdMode: String = "all"
        private set

    val adPolicyRevision = kotlinx.coroutines.flow.MutableStateFlow(0L)

    private const val PREFS_NAME = "zenvora_ad_controls_prefs"

    fun loadCachedPolicy(context: android.content.Context) {
        try {
            val p = context.applicationContext.getSharedPreferences(PREFS_NAME, android.content.Context.MODE_PRIVATE)
            globalAdsEnabled = p.getBoolean("ads_enabled", true)
            bannerAdsEnabled = p.getBoolean("banner_enabled", true)
            interstitialAdsEnabled = p.getBoolean("interstitial_enabled", true)
            rewardedAdsEnabled = p.getBoolean("rewarded_enabled", true)
            appOpenAdsEnabled = p.getBoolean("app_open_enabled", true)
            nativeAdsEnabled = p.getBoolean("native_enabled", true)
            folderExitAdsEnabled = p.getBoolean("folder_exit_enabled", false)
            checklistItemAdsEnabled = p.getBoolean("checklist_item_enabled", false)
            folderCreateAdsEnabled = p.getBoolean("folder_create_enabled", true)
            documentImportAdsEnabled = p.getBoolean("document_import_enabled", true)
            currentAdMode = p.getString("ad_mode", "all") ?: "all"
            adPolicyRevision.value = adPolicyRevision.value + 1L
        } catch (_: Exception) {}
    }

    fun applyRemotePolicy(
        context: android.content.Context,
        adsEnabled: Boolean,
        adMode: String,
        bannerEnabled: Boolean,
        interstitialEnabled: Boolean,
        rewardedEnabled: Boolean,
        appOpenEnabled: Boolean,
        nativeEnabled: Boolean,
        folderExitEnabled: Boolean = false,
        checklistItemEnabled: Boolean = false,
        folderCreateEnabled: Boolean = true,
        documentImportEnabled: Boolean = true
    ) {
        globalAdsEnabled = adsEnabled
        currentAdMode = adMode
        bannerAdsEnabled = bannerEnabled
        interstitialAdsEnabled = interstitialEnabled
        rewardedAdsEnabled = rewardedEnabled
        appOpenAdsEnabled = appOpenEnabled
        nativeAdsEnabled = nativeEnabled
        folderExitAdsEnabled = folderExitEnabled
        checklistItemAdsEnabled = checklistItemEnabled
        folderCreateAdsEnabled = folderCreateEnabled
        documentImportAdsEnabled = documentImportEnabled
        adPolicyRevision.value = adPolicyRevision.value + 1L
        try {
            context.applicationContext.getSharedPreferences(PREFS_NAME, android.content.Context.MODE_PRIVATE)
                .edit()
                .putBoolean("ads_enabled", adsEnabled)
                .putString("ad_mode", adMode)
                .putBoolean("banner_enabled", bannerEnabled)
                .putBoolean("interstitial_enabled", interstitialEnabled)
                .putBoolean("rewarded_enabled", rewardedEnabled)
                .putBoolean("app_open_enabled", appOpenEnabled)
                .putBoolean("native_enabled", nativeEnabled)
                .putBoolean("folder_exit_enabled", folderExitEnabled)
                .putBoolean("checklist_item_enabled", checklistItemEnabled)
                .putBoolean("folder_create_enabled", folderCreateEnabled)
                .putBoolean("document_import_enabled", documentImportEnabled)
                .apply()
        } catch (_: Exception) {}
    }

    /**
     * Global monetization toggle. Allows instantly disabling ads remotely or locally if required.
     * Evaluates Admin global switch, local toggle, and user-specific remote override from Firestore.
     */
    var isAdsEnabled: Boolean
        get() = internalAdsEnabled && globalAdsEnabled && !com.zenvora.app.core.telemetry.UserTelemetryManager.isAdsDisabledForUser
        set(value) { internalAdsEnabled = value }

    val isBannerAdsAllowed: Boolean
        get() = isAdsEnabled && bannerAdsEnabled

    val isInterstitialAdsAllowed: Boolean
        get() = isAdsEnabled && interstitialAdsEnabled

    val isRewardedAdsAllowed: Boolean
        get() = isAdsEnabled && rewardedAdsEnabled

    val isAppOpenAdsAllowed: Boolean
        get() = isAdsEnabled && appOpenAdsEnabled

    val isNativeAdsAllowed: Boolean
        get() = isAdsEnabled && nativeAdsEnabled

    /**
     * When true, only Google-provided test ad unit IDs are served.
     * Automatically true during debug builds, false during release builds.
     */
    var isTestMode: Boolean = com.zenvora.app.BuildConfig.DEBUG

    // Interstitial Full-Screen Ad Waterfall
    var productionInterstitialHighAdUnitId: String? = "ca-app-pub-1239078847658553/6597251753"
    var productionInterstitialMediumAdUnitId: String? = "ca-app-pub-1239078847658553/7531059475"
    var productionInterstitialAllAdUnitId: String? = "ca-app-pub-1239078847658553/6575190127"

    // Legacy backwards-compatibility alias
    var productionInterstitialAdUnitId: String?
        get() = productionInterstitialHighAdUnitId
        set(value) { productionInterstitialHighAdUnitId = value }

    // Banner Ad Waterfall
    var productionBannerHighAdUnitId: String? = "ca-app-pub-1239078847658553/7335618355"
    var productionBannerMediumAdUnitId: String? = "ca-app-pub-1239078847658553/9317204855"
    var productionBannerAllAdUnitId: String? = "ca-app-pub-1239078847658553/5184630567"

    // Legacy backwards-compatibility alias
    var productionBannerAdUnitId: String?
        get() = productionBannerHighAdUnitId
        set(value) { productionBannerHighAdUnitId = value }

    // App Open Ad Waterfall
    var productionAppOpenHighAdUnitId: String? = "ca-app-pub-1239078847658553/3695756242"
    var productionAppOpenMediumAdUnitId: String? = "ca-app-pub-1239078847658553/2087161100"
    var productionAppOpenAllAdUnitId: String? = "ca-app-pub-1239078847658553/3600086158"

    // Legacy backwards-compatibility alias
    var productionAppOpenAdUnitId: String?
        get() = productionAppOpenHighAdUnitId
        set(value) { productionAppOpenHighAdUnitId = value }

    // Native Advanced Ad Waterfall
    var productionNativeHighAdUnitId: String? = "ca-app-pub-1239078847658553/7607081097"
    var productionNativeMediumAdUnitId: String? = "ca-app-pub-1239078847658553/8157745431"
    var productionNativeAllAdUnitId: String? = "ca-app-pub-1239078847658553/6186188212"

    // Rewarded Video Ad Waterfall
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
