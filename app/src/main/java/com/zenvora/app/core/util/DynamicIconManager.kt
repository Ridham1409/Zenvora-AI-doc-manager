package com.zenvora.app.core.util

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager

/**
 * Ensures the app launcher is locked to the official Default Icon and all legacy aliases are disabled.
 */
object DynamicIconManager {

    private const val PREFS_NAME = "zenvora_icon_prefs"
    private const val KEY_ACTIVE_ICON = "current_active_festival_icon"

    private val LEGACY_ALIASES = listOf(
        "MainActivityDiwali",
        "MainActivityChristmas",
        "MainActivityHoli",
        "MainActivityGaneshChaturthi",
        "MainActivityJanmashtami",
        "MainActivityMahaShivratri",
        "MainActivityMakarSankranti",
        "MainActivityNavratri",
        "MainActivityRakshaBandhan",
        "MainActivityRamNavami",
        "MainActivityRepublicDay"
    )

    /**
     * Resets launcher to standard default MainActivity icon and ensures all legacy aliases are completely disabled.
     */
    fun resetToDefault(context: Context) {
        try {
            val pm = context.packageManager
            val pkg = context.packageName

            // 1. Ensure MainActivity is explicitly enabled as the primary launcher
            val mainComp = ComponentName(pkg, "$pkg.MainActivity")
            pm.setComponentEnabledSetting(
                mainComp,
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP
            )

            // 2. Explicitly disable any previously activated festival alias so phone launcher drops it immediately
            for (alias in LEGACY_ALIASES) {
                try {
                    val aliasComp = ComponentName(pkg, "$pkg.$alias")
                    pm.setComponentEnabledSetting(
                        aliasComp,
                        PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                        PackageManager.DONT_KILL_APP
                    )
                } catch (_: Exception) {}
            }

            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit().putString(KEY_ACTIVE_ICON, "default").apply()
        } catch (_: Exception) {}
    }
}
