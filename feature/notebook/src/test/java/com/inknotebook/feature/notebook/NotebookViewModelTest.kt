package com.inknotebook.feature.notebook

import android.content.Context
import com.inknotebook.core.data.model.AppSettings
import com.inknotebook.core.data.model.CoverTexture
import com.inknotebook.core.data.model.InkColorPalette
import com.inknotebook.core.data.model.Notebook
import com.inknotebook.core.data.model.NotebookToolMode
import com.inknotebook.core.data.model.Page
import com.inknotebook.core.data.model.PaperStyle
import com.inknotebook.core.data.model.PenPresets
import com.inknotebook.core.data.model.RulingTemplate
import com.inknotebook.core.data.ocr.OcrIndexScheduler
import com.inknotebook.core.data.preferences.UserPreferencesRepository
import com.inknotebook.core.data.repository.NotebookRepository
import com.inknotebook.core.data.repository.PageRepository
import com.inknotebook.core.data.serialization.StrokeSerializer
import com.inknotebook.core.inkrendering.brush.BrushPresetProvider
import com.inknotebook.core.input.NotebookGestureAction
import com.inknotebook.core.pagecurl.PageTurnSoundIds
import com.inknotebook.core.pdfexport.PdfExportResult
import com.inknotebook.core.pdfexport.PdfExporter
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class NotebookViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var context: Context
    private lateinit var notebookRepository: NotebookRepository
    private lateinit var pageRepository: PageRepository
    private lateinit var prefsRepository: UserPreferencesRepository
    private lateinit var strokeSerializer: StrokeSerializer
    private lateinit var brushPresetProvider: BrushPresetProvider
    private lateinit var ocrIndexScheduler: OcrIndexScheduler
    private lateinit var pdfExporter: PdfExporter
    private val soundIds = PageTurnSoundIds(0, 0)

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        context = mockk(relaxed = true)
        notebookRepository = mockk(relaxed = true)
        pageRepository = mockk(relaxed = true)
        prefsRepository = mockk(relaxed = true)
        strokeSerializer = mockk(relaxed = true)
        brushPresetProvider = mockk(relaxed = true)
        ocrIndexScheduler = mockk(relaxed = true)
        pdfExporter = mockk(relaxed = true)

        every { prefsRepository.settings } returns flowOf(AppSettings())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `switching preset and color updates tool state on the fly`() = runTest {
        val vm = NotebookViewModel(
            context, notebookRepository, pageRepository, prefsRepository, strokeSerializer, brushPresetProvider, ocrIndexScheduler, pdfExporter, soundIds
        )
        val calligraphy = PenPresets.byId("fountain_calligraphy")
        val cobalt = InkColorPalette.options[1].argb

        vm.selectToolMode(NotebookToolMode.ERASER)
        assertEquals(NotebookToolMode.ERASER, vm.uiState.value.activeToolMode)

        vm.selectPreset(calligraphy)
        vm.selectColor(cobalt)

        assertEquals(NotebookToolMode.PEN, vm.uiState.value.activeToolMode)
        assertEquals(calligraphy, vm.uiState.value.selectedPreset)
        assertEquals(cobalt, vm.uiState.value.selectedColorArgb)
    }

    @Test
    fun `top edge reveal gesture restores hidden toolbar`() = runTest {
        val vm = NotebookViewModel(
            context, notebookRepository, pageRepository, prefsRepository, strokeSerializer, brushPresetProvider, ocrIndexScheduler, pdfExporter, soundIds
        )
        assertTrue(vm.uiState.value.toolbarVisible)

        vm.toggleToolbarVisibility()
        assertFalse(vm.uiState.value.toolbarVisible)

        vm.onGestureAction(NotebookGestureAction.RevealToolbar)
        assertTrue(vm.uiState.value.toolbarVisible)
    }

    @Test
    fun `loads notebook pages and delegates sensitivity sliders to preferences`() = runTest {
        val nb = Notebook(
            id = "nb1",
            title = "Тест",
            coverColorArgb = 0xFF254D3E,
            coverTexture = CoverTexture.CLASSIC_LEATHER,
            logoUri = null,
            paperStyle = PaperStyle.OFFSET,
            rulingTemplate = RulingTemplate.LINED,
            sortOrder = 0,
            isFavorite = false,
            createdAtMillis = 1L,
            updatedAtMillis = 1L
        )
        val page0 = Page("p0", "nb1", 0, "", 1600, 2260, "", false, null, 1L, 1L)
        every { notebookRepository.observeNotebook("nb1") } returns MutableStateFlow(nb)
        every { pageRepository.observePages("nb1") } returns MutableStateFlow(listOf(page0))
        every { pageRepository.observePageContent("p0") } returns MutableStateFlow(null)

        val vm = NotebookViewModel(
            context, notebookRepository, pageRepository, prefsRepository, strokeSerializer, brushPresetProvider, ocrIndexScheduler, pdfExporter, soundIds
        )
        vm.loadNotebook("nb1")
        advanceUntilIdle()

        assertEquals("nb1", vm.uiState.value.notebook?.id)
        assertEquals(1, vm.uiState.value.pages.size)

        vm.setPressureSensitivity(1.5f)
        vm.setThicknessScale(1.2f)
        coEvery { ocrIndexScheduler.reindexNotebookNow("nb1") } returns 1
        coEvery { pdfExporter.exportToCacheFile("nb1") } returns PdfExportResult(pageCount = 1)
        vm.reindexCurrentNotebookOcr()
        vm.exportPdfToCacheFile {}
        advanceUntilIdle()

        coVerify { prefsRepository.setPressureSensitivity(1.5f) }
        coVerify { prefsRepository.setThicknessScale(1.2f) }
        coVerify { ocrIndexScheduler.reindexNotebookNow("nb1") }
        coVerify { pdfExporter.exportToCacheFile("nb1") }
    }

    @Test
    fun `page content loads once instead of re-collecting Room flow while editing`() = runTest {
        val nb = Notebook(
            id = "nb1",
            title = "Тест",
            coverColorArgb = 0xFF254D3E,
            coverTexture = CoverTexture.CLASSIC_LEATHER,
            logoUri = null,
            paperStyle = PaperStyle.OFFSET,
            rulingTemplate = RulingTemplate.LINED,
            sortOrder = 0,
            isFavorite = false,
            createdAtMillis = 1L,
            updatedAtMillis = 1L
        )
        val page0 = Page("p0", "nb1", 0, "", 1600, 2260, "", false, null, 1L, 1L)
        every { notebookRepository.observeNotebook("nb1") } returns MutableStateFlow(nb)
        every { pageRepository.observePages("nb1") } returns MutableStateFlow(listOf(page0))
        coEvery { pageRepository.getPageContent("p0") } returns com.inknotebook.core.data.model.PageWithContent(
            page = page0,
            strokes = emptyList(),
            embeds = emptyList()
        )

        val vm = NotebookViewModel(
            context, notebookRepository, pageRepository, prefsRepository, strokeSerializer, brushPresetProvider, ocrIndexScheduler, pdfExporter, soundIds
        )
        vm.loadNotebook("nb1")
        advanceUntilIdle()

        coVerify(exactly = 1) { pageRepository.getPageContent("p0") }
        assertEquals(0, vm.uiState.value.currentPageStrokes.size)
    }
}
