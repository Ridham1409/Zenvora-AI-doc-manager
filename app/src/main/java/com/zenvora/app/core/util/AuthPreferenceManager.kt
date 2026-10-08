package com.zenvora.app.core.util

import android.content.Context
import android.content.SharedPreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthPreferenceManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("zenvora_auth_prefs", Context.MODE_PRIVATE)

    private val _isOnboardingDone = MutableStateFlow(prefs.getBoolean(KEY_ONBOARDING_DONE, false))
    val isOnboardingDone: StateFlow<Boolean> = _isOnboardingDone.asStateFlow()

    private val _isSignedIn = MutableStateFlow(prefs.getBoolean(KEY_SIGNED_IN, false))
    val isSignedIn: StateFlow<Boolean> = _isSignedIn.asStateFlow()

    private val _isPinSet = MutableStateFlow(prefs.getBoolean(KEY_PIN_SET, false))
    val isPinSet: StateFlow<Boolean> = _isPinSet.asStateFlow()

    private val _isBiometricEnabled = MutableStateFlow(prefs.getBoolean(KEY_BIOMETRIC_ENABLED, true))
    val isBiometricEnabled: StateFlow<Boolean> = _isBiometricEnabled.asStateFlow()

    fun setOnboardingDone(done: Boolean) {
        prefs.edit().putBoolean(KEY_ONBOARDING_DONE, done).apply()
        _isOnboardingDone.value = done
    }

    fun setSignedIn(signedIn: Boolean) {
        prefs.edit().putBoolean(KEY_SIGNED_IN, signedIn).apply()
        _isSignedIn.value = signedIn
    }

    fun savePin(pin: String) {
        prefs.edit()
            .putString(KEY_APP_PIN, pin)
            .putBoolean(KEY_PIN_SET, true)
            .apply()
        _isPinSet.value = true
    }

    fun verifyPin(pin: String): Boolean {
        val storedPin = prefs.getString(KEY_APP_PIN, null) ?: return true
        return storedPin == pin
    }

    fun setBiometricEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_BIOMETRIC_ENABLED, enabled).apply()
        _isBiometricEnabled.value = enabled
    }

    fun clearAuth() {
        prefs.edit()
            .remove(KEY_SIGNED_IN)
            .remove(KEY_PIN_SET)
            .remove(KEY_APP_PIN)
            .apply()
        _isSignedIn.value = false
        _isPinSet.value = false
    }

    companion object {
        private const val KEY_ONBOARDING_DONE = "key_onboarding_done"
        private const val KEY_SIGNED_IN = "key_signed_in"
        private const val KEY_PIN_SET = "key_pin_set"
        private const val KEY_APP_PIN = "key_app_pin"
        private const val KEY_BIOMETRIC_ENABLED = "key_biometric_enabled"
    }
}
