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
    private const val MIN_COOLDOWN_MS = 20_000L // 20s cooldown between automatic full-screen ads

    private var interstitialAd: InterstitialAd? = null
    private var isLoading: Boolean = false
    private var lastAdShownTimestamp: Long = 0L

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
     * Shows the preloaded interstitial ad if available and cooldown period has elapsed.
     * Guaranteed to invoke [onDismissed] whether the ad successfully shows, fails, or was not ready.
     */
    fun showInterstitialAd(
        activity: Activity?,
        force: Boolean = false,
        onDismissed: () -> Unit = {}
    ) {
        if (!AdMobConfig.isAdsEnabled || activity == null) {
            onDismissed()
            return
        }

        val currentTime = System.currentTimeMillis()
        if (!force && (currentTime - lastAdShownTimestamp < MIN_COOLDOWN_MS)) {
            // Respect UX frequency cooldown
            Log.d(TAG, "Skipping interstitial ad due to frequency cooldown")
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
                    lastAdShownTimestamp = System.currentTimeMillis()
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
                    lastAdShownTimestamp = System.currentTimeMillis()
                }
            }

            currentAd.show(activity)
        }
    }
}
