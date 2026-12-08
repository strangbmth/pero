package com.inknotebook.core.inkrendering.brush

import androidx.ink.brush.Brush
import androidx.ink.brush.SelfOverlap
import androidx.ink.brush.StockBrushes
import com.inknotebook.core.data.model.BrushStyleKind
import com.inknotebook.core.data.model.PenPreset
import kotlin.math.roundToInt

/**
 * Stable 1.0.0 implementation mapping the 14 stylized Russian pen presets
 * to StockBrushes with calibrated thickness, alpha, and pressure scaling.
 */
class StockBrushPresetProvider : BrushPresetProvider {

    override fun createBrush(
        preset: PenPreset,
        colorArgb: Long,
        pressureSensitivity: Float,
        thicknessScale: Float
    ): Brush {
        val clampedPressure = pressureSensitivity.coerceIn(0.25f, 2.0f)
        val clampedThickness = thicknessScale.coerceIn(0.4f, 2.5f)

        val family = when (preset.brushStyleKind) {
            BrushStyleKind.PRESSURE_PEN -> StockBrushes.pressurePen()
            BrushStyleKind.MARKER -> StockBrushes.marker()
            BrushStyleKind.HIGHLIGHTER -> StockBrushes.highlighter(SelfOverlap.DISCARD)
        }

        // Pressure sensitivity scales dynamic pressure-reactive brushes slightly more than flat markers.
        val pressureMultiplier = 1f + (clampedPressure - 1f) * preset.pressureWeight * 0.35f
        val effectiveSize = (preset.baseSizePx * clampedThickness * pressureMultiplier)
            .coerceIn(1.0f, 64.0f)

        val effectiveArgb = applyAlpha(colorArgb, preset.baseAlpha)

        return Brush.createWithColorIntArgb(
            family = family,
            colorIntArgb = effectiveArgb,
            size = effectiveSize,
            epsilon = DEFAULT_EPSILON
        )
    }

    internal companion object {
        const val DEFAULT_EPSILON = 0.1f

        fun applyAlpha(colorArgb: Long, alphaFactor: Float): Int {
            val baseInt = colorArgb.toInt()
            val originalAlpha = (baseInt ushr 24) and 0xFF
            val scaledAlpha = (originalAlpha * alphaFactor.coerceIn(0f, 1f)).roundToInt().coerceIn(0, 255)
            return (scaledAlpha shl 24) or (baseInt and 0x00FFFFFF)
        }
    }
}
