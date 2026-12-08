package com.inknotebook.core.inkrendering.tools

import com.inknotebook.core.data.model.StoredStroke
import com.inknotebook.core.input.StrokePoint2D
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UndoRedoAndPolygonTest {

    @Test
    fun `undo redo stack reverses and replays snapshots and clears redo on new edit`() {
        val stack = UndoRedoStack(maxHistorySize = 10)
        val s0 = PageHistorySnapshot(emptyList(), emptyList())
        val stroke1 = StoredStroke(
            id = "s1",
            pageId = "p1",
            orderIndex = 0,
            brushPresetId = "gel_classic",
            colorArgb = 0xFF000000L,
            sizePx = 4f,
            pressureSensitivity = 1f,
            thicknessScale = 1f,
            inputBatchBytes = byteArrayOf(1, 2),
            createdAtMillis = 10L
        )
        val s1 = PageHistorySnapshot(listOf(stroke1), emptyList())
        val stroke2 = stroke1.copy(id = "s2", orderIndex = 1)
        val s2 = PageHistorySnapshot(listOf(stroke1, stroke2), emptyList())

        assertFalse(stack.canUndo)
        stack.record(s0, s1)
        stack.record(s1, s2)
        assertTrue(stack.canUndo)

        val undone1 = stack.undo()
        assertEquals(s1, undone1)
        assertTrue(stack.canRedo)

        val redone = stack.redo()
        assertEquals(s2, redone)
        assertFalse(stack.canRedo)

        // Undo back to s1 then record a new branch s3 -> redo must clear
        stack.undo()
        val s3 = PageHistorySnapshot(listOf(stroke1.copy(colorArgb = 0xFFFF0000L)), emptyList())
        stack.record(s1, s3)
        assertFalse(stack.canRedo)
        assertNull(stack.redo())
    }

    @Test
    fun `polygon hit test accurately detects interior vs exterior points`() {
        val square = listOf(
            StrokePoint2D(100f, 100f),
            StrokePoint2D(300f, 100f),
            StrokePoint2D(300f, 300f),
            StrokePoint2D(100f, 300f)
        )
        assertTrue(PolygonMath.isPointInPolygon(200f, 200f, square))
        assertFalse(PolygonMath.isPointInPolygon(50f, 200f, square))
        assertFalse(PolygonMath.isPointInPolygon(350f, 350f, square))
        val bounds = PolygonMath.computeBounds(square)
        assertNotNull(bounds)
        assertEquals(100f, bounds!!.left, 0.01f)
        assertEquals(300f, bounds.right, 0.01f)
    }
}
