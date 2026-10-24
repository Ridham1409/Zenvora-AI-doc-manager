package com.zenvora.app.core.util

import android.content.Context
import android.net.ConnectivityManager
import android.os.Build
import android.util.Log

/**
 * Utility for detecting active Private DNS (e.g. AdGuard, NextDNS, dns.adguard.com)
 * or local ad-blocking DNS servers that block AdMob monetization and rewarded video ads.
 */
object NetworkAdblockDetector {

    private const val TAG = "NetworkAdblockDetector"

    /**
     * Checks if Private DNS or an ad-blocking DNS provider is active on the current device network.
     */
    fun isPrivateDnsOrAdBlockActive(context: Context): Boolean {
        try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return false

            val activeNetwork = cm.activeNetwork ?: return false
            val linkProperties = cm.getLinkProperties(activeNetwork) ?: return false

            // 1. Android 9+ (API 28+) Strict Mode Private DNS Check
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val privateDnsName = linkProperties.privateDnsServerName
                if (!privateDnsName.isNullOrBlank()) {
                    Log.d(TAG, "Active Private DNS hostname detected: $privateDnsName")
                    return true
                }
            }

            // 2. Inspect configured DNS Server IP addresses for known ad-blockers
            val dnsServers = linkProperties.dnsServers
            for (dns in dnsServers) {
                val host = dns.hostAddress ?: ""
                if (isAdBlockDnsHost(host)) {
                    Log.d(TAG, "Ad-blocking DNS server IP detected: $host")
                    return true
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Error checking DNS status: ${e.message}")
        }
        return false
    }

    private fun isAdBlockDnsHost(host: String): Boolean {
        // Known AdGuard, NextDNS, Mullvad, Alternate DNS ad-blocking IPv4 & IPv6 prefixes
        val adBlockPrefixes = listOf(
            "94.140.14.",    // AdGuard DNS Default
            "94.140.15.",    // AdGuard DNS Family
            "45.90.28.",     // NextDNS Primary
            "45.90.30.",     // NextDNS Secondary
            "176.103.130.",  // AdGuard Legacy
            "103.247.36.",   // Blockada DNS
            "198.101.242.",  // Alternate DNS
            "76.76.19.",     // ControlD AdBlock
            "2a10:50c0:"     // AdGuard IPv6
        )
        return adBlockPrefixes.any { host.startsWith(it, ignoreCase = true) }
    }
}
