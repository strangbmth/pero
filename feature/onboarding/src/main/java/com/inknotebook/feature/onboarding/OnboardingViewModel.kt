package com.inknotebook.feature.onboarding

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.inknotebook.core.data.model.CoverColorPalette
import com.inknotebook.core.data.model.CoverTexture
import com.inknotebook.core.data.model.PaperStyle
import com.inknotebook.core.data.model.RulingTemplate
import com.inknotebook.core.data.preferences.UserPreferencesRepository
import com.inknotebook.core.data.repository.NotebookRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import javax.inject.Inject

enum class OnboardingStep(val index: Int) {
    WELCOME(0),
    COVER_SETUP(1),
    PAPER_AND_RULING(2),
    READY(3)
}

data class OnboardingUiState(
    val step: OnboardingStep = OnboardingStep.WELCOME,
    val title: String = "Мой блокнот",
    val coverColorArgb: Long = CoverColorPalette.defaultColor.argb,
    val coverTexture: CoverTexture = CoverTexture.CLASSIC_LEATHER,
    val logoUri: String? = null,
    val paperStyle: PaperStyle = PaperStyle.OFFSET,
    val rulingTemplate: RulingTemplate = RulingTemplate.LINED,
    val pageTurnSoundEnabled: Boolean = true,
    val animationsEnabled: Boolean = true,
    val isCreating: Boolean = false
)

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val notebookRepository: NotebookRepository,
    private val userPreferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(OnboardingUiState())
    val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            userPreferencesRepository.settings.collect { settings ->
                _uiState.update {
                    it.copy(
                        pageTurnSoundEnabled = settings.pageTurnSoundEnabled,
                        animationsEnabled = settings.animationsEnabled
                    )
                }
            }
        }
    }

    fun setPageTurnSoundEnabled(enabled: Boolean) {
        _uiState.update { it.copy(pageTurnSoundEnabled = enabled) }
        viewModelScope.launch {
            userPreferencesRepository.setPageTurnSoundEnabled(enabled)
        }
    }

    fun setAnimationsEnabled(enabled: Boolean) {
        _uiState.update { it.copy(animationsEnabled = enabled) }
        viewModelScope.launch {
            userPreferencesRepository.setAnimationsEnabled(enabled)
        }
    }

    fun nextStep() {
        _uiState.update { state ->
            val nextIndex = (state.step.index + 1).coerceAtMost(OnboardingStep.READY.index)
            state.copy(step = OnboardingStep.entries[nextIndex])
        }
    }

    fun previousStep() {
        _uiState.update { state ->
            val prevIndex = (state.step.index - 1).coerceAtLeast(OnboardingStep.WELCOME.index)
            state.copy(step = OnboardingStep.entries[prevIndex])
        }
    }

    fun updateTitle(title: String) {
        _uiState.update { it.copy(title = title) }
    }

    fun selectCoverColor(colorArgb: Long) {
        _uiState.update { it.copy(coverColorArgb = colorArgb) }
    }

    fun selectCoverTexture(texture: CoverTexture) {
        _uiState.update { it.copy(coverTexture = texture) }
    }

    fun clearLogo() {
        _uiState.update { it.copy(logoUri = null) }
    }

    fun importCoverLogo(sourceUri: Uri) {
        viewModelScope.launch {
            val savedPath = withContext(Dispatchers.IO) {
                runCatching {
                    val dir = File(appContext.filesDir, "covers").apply { mkdirs() }
                    val target = File(dir, "logo_${UUID.randomUUID()}.img")
                    appContext.contentResolver.openInputStream(sourceUri)?.use { input ->
                        target.outputStream().use { output -> input.copyTo(output) }
                    } ?: return@runCatching null
                    target.absolutePath
                }.getOrNull()
            }
            if (savedPath != null) {
                _uiState.update { it.copy(logoUri = savedPath) }
            }
        }
    }

    fun selectPaperStyle(style: PaperStyle) {
        _uiState.update { it.copy(paperStyle = style) }
    }

    fun selectRulingTemplate(template: RulingTemplate) {
        _uiState.update { it.copy(rulingTemplate = template) }
    }

    fun skipPaperToDefaultsAndFinish() {
        _uiState.update {
            it.copy(
                paperStyle = PaperStyle.OFFSET,
                rulingTemplate = RulingTemplate.LINED,
                step = OnboardingStep.READY
            )
        }
    }

    fun completeOnboarding(onCreated: (notebookId: String) -> Unit) {
        val current = _uiState.value
        if (current.isCreating) return
        _uiState.update { it.copy(isCreating = true) }

        viewModelScope.launch {
            val created = notebookRepository.createNotebook(
                title = current.title.trim().ifEmpty { "Мой блокнот" },
                coverColorArgb = current.coverColorArgb,
                coverTexture = current.coverTexture,
                logoUri = current.logoUri,
                paperStyle = current.paperStyle,
                rulingTemplate = current.rulingTemplate
            )
            userPreferencesRepository.setOnboardingCompleted(true)
            _uiState.update { it.copy(isCreating = false) }
            onCreated(created.id)
        }
    }
}
