package com.zenvora.app.core.designsystem.theme

import android.content.Context
import android.content.SharedPreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

enum class AppThemeMode(val title: String) {
    SYSTEM("System Default"),
    LIGHT("Light"),
    DARK("Dark")
}

@Singleton
class ThemeManager internal constructor(
    private val prefs: SharedPreferences?
) {
    @Inject
    constructor(@ApplicationContext context: Context) : this(
        try {
            context.getSharedPreferences("zenvora_theme_prefs", Context.MODE_PRIVATE)
        } catch (_: Exception) {
            null
        }
    )

    // Secondary constructor for pure unit testing
    constructor() : this(null)

    private val _themeMode: MutableStateFlow<AppThemeMode>

    init {
        val storedName = prefs?.getString(KEY_THEME_MODE, AppThemeMode.SYSTEM.name)
        val initialMode = try {
            AppThemeMode.valueOf(storedName ?: AppThemeMode.SYSTEM.name)
        } catch (_: Exception) {
            AppThemeMode.SYSTEM
        }
        _themeMode = MutableStateFlow(initialMode)
    }

    val themeMode: StateFlow<AppThemeMode> = _themeMode.asStateFlow()

    fun setThemeMode(mode: AppThemeMode) {
        prefs?.edit()?.putString(KEY_THEME_MODE, mode.name)?.apply()
        _themeMode.value = mode
    }

    companion object {
        private const val KEY_THEME_MODE = "key_theme_mode"
    }
}
