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
}
