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
 * Manages Google AdMob Interstitial Video and Full-Screen Ads with test-first reliability,
 * automatic preloading, frequency cooldown, and privacy compliance.
 */
object AdMobInterstitialManager {

    private const val TAG = "ZenvoraAdMob"

    /**
     * Minimum cooldown period between consecutive full-screen interstitial ads (120 seconds).
     */
    const val GLOBAL_COOLDOWN_MS = 120_000L

    /**
     * Rolling session window duration for capping ad impressions (30 minutes).
     */
    const val SESSION_WINDOW_MS = 30 * 60 * 1000L

    /**
     * Maximum interstitial impressions permitted within the rolling 30-minute session window.
     */
    const val MAX_INTERSTITIALS_PER_SESSION = 4

    private var interstitialAd: InterstitialAd? = null
    private var isLoading: Boolean = false
    private var lastAdShownTimestamp: Long = 0L

    // Tracks timestamps of shown interstitials within the current active session
    private val adImpressionTimestamps = mutableListOf<Long>()

    /**
     * Evaluates whether an interstitial opportunity is eligible under global frequency and session cap rules.
     */
    @Synchronized
    fun canShowInterstitial(contextTag: String? = null, force: Boolean = false): Boolean {
        if (!AdMobConfig.isAdsEnabled) return false
        if (force) return true

        if (contextTag != null && !AdPlacementPolicy.isAdAllowed(contextTag)) {
            Log.d(TAG, "Ad rejected: context '$contextTag' is forbidden by policy.")
            return false
        }

        val now = System.currentTimeMillis()

        // Rule 1: 120-second global cooldown between any two interstitial displays
        if (now - lastAdShownTimestamp < GLOBAL_COOLDOWN_MS) {
            val remainingSec = (GLOBAL_COOLDOWN_MS - (now - lastAdShownTimestamp)) / 1000
            Log.d(TAG, "Ad rejected: cooldown active ($remainingSec s remaining).")
            return false
        }

        // Rule 2: Session cap - at most 4 interstitials within a rolling 30-minute window
        adImpressionTimestamps.removeAll { timestamp -> now - timestamp > SESSION_WINDOW_MS }
        if (adImpressionTimestamps.size >= MAX_INTERSTITIALS_PER_SESSION) {
            Log.d(TAG, "Ad rejected: session cap reached (${adImpressionTimestamps.size}/$MAX_INTERSTITIALS_PER_SESSION in last 30 mins).")
            return false
        }

        return true
    }

    /**
     * Preloads an interstitial ad into memory so it's ready for instant display without blocking the UI.
     */
    fun preloadAd(context: Context) {
        if (!AdMobConfig.isAdsEnabled) return
        if (interstitialAd != null || isLoading) return

        isLoading = true
        val adUnitId = AdMobConfig.getActiveInterstitialAdUnitId()
        val request = AdRequest.Builder().build()

        Handler(Looper.getMainLooper()).post {
            InterstitialAd.load(
                context.applicationContext,
                adUnitId,
                request,
                object : InterstitialAdLoadCallback() {
                    override fun onAdLoaded(ad: InterstitialAd) {
                        isLoading = false
                        interstitialAd = ad
                        Log.d(TAG, "Interstitial Ad loaded successfully [Unit: $adUnitId]")
                    }

                    override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                        isLoading = false
                        interstitialAd = null
                        Log.w(TAG, "Failed to load interstitial ad: ${loadAdError.message}")
                    }
                }
            )
        }
    }

    /**
     * Shows the preloaded interstitial ad if available and both cooldown and session-cap rules permit.
     * Guaranteed to invoke [onDismissed] whether the ad successfully shows, fails, is blocked by rules, or was not ready.
     *
     * @param activity Hosting Activity for the full-screen ad.
     * @param contextTag Screen/action tag checked against AdPlacementPolicy.
     * @param force Bypasses cooldown/session caps (reserved for explicit user-triggered events).
     * @param onDismissed Invoked when the ad flow finishes or when skipped.
     */
    fun showInterstitialAd(
        activity: Activity?,
        contextTag: String? = null,
        force: Boolean = false,
        onDismissed: () -> Unit = {}
    ) {
        if (!AdMobConfig.isAdsEnabled || activity == null) {
            onDismissed()
            return
        }

        if (!canShowInterstitial(contextTag, force)) {
            onDismissed()
            return
        }

        val currentAd = interstitialAd
        if (currentAd == null) {
            // Not ready yet; preload for next time and continue without blocking user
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
                }
            }

            currentAd.show(activity)
        }
    }

    /**
     * Resets internal timestamps and impression records for testing purposes.
     */
    fun resetForTesting() {
        lastAdShownTimestamp = 0L
        synchronized(adImpressionTimestamps) {
            adImpressionTimestamps.clear()
        }
    }

    /**
     * Manually records an impression timestamp for testing frequency capping.
     */
    fun recordImpressionForTesting(timestamp: Long = System.currentTimeMillis()) {
        lastAdShownTimestamp = timestamp
        synchronized(adImpressionTimestamps) {
            adImpressionTimestamps.add(timestamp)
        }
    }
}
