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

    private val _isVaultPinSet = MutableStateFlow(prefs.getBoolean(KEY_VAULT_PIN_SET, false))
    val isVaultPinSet: StateFlow<Boolean> = _isVaultPinSet.asStateFlow()

    private val _isAppLockEnabled = MutableStateFlow(prefs.getBoolean(KEY_APP_LOCK_ENABLED, true))
    val isAppLockEnabled: StateFlow<Boolean> = _isAppLockEnabled.asStateFlow()

    private val _isBiometricEnabled = MutableStateFlow(prefs.getBoolean(KEY_BIOMETRIC_ENABLED, true))
    val isBiometricEnabled: StateFlow<Boolean> = _isBiometricEnabled.asStateFlow()

    private val _customDisplayName = MutableStateFlow(prefs.getString(KEY_CUSTOM_NAME, null))
    val customDisplayName: StateFlow<String?> = _customDisplayName.asStateFlow()

    private val _customPhotoUri = MutableStateFlow(
        prefs.getString(KEY_CUSTOM_PHOTO, null) ?: ProfilePhotoManager.getLocalAvatarUri(context)
    )
    val customPhotoUri: StateFlow<String?> = _customPhotoUri.asStateFlow()

    private val _userPhone = MutableStateFlow(prefs.getString(KEY_USER_PHONE, null))
    val userPhone: StateFlow<String?> = _userPhone.asStateFlow()

    private val _userDob = MutableStateFlow(prefs.getString(KEY_USER_DOB, null))
    val userDob: StateFlow<String?> = _userDob.asStateFlow()

    fun updateProfile(name: String?, photoUri: String?, phone: String?, dob: String?) {
        prefs.edit()
            .putString(KEY_CUSTOM_NAME, name)
            .putString(KEY_CUSTOM_PHOTO, photoUri)
            .putString(KEY_USER_PHONE, phone)
            .putString(KEY_USER_DOB, dob)
            .apply()
        _customDisplayName.value = name
        _customPhotoUri.value = photoUri
        _userPhone.value = phone
        _userDob.value = dob
    }

    fun setOnboardingDone(done: Boolean) {
        prefs.edit().putBoolean(KEY_ONBOARDING_DONE, done).apply()
        _isOnboardingDone.value = done
    }

    fun setSignedIn(signedIn: Boolean) {
        prefs.edit().putBoolean(KEY_SIGNED_IN, signedIn).apply()
        _isSignedIn.value = signedIn
    }

    fun setAppLockEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_APP_LOCK_ENABLED, enabled).apply()
        _isAppLockEnabled.value = enabled
    }

    fun getStoredPinLength(): Int {
        val stored = prefs.getString(KEY_APP_PIN, null)
        return if (!stored.isNullOrEmpty()) stored.length else 6
    }

    fun savePin(pin: String) {
        prefs.edit()
            .putString(KEY_APP_PIN, pin)
            .putBoolean(KEY_PIN_SET, true)
            .putBoolean(KEY_APP_LOCK_ENABLED, true)
            .apply()
        _isPinSet.value = true
        _isAppLockEnabled.value = true
    }

    fun verifyPin(pin: String): Boolean {
        val storedPin = prefs.getString(KEY_APP_PIN, null) ?: return true
        return storedPin == pin
    }

    fun getStoredVaultPinLength(): Int {
        val stored = prefs.getString(KEY_VAULT_PIN, null)
        return if (!stored.isNullOrEmpty()) stored.length else 4
    }

    fun saveVaultPin(pin: String) {
        prefs.edit()
            .putString(KEY_VAULT_PIN, pin)
            .putBoolean(KEY_VAULT_PIN_SET, true)
            .apply()
        _isVaultPinSet.value = true
    }

    fun verifyVaultPin(pin: String): Boolean {
        val storedPin = prefs.getString(KEY_VAULT_PIN, null) ?: return false
        return storedPin == pin
    }

    fun isVaultPinSameAsAppPin(vaultPin: String): Boolean {
        val appPin = prefs.getString(KEY_APP_PIN, null)
        return !appPin.isNullOrEmpty() && appPin == vaultPin
    }

    fun resetVaultPinWithAppPin(appPin: String, newVaultPin: String): Boolean {
        if (verifyPin(appPin)) {
            saveVaultPin(newVaultPin)
            return true
        }
        return false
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
            .remove(KEY_APP_LOCK_ENABLED)
            .apply()
        _isSignedIn.value = false
        _isPinSet.value = false
        _isAppLockEnabled.value = true
    }

    companion object {
        private const val KEY_ONBOARDING_DONE = "key_onboarding_done"
        private const val KEY_SIGNED_IN = "key_signed_in"
        private const val KEY_PIN_SET = "key_pin_set"
        private const val KEY_APP_PIN = "key_app_pin"
        private const val KEY_VAULT_PIN = "key_vault_pin"
        private const val KEY_VAULT_PIN_SET = "key_vault_pin_set"
        private const val KEY_APP_LOCK_ENABLED = "key_app_lock_enabled"
        private const val KEY_BIOMETRIC_ENABLED = "key_biometric_enabled"
        private const val KEY_CUSTOM_NAME = "key_custom_name"
        private const val KEY_CUSTOM_PHOTO = "key_custom_photo"
        private const val KEY_USER_PHONE = "key_user_phone"
        private const val KEY_USER_DOB = "key_user_dob"
    }
}
