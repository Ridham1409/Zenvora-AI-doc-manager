package com.zenvora.app.core.monetization

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback

/**
 * Manages Google AdMob Interstitial Full-Screen Ads with a 3-Tier eCPM Waterfall
 * (High Floor -> Medium Floor -> All Prices), test safety, and frequency cooldown.
 */
object AdMobInterstitialManager {

    private const val TAG = "ZenvoraAdMob"

    /**
     * Minimum cooldown period between consecutive full-screen interstitial ads (25 seconds).
     */
    const val GLOBAL_COOLDOWN_MS = 25_000L

    /**
     * Rolling session window duration for capping ad impressions (30 minutes).
     */
    const val SESSION_WINDOW_MS = 30 * 60 * 1000L

    /**
     * Maximum interstitial impressions permitted within the rolling 30-minute session window.
     */
    const val MAX_INTERSTITIALS_PER_SESSION = 8

    private var interstitialAd: InterstitialAd? = null
    private var isLoading: Boolean = false
    private var lastAdShownTimestamp: Long = 0L

    // Tracks timestamps of shown interstitials within the current active session
    private val adImpressionTimestamps = mutableListOf<Long>()

    /**
     * Evaluates whether an interstitial opportunity is eligible under frequency rules.
     */
    @Synchronized
    fun canShowInterstitial(contextTag: String? = null, force: Boolean = false): Boolean {
        if (!AdMobConfig.isInterstitialAdsAllowed) return false
        if (force) return true

        if (contextTag != null && !AdPlacementPolicy.isAdAllowed(contextTag)) {
            Log.d(TAG, "Ad rejected: context '$contextTag' is forbidden by policy.")
            return false
        }

        if (contextTag == "folder_exit" && !AdMobConfig.folderExitAdsEnabled) {
            Log.d(TAG, "Ad rejected: folder_exit ads are disabled.")
            return false
        }
        if (contextTag == "checklist_item_toggled" && !AdMobConfig.checklistItemAdsEnabled) {
            Log.d(TAG, "Ad rejected: checklist_item_toggled ads are disabled.")
            return false
        }
        if (contextTag == "folder_created" && !AdMobConfig.folderCreateAdsEnabled) {
            Log.d(TAG, "Ad rejected: folder_created ads are disabled.")
            return false
        }
        if (contextTag == "document_imported" && !AdMobConfig.documentImportAdsEnabled) {
            Log.d(TAG, "Ad rejected: document_imported ads are disabled.")
            return false
        }

        val now = System.currentTimeMillis()

        // Rule 1: 25-second cooldown between consecutive interstitial displays
        val effectiveCooldown = if (contextTag == "document_imported" || contextTag == "pdf_viewer_exit") 8_000L else GLOBAL_COOLDOWN_MS
        if (now - lastAdShownTimestamp < effectiveCooldown) {
            val remainingSec = (GLOBAL_COOLDOWN_MS - (now - lastAdShownTimestamp)) / 1000
            Log.d(TAG, "Ad rejected: cooldown active ($remainingSec s remaining).")
            return false
        }

        // Rule 2: Session cap within rolling 30-minute window
        adImpressionTimestamps.removeAll { timestamp -> now - timestamp > SESSION_WINDOW_MS }
        if (adImpressionTimestamps.size >= MAX_INTERSTITIALS_PER_SESSION) {
            Log.d(TAG, "Ad rejected: session cap reached (${adImpressionTimestamps.size}/$MAX_INTERSTITIALS_PER_SESSION).")
            return false
        }

        return true
    }

    /**
     * Preloads an interstitial ad into memory via the 3-tier waterfall.
     */
    fun preloadAd(context: Context) {
        if (!AdMobConfig.isInterstitialAdsAllowed) return
        if (interstitialAd != null || isLoading) return

        val tiers = AdMobConfig.getInterstitialWaterfallUnitIds()
        loadWaterfallTier(context.applicationContext, tiers, 0)
    }

