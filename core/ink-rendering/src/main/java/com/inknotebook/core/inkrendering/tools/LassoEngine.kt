package com.inknotebook.core.inkrendering.tools

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import androidx.ink.strokes.ImmutableStrokeInputBatch
import androidx.ink.strokes.MutableStrokeInputBatch
import androidx.ink.strokes.Stroke
import androidx.ink.strokes.StrokeInput
import androidx.ink.strokes.StrokeInputBatch
import com.inknotebook.core.data.model.PageEmbed
import com.inknotebook.core.data.model.StoredStroke
import com.inknotebook.core.inkrendering.canvas.RenderableStroke
import com.inknotebook.core.input.StrokeBounds
import com.inknotebook.core.input.StrokePoint2D
import kotlin.math.cos
import kotlin.math.sin

data class LassoSelectionState(
    val selectedStrokeIds: Set<String> = emptySet(),
    val selectedEmbedIds: Set<String> = emptySet(),
    val bounds: StrokeBounds? = null
) {
    val isEmpty: Boolean get() = selectedStrokeIds.isEmpty() && selectedEmbedIds.isEmpty()

    fun containsPoint(x: Float, y: Float, paddingPx: Float = 24f): Boolean {
        val b = bounds ?: return false
        return x >= b.left - paddingPx &&
            x <= b.right + paddingPx &&
            y >= b.top - paddingPx &&
            y <= b.bottom + paddingPx
    }
}

data class LassoClipboard(
    val strokes: List<StoredStroke>,
    val embeds: List<PageEmbed>
) {
    val isEmpty: Boolean get() = strokes.isEmpty() && embeds.isEmpty()
}

/**
 * Pure-Kotlin polygon hit-testing helpers (testable on JVM without native Ink libs).
 */
object PolygonMath {

    fun computeBounds(points: List<StrokePoint2D>): StrokeBounds? {
        if (points.isEmpty()) return null
        var minX = Float.POSITIVE_INFINITY
        var minY = Float.POSITIVE_INFINITY
        var maxX = Float.NEGATIVE_INFINITY
        var maxY = Float.NEGATIVE_INFINITY
        for (p in points) {
            if (p.x < minX) minX = p.x
            if (p.y < minY) minY = p.y
            if (p.x > maxX) maxX = p.x
            if (p.y > maxY) maxY = p.y
        }
        return StrokeBounds(minX, minY, maxX, maxY)
    }

    fun isPointInPolygon(x: Float, y: Float, polygon: List<StrokePoint2D>): Boolean {
        if (polygon.size < 3) return false
        var inside = false
        var j = polygon.lastIndex
        for (i in polygon.indices) {
            val xi = polygon[i].x
            val yi = polygon[i].y
            val xj = polygon[j].x
            val yj = polygon[j].y

            val intersects = ((yi > y) != (yj > y)) &&
                (x < (xj - xi) * (y - yi) / ((yj - yi).takeIf { it != 0f } ?: 1e-6f) + xi)
            if (intersects) inside = !inside
            j = i
        }
        return inside
    }
}

object LassoEngine {

    fun selectInsideContour(
        contour: List<StrokePoint2D>,
        strokes: List<RenderableStroke>,
        embeds: List<PageEmbed>
    ): LassoSelectionState {
        if (contour.size < 3) return LassoSelectionState()
        val polyBounds = PolygonMath.computeBounds(contour) ?: return LassoSelectionState()

        val selectedStrokeIds = HashSet<String>()
        val selectedEmbedIds = HashSet<String>()
        var minX = Float.POSITIVE_INFINITY
        var minY = Float.POSITIVE_INFINITY
        var maxX = Float.NEGATIVE_INFINITY
        var maxY = Float.NEGATIVE_INFINITY

        val reusable = StrokeInput()
        for (item in strokes) {
            val bbox = item.stroke.shape.computeBoundingBox() ?: continue
            if (bbox.xMax < polyBounds.left ||
                bbox.xMin > polyBounds.right ||
                bbox.yMax < polyBounds.top ||
                bbox.yMin > polyBounds.bottom
            ) {
                continue
            }
            val inputs = item.stroke.inputs
            var hitCount = 0
            val sampleStep = (inputs.size / 12).coerceAtLeast(1)
            var checked = 0
            var i = 0
            while (i < inputs.size) {
                inputs.populate(i, reusable)
                checked++
                if (PolygonMath.isPointInPolygon(reusable.x, reusable.y, contour)) {
                    hitCount++
                }
                i += sampleStep
            }
            // Select stroke if majority or center of its sampled points fall inside the lasso loop
            val centerInside = PolygonMath.isPointInPolygon(
                (bbox.xMin + bbox.xMax) * 0.5f,
                (bbox.yMin + bbox.yMax) * 0.5f,
                contour
            )
            if (centerInside || (checked > 0 && hitCount * 2 >= checked)) {
                selectedStrokeIds += item.id
                minX = minOf(minX, bbox.xMin)
                minY = minOf(minY, bbox.yMin)
                maxX = maxOf(maxX, bbox.xMax)
                maxY = maxOf(maxY, bbox.yMax)
            }
        }

        for (embed in embeds) {
            val cx = embed.x + embed.width * 0.5f
            val cy = embed.y + embed.height * 0.5f
            if (PolygonMath.isPointInPolygon(cx, cy, contour)) {
                selectedEmbedIds += embed.id
                minX = minOf(minX, embed.x)
                minY = minOf(minY, embed.y)
                maxX = maxOf(maxX, embed.x + embed.width)
                maxY = maxOf(maxY, embed.y + embed.height)
            }
        }

        if (selectedStrokeIds.isEmpty() && selectedEmbedIds.isEmpty()) {
            return LassoSelectionState()
        }

        return LassoSelectionState(
            selectedStrokeIds = selectedStrokeIds,
            selectedEmbedIds = selectedEmbedIds,
            bounds = StrokeBounds(minX, minY, maxX, maxY)
        )
    }

