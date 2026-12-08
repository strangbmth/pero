package com.inknotebook.core.input

import android.view.MotionEvent

/**
 * Normalized hardware input source derived from MotionEvent tool types.
 */
enum class InputToolKind {
    STYLUS,
    STYLUS_ERASER,
    FINGER,
    PALM,
    MOUSE,
    UNKNOWN
}

/**
 * Current palm-rejection session state.
 */
enum class InputSessionMode {
    /** Stylus is currently hovering or in contact with the digitizer. */
    STYLUS_ACTIVE,
    /** Stylus recently lifted; finger drawing remains locked to avoid resting-palm marks. */
    STYLUS_COOLDOWN,
    /** No active stylus detected; finger is allowed as drawing fallback (excluding palms). */
    FINGER_FALLBACK
}

data class PointerSample(
    val pointerId: Int,
    val toolKind: InputToolKind,
    val x: Float,
    val y: Float,
    val pressure: Float,
    val touchMajorPx: Float,
    val touchMinorPx: Float,
    val eventTimeMillis: Long
)

private const val TOOL_TYPE_PALM_COMPAT = 5

fun classifyMotionToolType(toolType: Int): InputToolKind = when (toolType) {
    MotionEvent.TOOL_TYPE_STYLUS -> InputToolKind.STYLUS
    MotionEvent.TOOL_TYPE_ERASER -> InputToolKind.STYLUS_ERASER
    MotionEvent.TOOL_TYPE_FINGER -> InputToolKind.FINGER
    MotionEvent.TOOL_TYPE_MOUSE -> InputToolKind.MOUSE
    TOOL_TYPE_PALM_COMPAT -> InputToolKind.PALM
    else -> InputToolKind.UNKNOWN
}

fun InputToolKind.isStylus(): Boolean =
    this == InputToolKind.STYLUS || this == InputToolKind.STYLUS_ERASER
