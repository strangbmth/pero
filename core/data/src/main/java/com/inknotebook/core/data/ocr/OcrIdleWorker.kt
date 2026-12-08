package com.inknotebook.core.data.ocr

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.inknotebook.core.data.repository.PageRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

/**
 * WorkManager idle catch-up worker for pages left dirty when the app was closed
 * or while offline OCR models were pending download.
 */
@HiltWorker
class OcrIdleWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val pageRepository: PageRepository,
    private val ocrRecognizer: OcrRecognizer,
    private val modelManager: DigitalInkModelManager
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val dirtyPages = pageRepository.getOcrDirtyPages()
        if (dirtyPages.isEmpty()) return Result.success()

        // Ensure models exist before batch indexing (downloads only if not yet cached locally).
        val status = modelManager.ensureModelsDownloaded()
        if (!status.anyReady) {
            return Result.retry()
        }

        var hadFailure = false
        for (page in dirtyPages) {
            val recognized = ocrRecognizer.recognizePage(page.id)
            if (recognized == null) {
                hadFailure = true
            }
        }
        return if (hadFailure) Result.retry() else Result.success()
    }

    companion object {
        const val UNIQUE_WORK_NAME = "ink_notebook_ocr_idle_sync"
    }
}
