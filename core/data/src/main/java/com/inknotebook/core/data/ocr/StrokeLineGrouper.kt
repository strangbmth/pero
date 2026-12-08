package com.inknotebook.core.data.ocr

/**
 * Pure-Kotlin stroke point and stroke sample used for line grouping and ML Kit Ink building.
 */
data class OcrPoint(
    val x: Float,
    val y: Float,
    val timestampMillis: Long
)

data class OcrStrokeSample(
    val strokeId: String,
    val orderIndex: Int,
    val points: List<OcrPoint>,
    val createdAtMillis: Long
) {
    val minY: Float = points.minOfOrNull { it.y } ?: 0f
    val maxY: Float = points.maxOfOrNull { it.y } ?: 0f
    val centerY: Float = (minY + maxY) * 0.5f
    val height: Float = (maxY - minY).coerceAtLeast(1f)
}

data class OcrLineGroup(
    val lineCenterY: Float,
    val strokes: List<OcrStrokeSample>
)

/**
 * Groups handwriting strokes into horizontal lines using Y proximity and temporal order.
 * Strictly preserves natural writing order within each line and NEVER sorts strokes by X
 * per specification section 2.10.
 */
object StrokeLineGrouper {

    fun groupIntoLines(
        strokes: List<OcrStrokeSample>,
        baseLineTolerancePx: Float = 44f
    ): List<OcrLineGroup> {
        if (strokes.isEmpty()) return emptyList()

        // Preserve natural chronological writing order
        val ordered = strokes
            .filter { it.points.isNotEmpty() }
            .sortedWith(compareBy<OcrStrokeSample> { it.orderIndex }.thenBy { it.createdAtMillis })

        if (ordered.isEmpty()) return emptyList()

        val medianHeight = ordered.map { it.height }.sorted().let { it[it.size / 2] }
        val tolerance = maxOf(baseLineTolerancePx, medianHeight * 0.9f)

        class MutableLine(first: OcrStrokeSample) {
            val items = mutableListOf(first)
            var minY = first.minY
            var maxY = first.maxY
            val centerY: Float get() = (minY + maxY) * 0.5f
        }

        val lines = mutableListOf<MutableLine>()

        for (stroke in ordered) {
            // Find the best matching existing line by Y overlap / proximity
            var bestLine: MutableLine? = null
            var bestDistance = Float.MAX_VALUE

            for (line in lines) {
                val yOverlaps = stroke.minY <= line.maxY + tolerance * 0.5f &&
                    stroke.maxY >= line.minY - tolerance * 0.5f
                val centerDist = kotlin.math.abs(stroke.centerY - line.centerY)
                if ((yOverlaps || centerDist <= tolerance) && centerDist < bestDistance) {
                    bestDistance = centerDist
                    bestLine = line
                }
            }

            if (bestLine != null) {
                bestLine.items += stroke
                bestLine.minY = minOf(bestLine.minY, stroke.minY)
                bestLine.maxY = maxOf(bestLine.maxY, stroke.maxY)
            } else {
                lines += MutableLine(stroke)
            }
        }

        // Order lines top-to-bottom; within each line, strokes stay in original writing order
        return lines
            .sortedBy { it.minY }
            .map { line ->
                OcrLineGroup(
                    lineCenterY = line.centerY,
                    strokes = line.items.toList()
                )
            }
    }
}
