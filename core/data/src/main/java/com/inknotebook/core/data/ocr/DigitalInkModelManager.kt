package com.inknotebook.core.data.ocr

import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.vision.digitalink.recognition.DigitalInkRecognitionModel
import com.google.mlkit.vision.digitalink.recognition.DigitalInkRecognitionModelIdentifier
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

data class OcrModelStatus(
    val russianDownloaded: Boolean,
    val englishDownloaded: Boolean
) {
    val anyReady: Boolean get() = russianDownloaded || englishDownloaded
}

interface DigitalInkModelManager {
    suspend fun getModelStatus(): OcrModelStatus
    suspend fun ensureModelsDownloaded(wifiOnly: Boolean = false): OcrModelStatus
    fun modelForTag(languageTag: String): DigitalInkRecognitionModel?
}

@Singleton
class MlKitDigitalInkModelManager @Inject constructor() : DigitalInkModelManager {

    private val remoteModelManager: RemoteModelManager by lazy { RemoteModelManager.getInstance() }

    override fun modelForTag(languageTag: String): DigitalInkRecognitionModel? {
        val identifier = runCatching {
            DigitalInkRecognitionModelIdentifier.fromLanguageTag(languageTag)
        }.getOrNull() ?: return null
        return DigitalInkRecognitionModel.builder(identifier).build()
    }

    override suspend fun getModelStatus(): OcrModelStatus {
        val ruReady = isDownloaded(TAG_RUSSIAN)
        val enReady = isDownloaded(TAG_ENGLISH)
        return OcrModelStatus(russianDownloaded = ruReady, englishDownloaded = enReady)
    }

    override suspend fun ensureModelsDownloaded(wifiOnly: Boolean): OcrModelStatus {
        val conditions = DownloadConditions.Builder().apply {
            if (wifiOnly) requireWifi()
        }.build()

        val ruReady = ensureSingleModel(TAG_RUSSIAN, conditions)
        val enReady = ensureSingleModel(TAG_ENGLISH, conditions)
        return OcrModelStatus(russianDownloaded = ruReady, englishDownloaded = enReady)
    }

    private suspend fun isDownloaded(tag: String): Boolean {
        val model = modelForTag(tag) ?: return false
        return runCatching { remoteModelManager.isModelDownloaded(model).await() }.getOrDefault(false)
    }

    private suspend fun ensureSingleModel(tag: String, conditions: DownloadConditions): Boolean {
        val model = modelForTag(tag) ?: return false
        val already = runCatching { remoteModelManager.isModelDownloaded(model).await() }.getOrDefault(false)
        if (already) return true
        return runCatching {
            remoteModelManager.download(model, conditions).await()
            true
        }.getOrDefault(false)
    }

    companion object {
        const val TAG_RUSSIAN = "ru-RU"
        const val TAG_ENGLISH = "en-US"
    }
}
