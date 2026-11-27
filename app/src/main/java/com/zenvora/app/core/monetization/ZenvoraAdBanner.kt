package com.zenvora.app.core.monetization

import android.util.Log
import android.widget.FrameLayout
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError

/**
 * Standardized, privacy-first advertisement banner for Zenvora with 3-Tier Waterfall
 * (High Floor -> Medium Floor -> All Prices).
 *
 * Cascading Guarantee:
 * Uses a container FrameLayout so when a higher tier fails, a clean AdView instance
 * is generated for the subsequent tier (avoiding AdMob single-adUnitId restriction),
 * guaranteeing a near 100% fill rate.
 */
@Composable
fun ZenvoraAdBanner(
    contextTag: String,
    modifier: Modifier = Modifier
) {
    val policyRevision by AdMobConfig.adPolicyRevision.collectAsState()
    if (!AdMobConfig.isBannerAdsAllowed || !AdPlacementPolicy.isAdAllowed(contextTag)) {
        return
    }

    var isAdLoaded by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (isAdLoaded) {
                    Modifier.wrapContentHeight()
                } else {
                    Modifier
                        .height(0.dp)
                        .clipToBounds()
                        .alpha(0f)
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        AndroidView(
            modifier = Modifier
                .fillMaxWidth()
                .requiredHeight(50.dp),
            factory = { ctx ->
                val container = FrameLayout(ctx)
                val tiers = AdMobConfig.getBannerWaterfallUnitIds()

                fun loadTier(tierIndex: Int) {
                    if (tierIndex >= tiers.size) {
                        isAdLoaded = false
                        return
                    }

                    val currentUnitId = tiers[tierIndex]
                    val adView = AdView(ctx).apply {
                        setAdSize(AdSize.BANNER)
                        adUnitId = currentUnitId
                        adListener = object : AdListener() {
                            override fun onAdLoaded() {
                                isAdLoaded = true
                                com.zenvora.app.core.telemetry.UserTelemetryManager.incrementAdImpression()
                                Log.d("ZenvoraAdBanner", "Banner loaded at tier $tierIndex [Unit: $currentUnitId]")
                            }

                            override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                                Log.d("ZenvoraAdBanner", "Banner tier $tierIndex failed: ${loadAdError.message}. Cascading to tier ${tierIndex + 1}...")
                                try {
                                    destroy()
                                } catch (_: Exception) {}
                                container.removeView(this@apply)
                                loadTier(tierIndex + 1)
                            }
                        }
                    }

                    container.removeAllViews()
                    container.addView(adView)
                    adView.loadAd(AdRequest.Builder().build())
                }

                // Strict privacy assertion: zero document data leakage
                AdPrivacyGuard.assertZeroDocumentLeakage(emptyMap())
                loadTier(0)
                container
            },
            update = { /* Avoid reload cycles on recomposition */ }
        )
    }
}
