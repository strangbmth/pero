package com.inknotebook.core.data.serialization

import androidx.ink.brush.InputToolType
import androidx.ink.strokes.ImmutableStrokeInputBatch
import androidx.ink.strokes.MutableStrokeInputBatch
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Instrumented test running on Android device/emulator where native libink.so is loaded.
 */
@RunWith(AndroidJUnit4::class)
class InkStrokeSerializerInstrumentedTest {

    private val serializer = InkStrokeSerializer()

    @Test
    fun emptyBatchEncodesToEmptyBytesAndDecodesToEmpty() {
        val bytes = serializer.encode(ImmutableStrokeInputBatch.EMPTY)
        assertEquals(0, bytes.size)
        assertTrue(serializer.decode(bytes).isEmpty())
    }

    @Test
    fun roundTripPreservesPointsTimestampsAndPressure() {
        val batch = MutableStrokeInputBatch().apply {
            add(InputToolType.STYLUS, 10f, 20f, 0L, 0.35f)
            add(InputToolType.STYLUS, 24.5f, 38.25f, 12L, 0.70f)
            add(InputToolType.STYLUS, 52.0f, 60.0f, 24L, 0.90f)
        }.toImmutable()

        val bytes = serializer.encode(batch)
        assertTrue(bytes.isNotEmpty())

        val decoded = serializer.decode(bytes)
        assertEquals(3, decoded.size)
        assertEquals(InputToolType.STYLUS, decoded.getToolType())
        assertEquals(10f, decoded[0].x, 0.01f)
        assertEquals(20f, decoded[0].y, 0.01f)
        assertEquals(24L, decoded[2].elapsedTimeMillis)
        assertEquals(0.90f, decoded[2].pressure, 0.02f)
    }
}
