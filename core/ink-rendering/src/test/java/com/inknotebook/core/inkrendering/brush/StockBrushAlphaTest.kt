package com.inknotebook.core.inkrendering.brush

import org.junit.Assert.assertEquals
import org.junit.Test

class StockBrushAlphaTest {

    @Test
    fun `applyAlpha scales ARGB alpha channel without altering RGB`() {
        val color = 0xFFFFDF4DL
        val result = StockBrushPresetProvider.applyAlpha(color, 0.40f)
        assertEquals(0x66, (result ushr 24) and 0xFF)
        assertEquals(0xFFDF4D, result and 0x00FFFFFF)
    }
}
