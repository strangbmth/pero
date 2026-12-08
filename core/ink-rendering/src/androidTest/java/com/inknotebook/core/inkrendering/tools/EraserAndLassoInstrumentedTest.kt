package com.inknotebook.core.inkrendering.tools

import androidx.ink.brush.InputToolType
import androidx.ink.strokes.MutableStrokeInputBatch
import androidx.ink.strokes.Stroke
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.inknotebook.core.data.model.EraserMode
import com.inknotebook.core.data.model.InkColorPalette
import com.inknotebook.core.data.model.PenPresets
import com.inknotebook.core.inkrendering.brush.StockBrushPresetProvider
import com.inknotebook.core.inkrendering.canvas.RenderableStroke
import com.inknotebook.core.input.StrokePoint2D
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class EraserAndLassoInstrumentedTest {

    private fun makeLineStroke(id: String, y: Float): RenderableStroke {
        val preset = PenPresets.defaultPreset
        val brush = StockBrushPresetProvider().createBrush(
            preset = preset,
            colorArgb = InkColorPalette.defaultColorArgb,
            pressureSensitivity = 1f,
            thicknessScale = 1f
        )
        val batch = MutableStrokeInputBatch().apply {
            for (x in 100..500 step 25) {
                add(InputToolType.STYLUS, x.toFloat(), y, (x - 100).toLong(), 0.5f)
            }
        }.toImmutable()
        return RenderableStroke(
            id = id,
            brushPresetId = preset.id,
            colorArgb = InkColorPalette.defaultColorArgb,
            sizePx = preset.baseSizePx,
            pressureSensitivity = 1f,
            thicknessScale = 1f,
            stroke = Stroke(brush = brush, inputs = batch)
        )
    }

    @Test
    fun strokeAndAreaEraserWorkWithPartitionedMesh() {
        val strokes = listOf(makeLineStroke("s1", 200f), makeLineStroke("s2", 400f))

        // BY_STROKE deletes hit stroke completely
        val byStroke = EraserEngine.applyEraserAt(strokes, EraserMode.BY_STROKE, 300f, 200f, 16f)
        assertTrue(byStroke.modified)
        assertEquals(listOf("s2"), byStroke.updatedStrokes.map { it.id })

        // BY_AREA splits s1 around x=300 into two segments
        val byArea = EraserEngine.applyEraserAt(strokes, EraserMode.BY_AREA, 300f, 200f, 40f)
        assertTrue(byArea.modified)
        assertEquals(3, byArea.updatedStrokes.size)
    }

    @Test
    fun lassoSelectsAndTranslatesStroke() {
        val strokes = listOf(makeLineStroke("s1", 200f), makeLineStroke("s2", 600f))
        val contour = listOf(
            StrokePoint2D(50f, 150f),
            StrokePoint2D(550f, 150f),
            StrokePoint2D(550f, 260f),
            StrokePoint2D(50f, 260f)
        )
        val selection = LassoEngine.selectInsideContour(contour, strokes, emptyList())
        assertEquals(setOf("s1"), selection.selectedStrokeIds)

        val moved = LassoEngine.transformStroke(strokes[0], dx = 40f, dy = 50f)
        assertEquals(140f, moved.stroke.inputs[0].x, 0.1f)
        assertEquals(250f, moved.stroke.inputs[0].y, 0.1f)
    }
}
