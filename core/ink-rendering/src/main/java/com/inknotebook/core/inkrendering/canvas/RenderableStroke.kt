package com.inknotebook.core.inkrendering.canvas

import androidx.ink.strokes.Stroke
import com.inknotebook.core.data.model.PenPresets
import com.inknotebook.core.data.model.StoredStroke
import com.inknotebook.core.data.serialization.StrokeSerializer
import com.inknotebook.core.inkrendering.brush.BrushPresetProvider

/**
 * In-memory renderable stroke pairing database metadata with an immutable androidx.ink.strokes.Stroke.
 */
data class RenderableStroke(
    val id: String,
    val brushPresetId: String,
    val colorArgb: Long,
    val sizePx: Float,
    val pressureSensitivity: Float,
    val thicknessScale: Float,
    val stroke: Stroke
)

fun StoredStroke.toRenderableStroke(
    serializer: StrokeSerializer,
    brushPresetProvider: BrushPresetProvider
): RenderableStroke {
    val preset = PenPresets.byId(brushPresetId)
    val brush = brushPresetProvider.createBrush(
        preset = preset,
        colorArgb = colorArgb,
        pressureSensitivity = pressureSensitivity,
        thicknessScale = thicknessScale
    )
    val inputBatch = serializer.decode(inputBatchBytes)
    return RenderableStroke(
        id = id,
        brushPresetId = brushPresetId,
        colorArgb = colorArgb,
        sizePx = sizePx,
        pressureSensitivity = pressureSensitivity,
        thicknessScale = thicknessScale,
        stroke = Stroke(brush = brush, inputs = inputBatch)
    )
}
