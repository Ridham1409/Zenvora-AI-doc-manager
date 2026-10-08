package com.zenvora.app

import com.zenvora.app.data.local.db.ZenvoraDatabase
import com.zenvora.app.data.local.db.entity.CategoryEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CategoryEntityTest {

    @Test
    fun categoryEntity_initialization_retainsValues() {
        val category = CategoryEntity(
            id = "identity",
            name = "Identity",
            iconResName = "ic_badge",
            sortOrder = 1
        )

        assertEquals("identity", category.id)
        assertEquals("Identity", category.name)
        assertEquals("ic_badge", category.iconResName)
        assertEquals(1, category.sortOrder)
    }

    @Test
    fun preseededCategories_containsExpectedNineCategories() {
        val categories = ZenvoraDatabase.PRESEEDED_CATEGORIES

        assertEquals(9, categories.size)
        val categoryIds = categories.map { it.id }.toSet()

        assertTrue(categoryIds.contains("identity"))
        assertTrue(categoryIds.contains("education"))
        assertTrue(categoryIds.contains("finance"))
        assertTrue(categoryIds.contains("business"))
        assertTrue(categoryIds.contains("government"))
        assertTrue(categoryIds.contains("certificate"))
        assertTrue(categoryIds.contains("receipt"))
        assertTrue(categoryIds.contains("medical"))
        assertTrue(categoryIds.contains("other"))
    }
}
