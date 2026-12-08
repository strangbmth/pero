package com.inknotebook.core.pdfexport

import android.content.Context
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.ink.brush.InputToolType
import androidx.ink.strokes.MutableStrokeInputBatch
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.inknotebook.core.data.model.CoverTexture
import com.inknotebook.core.data.model.InkColorPalette
import com.inknotebook.core.data.model.Notebook
import com.inknotebook.core.data.model.Page
import com.inknotebook.core.data.model.PageWithContent
import com.inknotebook.core.data.model.PaperStyle
import com.inknotebook.core.data.model.PenPresets
import com.inknotebook.core.data.model.RulingTemplate
import com.inknotebook.core.data.model.StoredStroke
import com.inknotebook.core.data.repository.NotebookRepository
import com.inknotebook.core.data.repository.PageRepository
import com.inknotebook.core.data.serialization.InkStrokeSerializer
import com.inknotebook.core.inkrendering.brush.StockBrushPresetProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PdfNotebookExporterInstrumentedTest {

    @Test
    fun exportsInkStrokesAndRendersValidPdfDocument() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val serializer = InkStrokeSerializer()
        val brushProvider = StockBrushPresetProvider()

        val batch = MutableStrokeInputBatch().apply {
            add(InputToolType.STYLUS, 200f, 300f, 0L, 0.5f)
            add(InputToolType.STYLUS, 500f, 320f, 30L, 0.7f)
        }.toImmutable()
        val storedStroke = StoredStroke(
            id = "s1",
            pageId = "p0",
            orderIndex = 0,
            brushPresetId = PenPresets.defaultPreset.id,
            colorArgb = InkColorPalette.defaultColorArgb,
            sizePx = PenPresets.defaultPreset.baseSizePx,
            pressureSensitivity = 1f,
            thicknessScale = 1f,
            inputBatchBytes = serializer.encode(batch),
            createdAtMillis = 1000L
        )
        val notebook = Notebook(
            id = "nb1",
            title = "Экспорт Тест",
            coverColorArgb = 0xFF254D3E,
            coverTexture = CoverTexture.CLASSIC_LEATHER,
            logoUri = null,
            paperStyle = PaperStyle.OFFSET,
            rulingTemplate = RulingTemplate.LINED,
            sortOrder = 0,
            isFavorite = false,
            createdAtMillis = 100L,
            updatedAtMillis = 100L
        )
        val page = Page("p0", "nb1", 0, "", 1600, 2260, "", false, null, 100L, 100L)

        val notebookRepo = object : NotebookRepository {
            override fun observeNotebooks(): Flow<List<Notebook>> = flowOf(listOf(notebook))
            override fun observeNotebook(notebookId: String): Flow<Notebook?> = flowOf(notebook)
            override suspend fun getNotebook(notebookId: String): Notebook? = notebook
            override suspend fun createNotebook(title: String, coverColorArgb: Long, coverTexture: CoverTexture, logoUri: String?, paperStyle: PaperStyle, rulingTemplate: RulingTemplate) = notebook
            override suspend fun updateNotebook(notebook: Notebook) {}
            override suspend fun renameNotebook(notebookId: String, title: String) {}
            override suspend fun duplicateNotebook(notebookId: String, copySuffix: String) = null
            override suspend fun deleteNotebook(notebookId: String) {}
            override suspend fun toggleFavorite(notebookId: String) {}
            override suspend fun reorderNotebooks(orderedNotebookIds: List<String>) {}
        }

        val pageRepo = object : PageRepository {
            override fun observePages(notebookId: String) = flowOf(listOf(page))
            override fun observePagesWithContent(notebookId: String) =
                flowOf(listOf(PageWithContent(page, listOf(storedStroke), emptyList())))
            override fun observePageContent(pageId: String) = flowOf(null)
            override suspend fun getPageContent(pageId: String) = null
            override suspend fun getOrCreatePageAt(notebookId: String, pageIndex: Int) = page
            override suspend fun appendPage(notebookId: String) = page
            override suspend fun updatePageTitle(pageId: String, title: String) {}
            override suspend fun saveStroke(stroke: StoredStroke) {}
            override suspend fun deleteStrokes(pageId: String, strokeIds: List<String>) {}
            override suspend fun replacePageStrokes(pageId: String, strokes: List<StoredStroke>) {}
            override suspend fun updateStrokesColor(pageId: String, strokeIds: List<String>, colorArgb: Long) {}
            override suspend fun addEmbed(embed: com.inknotebook.core.data.model.PageEmbed) {}
            override suspend fun updateEmbedBounds(embedId: String, pageId: String, x: Float, y: Float, width: Float, height: Float) {}
            override suspend fun deleteEmbed(embedId: String, pageId: String) {}
            override suspend fun markPageOcrDirty(pageId: String) {}
            override suspend fun markNotebookOcrDirty(notebookId: String) {}
            override suspend fun updatePageOcrResult(pageId: String, ocrText: String, updatedAtMillis: Long) {}
            override suspend fun getOcrDirtyPages() = emptyList<Page>()
        }

        val exporter = PdfNotebookExporter(
            context = context,
            notebookRepository = notebookRepo,
            pageRepository = pageRepo,
            pageLayerDrawer = AndroidPdfPageLayerDrawer(serializer, brushProvider),
            documentFactory = AndroidPdfDocumentFactory()
        )
        val res = exporter.exportToCacheFile("nb1")
        val file = res.outputFile!!
        assertTrue(file.exists())

        ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { renderer ->
                assertEquals(1, renderer.pageCount)
            }
        }
        file.delete()
    }
}