    fun recomputeSelectionBounds(
        selection: LassoSelectionState,
        strokes: List<RenderableStroke>,
        embeds: List<PageEmbed>
    ): LassoSelectionState {
        if (selection.isEmpty) return LassoSelectionState()
        var minX = Float.POSITIVE_INFINITY
        var minY = Float.POSITIVE_INFINITY
        var maxX = Float.NEGATIVE_INFINITY
        var maxY = Float.NEGATIVE_INFINITY
        var found = false

        for (s in strokes) {
            if (s.id in selection.selectedStrokeIds) {
                val b = s.stroke.shape.computeBoundingBox() ?: continue
                minX = minOf(minX, b.xMin)
                minY = minOf(minY, b.yMin)
                maxX = maxOf(maxX, b.xMax)
                maxY = maxOf(maxY, b.yMax)
                found = true
            }
        }
        for (e in embeds) {
            if (e.id in selection.selectedEmbedIds) {
                minX = minOf(minX, e.x)
                minY = minOf(minY, e.y)
                maxX = maxOf(maxX, e.x + e.width)
                maxY = maxOf(maxY, e.y + e.height)
                found = true
            }
        }
        return if (found) selection.copy(bounds = StrokeBounds(minX, minY, maxX, maxY)) else LassoSelectionState()
    }

    fun transformStroke(
        item: RenderableStroke,
        dx: Float,
        dy: Float,
        pivotX: Float = 0f,
        pivotY: Float = 0f,
        scale: Float = 1f,
        rotationDegrees: Float = 0f
    ): RenderableStroke {
        val transformedBatch = transformStrokeInputs(
            batch = item.stroke.inputs,
            dx = dx,
            dy = dy,
            pivotX = pivotX,
            pivotY = pivotY,
            scale = scale,
            rotationDegrees = rotationDegrees
        )
        return item.copy(stroke = Stroke(brush = item.stroke.brush, inputs = transformedBatch))
    }

    fun transformStrokeInputs(
        batch: StrokeInputBatch,
        dx: Float,
        dy: Float,
        pivotX: Float = 0f,
        pivotY: Float = 0f,
        scale: Float = 1f,
        rotationDegrees: Float = 0f
    ): ImmutableStrokeInputBatch {
        val radians = Math.toRadians(rotationDegrees.toDouble())
        val cosA = cos(radians).toFloat()
        val sinA = sin(radians).toFloat()

        val out = MutableStrokeInputBatch()
        val reusable = StrokeInput()
        for (i in 0 until batch.size) {
            batch.populate(i, reusable)
            val rx = (reusable.x - pivotX) * scale
            val ry = (reusable.y - pivotY) * scale
            val nx = pivotX + (rx * cosA - ry * sinA) + dx
            val ny = pivotY + (rx * sinA + ry * cosA) + dy
            out.add(
                type = reusable.toolType,
                x = nx,
                y = ny,
                elapsedTimeMillis = reusable.elapsedTimeMillis,
                strokeUnitLengthCm = reusable.strokeUnitLengthCm,
                pressure = reusable.pressure,
                tiltRadians = reusable.tiltRadians,
                orientationRadians = reusable.orientationRadians
            )
        }
        return out.toImmutable()
    }

    fun drawLassoOverlay(
        canvas: Canvas,
        activeContour: List<StrokePoint2D>,
        selection: LassoSelectionState
    ) {
        if (activeContour.size >= 2) {
            val contourPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 3f
                color = Color.argb(210, 44, 108, 194)
                pathEffect = DashPathEffect(floatArrayOf(14f, 10f), 0f)
            }
            val path = Path().apply {
                moveTo(activeContour.first().x, activeContour.first().y)
                for (i in 1 until activeContour.size) {
                    lineTo(activeContour[i].x, activeContour[i].y)
                }
            }
            canvas.drawPath(path, contourPaint)
        }

        val b = selection.bounds ?: return
        val rect = RectF(b.left - 12f, b.top - 12f, b.right + 12f, b.bottom + 12f)
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = Color.argb(26, 44, 108, 194)
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
            color = Color.argb(220, 44, 108, 194)
            pathEffect = DashPathEffect(floatArrayOf(10f, 8f), 0f)
        }
        val handlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = Color.rgb(44, 108, 194)
        }
        canvas.drawRect(rect, fillPaint)
        canvas.drawRect(rect, borderPaint)
        val r = 7f
        canvas.drawCircle(rect.left, rect.top, r, handlePaint)
        canvas.drawCircle(rect.right, rect.top, r, handlePaint)
        canvas.drawCircle(rect.left, rect.bottom, r, handlePaint)
        canvas.drawCircle(rect.right, rect.bottom, r, handlePaint)
    }
}
