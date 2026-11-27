package com.zenvora.app.core.monetization

import android.app.Activity
import android.content.Context
import android.util.Log
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.appopen.AppOpenAd
import java.util.Date

/**
 * Manages Google AdMob App Open Ads with a 3-Tier eCPM Waterfall
 * (High Floor -> Medium Floor -> All Prices) on app start and resume.
 */
object AppOpenAdManager {

    private const val TAG = "ZenvoraAppOpenAd"
    private const val FOUR_HOURS_MS = 4 * 60 * 60 * 1000L
    private const val COOLDOWN_MS = 60_000L // 60-second cooldown between app open/resume displays

    private var appOpenAd: AppOpenAd? = null
    private var isLoadingAd: Boolean = false
    private var isShowingAd: Boolean = false
    private var loadTimestamp: Long = 0L
    private var lastShownTimestamp: Long = 0L

    /**
     * Preloads an App Open ad asynchronously via the 3-tier waterfall.
     */
    fun loadAd(context: Context) {
        if (!AdMobConfig.isAppOpenAdsAllowed) return
        if (isLoadingAd || isAdAvailable()) return

        val tiers = AdMobConfig.getAppOpenWaterfallUnitIds()
        loadWaterfallTier(context.applicationContext, tiers, 0)
    }

    private fun loadWaterfallTier(appContext: Context, tiers: List<String>, index: Int) {
        if (index >= tiers.size) {
            isLoadingAd = false
            appOpenAd = null
            Log.w(TAG, "All App Open waterfall tiers failed to load.")
            return
        }

        isLoadingAd = true
        val unitId = tiers[index]
        val request = AdRequest.Builder().build()

        AppOpenAd.load(
            appContext,
            unitId,
            request,
            object : AppOpenAd.AppOpenAdLoadCallback() {
                override fun onAdLoaded(ad: AppOpenAd) {
                    appOpenAd = ad
                    isLoadingAd = false
                    loadTimestamp = Date().time
                    Log.d(TAG, "App Open Ad loaded at Tier $index [Unit: $unitId]")
                }

                override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                    Log.w(TAG, "App Open Tier $index ($unitId) failed: ${loadAdError.message}. Cascading to tier ${index + 1}...")
                    loadWaterfallTier(appContext, tiers, index + 1)
                }
            }
        )
    }

    /**
     * Checks if a valid, unexpired ad is available.
     */
    fun isAdAvailable(): Boolean {
        return appOpenAd != null && (Date().time - loadTimestamp < FOUR_HOURS_MS)
    }

    /**
     * Checks whether an App Open ad can be shown right now according to cooldown rules.
     */
    fun canShowAppOpenAd(): Boolean {
        if (!AdMobConfig.isAppOpenAdsAllowed) return false
        if (!isAdAvailable()) return false
        val now = System.currentTimeMillis()
        return (now - lastShownTimestamp >= COOLDOWN_MS)
    }

    /**
     * Shows the App Open ad if available, otherwise continues smoothly.
     */
    fun showAdIfAvailable(activity: Activity, force: Boolean = false, onDismissed: () -> Unit = {}) {
        if (!AdMobConfig.isAppOpenAdsAllowed) {
            onDismissed()
            return
        }

        if (isShowingAd) {
            onDismissed()
            return
        }

        if (!force && !canShowAppOpenAd()) {
            if (!isAdAvailable() && !isLoadingAd) {
                loadAd(activity)
            }
            onDismissed()
            return
        }

        val ad = appOpenAd
        if (ad == null) {
            loadAd(activity)
            onDismissed()
            return
        }

        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                Log.d(TAG, "App Open ad dismissed by user")
                appOpenAd = null
                isShowingAd = false
                lastShownTimestamp = System.currentTimeMillis()
                com.zenvora.app.core.telemetry.UserTelemetryManager.incrementAdImpression()
                loadAd(activity)
                onDismissed()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                Log.w(TAG, "App Open ad failed to show: ${adError.message}")
                appOpenAd = null
                isShowingAd = false
                loadAd(activity)
                onDismissed()
            }

            override fun onAdShowedFullScreenContent() {
                isShowingAd = true
                lastShownTimestamp = System.currentTimeMillis()
                com.zenvora.app.core.telemetry.UserTelemetryManager.incrementAdImpression()
                Log.d(TAG, "App Open ad displayed successfully")
            }
        }

        isShowingAd = true
        ad.show(activity)
    }
}
