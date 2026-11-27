package com.zenvora.app.core.monetization

import android.content.Context
import android.graphics.Color as AndroidColor
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdLoader
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdOptions
import com.google.android.gms.ads.nativead.NativeAdView

/**
 * Standardized, privacy-first Native Advanced Ad Card for Zenvora.
 *
 * Implements a 3-Tier Waterfall (High Floor -> Medium Floor -> All Prices).
 * Inlines seamlessly into document lists and folder grids.
 */
@Composable
fun ZenvoraNativeAdCard(
    contextTag: String = "list_inline",
    modifier: Modifier = Modifier
) {
    val policyRevision by AdMobConfig.adPolicyRevision.collectAsState()
    if (!AdMobConfig.isNativeAdsAllowed || !AdPlacementPolicy.isAdAllowed(contextTag)) return

    var nativeAdState by remember { mutableStateOf<NativeAd?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            nativeAdState?.destroy()
        }
    }

    if (nativeAdState == null) {
        AndroidView(
            modifier = Modifier.fillMaxWidth().wrapContentHeight(),
            factory = { context ->
                val tiers = AdMobConfig.getNativeWaterfallUnitIds()
                var currentTierIndex = 0

                fun loadNativeTier(tierIndex: Int) {
                    if (tierIndex >= tiers.size) return
                    val unitId = tiers[tierIndex]

                    val adLoader = AdLoader.Builder(context, unitId)
                        .forNativeAd { ad ->
                            nativeAdState = ad
                            com.zenvora.app.core.telemetry.UserTelemetryManager.incrementAdImpression()
                        }
                        .withAdListener(object : AdListener() {
                            override fun onAdFailedToLoad(error: LoadAdError) {
                                currentTierIndex++
                                if (currentTierIndex < tiers.size) {
                                    loadNativeTier(currentTierIndex)
                                }
                            }
                        })
                        .withNativeAdOptions(
                            NativeAdOptions.Builder()
                                .setReturnUrlsForImageAssets(false)
                                .build()
                        )
                        .build()

                    adLoader.loadAd(AdRequest.Builder().build())
                }

                loadNativeTier(0)
                View(context)
            }
        )
    }

    val ad = nativeAdState
    if (ad != null) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
        ) {
            AndroidView(
                modifier = Modifier.fillMaxWidth().wrapContentHeight(),
                factory = { context ->
                    buildNativeAdView(context, ad)
                },
                update = { view ->
                    populateNativeAdView(ad, view)
                }
            )
        }
    }
}

private fun buildNativeAdView(context: Context, ad: NativeAd): NativeAdView {
    val nativeAdView = NativeAdView(context)
    val density = context.resources.displayMetrics.density

    // Card background container
    val cardLayout = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(
            (14 * density).toInt(),
            (12 * density).toInt(),
            (14 * density).toInt(),
            (12 * density).toInt()
        )
        val bgDrawable = android.graphics.drawable.GradientDrawable().apply {
            setColor(AndroidColor.parseColor("#0F172A")) // Slate 900
            cornerRadius = 16 * density
            setStroke((1 * density).toInt(), AndroidColor.parseColor("#334155")) // Slate 700
        }
        background = bgDrawable
    }

    // App Icon
    val iconView = ImageView(context).apply {
        layoutParams = LinearLayout.LayoutParams((44 * density).toInt(), (44 * density).toInt()).apply {
            marginEnd = (12 * density).toInt()
        }
        scaleType = ImageView.ScaleType.FIT_CENTER
    }
    cardLayout.addView(iconView)
    nativeAdView.iconView = iconView

    // Text Content Column
    val textLayout = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
    }

    // Row with "Ad" badge and Headline
    val headerRow = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }

    val badgeView = TextView(context).apply {
        text = "Ad"
        textSize = 10f
        setTextColor(AndroidColor.parseColor("#0F172A"))
        typeface = Typeface.DEFAULT_BOLD
        setPadding((5 * density).toInt(), (1 * density).toInt(), (5 * density).toInt(), (1 * density).toInt())
        val badgeDrawable = android.graphics.drawable.GradientDrawable().apply {
            setColor(AndroidColor.parseColor("#FBBF24")) // Amber
            cornerRadius = 4 * density
        }
        background = badgeDrawable
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            marginEnd = (6 * density).toInt()
        }
    }
    headerRow.addView(badgeView)

    val headlineView = TextView(context).apply {
        textSize = 13f
        setTextColor(AndroidColor.parseColor("#F8FAFC"))
        typeface = Typeface.DEFAULT_BOLD
        maxLines = 1
        ellipsize = android.text.TextUtils.TruncateAt.END
    }
    headerRow.addView(headlineView)
    nativeAdView.headlineView = headlineView
    textLayout.addView(headerRow)

    val bodyView = TextView(context).apply {
        textSize = 11f
        setTextColor(AndroidColor.parseColor("#94A3B8"))
        maxLines = 2
        ellipsize = android.text.TextUtils.TruncateAt.END
        setPadding(0, (2 * density).toInt(), 0, 0)
    }
    textLayout.addView(bodyView)
    nativeAdView.bodyView = bodyView

    cardLayout.addView(textLayout)

    // Call to Action Button
    val ctaButton = Button(context).apply {
        textSize = 11f
        setTextColor(AndroidColor.WHITE)
        typeface = Typeface.DEFAULT_BOLD
        isAllCaps = false
        val ctaDrawable = android.graphics.drawable.GradientDrawable().apply {
            setColor(AndroidColor.parseColor("#4F46E5")) // Indigo
            cornerRadius = 10 * density
        }
        background = ctaDrawable
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            (36 * density).toInt()
        ).apply {
            marginStart = (8 * density).toInt()
        }
        setPadding((12 * density).toInt(), 0, (12 * density).toInt(), 0)
    }
    cardLayout.addView(ctaButton)
    nativeAdView.callToActionView = ctaButton

    nativeAdView.addView(cardLayout)
    populateNativeAdView(ad, nativeAdView)
    return nativeAdView
}

private fun populateNativeAdView(nativeAd: NativeAd, nativeAdView: NativeAdView) {
    (nativeAdView.headlineView as? TextView)?.text = nativeAd.headline

    val bodyView = nativeAdView.bodyView as? TextView
    if (nativeAd.body != null) {
        bodyView?.visibility = View.VISIBLE
        bodyView?.text = nativeAd.body
    } else {
        bodyView?.visibility = View.GONE
    }

    val iconView = nativeAdView.iconView as? ImageView
    if (nativeAd.icon?.drawable != null) {
        iconView?.visibility = View.VISIBLE
        iconView?.setImageDrawable(nativeAd.icon?.drawable)
    } else {
        iconView?.visibility = View.GONE
    }

    val ctaView = nativeAdView.callToActionView as? Button
    if (nativeAd.callToAction != null) {
        ctaView?.visibility = View.VISIBLE
        ctaView?.text = nativeAd.callToAction
    } else {
        ctaView?.visibility = View.GONE
    }

    nativeAdView.setNativeAd(nativeAd)
}
