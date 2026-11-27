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
import com.google.android.gms.ads.OnUserEarnedRewardListener
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback

/**
 * Manages Google AdMob Rewarded Video Ads with a 3-Tier eCPM Waterfall
 * (High Floor -> Medium Floor -> All Prices) for user reward actions like unlocking AI credits.
 *
 * Guarantees idempotency: prevents rapid multi-click glitch where one ad awarded multiple credits.
 */
object AdMobRewardedManager {

    private const val TAG = "ZenvoraRewardedAd"

    private var rewardedAd: RewardedAd? = null
    private var isLoading: Boolean = false
    private var isShowingAd: Boolean = false
    private var currentTierIndex: Int = 0

    fun isAdLoaded(): Boolean = rewardedAd != null
    fun isBusy(): Boolean = isLoading || isShowingAd

    /**
     * Preloads a Rewarded Ad into memory via the 3-tier waterfall.
     */
    fun preloadAd(context: Context) {
        if (!AdMobConfig.isRewardedAdsAllowed) return
        if (rewardedAd != null || isLoading || isShowingAd) return

        val tiers = AdMobConfig.getRewardedWaterfallUnitIds()
        loadWaterfallTier(context.applicationContext, tiers, 0)
    }

    private fun loadWaterfallTier(appContext: Context, tiers: List<String>, index: Int) {
        if (index >= tiers.size) {
            isLoading = false
            rewardedAd = null
            Log.w(TAG, "All rewarded ad waterfall tiers failed to load.")
            return
        }

        isLoading = true
        currentTierIndex = index
        val unitId = tiers[index]
        val request = AdRequest.Builder().build()

        Handler(Looper.getMainLooper()).post {
            RewardedAd.load(
                appContext,
                unitId,
                request,
                object : RewardedAdLoadCallback() {
                    override fun onAdLoaded(ad: RewardedAd) {
                        isLoading = false
                        rewardedAd = ad
                        Log.d(TAG, "Rewarded Ad successfully loaded at Tier $index [Unit: $unitId]")
                    }

                    override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                        Log.w(TAG, "Tier $index ($unitId) failed to load: ${loadAdError.message}. Cascading to tier ${index + 1}...")
                        loadWaterfallTier(appContext, tiers, index + 1)
                    }
                }
            )
        }
    }

    /**
     * Shows the preloaded rewarded ad, or fast-loads through the waterfall if not yet ready.
     * Invokes [onRewardEarned] strictly once when user finishes watching and earns the reward.
     */
    fun showRewardedAd(
        activity: Activity,
        onRewardEarned: () -> Unit,
        onAdDismissed: () -> Unit = {},
        onAdUnavailable: () -> Unit = {}
    ) {
        if (!AdMobConfig.isRewardedAdsAllowed) {
            Log.d(TAG, "Rewarded ads disabled remotely. Granting reward fallback.")
            onRewardEarned()
            onAdDismissed()
            return
        }

        // Debounce: prevent duplicate parallel show requests
        if (isShowingAd) {
            Log.w(TAG, "Rewarded ad show already in progress. Ignoring duplicate call.")
            return
        }

        isShowingAd = true
        var rewardGrantedThisSession = false

        val safeRewardEarned = {
            if (!rewardGrantedThisSession) {
                rewardGrantedThisSession = true
                Log.d(TAG, "Dispatching single verified reward callback to listener.")
                onRewardEarned()
            }
        }

        val ad = rewardedAd
        if (ad != null) {
            ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdShowedFullScreenContent() {
                    Log.d(TAG, "Rewarded ad presented full-screen.")
                }

                override fun onAdDismissedFullScreenContent() {
                    Log.d(TAG, "Rewarded ad dismissed.")
                    rewardedAd = null
                    isShowingAd = false
                    preloadAd(activity)
                    onAdDismissed()
                }

                override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                    Log.e(TAG, "Rewarded ad failed to show: ${adError.message}")
                    rewardedAd = null
                    isShowingAd = false
                    preloadAd(activity)
                    onAdUnavailable()
                }
            }

            ad.show(activity, OnUserEarnedRewardListener { rewardItem ->
                Log.d(TAG, "User earned reward: ${rewardItem.amount} ${rewardItem.type}")
                safeRewardEarned()
            })
            return
        }

        // Ad wasn't preloaded, attempt fast cascade
        Log.d(TAG, "No preloaded rewarded ad. Attempting fast cascade...")
        val tiers = AdMobConfig.getRewardedWaterfallUnitIds()

        fun cascadeAndShow(index: Int) {
            if (index >= tiers.size) {
                isLoading = false
                isShowingAd = false
                Log.w(TAG, "No rewarded ad available across all tiers.")
                onAdUnavailable()
                return
            }

            isLoading = true
            val unitId = tiers[index]
            val request = AdRequest.Builder().build()

            Handler(Looper.getMainLooper()).post {
                RewardedAd.load(
                    activity.applicationContext,
                    unitId,
                    request,
                    object : RewardedAdLoadCallback() {
                        override fun onAdLoaded(loadedAd: RewardedAd) {
                            isLoading = false
                            rewardedAd = null
                            loadedAd.fullScreenContentCallback = object : FullScreenContentCallback() {
                                override fun onAdDismissedFullScreenContent() {
                                    isShowingAd = false
                                    preloadAd(activity)
                                    onAdDismissed()
                                }

                                override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                                    isShowingAd = false
                                    preloadAd(activity)
                                    onAdUnavailable()
                                }
                            }
                            loadedAd.show(activity, OnUserEarnedRewardListener {
                                safeRewardEarned()
                            })
                        }

                        override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                            Log.w(TAG, "Fast-cascade tier $index failed: ${loadAdError.message}")
                            cascadeAndShow(index + 1)
                        }
                    }
                )
            }
        }

        cascadeAndShow(0)
    }
}
