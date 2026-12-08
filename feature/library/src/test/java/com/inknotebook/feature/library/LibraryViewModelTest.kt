package com.inknotebook.feature.library

import com.inknotebook.core.data.model.AppSettings
import com.inknotebook.core.data.model.CoverTexture
import com.inknotebook.core.data.model.Notebook
import com.inknotebook.core.data.model.NotebookSearchHit
import com.inknotebook.core.data.model.PaperStyle
import com.inknotebook.core.data.model.RulingTemplate
import com.inknotebook.core.data.model.SearchMatchSource
import com.inknotebook.core.data.model.ThemeMode
import com.inknotebook.core.data.ocr.DigitalInkModelManager
import com.inknotebook.core.data.ocr.OcrModelStatus
import com.inknotebook.core.data.preferences.UserPreferencesRepository
import com.inknotebook.core.data.repository.NotebookRepository
import com.inknotebook.core.data.repository.SearchRepository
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LibraryViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var notebookRepository: NotebookRepository
    private lateinit var searchRepository: SearchRepository
    private lateinit var prefsRepository: UserPreferencesRepository
    private lateinit var modelManager: DigitalInkModelManager
    private lateinit var pdfExporter: PdfExporter
    private lateinit var notebooksFlow: MutableStateFlow<List<Notebook>>

    private val nb1 = Notebook(
        id = "nb-1",
        title = "Математика",
        coverColorArgb = 0xFF254D3E,
        coverTexture = CoverTexture.CLASSIC_LEATHER,
        logoUri = null,
        paperStyle = PaperStyle.OFFSET,
        rulingTemplate = RulingTemplate.GRID,
        sortOrder = 0,
        isFavorite = false,
        createdAtMillis = 100L,
        updatedAtMillis = 200L
    )
    private val nb2 = Notebook(
        id = "nb-2",
        title = "Проект",
        coverColorArgb = 0xFF6B2D36,
        coverTexture = CoverTexture.LINEN_FABRIC,
        logoUri = null,
        paperStyle = PaperStyle.COATED,
        rulingTemplate = RulingTemplate.LINED,
        sortOrder = 1,
        isFavorite = true,
        createdAtMillis = 100L,
        updatedAtMillis = 300L
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        notebooksFlow = MutableStateFlow(listOf(nb1, nb2))
        notebookRepository = mockk(relaxed = true)
        searchRepository = mockk(relaxed = true)
        prefsRepository = mockk(relaxed = true)
        modelManager = mockk(relaxed = true)
        pdfExporter = mockk(relaxed = true)

        every { notebookRepository.observeNotebooks() } returns notebooksFlow
        every { prefsRepository.settings } returns flowOf(AppSettings())
        coEvery { modelManager.getModelStatus() } returns OcrModelStatus(russianDownloaded = true, englishDownloaded = false)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `favorites appear first and search queries ocr hits`() = runTest {
        val hit = NotebookSearchHit(
            notebook = nb1,
            pageId = "p-2",
            pageIndex = 1,
            matchSource = SearchMatchSource.OCR_TEXT,
            snippet = "Теорема Пифагора"
        )
        every { searchRepository.observeSearch(match { it.text == "Пифагор" }) } returns flowOf(listOf(hit))

        val vm = LibraryViewModel(notebookRepository, searchRepository, prefsRepository, modelManager, pdfExporter)
        advanceUntilIdle()

        // nb2 is favorite so it should be sorted first
        assertEquals(listOf("nb-2", "nb-1"), vm.uiState.value.notebooks.map { it.id })

        vm.updateSearchText("Пифагор")
        advanceUntilIdle()

        assertTrue(vm.uiState.value.isSearchActive)
        assertEquals(1, vm.uiState.value.searchHits.size)
        assertEquals("Теорема Пифагора", vm.uiState.value.searchHits.first().snippet)
    }

    @Test
    fun `rename delete reorder and theme settings delegate to repositories`() = runTest {
        val vm = LibraryViewModel(notebookRepository, searchRepository, prefsRepository, modelManager, pdfExporter)
        advanceUntilIdle()

        vm.requestRename(nb1)
        vm.confirmRename("Геометрия")
        vm.moveNotebook("nb-2", "nb-1")
        vm.setThemeMode(ThemeMode.DARK)
        vm.setPageTurnSoundEnabled(false)
        vm.setAnimationsEnabled(false)
        vm.requestDelete(nb1)
        vm.confirmDelete()
        advanceUntilIdle()

        coVerify { notebookRepository.renameNotebook("nb-1", "Геометрия") }
        coVerify { notebookRepository.reorderNotebooks(listOf("nb-1", "nb-2")) }
        coVerify { prefsRepository.setThemeMode(ThemeMode.DARK) }
        coVerify { prefsRepository.setPageTurnSoundEnabled(false) }
        coVerify { prefsRepository.setAnimationsEnabled(false) }
        coVerify { notebookRepository.deleteNotebook("nb-1") }
    }
}
