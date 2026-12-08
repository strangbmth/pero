package com.inknotebook.core.inkrendering.brush

import androidx.ink.brush.Brush
import com.inknotebook.core.data.model.PenPreset

/**
 * Isolates brush creation from UI and storage layers.
 * Currently backed by androidx.ink 1.0.0 Stable StockBrushes;
 * custom BrushFamily assets can be plugged in via an alternate implementation if needed.
 */
interface BrushPresetProvider {
    fun createBrush(
        preset: PenPreset,
        colorArgb: Long,
        pressureSensitivity: Float,
        thicknessScale: Float
    ): Brush
}
