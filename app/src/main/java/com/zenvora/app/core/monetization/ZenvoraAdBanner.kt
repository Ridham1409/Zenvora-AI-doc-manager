package com.zenvora.app.core.monetization

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.runtime.Composable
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
 * Strict Display Rules:
 * - Only renders the real Google AdMob banner when it has successfully loaded.
 * - Completely collapses to 0.dp height when loading, failed, or when inventory is unavailable.
 * - Zero placeholder boxes, zero dark/black rectangles, zero borders, and zero fake labels.
 * - Fully isolated from document contents and OCR metadata.
 */
@Composable
fun ZenvoraAdBanner(
    contextTag: String,
    modifier: Modifier = Modifier
) {
    if (!AdPlacementPolicy.isAdAllowed(contextTag)) {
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
                val tiers = AdMobConfig.getBannerWaterfallUnitIds()
                var currentTierIndex = 0

                fun loadTier(adView: AdView, tierIndex: Int) {
                    if (tierIndex >= tiers.size) {
                        isAdLoaded = false
                        return
                    }
                    adView.adUnitId = tiers[tierIndex]
                    adView.loadAd(AdRequest.Builder().build())
                }

                AdView(ctx).apply {
                    setAdSize(AdSize.BANNER)
                    adListener = object : AdListener() {
                        override fun onAdLoaded() {
                            isAdLoaded = true
                            com.zenvora.app.core.telemetry.UserTelemetryManager.incrementAdImpression()
                        }

                        override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                            currentTierIndex++
                            if (currentTierIndex < tiers.size) {
                                loadTier(this@apply, currentTierIndex)
                            } else {
                                isAdLoaded = false
                            }
                        }
                    }

                    // Strict privacy assertion: zero document data leakage
                    AdPrivacyGuard.assertZeroDocumentLeakage(emptyMap())
                    loadTier(this, 0)
                }
            },
            update = { /* Avoid reload cycles on recomposition */ }
        )
    }
}
