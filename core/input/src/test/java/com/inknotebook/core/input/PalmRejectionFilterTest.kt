package com.inknotebook.core.input

import android.view.MotionEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PalmRejectionFilterTest {

    @Test
    fun `finger draws in fallback mode when no stylus detected and small touch size`() {
        var now = 1_000L
        val filter = PalmRejectionFilter(density = 2.0f, timeProvider = { now })

        assertEquals(InputSessionMode.FINGER_FALLBACK, filter.currentSessionMode())
        val down = filter.processSample(
            PointerSample(0, InputToolKind.FINGER, 100f, 100f, 0.5f, 20f, 18f, now),
            MotionEvent.ACTION_DOWN
        )
        assertTrue(down is PalmFilterDecision.DrawWithFingerFallback)
    }

    @Test
    fun `oversized palm contact is rejected even in fallback mode`() {
        val now = 1_000L
        val filter = PalmRejectionFilter(density = 2.0f, timeProvider = { now })

        val hardwarePalm = filter.processSample(
            PointerSample(0, InputToolKind.PALM, 200f, 200f, 0.8f, 30f, 30f, now),
            MotionEvent.ACTION_DOWN
        )
        assertTrue(hardwarePalm is PalmFilterDecision.RejectedPalm)

        val largeContact = filter.processSample(
            PointerSample(1, InputToolKind.FINGER, 250f, 250f, 0.8f, 110f, 80f, now),
            MotionEvent.ACTION_DOWN
        )
        assertTrue(largeContact is PalmFilterDecision.RejectedPalm)
    }

    @Test
    fun `stylus hover cancels active finger stroke and locks finger to navigation`() {
        var now = 1_000L
        val filter = PalmRejectionFilter(
            density = 2.0f,
            stylusCooldownMillis = 2_000L,
            timeProvider = { now }
        )

        val fingerStart = filter.processSample(
            PointerSample(1, InputToolKind.FINGER, 100f, 100f, 0.4f, 16f, 16f, now),
            MotionEvent.ACTION_DOWN
        )
        assertTrue(fingerStart is PalmFilterDecision.DrawWithFingerFallback)

        now += 100L
        val stylusHover = filter.processSample(
            PointerSample(2, InputToolKind.STYLUS, 300f, 300f, 0f, 0f, 0f, now),
            MotionEvent.ACTION_HOVER_ENTER
        )
        assertTrue(stylusHover is PalmFilterDecision.DrawWithStylus)
        assertTrue((stylusHover as PalmFilterDecision.DrawWithStylus).cancelActiveFingerStroke)
        assertEquals(InputSessionMode.STYLUS_ACTIVE, filter.currentSessionMode())

        // Finger during active stylus can only navigate, never draw.
        val fingerDuringStylus = filter.processSample(
            PointerSample(3, InputToolKind.FINGER, 120f, 120f, 0.5f, 18f, 18f, now),
            MotionEvent.ACTION_DOWN
        )
        assertEquals(PalmFilterDecision.NavigateWithFinger, fingerDuringStylus)
    }

    @Test
    fun `stylus lift keeps cooldown lock before allowing finger fallback`() {
        var now = 1_000L
        val filter = PalmRejectionFilter(
            density = 2.0f,
            stylusCooldownMillis = 2_000L,
            timeProvider = { now }
        )

        filter.processSample(
            PointerSample(0, InputToolKind.STYLUS, 300f, 300f, 0.7f, 2f, 2f, now),
            MotionEvent.ACTION_DOWN
        )
        now += 300L
        filter.processSample(
            PointerSample(0, InputToolKind.STYLUS, 350f, 300f, 0f, 2f, 2f, now),
            MotionEvent.ACTION_UP
        )

        // Immediately after stylus lift -> cooldown active -> finger only navigates.
        now += 500L
        assertEquals(InputSessionMode.STYLUS_COOLDOWN, filter.currentSessionMode())
        val fingerDuringCooldown = filter.processSample(
            PointerSample(1, InputToolKind.FINGER, 400f, 400f, 0.5f, 20f, 20f, now),
            MotionEvent.ACTION_DOWN
        )
        assertEquals(PalmFilterDecision.NavigateWithFinger, fingerDuringCooldown)

        // After cooldown expires without stylus activity -> fallback returns.
        now += 2_000L
        assertEquals(InputSessionMode.FINGER_FALLBACK, filter.currentSessionMode())
        val fingerAfterCooldown = filter.processSample(
            PointerSample(1, InputToolKind.FINGER, 400f, 400f, 0.5f, 20f, 20f, now),
            MotionEvent.ACTION_DOWN
        )
        assertTrue(fingerAfterCooldown is PalmFilterDecision.DrawWithFingerFallback)
        now += 50L
        filter.processSample(
            PointerSample(1, InputToolKind.FINGER, 410f, 400f, 0f, 20f, 20f, now),
            MotionEvent.ACTION_UP
        )
        assertFalse(
            (filter.processSample(
                PointerSample(2, InputToolKind.STYLUS_ERASER, 420f, 420f, 0.5f, 2f, 2f, now),
                MotionEvent.ACTION_DOWN
            ) as PalmFilterDecision.DrawWithStylus).cancelActiveFingerStroke
        )
    }

    @Test
    fun `multi-touch in fallback mode routes to navigation`() {
        val now = 1_000L
        val filter = PalmRejectionFilter(density = 2.0f, timeProvider = { now })

        val twoFinger = filter.processSample(
            PointerSample(1, InputToolKind.FINGER, 150f, 150f, 0.5f, 18f, 18f, now),
            MotionEvent.ACTION_POINTER_DOWN,
            pointerCount = 2
        )
        assertEquals(PalmFilterDecision.NavigateWithFinger, twoFinger)
    }
}
