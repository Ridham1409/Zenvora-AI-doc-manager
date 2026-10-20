package com.zenvora.app.core.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.browser.customtabs.CustomTabsIntent

/**
 * Utility for opening verified web links (Privacy Policy, Terms of Service, Xpeartz Branding)
 * via high-speed Chrome Custom Tabs with seamless fallback to the standard system browser.
 */
object WebLinkHelper {

    /**
     * Exact verified live URL for the Zenvora Privacy Policy.
     */
    const val PRIVACY_POLICY_URL = "https://xpeartz.com/zenvora/privacy-policy/"

    /**
     * Exact verified live URL for the Zenvora Terms of Service.
     */
    const val TERMS_OF_SERVICE_URL = "https://xpeartz.com/zenvora/terms/"

    /**
     * Official Xpeartz Technologies corporate website.
     */
    const val XPEARTZ_WEBSITE_URL = "https://xpeartz.com/"

    /**
     * Official Zenvora product page.
     */
    const val ZENVORA_PRODUCT_URL = "https://xpeartz.com/zenvora/"

    /**
     * Opens a verified URL using Android Custom Tabs, falling back to ACTION_VIEW if Custom Tabs
     * are not available on the device.
     */
    fun openUrl(context: Context, url: String) {
        val uri = Uri.parse(url)
        try {
            val customTabsIntent = CustomTabsIntent.Builder()
                .setShowTitle(true)
                .setUrlBarHidingEnabled(false)
                .build()
            customTabsIntent.launchUrl(context, uri)
        } catch (e: Exception) {
            // Fallback to standard ACTION_VIEW intent
            try {
                val browserIntent = Intent(Intent.ACTION_VIEW, uri).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(browserIntent)
            } catch (fallbackError: Exception) {
                Toast.makeText(context, "Unable to open link: $url", Toast.LENGTH_SHORT).show()
            }
        }
    }

    /**
     * Convenience method to open the verified Privacy Policy.
     */
    fun openPrivacyPolicy(context: Context) {
        openUrl(context, PRIVACY_POLICY_URL)
    }

    /**
     * Convenience method to open the verified Terms of Service.
     */
    fun openTermsOfService(context: Context) {
        openUrl(context, TERMS_OF_SERVICE_URL)
    }

    /**
     * Convenience method to open the official Xpeartz website.
     */
    fun openXpeartzWebsite(context: Context) {
        openUrl(context, XPEARTZ_WEBSITE_URL)
    }
}
