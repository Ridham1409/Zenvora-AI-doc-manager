package com.zenvora.app

import com.zenvora.app.core.designsystem.theme.AppThemeMode
import com.zenvora.app.core.designsystem.theme.ThemeManager
import org.junit.Assert.assertEquals
import org.junit.Test

class ThemeManagerTest {

    @Test
    fun themeManager_defaultMode_isSystem() {
        val manager = ThemeManager()
        assertEquals(AppThemeMode.SYSTEM, manager.themeMode.value)
    }

    @Test
    fun themeManager_setThemeMode_updatesState() {
        val manager = ThemeManager()

        manager.setThemeMode(AppThemeMode.DARK)
        assertEquals(AppThemeMode.DARK, manager.themeMode.value)

        manager.setThemeMode(AppThemeMode.LIGHT)
        assertEquals(AppThemeMode.LIGHT, manager.themeMode.value)

        manager.setThemeMode(AppThemeMode.SYSTEM)
        assertEquals(AppThemeMode.SYSTEM, manager.themeMode.value)
    }
}
