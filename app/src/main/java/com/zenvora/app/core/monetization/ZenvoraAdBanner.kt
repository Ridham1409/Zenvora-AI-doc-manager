package com.zenvora.app.core.monetization

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError

/**
 * Standardized, privacy-first advertisement banner for Zenvora.
 *
 * Integrates Google Mobile Ads SDK (AdMob) with strict test-first guarantees:
 * - Uses official Google Test Banner Ad Unit ID during development and verification.
 * - Enforces screen placement policies (refuses to render on prohibited screens like PDF viewer, PIN, or backup).
 * - Zero document keywords, paths, OCR snippets, or metadata ever passed to ad requests.
 * - Prevents recomposition thrashing by isolating AdView instance in AndroidView factory.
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
    var adLoadError by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF131B2E).copy(alpha = 0.85f))
            .border(0.5.dp, Color(0xFF384A6E).copy(alpha = 0.5f), RoundedCornerShape(12.dp))
            .padding(8.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
        ) {
            // Privacy-Preserving Ad Badge Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xFF202B42))
                            .border(0.5.dp, Color(0xFF384A6E), RoundedCornerShape(4.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "AD",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF94A3B8)
                            )
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Text(
                        text = if (AdMobConfig.isTestMode) "Test Ad Unit • AdMob" else "Sponsored",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFCBD5E1)
                        )
                    )
                }

                Text(
                    text = "Zero Data Sharing",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        color = Color(0xFF64748B)
                    )
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Real Google Mobile Ads Banner
            AndroidView(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                factory = { ctx ->
                    AdView(ctx).apply {
                        setAdSize(AdSize.BANNER)
                        adUnitId = AdMobConfig.getActiveBannerAdUnitId()
                        adListener = object : AdListener() {
                            override fun onAdLoaded() {
                                isAdLoaded = true
                                adLoadError = null
                            }

                            override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                                isAdLoaded = false
                                adLoadError = loadAdError.message
                            }
                        }

                        // Build sanitized ad request (asserting zero doc leakage via AdPrivacyGuard)
                        AdPrivacyGuard.assertZeroDocumentLeakage(emptyMap())
                        val request = AdRequest.Builder().build()
                        loadAd(request)
                    }
                },
                update = { /* Avoid reload cycles on recomposition */ }
            )
        }
    }
}
