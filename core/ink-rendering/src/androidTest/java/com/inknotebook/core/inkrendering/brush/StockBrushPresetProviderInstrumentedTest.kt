package com.inknotebook.core.inkrendering.brush

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.inknotebook.core.data.model.InkColorPalette
import com.inknotebook.core.data.model.PenPresets
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class StockBrushPresetProviderInstrumentedTest {

    @Test
    fun allFourteenPresetsBuildValidBrushes() {
        val provider = StockBrushPresetProvider()
        PenPresets.all.forEach { preset ->
            val brush = provider.createBrush(
                preset = preset,
                colorArgb = InkColorPalette.defaultColorArgb,
                pressureSensitivity = 1.0f,
                thicknessScale = 1.0f
            )
            assertTrue(brush.size >= 1.0f)
        }
    }
}
