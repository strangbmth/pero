package com.inknotebook.core.inkrendering.canvas

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PageViewportStateTest {

    @Test
    fun `zoom is strictly clamped to 25 percent through 400 percent`() {
        val state = PageViewportState(pageWidthPx = 1600f, pageHeightPx = 2260f)
        state.updateViewportSize(1600f, 1000f)

        state.setZoomAround(targetScale = 0.05f, focusX = 800f, focusY = 500f)
        assertEquals(0.25f, state.zoomScale, 0.0001f)

        state.setZoomAround(targetScale = 10.0f, focusX = 800f, focusY = 500f)
        assertEquals(4.0f, state.zoomScale, 0.0001f)
    }

    @Test
    fun `double tap toggles fit to width and 100 percent`() {
        val state = PageViewportState(pageWidthPx = 1600f, pageHeightPx = 2260f)
        state.updateViewportSize(800f, 1200f)

        assertEquals(0.5f, state.zoomScale, 0.001f)
        assertTrue(state.isAtBaseZoom())

        state.toggleFitOr100(focusX = 400f, focusY = 600f)
        assertEquals(1.0f, state.zoomScale, 0.001f)

        state.toggleFitOr100(focusX = 400f, focusY = 600f)
        assertEquals(0.5f, state.zoomScale, 0.001f)
    }

    @Test
    fun `screenToPage and pageToScreen are inverse transforms`() {
        val state = PageViewportState(pageWidthPx = 1600f, pageHeightPx = 2260f)
        state.updateViewportSize(1200f, 1800f)
        state.applyTransform(centroidX = 600f, centroidY = 900f, panX = 45f, panY = -80f, zoomChange = 2.0f)

        val (pageX, pageY) = state.screenToPage(712f, 540f)
        val (screenX, screenY) = state.pageToScreen(pageX, pageY)
        assertEquals(712f, screenX, 0.01f)
        assertEquals(540f, screenY, 0.01f)
    }
}
