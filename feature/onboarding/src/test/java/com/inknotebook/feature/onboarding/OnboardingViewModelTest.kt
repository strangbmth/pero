package com.inknotebook.feature.onboarding

import android.content.Context
import com.inknotebook.core.data.model.AppSettings
import com.inknotebook.core.data.model.CoverColorPalette
import com.inknotebook.core.data.model.CoverTexture
import com.inknotebook.core.data.model.Notebook
import com.inknotebook.core.data.model.PaperStyle
import com.inknotebook.core.data.model.RulingTemplate
import com.inknotebook.core.data.preferences.UserPreferencesRepository
import com.inknotebook.core.data.repository.NotebookRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class OnboardingViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var context: Context
    private lateinit var notebookRepository: NotebookRepository
    private lateinit var prefsRepository: UserPreferencesRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        context = mockk(relaxed = true)
        notebookRepository = mockk(relaxed = true)
        prefsRepository = mockk(relaxed = true)
        every { prefsRepository.settings } returns flowOf(AppSettings())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `wizard steps advance and skip applies default offset lined paper`() = runTest {
        val vm = OnboardingViewModel(context, notebookRepository, prefsRepository)
        assertEquals(OnboardingStep.WELCOME, vm.uiState.value.step)

        vm.nextStep()
        assertEquals(OnboardingStep.COVER_SETUP, vm.uiState.value.step)

        vm.updateTitle("Личный дневник")
        vm.selectCoverTexture(CoverTexture.KRAFT_CARD)
        vm.nextStep()
        assertEquals(OnboardingStep.PAPER_AND_RULING, vm.uiState.value.step)

        vm.selectPaperStyle(PaperStyle.KRAFT)
        vm.selectRulingTemplate(RulingTemplate.GRID)
        vm.skipPaperToDefaultsAndFinish()

        assertEquals(OnboardingStep.READY, vm.uiState.value.step)
        assertEquals(PaperStyle.OFFSET, vm.uiState.value.paperStyle)
        assertEquals(RulingTemplate.LINED, vm.uiState.value.rulingTemplate)
    }

    @Test
    fun `completeOnboarding creates notebook and marks onboarding completed`() = runTest {
        val expectedNotebook = Notebook(
            id = "nb-first",
            title = "Мой первый блокнот",
            coverColorArgb = CoverColorPalette.options[0].argb,
            coverTexture = CoverTexture.MINIMAL_MATTE,
            logoUri = null,
            paperStyle = PaperStyle.COATED,
            rulingTemplate = RulingTemplate.PLANNER,
            sortOrder = 1,
            isFavorite = false,
            createdAtMillis = 100L,
            updatedAtMillis = 100L
        )
        coEvery {
            notebookRepository.createNotebook(
                title = "Мой первый блокнот",
                coverColorArgb = CoverColorPalette.options[0].argb,
                coverTexture = CoverTexture.MINIMAL_MATTE,
                logoUri = null,
                paperStyle = PaperStyle.COATED,
                rulingTemplate = RulingTemplate.PLANNER
            )
        } returns expectedNotebook

        val vm = OnboardingViewModel(context, notebookRepository, prefsRepository)
        vm.updateTitle("Мой первый блокнот")
        vm.selectCoverColor(CoverColorPalette.options[0].argb)
        vm.selectCoverTexture(CoverTexture.MINIMAL_MATTE)
        vm.selectPaperStyle(PaperStyle.COATED)
        vm.selectRulingTemplate(RulingTemplate.PLANNER)

        var navigatedId: String? = null
        vm.completeOnboarding { navigatedId = it }
        advanceUntilIdle()

        vm.setPageTurnSoundEnabled(false)
        vm.setAnimationsEnabled(false)
        advanceUntilIdle()

        assertEquals("nb-first", navigatedId)
        coVerify { prefsRepository.setOnboardingCompleted(true) }
        coVerify { prefsRepository.setPageTurnSoundEnabled(false) }
        coVerify { prefsRepository.setAnimationsEnabled(false) }
    }
}
