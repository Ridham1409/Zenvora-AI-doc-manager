package com.zenvora.app.core.util

import android.content.Context
import android.net.Uri
import android.util.Log
import com.android.installreferrer.api.InstallReferrerClient
import com.android.installreferrer.api.InstallReferrerStateListener
import com.android.installreferrer.api.ReferrerDetails
import com.zenvora.app.core.telemetry.UserTelemetryManager

/**
 * Safely fetches and records Google Play Install Referrer parameters.
 * Captures referral invite codes (e.g. utm_campaign=<referrerUid>)
 * passed when a user installs Zenvora from a Google Play Store referral link.
 */
object InstallReferrerHelper {

    private const val TAG = "InstallReferrerHelper"
    private const val PREFS_NAME = "zenvora_referral_prefs"
    private const val KEY_REFERRED_BY = "referred_by_code"

    fun checkAndRecordInstallReferrer(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs.contains(KEY_REFERRED_BY)) {
            // Already attributed via deep link or previous launch
            return
        }

        try {
            val referrerClient = InstallReferrerClient.newBuilder(context).build()
            referrerClient.startConnection(object : InstallReferrerStateListener {
                override fun onInstallReferrerSetupFinished(responseCode: Int) {
                    when (responseCode) {
                        InstallReferrerClient.InstallReferrerResponse.OK -> {
                            try {
                                val response: ReferrerDetails = referrerClient.installReferrer
                                val referrerUrl = response.installReferrer ?: ""
                                Log.d(TAG, "Install referrer raw string: $referrerUrl")

                                if (referrerUrl.isNotBlank()) {
                                    val dummyUri = Uri.parse("https://dummy.com/?$referrerUrl")
                                    val code = dummyUri.getQueryParameter("utm_campaign")
                                        ?: dummyUri.getQueryParameter("ref")
                                        ?: dummyUri.getQueryParameter("code")

                                    if (!code.isNullOrBlank() && !prefs.contains(KEY_REFERRED_BY)) {
                                        prefs.edit().putString(KEY_REFERRED_BY, code).apply()
                                        Log.i(TAG, "Successfully attributed referral to referrer UID: $code")
                                        UserTelemetryManager.logUserAction("INSTALL_REFERRER_ATTRIBUTED", "Code: $code")
                                        UserTelemetryManager.syncUserSession(context)
                                    }
                                }
                            } catch (e: Exception) {
                                Log.w(TAG, "Error parsing install referrer response: ${e.message}")
                            } finally {
                                try {
                                    referrerClient.endConnection()
                                } catch (_: Exception) {}
                            }
                        }
                        InstallReferrerClient.InstallReferrerResponse.FEATURE_NOT_SUPPORTED -> {
                            Log.d(TAG, "Install Referrer API not supported on this device")
                            try { referrerClient.endConnection() } catch (_: Exception) {}
                        }
                        InstallReferrerClient.InstallReferrerResponse.SERVICE_UNAVAILABLE -> {
                            Log.d(TAG, "Install Referrer service unavailable")
                            try { referrerClient.endConnection() } catch (_: Exception) {}
                        }
                        else -> {
                            try { referrerClient.endConnection() } catch (_: Exception) {}
                        }
                    }
                }

                override fun onInstallReferrerServiceDisconnected() {
                    Log.d(TAG, "Install Referrer service disconnected")
                }
            })
        } catch (e: Exception) {
            Log.w(TAG, "Could not initialize InstallReferrerClient: ${e.message}")
        }
    }
}
