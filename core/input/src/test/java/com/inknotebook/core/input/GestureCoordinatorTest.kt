package com.inknotebook.core.input

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GestureCoordinatorTest {

    private val coordinator = GestureCoordinator(density = 2.0f)

    @Test
    fun `two-finger double tap triggers Undo and three-finger triggers Redo`() {
        assertNull(coordinator.registerFingerTap(2, 300f, 300f, 80L, 4f, 1_000L))
        val undo = coordinator.registerFingerTap(2, 305f, 302f, 85L, 5f, 1_200L)
        assertEquals(NotebookGestureAction.Undo, undo)

        assertNull(coordinator.registerFingerTap(3, 300f, 300f, 90L, 4f, 2_000L))
        val redo = coordinator.registerFingerTap(3, 302f, 301f, 80L, 6f, 2_210L)
        assertEquals(NotebookGestureAction.Redo, redo)
    }

    @Test
    fun `one-finger double tap does not trigger zoom`() {
        assertNull(coordinator.registerFingerTap(1, 500f, 400f, 60L, 2f, 1_000L))
        val action = coordinator.registerFingerTap(1, 508f, 404f, 60L, 2f, 1_180L)
        assertNull(action)
    }

    @Test
    fun `ignores left and right edge swipes for system Back safety`() {
        val viewportWidth = 2000f
        val leftEdge = coordinator.classifyOneFingerSwipe(
            startX = 20f,
            startY = 600f,
            endX = 320f,
            endY = 605f,
            durationMillis = 150L,
            viewportWidthPx = viewportWidth,
            currentZoomScale = 1.0f
        )
        assertNull(leftEdge)

        val rightEdge = coordinator.classifyOneFingerSwipe(
            startX = 1970f,
            startY = 600f,
            endX = 1650f,
            endY = 605f,
            durationMillis = 150L,
            viewportWidthPx = viewportWidth,
            currentZoomScale = 1.0f
        )
        assertNull(rightEdge)
    }

    @Test
    fun `center horizontal swipe triggers page curl only at 100 percent zoom`() {
        val next = coordinator.classifyOneFingerSwipe(
            startX = 1100f,
            startY = 600f,
            endX = 700f,
            endY = 610f,
            durationMillis = 180L,
            viewportWidthPx = 2000f,
            currentZoomScale = 1.0f
        )
        assertTrue(next is NotebookGestureAction.PageCurlSwipe)
        assertEquals(SwipeDirection.NEXT_PAGE, (next as NotebookGestureAction.PageCurlSwipe).direction)

        val blockedWhenZoomed = coordinator.classifyOneFingerSwipe(
            startX = 1100f,
            startY = 600f,
            endX = 700f,
            endY = 610f,
            durationMillis = 180L,
            viewportWidthPx = 2000f,
            currentZoomScale = 1.75f
        )
        assertNull(blockedWhenZoomed)
    }

    @Test
    fun `top edge swipe down reveals toolbar`() {
        val action = coordinator.classifyOneFingerSwipe(
            startX = 800f,
            startY = 24f,
            endX = 810f,
            endY = 240f,
            durationMillis = 160L,
            viewportWidthPx = 2000f,
            currentZoomScale = 1.5f
        )
        assertEquals(NotebookGestureAction.RevealToolbar, action)
    }

    @Test
    fun `stylus stationary hold vs tap vs stroke`() {
        val tap = coordinator.classifyStylusRelease(200f, 300f, maxDisplacementPx = 4f, durationMillis = 120L)
        assertTrue(tap is NotebookGestureAction.StylusTap)

        val longPress = coordinator.classifyStylusRelease(200f, 300f, maxDisplacementPx = 6f, durationMillis = 500L)
        assertTrue(longPress is NotebookGestureAction.StylusLongPress)

        val stroke = coordinator.classifyStylusRelease(200f, 300f, maxDisplacementPx = 60f, durationMillis = 500L)
        assertNull(stroke)
    }
}
