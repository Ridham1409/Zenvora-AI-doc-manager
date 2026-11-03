package com.zenvora.app.core.util

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.util.Log
import com.google.android.play.core.review.ReviewManagerFactory

/**
 * Manages Google Play In-App Reviews and smart rating prompt reminders.
 *
 * Rules:
 * - Triggers only after sufficient usage (>= 2 app launches or document operations).
 * - Respects user choice: if reviewed or dismissed with "No, Thanks", never shows again.
 * - If postponed with "Remind Me Later", waits at least 48 hours before checking again.
 * - Always opens the canonical package `com.xpeartz.zenvora`.
 */
object ReviewPromptManager {

    private const val TAG = "ZenvoraReview"
    private const val PREFS_NAME = "zenvora_review_preferences"
    private const val KEY_REVIEW_COMPLETED = "has_reviewed_or_dismissed_forever"
    private const val KEY_LAUNCH_COUNT = "app_launch_count"
    private const val KEY_LAST_PROMPT_TIMESTAMP = "last_review_prompt_time"

    private const val MIN_LAUNCHES_BEFORE_PROMPT = 2
    private const val REMINDER_COOLDOWN_MS = 48 * 60 * 60 * 1000L // 48 hours

    const val PLAY_STORE_URL = "https://play.google.com/store/apps/details?id=com.xpeartz.zenvora"

    /**
     * Checks whether the app was installed from Google Play Store (com.android.vending).
     */
    fun isInstalledFromPlayStore(context: Context): Boolean {
        return try {
            val installer = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                context.packageManager.getInstallSourceInfo(context.packageName).installingPackageName
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getInstallerPackageName(context.packageName)
            }
            installer == "com.android.vending"
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Records an app launch or significant milestone.
     */
    fun recordLaunch(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs.getBoolean(KEY_REVIEW_COMPLETED, false)) return

        val count = prefs.getInt(KEY_LAUNCH_COUNT, 0) + 1
        prefs.edit().putInt(KEY_LAUNCH_COUNT, count).apply()
        Log.d(TAG, "Recorded app launch count: $count")
    }

    /**
     * Determines whether the rating prompt dialog should be presented to the user.
     */
    fun shouldShowPrompt(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs.getBoolean(KEY_REVIEW_COMPLETED, false)) return false

        val count = prefs.getInt(KEY_LAUNCH_COUNT, 0)
        val lastPromptTime = prefs.getLong(KEY_LAST_PROMPT_TIMESTAMP, 0L)
        val now = System.currentTimeMillis()

        return (count >= MIN_LAUNCHES_BEFORE_PROMPT) && (now - lastPromptTime >= REMINDER_COOLDOWN_MS)
    }

    /**
     * Records that the prompt was shown and postponed for later.
     */
    fun postponePrompt(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putLong(KEY_LAST_PROMPT_TIMESTAMP, System.currentTimeMillis()).apply()
        Log.d(TAG, "Review prompt postponed for 48 hours")
    }

    /**
     * Marks the review flow completed or dismissed permanently. Will never show prompt again.
     */
    fun dismissForever(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_REVIEW_COMPLETED, true).apply()
        Log.d(TAG, "Review prompt marked dismissed forever")
    }

    /**
     * Unified official rating trigger:
     * - If installed from Google Play: pops up official Google Play In-App Review bottom sheet.
     * - If sideloaded/debug build or on error: opens Google Play Store listing directly.
     */
    fun openOfficialReviewOrPlayStore(activity: Activity, onComplete: (() -> Unit)? = null) {
        launchReviewFlow(activity, onComplete)
    }

    /**
     * Initiates Google Play In-App Review flow with fallback to Google Play app listing.
     * On debug/sideloaded builds, the In-App Review API suppresses the dialog silently,
     * so this automatically redirects directly to Google Play Store app.
     */
    fun launchReviewFlow(activity: Activity, onComplete: (() -> Unit)? = null) {
        dismissForever(activity)
        if (!isInstalledFromPlayStore(activity)) {
            Log.d(TAG, "Not installed from Play Store (debug/sideload); opening Play Store directly")
            openPlayStore(activity)
            onComplete?.invoke()
            return
        }

        try {
            val manager = ReviewManagerFactory.create(activity)
            val request = manager.requestReviewFlow()
            request.addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val reviewInfo = task.result
                    val flow = manager.launchReviewFlow(activity, reviewInfo)
                    flow.addOnCompleteListener {
                        Log.d(TAG, "Google Play In-App Review flow finished")
                        onComplete?.invoke()
                    }
                } else {
                    Log.w(TAG, "In-app review flow unavailable; falling back to Play Store link")
                    openPlayStore(activity)
                    onComplete?.invoke()
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Error initiating in-app review: ${e.message}")
            openPlayStore(activity)
            onComplete?.invoke()
        }
    }

    /**
     * Opens the Zenvora Play Store listing directly.
     * Targets Google Play Store app (com.android.vending) first, with browser fallback.
     */
    fun openPlayStore(context: Context) {
        val packageName = "com.xpeartz.zenvora"
        try {
            val marketIntent = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$packageName")).apply {
                setPackage("com.android.vending")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_HISTORY)
            }
            context.startActivity(marketIntent)
        } catch (_: Exception) {
            try {
                val marketIntent = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$packageName")).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_HISTORY)
                }
                context.startActivity(marketIntent)
            } catch (_: Exception) {
                val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse(PLAY_STORE_URL)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(webIntent)
            }
        }
    }
}
