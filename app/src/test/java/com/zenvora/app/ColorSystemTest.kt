package com.zenvora.app

import com.zenvora.app.core.designsystem.theme.CategoryAccentBusiness
import com.zenvora.app.core.designsystem.theme.CategoryAccentEducation
import com.zenvora.app.core.designsystem.theme.CategoryAccentFinance
import com.zenvora.app.core.designsystem.theme.CategoryAccentIdentity
import com.zenvora.app.core.designsystem.theme.CategoryAccentLegal
import com.zenvora.app.core.designsystem.theme.CategoryAccentMedical
import com.zenvora.app.core.designsystem.theme.CategoryAccentOther
import com.zenvora.app.core.designsystem.theme.CategoryAccentPersonal
import com.zenvora.app.core.designsystem.theme.CategoryAccentTax
import com.zenvora.app.core.designsystem.theme.getCategoryAccentColor
import org.junit.Assert.assertEquals
import org.junit.Test

class ColorSystemTest {

    @Test
    fun getCategoryAccentColor_returnsExpectedAccents() {
        assertEquals(CategoryAccentIdentity, getCategoryAccentColor("identity"))
        assertEquals(CategoryAccentEducation, getCategoryAccentColor("education"))
        assertEquals(CategoryAccentFinance, getCategoryAccentColor("finance"))
        assertEquals(CategoryAccentBusiness, getCategoryAccentColor("business"))
        assertEquals(CategoryAccentLegal, getCategoryAccentColor("legal"))
        assertEquals(CategoryAccentMedical, getCategoryAccentColor("medical"))
        assertEquals(CategoryAccentTax, getCategoryAccentColor("tax"))
        assertEquals(CategoryAccentPersonal, getCategoryAccentColor("personal"))
        assertEquals(CategoryAccentOther, getCategoryAccentColor("other"))
    }

    @Test
    fun getCategoryAccentColor_caseInsensitive_andFallback() {
        assertEquals(CategoryAccentFinance, getCategoryAccentColor("FINANCE"))
        assertEquals(CategoryAccentIdentity, getCategoryAccentColor("Identity"))
        assertEquals(CategoryAccentOther, getCategoryAccentColor("unknown_cat"))
        assertEquals(CategoryAccentOther, getCategoryAccentColor(null))
    }

    @Test
    fun zenvoraColors_lightModeContract() {
        val light = com.zenvora.app.core.designsystem.theme.ZenvoraLightColors
        org.junit.Assert.assertFalse(light.isDark)
        assertEquals(androidx.compose.ui.graphics.Color.White, light.surface)
        assertEquals(androidx.compose.ui.graphics.Color(0xFFF6F8FC), light.canvas)
        assertEquals(androidx.compose.ui.graphics.Color(0xFF1B2540), light.textPrimary)
        assertEquals(androidx.compose.ui.graphics.Color(0xFF64708A), light.textSecondary)
        assertEquals(androidx.compose.ui.graphics.Color(0xFFE2E8F0), light.border)
    }

    @Test
    fun zenvoraColors_darkModeContract() {
        val dark = com.zenvora.app.core.designsystem.theme.ZenvoraDarkColors
        org.junit.Assert.assertTrue(dark.isDark)
        assertEquals(androidx.compose.ui.graphics.Color(0xFF161D33), dark.surface)
        assertEquals(androidx.compose.ui.graphics.Color(0xFF0E1424), dark.canvas)
        assertEquals(androidx.compose.ui.graphics.Color(0xFFF8FAFC), dark.textPrimary)
        assertEquals(androidx.compose.ui.graphics.Color(0xFF94A3B8), dark.textSecondary)
        assertEquals(androidx.compose.ui.graphics.Color(0x1FFFFFFF), dark.border)
    }

    @Test
    fun materialTheme_colorSchemes_alignWithZenvoraSemanticSurfaces() {
        val lightScheme = com.zenvora.app.core.designsystem.theme.LightColorScheme
        val darkScheme = com.zenvora.app.core.designsystem.theme.DarkColorScheme

        assertEquals(androidx.compose.ui.graphics.Color(0xFFFFFFFF), lightScheme.surface)
        assertEquals(androidx.compose.ui.graphics.Color(0xFFF6F8FC), lightScheme.background)

        assertEquals(androidx.compose.ui.graphics.Color(0xFF161D33), darkScheme.surface)
        assertEquals(androidx.compose.ui.graphics.Color(0xFF0E1424), darkScheme.background)
    }
}
