package com.zenvora.app.core.util

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Manages the first-time user onboarding tour state and persistence.
 * Tours are automatically launched when first opening the app,
 * and can be replayed at any time via Settings.
 */
object OnboardingTourManager {
    private const val PREFS_NAME = "zenvora_tour_prefs"
    private const val KEY_TOUR_COMPLETED = "has_completed_onboarding_tour"

    private val _isTourActive = MutableStateFlow(false)
    val isTourActive: StateFlow<Boolean> = _isTourActive.asStateFlow()

    /**
     * Checks if the user has already finished or skipped the onboarding tour.
     */
    fun isTourCompleted(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_TOUR_COMPLETED, false)
    }

    /**
     * Launches the tour if the user has not seen it yet.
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
     * Marks the tour as completed and hides the overlay.
     */
    fun completeTour(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_TOUR_COMPLETED, true).apply()
        _isTourActive.value = false
    }

    /**
     * Dismisses the tour without saving permanent completion.
     */
    fun dismissTour() {
        _isTourActive.value = false
    }
}
