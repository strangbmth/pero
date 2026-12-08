package com.inknotebook.core.data.ocr

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.work.ListenableWorker
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import androidx.work.testing.TestListenableWorkerBuilder
import com.inknotebook.core.data.model.Page
import com.inknotebook.core.data.repository.PageRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class OcrIdleWorkerTest {

    @Test
    fun `indexes dirty pages and returns success when model is ready`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val pageRepo = mockk<PageRepository>()
        val recognizer = mockk<OcrRecognizer>()
        val modelManager = mockk<DigitalInkModelManager>()

        val dirtyPage = Page("p1", "nb1", 0, "", 1600, 2260, "", true, null, 1L, 1L)
        coEvery { pageRepo.getOcrDirtyPages() } returns listOf(dirtyPage)
        coEvery { modelManager.ensureModelsDownloaded(any()) } returns OcrModelStatus(
            russianDownloaded = true,
            englishDownloaded = false
        )
        coEvery { recognizer.recognizePage("p1") } returns "Привет мир"

        val worker = TestListenableWorkerBuilder<OcrIdleWorker>(context)
            .setWorkerFactory(object : WorkerFactory() {
                override fun createWorker(
                    appContext: Context,
                    workerClassName: String,
                    workerParameters: WorkerParameters
                ): ListenableWorker = OcrIdleWorker(
                    appContext, workerParameters, pageRepo, recognizer, modelManager
                )
            })
            .build()

        val result = worker.doWork()
        assertEquals(ListenableWorker.Result.success(), result)
        coVerify(exactly = 1) { recognizer.recognizePage("p1") }
    }

    @Test
    fun `returns retry when offline models are not downloaded yet`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val pageRepo = mockk<PageRepository>()
        val recognizer = mockk<OcrRecognizer>()
        val modelManager = mockk<DigitalInkModelManager>()

        val dirtyPage = Page("p1", "nb1", 0, "", 1600, 2260, "", true, null, 1L, 1L)
        coEvery { pageRepo.getOcrDirtyPages() } returns listOf(dirtyPage)
        coEvery { modelManager.ensureModelsDownloaded(any()) } returns OcrModelStatus(
            russianDownloaded = false,
            englishDownloaded = false
        )

        val worker = TestListenableWorkerBuilder<OcrIdleWorker>(context)
            .setWorkerFactory(object : WorkerFactory() {
                override fun createWorker(
                    appContext: Context,
                    workerClassName: String,
                    workerParameters: WorkerParameters
                ): ListenableWorker = OcrIdleWorker(
                    appContext, workerParameters, pageRepo, recognizer, modelManager
                )
            })
            .build()

        val result = worker.doWork()
        assertEquals(ListenableWorker.Result.retry(), result)
    }
}
