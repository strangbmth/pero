package com.inknotebook.core.data.ocr

import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.inknotebook.core.data.repository.PageRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Coordinates the 3-tier hybrid OCR indexing pipeline (specification section 2.10):
 * 1. Debounced background recognition (~2.5 s after writing pauses).
 * 2. Idle WorkManager catch-up (RequiresCharging + RequiresDeviceIdle).
 * 3. Manual reindex trigger from notebook settings.
 */
interface OcrIndexScheduler {
    fun scheduleDebouncedPageIndex(pageId: String)
    fun enqueueIdleCatchUp()
    suspend fun reindexNotebookNow(notebookId: String): Int
}

@Singleton
class HybridOcrIndexScheduler @Inject constructor(
    private val pageRepository: PageRepository,
    private val ocrRecognizer: OcrRecognizer,
    private val modelManager: DigitalInkModelManager,
    private val workManager: WorkManager
) : OcrIndexScheduler {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val pendingJobs = HashMap<String, Job>()

    override fun scheduleDebouncedPageIndex(pageId: String) {
        synchronized(pendingJobs) {
            pendingJobs.remove(pageId)?.cancel()
            pendingJobs[pageId] = scope.launch {
                delay(DEBOUNCE_MILLIS)
                val status = modelManager.getModelStatus()
                if (!status.anyReady) {
                    modelManager.ensureModelsDownloaded()
                }
                ocrRecognizer.recognizePage(pageId)
                synchronized(pendingJobs) {
                    pendingJobs.remove(pageId)
                }
            }
        }
        enqueueIdleCatchUp()
    }

    override fun enqueueIdleCatchUp() {
        val constraints = Constraints.Builder()
            .setRequiresCharging(true)
            .setRequiresDeviceIdle(true)
            .build()

        val request = OneTimeWorkRequestBuilder<OcrIdleWorker>()
            .setConstraints(constraints)
            .build()

        workManager.enqueueUniqueWork(
            OcrIdleWorker.UNIQUE_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    override suspend fun reindexNotebookNow(notebookId: String): Int {
        pageRepository.markNotebookOcrDirty(notebookId)
        val status = modelManager.getModelStatus()
        if (!status.anyReady) {
            modelManager.ensureModelsDownloaded()
        }
        val pages = pageRepository.observePages(notebookId).first()
        var count = 0
        for (page in pages) {
            if (ocrRecognizer.recognizePage(page.id) != null) {
                count++
            }
        }
        return count
    }

    companion object {
        const val DEBOUNCE_MILLIS = 2_500L
    }
}
