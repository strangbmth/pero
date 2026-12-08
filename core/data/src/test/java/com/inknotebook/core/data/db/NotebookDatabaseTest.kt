package com.inknotebook.core.data.db

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.inknotebook.core.data.model.CoverTexture
import com.inknotebook.core.data.model.EmbedType
import com.inknotebook.core.data.model.PageEmbed
import com.inknotebook.core.data.model.PaperStyle
import com.inknotebook.core.data.model.RulingTemplate
import com.inknotebook.core.data.model.SearchMatchSource
import com.inknotebook.core.data.model.SearchQuery
import com.inknotebook.core.data.model.StoredStroke
import com.inknotebook.core.data.repository.RoomNotebookRepository
import com.inknotebook.core.data.repository.RoomPageRepository
import com.inknotebook.core.data.repository.RoomSearchRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class NotebookDatabaseTest {

    private lateinit var db: InkNotebookDatabase
    private lateinit var notebookRepo: RoomNotebookRepository
    private lateinit var pageRepo: RoomPageRepository
    private lateinit var searchRepo: RoomSearchRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, InkNotebookDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        notebookRepo = RoomNotebookRepository(
            database = db,
            notebookDao = db.notebookDao(),
            pageDao = db.pageDao(),
            strokeDao = db.strokeDao(),
            pageEmbedDao = db.pageEmbedDao()
        )
        pageRepo = RoomPageRepository(
            database = db,
            notebookDao = db.notebookDao(),
            pageDao = db.pageDao(),
            strokeDao = db.strokeDao(),
            pageEmbedDao = db.pageEmbedDao()
        )
        searchRepo = RoomSearchRepository(
            notebookDao = db.notebookDao(),
            pageDao = db.pageDao()
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `creating notebook initializes page zero and supports strokes and duplication`() = runTest {
        val notebook = notebookRepo.createNotebook(
            title = "Конспект по физике",
            coverColorArgb = 0xFF254D3E,
            coverTexture = CoverTexture.LINEN_FABRIC,
            paperStyle = PaperStyle.OFFSET,
            rulingTemplate = RulingTemplate.GRID
        )

        val pages = pageRepo.observePages(notebook.id).first()
        assertEquals(1, pages.size)
        assertEquals(0, pages[0].pageIndex)

        val page0 = pages[0]
        val payload = byteArrayOf(1, 2, 3, 4, 5)
        pageRepo.saveStroke(
            StoredStroke(
                id = "s1",
                pageId = page0.id,
                orderIndex = -1,
                brushPresetId = "gel_classic",
                colorArgb = 0xFF1A1B1E,
                sizePx = 4.2f,
                pressureSensitivity = 1.0f,
                thicknessScale = 1.0f,
                inputBatchBytes = payload,
                createdAtMillis = 1000L
            )
        )
        pageRepo.addEmbed(
            PageEmbed(
                id = "e1",
                pageId = page0.id,
                type = EmbedType.IMAGE,
                uri = "content://media/1",
                pdfPageIndex = 0,
                x = 100f,
                y = 200f,
                width = 400f,
                height = 300f,
                zOrder = -1,
                createdAtMillis = 1000L
            )
        )

        val content = pageRepo.getPageContent(page0.id)
        assertNotNull(content)
        assertTrue(content!!.page.ocrDirty)
        assertEquals(1, content.strokes.size)
        assertEquals(1, content.embeds.size)
        assertTrue(content.strokes[0].inputBatchBytes.contentEquals(payload))

        val copy = notebookRepo.duplicateNotebook(notebook.id)
        assertNotNull(copy)
        assertEquals("Конспект по физике (копия)", copy!!.title)
        val copiedPages = pageRepo.observePagesWithContent(copy.id).first()
        assertEquals(1, copiedPages.size)
        assertEquals(1, copiedPages[0].strokes.size)
        assertEquals(1, copiedPages[0].embeds.size)

        notebookRepo.deleteNotebook(notebook.id)
        assertNull(notebookRepo.getNotebook(notebook.id))
        assertNull(pageRepo.getPageContent(page0.id))
    }

    @Test
    fun `search matches notebook title, page title, ocr text, and date range`() = runTest {
        val nb = notebookRepo.createNotebook(title = "Дневник идей")
        val page0 = pageRepo.observePages(nb.id).first().first()
        pageRepo.updatePageTitle(page0.id, "Архитектура заметок")
        pageRepo.updatePageOcrResult(page0.id, "Закон Ома и кинематика твёрдого тела", 5000L)

        val titleHits = searchRepo.search(SearchQuery(text = "Дневник"))
        assertTrue(titleHits.any { it.matchSource == SearchMatchSource.NOTEBOOK_TITLE })

        val pageTitleHits = searchRepo.search(SearchQuery(text = "Архитектура"))
        assertTrue(pageTitleHits.any { it.matchSource == SearchMatchSource.PAGE_TITLE })

        val ocrHits = searchRepo.search(SearchQuery(text = "кинематика"))
        assertEquals(1, ocrHits.size)
        assertEquals(SearchMatchSource.OCR_TEXT, ocrHits[0].matchSource)
        assertTrue(ocrHits[0].snippet.contains("кинематика"))

        val futureRangeHits = searchRepo.search(
            SearchQuery(createdFromMillis = nb.createdAtMillis + 10_000L)
        )
        assertTrue(futureRangeHits.isEmpty())

        val matchingRangeHits = searchRepo.search(
            SearchQuery(
                createdFromMillis = nb.createdAtMillis - 1000L,
                createdToMillis = nb.createdAtMillis + 1000L
            )
        )
        assertEquals(1, matchingRangeHits.size)
        assertEquals(SearchMatchSource.DATE, matchingRangeHits[0].matchSource)
    }

    @Test
    fun `reorder notebooks updates persistent sort order`() = runTest {
        val first = notebookRepo.createNotebook("Первый")
        val second = notebookRepo.createNotebook("Второй")
        val third = notebookRepo.createNotebook("Третий")

        notebookRepo.reorderNotebooks(listOf(third.id, first.id, second.id))
        val reordered = notebookRepo.observeNotebooks().first()
        assertEquals(listOf(third.id, first.id, second.id), reordered.map { it.id })
    }
}
