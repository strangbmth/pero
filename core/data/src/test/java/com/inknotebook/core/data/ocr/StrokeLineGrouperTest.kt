package com.inknotebook.core.data.ocr

import org.junit.Assert.assertEquals
import org.junit.Test

class StrokeLineGrouperTest {

    @Test
    fun `groups strokes into lines by Y while preserving natural chronological order without X sorting`() {
        // Line 1 (around y=100): stroke B written at x=300 BEFORE stroke A (dotting/crossing back at x=120)
        // Line 2 (around y=240): stroke C
        val strokeB = OcrStrokeSample(
            strokeId = "line1_word2",
            orderIndex = 0,
            points = listOf(OcrPoint(300f, 100f, 1000L), OcrPoint(360f, 105f, 1050L)),
            createdAtMillis = 1000L
        )
        val strokeA = OcrStrokeSample(
            strokeId = "line1_back_dot",
            orderIndex = 1,
            points = listOf(OcrPoint(120f, 96f, 1200L), OcrPoint(130f, 102f, 1230L)),
            createdAtMillis = 1200L
        )
        val strokeC = OcrStrokeSample(
            strokeId = "line2_word1",
            orderIndex = 2,
            points = listOf(OcrPoint(100f, 240f, 2000L), OcrPoint(180f, 246f, 2060L)),
            createdAtMillis = 2000L
        )

        val lines = StrokeLineGrouper.groupIntoLines(listOf(strokeC, strokeA, strokeB))
        assertEquals(2, lines.size)

        // Top line first; inside top line, chronological order [line1_word2, line1_back_dot] must NOT be re-sorted by X!
        assertEquals(listOf("line1_word2", "line1_back_dot"), lines[0].strokes.map { it.strokeId })
        assertEquals(listOf("line2_word1"), lines[1].strokes.map { it.strokeId })
    }
}
