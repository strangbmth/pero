package com.inknotebook.core.input

import android.view.MotionEvent
import android.view.View
import androidx.input.motionprediction.MotionEventPredictor

data class PredictedMotionSample(
    val x: Float,
    val y: Float,
    val pressure: Float,
    val eventTimeMillis: Long
)

interface MotionPredictor {
    fun record(event: MotionEvent)
    fun predictSamples(): List<PredictedMotionSample>
}

/**
 * Wraps androidx.input:input-motionprediction to lower perceived S Pen latency
 * without leaking predicted points into persisted strokes or OCR.
 */
class AndroidMotionPredictionAdapter(
    view: View
) : MotionPredictor {

    private val predictor: MotionEventPredictor = MotionEventPredictor.newInstance(view)

    override fun record(event: MotionEvent) {
        predictor.record(event)
    }

    fun predictRawEvent(): MotionEvent? = predictor.predict()

    override fun predictSamples(): List<PredictedMotionSample> {
        val predicted = predictor.predict() ?: return emptyList()
        return try {
            val samples = ArrayList<PredictedMotionSample>(predicted.historySize + 1)
            for (h in 0 until predicted.historySize) {
                samples += PredictedMotionSample(
                    x = predicted.getHistoricalX(0, h),
                    y = predicted.getHistoricalY(0, h),
                    pressure = predicted.getHistoricalPressure(0, h),
                    eventTimeMillis = predicted.getHistoricalEventTime(h)
                )
            }
            samples += PredictedMotionSample(
                x = predicted.getX(0),
                y = predicted.getY(0),
                pressure = predicted.getPressure(0),
                eventTimeMillis = predicted.eventTime
            )
            samples
        } finally {
            predicted.recycle()
        }
    }
}
