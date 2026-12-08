package com.inknotebook.core.data.serialization

import androidx.ink.strokes.ImmutableStrokeInputBatch
import androidx.ink.strokes.StrokeInputBatch
import androidx.ink.storage.decode
import androidx.ink.storage.encode
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Serializes and deserializes StrokeInputBatch binary payloads via androidx.ink:ink-storage.
 * Brush styles are stored separately in StrokeEntity columns per specification section 4.
 */
interface StrokeSerializer {
    fun encode(batch: StrokeInputBatch): ByteArray
    fun decode(bytes: ByteArray): ImmutableStrokeInputBatch
}

@Singleton
class InkStrokeSerializer @Inject constructor() : StrokeSerializer {

    override fun encode(batch: StrokeInputBatch): ByteArray {
        if (batch.isEmpty()) return ByteArray(0)
        return ByteArrayOutputStream().use { out ->
            batch.encode(out)
            out.toByteArray()
        }
    }

    override fun decode(bytes: ByteArray): ImmutableStrokeInputBatch {
        if (bytes.isEmpty()) return ImmutableStrokeInputBatch.EMPTY
        return ByteArrayInputStream(bytes).use { input ->
            StrokeInputBatch.decode(input)
        }
    }
}
