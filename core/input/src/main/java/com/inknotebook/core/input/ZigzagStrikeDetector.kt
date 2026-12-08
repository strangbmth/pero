package com.inknotebook.core.input

import kotlin.math.hypot

data class StrokePoint2D(
    val x: Float,
    val y: Float,
    val timeMillis: Long = 0L
)

data class StrokeBounds(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
) {
    val width: Float get() = right - left
    val height: Float get() = bottom - top
}

data class ZigzagDetectionResult(
    val isStrikeThrough: Boolean,
    val reversalCount: Int,
    val pathLength: Float,
    val bounds: StrokeBounds
)

/**
 * Detects a scribble/zigzag gesture made with the stylus over an existing stroke
 * while keeping normal handwriting and stationary long-presses distinct.
 */
class ZigzagStrikeDetector(
    private val minPathLengthPx: Float = 110f,
    private val minSegmentLengthPx: Float = 12f,
    private val minReversals: Int = 4,
    private val minBacktrackRatio: Float = 2.8f,
    private val minBoxWidthPx: Float = 36f,
    private val maxDotThresholdForTurn: Float = -0.45f // >= ~117 degree sharp direction reversal
) {

    fun analyze(points: List<StrokePoint2D>): ZigzagDetectionResult {
        if (points.size < 4) {
            return ZigzagDetectionResult(
                isStrikeThrough = false,
                reversalCount = 0,
                pathLength = 0f,
                bounds = computeBounds(points)
            )
        }

        val bounds = computeBounds(points)
        var totalLength = 0f
        for (i in 1 until points.size) {
            totalLength += hypot(points[i].x - points[i - 1].x, points[i].y - points[i - 1].y)
        }

        if (totalLength < minPathLengthPx) {
            return ZigzagDetectionResult(
                isStrikeThrough = false,
                reversalCount = 0,
                pathLength = totalLength,
                bounds = bounds
            )
        }

        // Resample by minimum segment distance to eliminate digitizer micro-jitter.
        val simplified = ArrayList<StrokePoint2D>(points.size)
        simplified += points.first()
        for (i in 1 until points.size) {
            val prev = simplified.last()
            val curr = points[i]
            if (hypot(curr.x - prev.x, curr.y - prev.y) >= minSegmentLengthPx) {
                simplified += curr
            }
        }
        if (simplified.last() != points.last()) {
            simplified += points.last()
        }

        var reversals = 0
        var prevDx = 0f
        var prevDy = 0f
        var hasPrevVec = false

        for (i in 1 until simplified.size) {
            val dx = simplified[i].x - simplified[i - 1].x
            val dy = simplified[i].y - simplified[i - 1].y
            val len = hypot(dx, dy)
            if (len < 1e-3f) continue
            val ux = dx / len
            val uy = dy / len

            if (hasPrevVec) {
                val dot = prevDx * ux + prevDy * uy
                if (dot <= maxDotThresholdForTurn) {
                    reversals++
                }
            }
            prevDx = ux
            prevDy = uy
            hasPrevVec = true
        }

        val endpointDist = hypot(
            points.last().x - points.first().x,
            points.last().y - points.first().y
        ).coerceAtLeast(1f)
        val backtrackRatio = totalLength / endpointDist

        val isStrikeThrough = reversals >= minReversals &&
            backtrackRatio >= minBacktrackRatio &&
            bounds.width >= minBoxWidthPx

        return ZigzagDetectionResult(
            isStrikeThrough = isStrikeThrough,
            reversalCount = reversals,
            pathLength = totalLength,
            bounds = bounds
        )
    }

    private fun computeBounds(points: List<StrokePoint2D>): StrokeBounds {
        if (points.isEmpty()) return StrokeBounds(0f, 0f, 0f, 0f)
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
}
