package com.inknotebook.core.inkrendering.canvas

import android.graphics.Matrix
import com.inknotebook.core.data.model.Page
import kotlin.math.abs

/**
 * Manages page-to-screen zoom (25%–400%) and pan transformations.
 */
class PageViewportState(
    val pageWidthPx: Float = Page.DEFAULT_WIDTH_PX.toFloat(),
    val pageHeightPx: Float = Page.DEFAULT_HEIGHT_PX.toFloat()
) {
    var viewportWidthPx: Float = pageWidthPx
        private set
    var viewportHeightPx: Float = pageHeightPx
        private set

    var zoomScale: Float = 1.0f
        private set
    var panOffsetX: Float = 0f
        private set
    var panOffsetY: Float = 0f
        private set

    fun updateViewportSize(widthPx: Float, heightPx: Float) {
        if (widthPx <= 0f || heightPx <= 0f) return
        val wasUninitialized = viewportWidthPx == pageWidthPx && viewportHeightPx == pageHeightPx &&
            panOffsetX == 0f && panOffsetY == 0f
        viewportWidthPx = widthPx
        viewportHeightPx = heightPx
        if (wasUninitialized) {
            fitToWidth()
        } else {
            clampPan()
        }
    }

    fun fitToWidthScale(): Float {
        if (viewportWidthPx <= 0f || pageWidthPx <= 0f) return 1.0f
        return (viewportWidthPx / pageWidthPx).coerceIn(MIN_ZOOM, MAX_ZOOM)
    }

    fun fitToWidth() {
        zoomScale = fitToWidthScale()
        val scaledW = pageWidthPx * zoomScale
        val scaledH = pageHeightPx * zoomScale
        panOffsetX = (viewportWidthPx - scaledW) * 0.5f
        panOffsetY = if (scaledH < viewportHeightPx) {
            (viewportHeightPx - scaledH) * 0.5f
        } else {
            0f
        }
        clampPan()
    }

    /**
     * Toggles between "fit to width" and 100% zoom anchored around the user's double-tap focus point.
     */
    fun toggleFitOr100(focusX: Float, focusY: Float) {
        val fitScale = fitToWidthScale()
        if (abs(zoomScale - fitScale) <= FIT_EPSILON) {
            setZoomAround(targetScale = 1.0f, focusX = focusX, focusY = focusY)
        } else {
            fitToWidth()
        }
    }

    fun setZoomAround(targetScale: Float, focusX: Float, focusY: Float) {
        val clampedScale = targetScale.coerceIn(MIN_ZOOM, MAX_ZOOM)
        val pageFocusX = (focusX - panOffsetX) / zoomScale
        val pageFocusY = (focusY - panOffsetY) / zoomScale
        zoomScale = clampedScale
        panOffsetX = focusX - pageFocusX * zoomScale
        panOffsetY = focusY - pageFocusY * zoomScale
        clampPan()
    }

    fun applyTransform(
        centroidX: Float,
        centroidY: Float,
        panX: Float,
        panY: Float,
        zoomChange: Float
    ) {
        val newScale = (zoomScale * zoomChange).coerceIn(MIN_ZOOM, MAX_ZOOM)
        val pageCentroidX = (centroidX - panOffsetX) / zoomScale
        val pageCentroidY = (centroidY - panOffsetY) / zoomScale

        zoomScale = newScale
        panOffsetX = (centroidX + panX) - pageCentroidX * zoomScale
        panOffsetY = (centroidY + panY) - pageCentroidY * zoomScale
        clampPan()
    }

    fun isAtBaseZoom(tolerance: Float = 0.03f): Boolean {
        val fitScale = fitToWidthScale()
        return zoomScale <= fitScale + tolerance
    }

    fun screenToPage(screenX: Float, screenY: Float): Pair<Float, Float> {
        return ((screenX - panOffsetX) / zoomScale) to ((screenY - panOffsetY) / zoomScale)
    }

    fun pageToScreen(pageX: Float, pageY: Float): Pair<Float, Float> {
        return (pageX * zoomScale + panOffsetX) to (pageY * zoomScale + panOffsetY)
    }

    fun populatePageToViewMatrix(outMatrix: Matrix): Matrix {
        outMatrix.reset()
        outMatrix.setScale(zoomScale, zoomScale)
        outMatrix.postTranslate(panOffsetX, panOffsetY)
        return outMatrix
    }

    fun populateViewToPageMatrix(outMatrix: Matrix): Matrix {
        val pageToView = populatePageToViewMatrix(outMatrix)
        val inverse = Matrix()
        pageToView.invert(inverse)
        outMatrix.set(inverse)
        return outMatrix
    }

    private fun clampPan() {
        val scaledW = pageWidthPx * zoomScale
        val scaledH = pageHeightPx * zoomScale
        val marginX = viewportWidthPx * 0.25f
        val marginY = viewportHeightPx * 0.25f

        panOffsetX = if (scaledW <= viewportWidthPx) {
            (viewportWidthPx - scaledW) * 0.5f
        } else {
            panOffsetX.coerceIn(viewportWidthPx - scaledW - marginX, marginX)
        }

        panOffsetY = if (scaledH <= viewportHeightPx) {
            (viewportHeightPx - scaledH) * 0.5f
        } else {
            panOffsetY.coerceIn(viewportHeightPx - scaledH - marginY, marginY)
        }
    }

    companion object {
        const val MIN_ZOOM = 0.25f
        const val MAX_ZOOM = 4.0f
        private const val FIT_EPSILON = 0.05f
    }
}
