package com.inknotebook.core.pdfexport

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.test.core.app.ApplicationProvider
import com.inknotebook.core.data.model.CoverTexture
import com.inknotebook.core.data.model.Notebook
import com.inknotebook.core.data.model.Page
import com.inknotebook.core.data.model.PageWithContent
import com.inknotebook.core.data.model.PaperStyle
import com.inknotebook.core.data.model.RulingTemplate
import com.inknotebook.core.data.repository.NotebookRepository
import com.inknotebook.core.data.repository.PageRepository
import com.inknotebook.core.data.serialization.StrokeSerializer
import com.inknotebook.core.inkrendering.brush.BrushPresetProvider
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.spyk
import io.mockk.verify
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.OutputStream

@RunWith(RobolectricTestRunner::class)
class PdfNotebookExporterTest {

    @Test
    fun `exports multi-page notebook in pageIndex order with proportional PDF dimensions`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val notebookRepo = mockk<NotebookRepository>()
        val pageRepo = mockk<PageRepository>()
        val serializer = mockk<StrokeSerializer>()
        val brushProvider = mockk<BrushPresetProvider>()

        val notebook = Notebook(
            id = "nb1",
            title = "Заметки/Физика",
            coverColorArgb = 0xFF254D3E,
            coverTexture = CoverTexture.KRAFT_CARD,
            logoUri = null,
            paperStyle = PaperStyle.OFFSET,
            rulingTemplate = RulingTemplate.GRID,
            sortOrder = 0,
            isFavorite = false,
            createdAtMillis = 100L,
            updatedAtMillis = 200L
        )
        val p0 = Page("p0", "nb1", 0, "Введение", 1600, 2260, "", false, null, 100L, 100L)
        val p1 = Page("p1", "nb1", 1, "Формулы", 1600, 2260, "", false, null, 100L, 100L)

        coEvery { notebookRepo.getNotebook("nb1") } returns notebook
        every { pageRepo.observePagesWithContent("nb1") } returns flowOf(
            listOf(
                PageWithContent(p1, emptyList(), emptyList()),
                PageWithContent(p0, emptyList(), emptyList())
            )
        )

        val renderedPages = mutableListOf<Triple<Int, Int, Int>>()
        var closed = false
        val fakeFactory = object : PdfDocumentFactory {
            override fun openSession(): PdfDocumentSession = object : PdfDocumentSession {
                override fun renderPage(
                    widthPt: Int,
                    heightPt: Int,
                    pageNumberOneBased: Int,
                    draw: (Canvas) -> Unit
                ) {
                    renderedPages += Triple(widthPt, heightPt, pageNumberOneBased)
                    val bmp = Bitmap.createBitmap(widthPt, heightPt, Bitmap.Config.ARGB_8888)
                    draw(Canvas(bmp))
                    bmp.recycle()
                }

                override fun writeTo(outputStream: OutputStream) {
                    outputStream.write("%PDF-1.4\n%%EOF\n".toByteArray())
                }

                override fun close() {
                    closed = true
                }
            }
        }

        val drawer = spyk(AndroidPdfPageLayerDrawer(serializer, brushProvider))
        val exporter = PdfNotebookExporter(context, notebookRepo, pageRepo, drawer, fakeFactory)

        val result = exporter.exportToCacheFile("nb1")
        assertEquals(2, result.pageCount)
        assertTrue(closed)
        assertEquals(listOf(Triple(595, 840, 1), Triple(595, 840, 2)), renderedPages)

        val file = result.outputFile
        assertNotNull(file)
        assertTrue(file!!.exists())
        verify(exactly = 2) {
            drawer.drawPageWithContext(
                context = context,
                canvas = any(),
                pageWidthPx = 1600,
                pageHeightPx = 2260,
                targetPdfWidthPt = 595,
                targetPdfHeightPt = 840,
                paperStyle = PaperStyle.OFFSET,
                rulingTemplate = RulingTemplate.GRID,
                strokes = emptyList(),
                embeds = emptyList()
            )
        }
        file.delete()
    }
}
