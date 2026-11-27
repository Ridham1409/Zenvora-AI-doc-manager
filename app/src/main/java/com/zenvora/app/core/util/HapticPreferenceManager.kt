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
class HapticPreferenceManager internal constructor(
    private val prefs: SharedPreferences?
) {
    @Inject
    constructor(@ApplicationContext context: Context) : this(
        try {
            context.getSharedPreferences("zenvora_haptic_prefs", Context.MODE_PRIVATE)
        } catch (_: Exception) {
            null
        }
    )

    constructor() : this(null)

    private val _isHapticEnabled: MutableStateFlow<Boolean>

    init {
        val enabled = prefs?.getBoolean(KEY_HAPTIC_ENABLED, true) ?: true
        _isHapticEnabled = MutableStateFlow(enabled)
        globalHapticEnabled = enabled
    }

    val isHapticEnabled: StateFlow<Boolean> = _isHapticEnabled.asStateFlow()

    fun setHapticEnabled(enabled: Boolean) {
        globalHapticEnabled = enabled
        prefs?.edit()?.putBoolean(KEY_HAPTIC_ENABLED, enabled)?.apply()
        _isHapticEnabled.value = enabled
    }

    companion object {
        private const val KEY_HAPTIC_ENABLED = "key_haptic_enabled"
        
        // Static process-level cache for instant synchronous access in composables
        @Volatile
        var globalHapticEnabled: Boolean = true
            internal set
    }
}
