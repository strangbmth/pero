package com.inknotebook.core.data.ocr

import androidx.ink.strokes.StrokeInput
import com.google.mlkit.vision.digitalink.recognition.DigitalInkRecognition
import com.google.mlkit.vision.digitalink.recognition.DigitalInkRecognitionModel
import com.google.mlkit.vision.digitalink.recognition.DigitalInkRecognizerOptions
import com.google.mlkit.vision.digitalink.recognition.Ink
import com.inknotebook.core.data.model.StoredStroke
import com.inknotebook.core.data.repository.PageRepository
import com.inknotebook.core.data.serialization.StrokeSerializer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

interface OcrRecognizer {
    suspend fun recognizePage(pageId: String): String?
}

/**
 * Offline ML Kit Digital Ink recognizer that reads StrokeInputBatch payloads from Room,
 * groups strokes into lines in natural writing order, recognizes text per line,
 * and stores the concatenated index in PageEntity.ocrText.
 */
@Singleton
class MlKitOcrRecognizer @Inject constructor(
    private val pageRepository: PageRepository,
    private val strokeSerializer: StrokeSerializer,
    private val modelManager: DigitalInkModelManager
) : OcrRecognizer {

    override suspend fun recognizePage(pageId: String): String? = withContext(Dispatchers.Default) {
        val content = pageRepository.getPageContent(pageId) ?: return@withContext null
        if (content.strokes.isEmpty()) {
            pageRepository.updatePageOcrResult(pageId, "", System.currentTimeMillis())
            return@withContext ""
        }

        val status = modelManager.getModelStatus()
        val model: DigitalInkRecognitionModel? = when {
            status.russianDownloaded -> modelManager.modelForTag(MlKitDigitalInkModelManager.TAG_RUSSIAN)
            status.englishDownloaded -> modelManager.modelForTag(MlKitDigitalInkModelManager.TAG_ENGLISH)
            else -> null
        }

        // Never block or send over network; leave dirty for WorkManager if offline model isn't ready yet.
        if (model == null) return@withContext null

        val samples = extractSamples(content.strokes)
        val lines = StrokeLineGrouper.groupIntoLines(samples)
        if (lines.isEmpty()) {
            pageRepository.updatePageOcrResult(pageId, "", System.currentTimeMillis())
            return@withContext ""
        }

        val recognizer = DigitalInkRecognition.getClient(
            DigitalInkRecognizerOptions.builder(model).build()
        )
        return@withContext try {
            val recognizedLines = ArrayList<String>(lines.size)
            for (line in lines) {
                val ink = buildMlKitInk(line.strokes)
                val result = recognizer.recognize(ink).await()
                val topText = result.candidates.firstOrNull()?.text?.trim().orEmpty()
                if (topText.isNotEmpty()) {
                    recognizedLines += topText
                }
            }
            val finalText = recognizedLines.joinToString("\n")
            pageRepository.updatePageOcrResult(pageId, finalText, System.currentTimeMillis())
            finalText
        } catch (_: Exception) {
            null
        } finally {
            recognizer.close()
        }
    }

    private fun extractSamples(strokes: List<StoredStroke>): List<OcrStrokeSample> {
        val reusable = StrokeInput()
        return strokes.map { stored ->
            val batch = strokeSerializer.decode(stored.inputBatchBytes)
            val points = ArrayList<OcrPoint>(batch.size)
            for (i in 0 until batch.size) {
                batch.populate(i, reusable)
                points += OcrPoint(
                    x = reusable.x,
                    y = reusable.y,
                    timestampMillis = stored.createdAtMillis + reusable.elapsedTimeMillis
                )
            }
            OcrStrokeSample(
                strokeId = stored.id,
                orderIndex = stored.orderIndex,
                points = points,
                createdAtMillis = stored.createdAtMillis
            )
        }
    }

    private fun buildMlKitInk(strokes: List<OcrStrokeSample>): Ink {
        val inkBuilder = Ink.builder()
        for (sample in strokes) {
            val strokeBuilder = Ink.Stroke.builder()
            for (pt in sample.points) {
                strokeBuilder.addPoint(Ink.Point.create(pt.x, pt.y, pt.timestampMillis))
            }
            inkBuilder.addStroke(strokeBuilder.build())
        }
        return inkBuilder.build()
    }
}
