package com.inknotebook.core.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PenPresetsTest {

    @Test
    fun `exactly seven categories with two presets each`() {
        assertEquals(7, PenToolCategory.entries.size)
        assertEquals(14, PenPresets.all.size)
        PenToolCategory.entries.forEach { category ->
            val presets = PenPresets.byCategory(category)
            assertEquals("Category $category must have 2 presets", 2, presets.size)
        }
    }

    @Test
    fun `presets use stylized Russian names without real brands`() {
        val forbiddenBrands = listOf(
            "bic", "parker", "pilot", "stabilo", "faber", "lamy", "montblanc",
            "moleskine", "leuchtturm", "wacom", "staedtler", "sharpie", "posca",
            "uni", "zebra", "pentel", "sakura", "apple", "samsung"
        )
        PenPresets.all.forEach { preset ->
            val lower = preset.displayNameRu.lowercase()
            assertTrue("Russian name must not be blank", preset.displayNameRu.isNotBlank())
            forbiddenBrands.forEach { brand ->
                assertFalse(
                    "Preset '${preset.displayNameRu}' must not contain brand '$brand'",
                    lower.contains(brand)
                )
            }
        }
    }
}
