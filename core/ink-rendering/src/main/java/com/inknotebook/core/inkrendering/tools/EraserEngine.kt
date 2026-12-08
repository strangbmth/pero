package com.inknotebook.core.inkrendering.tools

import androidx.ink.geometry.AffineTransform
import androidx.ink.geometry.ImmutableBox
import androidx.ink.geometry.ImmutableVec
import androidx.ink.geometry.Intersection
import androidx.ink.strokes.MutableStrokeInputBatch
import androidx.ink.strokes.Stroke
import androidx.ink.strokes.StrokeInput
import com.inknotebook.core.data.model.EraserMode
import com.inknotebook.core.inkrendering.canvas.RenderableStroke
import java.util.UUID
import kotlin.math.hypot

data class AreaEraseOutcome(
    val updatedStrokes: List<RenderableStroke>,
    val modified: Boolean
)

/**
 * Geometry-backed eraser supporting:
 * - BY_STROKE: touching a stroke removes it completely.
 * - BY_AREA: dragging erases points within radiusPx, splitting strokes cleanly around the erased gap.
 * - Strike-through box queries for ZigzagStrikeDetector.
 */
object EraserEngine {

    fun findStrokesHitByPoint(
        strokes: List<RenderableStroke>,
        pageX: Float,
        pageY: Float,
        radiusPx: Float
    ): Set<String> {
        val box = ImmutableBox.fromCenterAndDimensions(
            ImmutableVec(pageX, pageY),
            radiusPx * 2f,
            radiusPx * 2f
        )
        return findStrokesIntersectingBox(strokes, box)
    }

    fun findStrokesIntersectingBox(
        strokes: List<RenderableStroke>,
        left: Float,
        top: Float,
        right: Float,
        bottom: Float
    ): Set<String> {
        val safeLeft = minOf(left, right)
        val safeRight = maxOf(left, right)
        val safeTop = minOf(top, bottom)
        val safeBottom = maxOf(top, bottom)
        val box = ImmutableBox.fromTwoPoints(
            ImmutableVec(safeLeft, safeTop),
            ImmutableVec(safeRight, safeBottom)
        )
        return findStrokesIntersectingBox(strokes, box)
    }

    private fun findStrokesIntersectingBox(
        strokes: List<RenderableStroke>,
        queryBox: ImmutableBox
    ): Set<String> {
        if (strokes.isEmpty()) return emptySet()
        val hits = HashSet<String>()
        for (item in strokes) {
            val bbox = item.stroke.shape.computeBoundingBox() ?: continue
            // Broad-phase AABB rejection for dense pages
            if (bbox.xMax < queryBox.xMin ||
                bbox.xMin > queryBox.xMax ||
                bbox.yMax < queryBox.yMin ||
                bbox.yMin > queryBox.yMax
            ) {
                continue
            }
            with(Intersection) {
                if (queryBox.intersects(item.stroke.shape, AffineTransform.IDENTITY)) {
                    hits += item.id
                }
            }
        }
        return hits
    }

    fun applyEraserAt(
        strokes: List<RenderableStroke>,
        mode: EraserMode,
        pageX: Float,
        pageY: Float,
        radiusPx: Float
    ): AreaEraseOutcome {
        val hitIds = findStrokesHitByPoint(strokes, pageX, pageY, radiusPx)
        if (hitIds.isEmpty()) {
            return AreaEraseOutcome(updatedStrokes = strokes, modified = false)
        }

        if (mode == EraserMode.BY_STROKE) {
            return AreaEraseOutcome(
                updatedStrokes = strokes.filterNot { it.id in hitIds },
                modified = true
            )
        }

        val result = ArrayList<RenderableStroke>(strokes.size)
        var modified = false
        for (item in strokes) {
            if (item.id !in hitIds) {
                result += item
                continue
            }
            val splitParts = splitStrokeOutsideRadius(item, pageX, pageY, radiusPx)
            if (splitParts.size != 1 || splitParts.firstOrNull()?.stroke !== item.stroke) {
                modified = true
            }
            result.addAll(splitParts)
        }
        return AreaEraseOutcome(updatedStrokes = result, modified = modified)
    }

    private fun splitStrokeOutsideRadius(
        item: RenderableStroke,
        centerX: Float,
        centerY: Float,
        radiusPx: Float
    ): List<RenderableStroke> {
        val inputs = item.stroke.inputs
        if (inputs.isEmpty()) return emptyList()

        val reusable = StrokeInput()
        val segments = ArrayList<MutableList<StrokeInput>>()
        var current = ArrayList<StrokeInput>()
        var erasedAnyPoint = false

        for (i in 0 until inputs.size) {
            inputs.populate(i, reusable)
            val dist = hypot(reusable.x - centerX, reusable.y - centerY)
            if (dist <= radiusPx) {
                erasedAnyPoint = true
                if (current.size >= 2) {
                    segments += current
                }
                current = ArrayList()
            } else {
                current += StrokeInput.create(
                    x = reusable.x,
                    y = reusable.y,
                    elapsedTimeMillis = reusable.elapsedTimeMillis,
                    toolType = reusable.toolType,
                    strokeUnitLengthCm = reusable.strokeUnitLengthCm,
                    pressure = reusable.pressure,
                    tiltRadians = reusable.tiltRadians,
                    orientationRadians = reusable.orientationRadians
                )
            }
        }
        if (current.size >= 2) {
            segments += current
        }

        // If mesh grazed within brush width without hitting sample centers, remove stroke if inside radius + half brush size
        if (!erasedAnyPoint) {
            return emptyList()
        }

        return segments.mapIndexed { idx, pts ->
            val batch = MutableStrokeInputBatch().apply {
                for (p in pts) add(p)
            }.toImmutable()
            item.copy(
                id = if (idx == 0) item.id else UUID.randomUUID().toString(),
                stroke = Stroke(brush = item.stroke.brush, inputs = batch)
            )
        }
    }
}