    private fun loadWaterfallTier(appContext: Context, tiers: List<String>, index: Int) {
        if (index >= tiers.size) {
            isLoading = false
            interstitialAd = null
            Log.w(TAG, "All interstitial waterfall tiers failed to load.")
            return
        }

        isLoading = true
        val unitId = tiers[index]
        val request = AdRequest.Builder().build()

        Handler(Looper.getMainLooper()).post {
            InterstitialAd.load(
                appContext,
                unitId,
                request,
                object : InterstitialAdLoadCallback() {
                    override fun onAdLoaded(ad: InterstitialAd) {
                        isLoading = false
                        interstitialAd = ad
                        Log.d(TAG, "Interstitial loaded at Tier $index [Unit: $unitId]")
                    }

                    override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                        Log.w(TAG, "Tier $index ($unitId) failed: ${loadAdError.message}. Cascading to tier ${index + 1}...")
                        loadWaterfallTier(appContext, tiers, index + 1)
                    }
                }
            )
        }
    }

    /**
     * Finds the host Activity from any Context.
     */
    fun findActivity(context: Context?): Activity? {
        var current = context
        while (current is android.content.ContextWrapper) {
            if (current is Activity) return current
            current = current.baseContext
        }
        return current as? Activity
    }


    /**
     * Guarantees an interstitial ad display for milestone events (like import or viewer exit).
     * If an ad is already preloaded, shows it instantly. If not, fast-cascades through the waterfall
     * and shows as soon as the tier resolves.
     */
    fun showOrLoadInterstitial(
        activity: Activity?,
        contextTag: String? = null,
        force: Boolean = false,
        onDismissed: () -> Unit = {}
    ) {
        if (!AdMobConfig.isInterstitialAdsAllowed || activity == null) {
            onDismissed()
            return
        }
        if (!canShowInterstitial(contextTag, force)) {
            onDismissed()
            return
        }

        if (interstitialAd != null) {
            showInterstitialAd(activity, contextTag, force, onDismissed)
            return
        }

        val tiers = AdMobConfig.getInterstitialWaterfallUnitIds()
        fun cascadeLoadAndShow(tierIndex: Int) {
            if (tierIndex >= tiers.size) {
                preloadAd(activity)
                onDismissed()
                return
            }
            val unitId = tiers[tierIndex]
            val request = AdRequest.Builder().build()
            Handler(Looper.getMainLooper()).post {
                InterstitialAd.load(
                    activity.applicationContext,
                    unitId,
                    request,
                    object : InterstitialAdLoadCallback() {
                        override fun onAdLoaded(ad: InterstitialAd) {
                            interstitialAd = ad
                            showInterstitialAd(activity, contextTag, force = true, onDismissed)
                        }

                        override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                            Log.d(TAG, "Fast-waterfall tier $tierIndex failed. Trying next tier...")
                            cascadeLoadAndShow(tierIndex + 1)
                        }
                    }
                )
            }
        }
        cascadeLoadAndShow(0)
    }

    fun showInterstitialAd(
        context: Context?,
        contextTag: String? = null,
        force: Boolean = false,
        onDismissed: () -> Unit = {}
    ) {
        showInterstitialAd(findActivity(context), contextTag, force, onDismissed)
    }

    /**
     * Shows the preloaded interstitial ad if available.
     */
    fun showInterstitialAd(
        activity: Activity?,
        contextTag: String? = null,
        force: Boolean = false,
        onDismissed: () -> Unit = {}
    ) {
        if (!AdMobConfig.isInterstitialAdsAllowed || activity == null) {
            onDismissed()
            return
        }

        if (!canShowInterstitial(contextTag, force)) {
            onDismissed()
            return
        }

        val currentAd = interstitialAd
        if (currentAd == null) {
            preloadAd(activity)
            onDismissed()
            return
        }

        Handler(Looper.getMainLooper()).post {
            currentAd.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdDismissedFullScreenContent() {
                    Log.d(TAG, "Interstitial ad dismissed by user")
                    interstitialAd = null
                    val now = System.currentTimeMillis()
                    lastAdShownTimestamp = now
                    synchronized(adImpressionTimestamps) {
                        adImpressionTimestamps.add(now)
                    }
                    com.zenvora.app.core.telemetry.UserTelemetryManager.incrementAdImpression()
                    preloadAd(activity)
                    onDismissed()
                }

                override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                    Log.w(TAG, "Interstitial ad failed to show: ${adError.message}")
                    interstitialAd = null
                    preloadAd(activity)
                    onDismissed()
                }

                override fun onAdShowedFullScreenContent() {
                    Log.d(TAG, "Interstitial ad opened")
                    val now = System.currentTimeMillis()
                    lastAdShownTimestamp = now
                    synchronized(adImpressionTimestamps) {
                        adImpressionTimestamps.add(now)
                    }
                    com.zenvora.app.core.telemetry.UserTelemetryManager.incrementAdImpression()
                }
            }

            currentAd.show(activity)
        }
    }

    fun resetForTesting() {
        lastAdShownTimestamp = 0L
        synchronized(adImpressionTimestamps) {
            adImpressionTimestamps.clear()
        }
    }

    fun recordImpressionForTesting(timestamp: Long = System.currentTimeMillis()) {
        lastAdShownTimestamp = timestamp
        synchronized(adImpressionTimestamps) {
            adImpressionTimestamps.add(timestamp)
        }
    }
}
