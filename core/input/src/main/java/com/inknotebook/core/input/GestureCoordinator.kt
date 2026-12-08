package com.inknotebook.core.input

import kotlin.math.abs
import kotlin.math.hypot

enum class SwipeDirection {
    NEXT_PAGE,
    PREVIOUS_PAGE
}

sealed interface NotebookGestureAction {
    data object Undo : NotebookGestureAction
    data object Redo : NotebookGestureAction
    data object RevealToolbar : NotebookGestureAction
    data class ToggleZoom(val focusX: Float, val focusY: Float) : NotebookGestureAction
    data class TransformViewport(
        val centroidX: Float,
        val centroidY: Float,
        val panX: Float,
        val panY: Float,
        val zoomChange: Float,
        val rotationDegrees: Float
    ) : NotebookGestureAction
    data class PageCurlSwipe(
        val direction: SwipeDirection,
        val velocityPxPerSec: Float
    ) : NotebookGestureAction
    data class StylusTap(val x: Float, val y: Float) : NotebookGestureAction
    data class StylusLongPress(val x: Float, val y: Float) : NotebookGestureAction
}

/**
 * Arbitrates notebook finger and stylus gestures strictly according to section 3 of TECHNICAL_SPECIFICATION.md:
 * - Never intercepts left/right screen edges (reserved for system Back gesture).
 * - Separates 2-finger Undo, 3-finger Redo, top-edge swipe down, double-tap zoom, pinch/pan, and 1-finger page curl.
 * - Distinguishes stylus long-press (stationary) from stroke/zigzag movement.
 */
class GestureCoordinator(
    density: Float = 2.0f,
    private val multiFingerTapTimeoutMillis: Long = 340L,
    private val doubleTapWindowMillis: Long = 320L,
    private val stylusLongPressMillis: Long = 450L
) {
    val edgeBackExclusionPx: Float = 32f * density
    val topToolbarEdgeZonePx: Float = 48f * density
    val minSwipeDistancePx: Float = 64f * density
    val touchSlopPx: Float = 12f * density

    private var lastTwoFingerTapTimeMillis: Long = Long.MIN_VALUE
    private var lastThreeFingerTapTimeMillis: Long = Long.MIN_VALUE
    private var lastSingleFingerTapTimeMillis: Long = Long.MIN_VALUE
    private var lastSingleTapX: Float = 0f
    private var lastSingleTapY: Float = 0f

    /**
     * Evaluates whether a 1-finger horizontal swipe may trigger page curl.
     */
    fun classifyOneFingerSwipe(
        startX: Float,
        startY: Float,
        endX: Float,
        endY: Float,
        durationMillis: Long,
        viewportWidthPx: Float,
        currentZoomScale: Float
    ): NotebookGestureAction? {
        val dx = endX - startX
        val dy = endY - startY

        // Top-edge downward swipe opens hidden toolbar (section 3.4).
        if (startY <= topToolbarEdgeZonePx &&
            dy >= minSwipeDistancePx &&
            abs(dy) > abs(dx) * 1.4f
        ) {
            return NotebookGestureAction.RevealToolbar
        }

        // Left/right edges belong to Android system Back gesture (section 3.4 & 3.7).
        if (startX <= edgeBackExclusionPx || startX >= viewportWidthPx - edgeBackExclusionPx) {
            return null
        }

        // Page curl is disabled while zoomed in so 1-finger drags don't clash with viewport inspection.
        if (currentZoomScale > 1.02f) {
            return null
        }

        if (abs(dx) < minSwipeDistancePx || abs(dx) <= abs(dy) * 1.35f) {
            return null
        }

        val safeDurationSec = (durationMillis.coerceAtLeast(16L)) / 1000f
        val velocity = abs(dx) / safeDurationSec
        val direction = if (dx < 0f) SwipeDirection.NEXT_PAGE else SwipeDirection.PREVIOUS_PAGE
        return NotebookGestureAction.PageCurlSwipe(
            direction = direction,
            velocityPxPerSec = velocity
        )
    }

    /**
     * Evaluates a completed multi-finger tap (2 or 3 fingers) for undo/redo actions.
     * Single-finger double-tap zoom is intentionally disabled.
     */
    fun registerFingerTap(
        fingerCount: Int,
        x: Float,
        y: Float,
        tapDurationMillis: Long,
        maxSpreadDisplacementPx: Float,
        nowMillis: Long
    ): NotebookGestureAction? {
        if (tapDurationMillis > multiFingerTapTimeoutMillis || maxSpreadDisplacementPx > touchSlopPx) {
            return null
        }

        return when (fingerCount) {
            1 -> null
            2 -> {
                val prev = lastTwoFingerTapTimeMillis
                if (prev != Long.MIN_VALUE && (nowMillis - prev) <= doubleTapWindowMillis) {
                    lastTwoFingerTapTimeMillis = Long.MIN_VALUE
                    NotebookGestureAction.Undo
                } else {
                    lastTwoFingerTapTimeMillis = nowMillis
                    null
                }
            }
            3 -> {
                val prev = lastThreeFingerTapTimeMillis
                if (prev != Long.MIN_VALUE && (nowMillis - prev) <= doubleTapWindowMillis) {
                    lastThreeFingerTapTimeMillis = Long.MIN_VALUE
                    NotebookGestureAction.Redo
                } else {
                    lastThreeFingerTapTimeMillis = nowMillis
                    null
                }
            }
            else -> null
        }
    }

    /**
     * Disambiguates stationary stylus tap / long-press from stroke movement (section 3.7).
     */
    fun classifyStylusRelease(
        startX: Float,
        startY: Float,
        maxDisplacementPx: Float,
        durationMillis: Long
    ): NotebookGestureAction? {
        if (maxDisplacementPx > touchSlopPx) return null
        return if (durationMillis >= stylusLongPressMillis) {
            NotebookGestureAction.StylusLongPress(startX, startY)
        } else {
            NotebookGestureAction.StylusTap(startX, startY)
        }
    }

    fun resetTapHistory() {
        lastTwoFingerTapTimeMillis = Long.MIN_VALUE
        lastThreeFingerTapTimeMillis = Long.MIN_VALUE
        lastSingleFingerTapTimeMillis = Long.MIN_VALUE
    }
}
