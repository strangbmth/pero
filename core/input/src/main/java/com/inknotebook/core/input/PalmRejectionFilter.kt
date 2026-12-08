package com.inknotebook.core.input

import android.view.MotionEvent

sealed interface PalmFilterDecision {
    data class DrawWithStylus(
        val pointerId: Int,
        val isEraserTip: Boolean,
        val cancelActiveFingerStroke: Boolean
    ) : PalmFilterDecision

    data class DrawWithFingerFallback(
        val pointerId: Int
    ) : PalmFilterDecision

    data object NavigateWithFinger : PalmFilterDecision

    data class RejectedPalm(val reason: String) : PalmFilterDecision
}

/**
 * Enforces specification section 2.12 and stylus-priority input constraints:
 * - Stylus is primary input; finger is drawing fallback ONLY when no stylus is detected.
 * - While stylus is active (or in post-lift cooldown), finger touches never draw and only navigate.
 * - Oversized contacts (palms) are rejected in all modes, including finger fallback.
 */
class PalmRejectionFilter(
    density: Float = 2.0f,
    private val stylusCooldownMillis: Long = DEFAULT_STYLUS_COOLDOWN_MILLIS,
    private val timeProvider: () -> Long = { System.currentTimeMillis() }
) {
    private val maxFingerTouchMajorPx: Float = 44f * density
    private val maxFingerTouchAreaPx2: Float = (40f * density) * (36f * density)

    private var stylusInContact: Boolean = false
    private var stylusHovering: Boolean = false
    private var lastStylusActivityMillis: Long = Long.MIN_VALUE
    private var activeFingerDrawingPointerId: Int? = null

    fun currentSessionMode(): InputSessionMode {
        if (stylusInContact || stylusHovering) return InputSessionMode.STYLUS_ACTIVE
        val now = timeProvider()
        val elapsed = now - lastStylusActivityMillis
        return if (lastStylusActivityMillis != Long.MIN_VALUE && elapsed in 0..stylusCooldownMillis) {
            InputSessionMode.STYLUS_COOLDOWN
        } else {
            InputSessionMode.FINGER_FALLBACK
        }
    }

    /**
     * Updates state from a raw Android MotionEvent and returns the routing decision for the primary/action pointer.
     */
    fun processMotionEvent(event: MotionEvent): PalmFilterDecision {
        val action = event.actionMasked
        val index = event.actionIndex.coerceIn(0, (event.pointerCount - 1).coerceAtLeast(0))
        val sample = PointerSample(
            pointerId = event.getPointerId(index),
            toolKind = classifyMotionToolType(event.getToolType(index)),
            x = event.getX(index),
            y = event.getY(index),
            pressure = event.getPressure(index),
            touchMajorPx = event.getTouchMajor(index),
            touchMinorPx = event.getTouchMinor(index),
            eventTimeMillis = event.eventTime
        )
        return processSample(sample, action, event.pointerCount)
    }

    /**
     * Pure-Kotlin entrypoint for deterministic unit testing and Compose pointer processing.
     */
    fun processSample(
        sample: PointerSample,
        actionMasked: Int,
        pointerCount: Int = 1
    ): PalmFilterDecision {
        val now = timeProvider()

        if (sample.toolKind.isStylus()) {
            when (actionMasked) {
                MotionEvent.ACTION_HOVER_ENTER,
                MotionEvent.ACTION_HOVER_MOVE -> {
                    stylusHovering = true
                    lastStylusActivityMillis = now
                }
                MotionEvent.ACTION_HOVER_EXIT -> {
                    stylusHovering = false
                    lastStylusActivityMillis = now
                }
                MotionEvent.ACTION_DOWN,
                MotionEvent.ACTION_POINTER_DOWN,
                MotionEvent.ACTION_MOVE -> {
                    stylusInContact = true
                    lastStylusActivityMillis = now
                }
                MotionEvent.ACTION_UP,
                MotionEvent.ACTION_POINTER_UP,
                MotionEvent.ACTION_CANCEL -> {
                    stylusInContact = false
                    lastStylusActivityMillis = now
                }
            }
            val shouldCancelFinger = activeFingerDrawingPointerId != null
            if (shouldCancelFinger) {
                activeFingerDrawingPointerId = null
            }
            return PalmFilterDecision.DrawWithStylus(
                pointerId = sample.pointerId,
                isEraserTip = sample.toolKind == InputToolKind.STYLUS_ERASER,
                cancelActiveFingerStroke = shouldCancelFinger
            )
        }

        if (sample.toolKind == InputToolKind.PALM) {
            releaseFingerIfNeeded(sample.pointerId, actionMasked)
            return PalmFilterDecision.RejectedPalm("Hardware reported TOOL_TYPE_PALM")
        }

        if (isOversizedContact(sample)) {
            releaseFingerIfNeeded(sample.pointerId, actionMasked)
            return PalmFilterDecision.RejectedPalm(
                "Contact size exceeds finger threshold (${sample.touchMajorPx}x${sample.touchMinorPx})"
            )
        }

        val mode = currentSessionMode()
        if (mode == InputSessionMode.STYLUS_ACTIVE || mode == InputSessionMode.STYLUS_COOLDOWN) {
            releaseFingerIfNeeded(sample.pointerId, actionMasked)
            return PalmFilterDecision.NavigateWithFinger
        }

        // Multi-touch in fallback mode is always navigation (zoom/pan/undo/redo), never drawing.
        if (pointerCount > 1) {
            activeFingerDrawingPointerId = null
            return PalmFilterDecision.NavigateWithFinger
        }

        return when (actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                activeFingerDrawingPointerId = sample.pointerId
                PalmFilterDecision.DrawWithFingerFallback(sample.pointerId)
            }
            MotionEvent.ACTION_MOVE -> {
                if (activeFingerDrawingPointerId == sample.pointerId) {
                    PalmFilterDecision.DrawWithFingerFallback(sample.pointerId)
                } else {
                    PalmFilterDecision.NavigateWithFinger
                }
            }
            MotionEvent.ACTION_UP,
            MotionEvent.ACTION_POINTER_UP,
            MotionEvent.ACTION_CANCEL -> {
                val wasDrawing = activeFingerDrawingPointerId == sample.pointerId
                releaseFingerIfNeeded(sample.pointerId, actionMasked)
                if (wasDrawing) {
                    PalmFilterDecision.DrawWithFingerFallback(sample.pointerId)
                } else {
                    PalmFilterDecision.NavigateWithFinger
                }
            }
            else -> PalmFilterDecision.NavigateWithFinger
        }
    }

    fun resetSession() {
        stylusInContact = false
        stylusHovering = false
        lastStylusActivityMillis = Long.MIN_VALUE
        activeFingerDrawingPointerId = null
    }

    private fun releaseFingerIfNeeded(pointerId: Int, actionMasked: Int) {
        if (activeFingerDrawingPointerId == pointerId &&
            (actionMasked == MotionEvent.ACTION_UP ||
                actionMasked == MotionEvent.ACTION_POINTER_UP ||
                actionMasked == MotionEvent.ACTION_CANCEL)
        ) {
            activeFingerDrawingPointerId = null
        }
    }

    private fun isOversizedContact(sample: PointerSample): Boolean {
        if (sample.touchMajorPx <= 0f) return false
        if (sample.touchMajorPx > maxFingerTouchMajorPx) return true
        val minor = if (sample.touchMinorPx > 0f) sample.touchMinorPx else sample.touchMajorPx
        return (sample.touchMajorPx * minor) > maxFingerTouchAreaPx2
    }

    companion object {
        const val DEFAULT_STYLUS_COOLDOWN_MILLIS = 2_500L
    }
}
