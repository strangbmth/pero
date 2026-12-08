package com.inknotebook.core.input

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ZigzagStrikeDetectorTest {

    private val detector = ZigzagStrikeDetector()

    @Test
    fun `detects horizontal zigzag scribble as strike-through`() {
        val zigzag = listOf(
            StrokePoint2D(100f, 200f, 0L),
            StrokePoint2D(180f, 195f, 20L),
            StrokePoint2D(105f, 210f, 40L),
            StrokePoint2D(185f, 205f, 60L),
            StrokePoint2D(110f, 220f, 80L),
            StrokePoint2D(190f, 215f, 100L),
            StrokePoint2D(115f, 225f, 120L)
        )
        val result = detector.analyze(zigzag)
        assertTrue("Expected strike-through, got $result", result.isStrikeThrough)
        assertTrue(result.reversalCount >= 4)
    }

    @Test
    fun `does not trigger on cursive letter with vertical loops`() {
        val cursiveM = listOf(
            StrokePoint2D(100f, 230f, 0L),
            StrokePoint2D(115f, 195f, 20L),
            StrokePoint2D(128f, 230f, 40L),
            StrokePoint2D(142f, 195f, 60L),
            StrokePoint2D(156f, 230f, 80L),
            StrokePoint2D(172f, 225f, 100L)
        )
        val result = detector.analyze(cursiveM)
        assertFalse("Cursive letters should not trigger strike-through", result.isStrikeThrough)
    }

    @Test
    fun `does not trigger on normal left-to-right handwriting stroke`() {
        val handwriting = listOf(
            StrokePoint2D(100f, 200f, 0L),
            StrokePoint2D(120f, 192f, 20L),
            StrokePoint2D(142f, 202f, 40L),
            StrokePoint2D(168f, 195f, 60L),
            StrokePoint2D(195f, 201f, 80L),
            StrokePoint2D(225f, 198f, 100L)
        )
        val result = detector.analyze(handwriting)
        assertFalse("Normal handwriting should not trigger strike-through", result.isStrikeThrough)
    }

    @Test
    fun `does not trigger on stationary long tap`() {
        val tap = listOf(
            StrokePoint2D(100f, 200f, 0L),
            StrokePoint2D(101f, 200f, 150L),
            StrokePoint2D(100f, 201f, 350L),
            StrokePoint2D(101f, 201f, 500L)
        )
        val result = detector.analyze(tap)
        assertFalse(result.isStrikeThrough)
    }
}
