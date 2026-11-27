package com.zenvora.app.core.util

import android.content.Context
import com.zenvora.app.BuildConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Manages the onboarding & app-update feature tour state and persistence.
 * Launches automatically for first-time users and whenever the app updates
 * to a newer version code, and can be replayed anytime via Settings.
 */
object OnboardingTourManager {
    private const val PREFS_NAME = "zenvora_tour_prefs"
    private const val KEY_TOUR_COMPLETED = "has_completed_onboarding_tour"
    private const val KEY_LAST_SEEN_VERSION = "last_seen_tour_version_code"

    private val _isTourActive = MutableStateFlow(false)
    val isTourActive: StateFlow<Boolean> = _isTourActive.asStateFlow()

    /**
     * Checks if the user has already finished the tour for the current app version.
     */
    fun isTourCompleted(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val completed = prefs.getBoolean(KEY_TOUR_COMPLETED, false)
        val lastVer = prefs.getInt(KEY_LAST_SEEN_VERSION, 0)
        return completed && lastVer >= BuildConfig.VERSION_CODE
    }

    /**
     * Launches the tour on first install or whenever a new app update is opened.
     */
    fun startTourIfFirstTime(context: Context) {
        if (!isTourCompleted(context)) {
            _isTourActive.value = true
        }
    }

    /**
     * Manually launches the tour (e.g. from Settings).
     */
    fun startTourManually() {
        _isTourActive.value = true
    }

    /**
     * Marks the tour as completed for the current app version and hides the overlay.
     */
    fun completeTour(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_TOUR_COMPLETED, true)
            .putInt(KEY_LAST_SEEN_VERSION, BuildConfig.VERSION_CODE)
            .apply()
        _isTourActive.value = false
    }

    /**
     * Dismisses the tour without saving permanent completion.
     */
    fun dismissTour() {
        _isTourActive.value = false
    }
}
