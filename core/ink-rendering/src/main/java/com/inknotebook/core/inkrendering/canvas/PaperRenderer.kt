package com.inknotebook.core.inkrendering.canvas

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import com.inknotebook.core.data.model.PaperStyle
import com.inknotebook.core.data.model.RulingTemplate
import kotlin.random.Random

/**
 * Shared deterministic Canvas renderer for paper backgrounds and translucent ruling overlays.
 * Used by both interactive page rendering and core:pdf-export so PDF output matches screen 1:1.
 */
object PaperRenderer {

    fun drawPaperBackground(
        canvas: Canvas,
        width: Float,
        height: Float,
        paperStyle: PaperStyle
    ) {
        val basePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = paperStyle.baseColorArgb.toInt()
        }
        canvas.drawRect(0f, 0f, width, height, basePaint)

        if (paperStyle.grainAlpha > 0f) {
            drawDeterministicPaperGrain(
                canvas = canvas,
                width = width,
                height = height,
                paperStyle = paperStyle
            )
        }
    }

    /**
     * Renders translucent ruling ON TOP of strokes and embeds per specification section 2.2.
     */
    fun drawRulingOverlay(
        canvas: Canvas,
        width: Float,
        height: Float,
        rulingTemplate: RulingTemplate
    ) {
        if (rulingTemplate == RulingTemplate.BLANK) return

        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.6f
            // Translucent ink-tinted grey so ruling gently shows through strokes
            color = Color.argb(74, 70, 82, 98)
        }
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.0f
            color = Color.argb(82, 168, 72, 72)
        }

        when (rulingTemplate) {
            RulingTemplate.LINED -> drawLined(canvas, width, height, linePaint, accentPaint)
            RulingTemplate.GRID -> drawGrid(canvas, width, height, linePaint)
            RulingTemplate.DOTS -> drawDots(canvas, width, height)
            RulingTemplate.PLANNER -> drawPlanner(canvas, width, height, linePaint, accentPaint)
            RulingTemplate.BLANK -> Unit
        }
    }

    private fun drawDeterministicPaperGrain(
        canvas: Canvas,
        width: Float,
        height: Float,
        paperStyle: PaperStyle
    ) {
        val alphaInt = (paperStyle.grainAlpha * 255).toInt().coerceIn(0, 64)
        val darkSpeckPaint = Paint().apply {
            color = Color.argb(alphaInt, 85, 65, 42)
            strokeWidth = 1.5f
        }
        val lightSpeckPaint = Paint().apply {
            color = Color.argb((alphaInt * 0.7f).toInt(), 255, 250, 240)
            strokeWidth = 1.2f
        }
        val rng = Random(paperStyle.ordinal * 9973 + 17)
        val count = when (paperStyle) {
            PaperStyle.KRAFT -> 950
            PaperStyle.OFFSET -> 500
            PaperStyle.COATED -> 180
            PaperStyle.SMOOTH_WHITE -> 0
        }
        repeat(count) { i ->
            val x = rng.nextFloat() * width
            val y = rng.nextFloat() * height
            if (paperStyle == PaperStyle.KRAFT && i % 4 == 0) {
                val dx = (rng.nextFloat() - 0.5f) * 14f
                val dy = (rng.nextFloat() - 0.5f) * 10f
                canvas.drawLine(x, y, x + dx, y + dy, if (i % 8 == 0) lightSpeckPaint else darkSpeckPaint)
            } else {
                canvas.drawPoint(x, y, if (i % 2 == 0) darkSpeckPaint else lightSpeckPaint)
            }
        }
    }

    private fun drawLined(
        canvas: Canvas,
        width: Float,
        height: Float,
        linePaint: Paint,
        marginPaint: Paint
    ) {
        val topMargin = 140f
        val lineStep = 64f
        var y = topMargin
        while (y < height - 48f) {
            canvas.drawLine(0f, y, width, y, linePaint)
            y += lineStep
        }
        val leftMarginX = 144f
        canvas.drawLine(leftMarginX, 0f, leftMarginX, height, marginPaint)
    }

    private fun drawGrid(canvas: Canvas, width: Float, height: Float, linePaint: Paint) {
        val step = 48f
        var x = step
        while (x < width) {
            canvas.drawLine(x, 0f, x, height, linePaint)
            x += step
        }
        var y = step
        while (y < height) {
            canvas.drawLine(0f, y, width, y, linePaint)
            y += step
        }
    }

    private fun drawDots(canvas: Canvas, width: Float, height: Float) {
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = Color.argb(92, 68, 78, 92)
        }
        val step = 48f
        val radius = 2.1f
        var y = step
        while (y < height) {
            var x = step
            while (x < width) {
                canvas.drawCircle(x, y, radius, dotPaint)
                x += step
            }
            y += step
        }
    }

    private fun drawPlanner(
        canvas: Canvas,
        width: Float,
        height: Float,
        linePaint: Paint,
        accentPaint: Paint
    ) {
        val headerY = 170f
        val splitX = width * 0.54f
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(110, 62, 72, 88)
            textSize = 24f
        }

        // Header divider + date box
        canvas.drawLine(64f, headerY, width - 64f, headerY, accentPaint)
        canvas.drawText("ДАТА / ПЛАН ДНЯ", 72f, headerY - 26f, labelPaint)
        canvas.drawText("ЗАДАЧИ И ЗАМЕТКИ", splitX + 24f, headerY - 26f, labelPaint)

        // Vertical column separator
        canvas.drawLine(splitX, headerY, splitX, height - 64f, linePaint)

        // Left hourly schedule (08:00 - 20:00)
        val rowCount = 13
        val usableHeight = (height - 84f) - headerY
        val rowHeight = usableHeight / rowCount
        for (i in 0 until rowCount) {
            val y = headerY + (i + 1) * rowHeight
            canvas.drawLine(64f, y, splitX - 16f, y, linePaint)
            val hour = 8 + i
            canvas.drawText(
                "%02d:00".format(hour),
                72f,
                y - rowHeight * 0.35f,
                labelPaint
            )
        }

        // Right checklist + free notes lines
        val boxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = Color.argb(90, 70, 82, 98)
        }
        var ry = headerY + 64f
        var taskIdx = 0
        while (ry < height - 84f) {
            if (taskIdx < 8) {
                canvas.drawRect(splitX + 24f, ry - 22f, splitX + 48f, ry + 2f, boxPaint)
                canvas.drawLine(splitX + 64f, ry, width - 64f, ry, linePaint)
            } else {
                canvas.drawLine(splitX + 24f, ry, width - 64f, ry, linePaint)
            }
            ry += 64f
            taskIdx++
        }
    }
}
