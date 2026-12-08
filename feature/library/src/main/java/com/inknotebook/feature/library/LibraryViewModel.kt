package com.inknotebook.feature.library

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.inknotebook.core.data.model.AppSettings
import com.inknotebook.core.data.model.CoverColorPalette
import com.inknotebook.core.data.model.CoverTexture
import com.inknotebook.core.data.model.Notebook
import com.inknotebook.core.data.model.NotebookSearchHit
import com.inknotebook.core.data.model.PaperStyle
import com.inknotebook.core.data.model.RulingTemplate
import com.inknotebook.core.data.model.SearchQuery
import com.inknotebook.core.data.model.ThemeMode
import com.inknotebook.core.data.ocr.DigitalInkModelManager
import com.inknotebook.core.data.ocr.OcrModelStatus
import com.inknotebook.core.data.preferences.UserPreferencesRepository
import com.inknotebook.core.data.repository.NotebookRepository
import com.inknotebook.core.data.repository.SearchRepository
import com.inknotebook.core.pdfexport.PdfExporter
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

enum class DateFilterPreset(val labelRu: String, val daysBack: Int?) {
    ALL("Все даты", null),
    TODAY("Сегодня", 1),
    WEEK("7 дней", 7),
    MONTH("30 дней", 30)
}

enum class LibraryLayoutMode {
    GRID,
    LIST
}

data class LibraryUiState(
    val notebooks: List<Notebook> = emptyList(),
    val layoutMode: LibraryLayoutMode = LibraryLayoutMode.GRID,
    val searchText: String = "",
    val dateFilter: DateFilterPreset = DateFilterPreset.ALL,
    val searchHits: List<NotebookSearchHit> = emptyList(),
    val isSearchActive: Boolean = false,
    val settings: AppSettings = AppSettings(),
    val ocrStatus: OcrModelStatus = OcrModelStatus(russianDownloaded = false, englishDownloaded = false),
    val isDownloadingOcrModels: Boolean = false,
    val showSettingsDialog: Boolean = false,
    val showCreateDialog: Boolean = false,
    val renameTarget: Notebook? = null,
    val deleteTarget: Notebook? = null,
    val pendingExportNotebook: Notebook? = null,
    val statusMessage: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class LibraryViewModel @Inject constructor(
    private val notebookRepository: NotebookRepository,
    private val searchRepository: SearchRepository,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val modelManager: DigitalInkModelManager,
    private val pdfExporter: PdfExporter
) : ViewModel() {

    private val _uiState = MutableStateFlow(LibraryUiState())
    val uiState: StateFlow<LibraryUiState> = _uiState.asStateFlow()

    private val queryFlow = MutableStateFlow(SearchQuery())

    init {
        viewModelScope.launch {
            combine(
                notebookRepository.observeNotebooks(),
                userPreferencesRepository.settings
            ) { notebooks, settings ->
                notebooks to settings
            }.collect { (notebooks, settings) ->
                _uiState.update { state ->
                    state.copy(
                        notebooks = notebooks.sortedWith(
                            compareByDescending<Notebook> { it.isFavorite }.thenBy { it.sortOrder }
                        ),
                        settings = settings
                    )
                }
            }
        }

        viewModelScope.launch {
            queryFlow.flatMapLatest { query ->
                if (query.isEmpty) flowOf(emptyList()) else searchRepository.observeSearch(query)
            }.collect { hits ->
                _uiState.update { it.copy(searchHits = hits) }
            }
        }

        refreshOcrStatus()
    }

    fun toggleLayoutMode() {
        _uiState.update {
            val next = if (it.layoutMode == LibraryLayoutMode.GRID) LibraryLayoutMode.LIST else LibraryLayoutMode.GRID
            it.copy(layoutMode = next)
        }
    }

    fun updateSearchText(text: String) {
        val currentFilter = _uiState.value.dateFilter
        _uiState.update { it.copy(searchText = text) }
        publishQuery(text, currentFilter)
    }

    fun selectDateFilter(preset: DateFilterPreset) {
        _uiState.update { it.copy(dateFilter = preset) }
        publishQuery(_uiState.value.searchText, preset)
    }

    private fun publishQuery(text: String, preset: DateFilterPreset) {
        val now = System.currentTimeMillis()
        val fromMillis = preset.daysBack?.let { days ->
            now - days.toLong() * 24L * 60L * 60L * 1000L
        }
        val query = SearchQuery(
            text = text,
            createdFromMillis = null,
            updatedFromMillis = fromMillis
        )
        _uiState.update { it.copy(isSearchActive = !query.isEmpty) }
        queryFlow.value = query
    }

    fun openCreateDialog() {
        _uiState.update { it.copy(showCreateDialog = true) }
    }

    fun dismissCreateDialog() {
        _uiState.update { it.copy(showCreateDialog = false) }
    }

    fun createNotebook(
        title: String,
        coverColorArgb: Long = CoverColorPalette.defaultColor.argb,
        coverTexture: CoverTexture = CoverTexture.CLASSIC_LEATHER,
        paperStyle: PaperStyle = PaperStyle.OFFSET,
        rulingTemplate: RulingTemplate = RulingTemplate.LINED,
        onCreated: (Notebook) -> Unit = {}
    ) {
        viewModelScope.launch {
            val created = notebookRepository.createNotebook(
                title = title,
                coverColorArgb = coverColorArgb,
                coverTexture = coverTexture,
                paperStyle = paperStyle,
                rulingTemplate = rulingTemplate
            )
            _uiState.update { it.copy(showCreateDialog = false) }
            onCreated(created)
        }
    }

    fun requestRename(notebook: Notebook) {
        _uiState.update { it.copy(renameTarget = notebook) }
    }

    fun dismissRename() {
        _uiState.update { it.copy(renameTarget = null) }
    }

    fun confirmRename(newTitle: String) {
        val target = _uiState.value.renameTarget ?: return
        val trimmed = newTitle.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            notebookRepository.renameNotebook(target.id, trimmed)
            _uiState.update { it.copy(renameTarget = null) }
        }
    }

    fun duplicateNotebook(notebook: Notebook) {
        viewModelScope.launch {
            val copy = notebookRepository.duplicateNotebook(notebook.id)
            if (copy != null) {
                _uiState.update { it.copy(statusMessage = "Создана копия: ${copy.title}") }
            }
        }
    }

    fun requestDelete(notebook: Notebook) {
        _uiState.update { it.copy(deleteTarget = notebook) }
    }

    fun dismissDelete() {
        _uiState.update { it.copy(deleteTarget = null) }
    }

    fun confirmDelete() {
        val target = _uiState.value.deleteTarget ?: return
        viewModelScope.launch {
            notebookRepository.deleteNotebook(target.id)
            _uiState.update { it.copy(deleteTarget = null, statusMessage = "Блокнот удалён") }
        }
    }

    fun toggleFavorite(notebook: Notebook) {
        viewModelScope.launch {
            notebookRepository.toggleFavorite(notebook.id)
        }
    }

    fun moveNotebook(fromId: String, toId: String) {
        if (fromId == toId) return
        val current = _uiState.value.notebooks.toMutableList()
        val fromIndex = current.indexOfFirst { it.id == fromId }
        val toIndex = current.indexOfFirst { it.id == toId }
        if (fromIndex < 0 || toIndex < 0) return

        val item = current.removeAt(fromIndex)
        current.add(toIndex, item)
        _uiState.update { it.copy(notebooks = current) }

        viewModelScope.launch {
            notebookRepository.reorderNotebooks(current.map { it.id })
        }
    }

    fun setPendingPdfExportNotebook(notebook: Notebook) {
        _uiState.update { it.copy(pendingExportNotebook = notebook) }
    }

    fun exportNotebookToUri(destinationUri: Uri) {
        val target = _uiState.value.pendingExportNotebook ?: return
        _uiState.update { it.copy(pendingExportNotebook = null) }
        viewModelScope.launch {
            runCatching {
                pdfExporter.exportToUri(target.id, destinationUri)
            }.onSuccess { result ->
                _uiState.update {
                    it.copy(statusMessage = "PDF сохранён (${result.pageCount} стр.)")
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(statusMessage = "Ошибка экспорта PDF: ${err.message ?: "неизвестно"}")
                }
            }
        }
    }

    fun shareNotebookAsPdf(notebook: Notebook, onReady: (File) -> Unit) {
        viewModelScope.launch {
            runCatching {
                pdfExporter.exportToCacheFile(notebook.id)
            }.onSuccess { result ->
                val file = result.outputFile
                if (file != null) {
                    onReady(file)
                } else {
                    _uiState.update { it.copy(statusMessage = "Не удалось подготовить PDF") }
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(statusMessage = "Ошибка экспорта PDF: ${err.message ?: "неизвестно"}")
                }
            }
        }
    }

    fun openSettings() {
        refreshOcrStatus()
        _uiState.update { it.copy(showSettingsDialog = true) }
    }

    fun dismissSettings() {
        _uiState.update { it.copy(showSettingsDialog = false) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            userPreferencesRepository.setThemeMode(mode)
        }
    }

    fun setPageTurnSoundEnabled(enabled: Boolean) {
        viewModelScope.launch {
            userPreferencesRepository.setPageTurnSoundEnabled(enabled)
        }
    }

    fun setAnimationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            userPreferencesRepository.setAnimationsEnabled(enabled)
        }
    }

    fun refreshOcrStatus() {
        viewModelScope.launch {
            val status = modelManager.getModelStatus()
            _uiState.update { it.copy(ocrStatus = status) }
        }
    }

    fun downloadOcrModels() {
        if (_uiState.value.isDownloadingOcrModels) return
        _uiState.update { it.copy(isDownloadingOcrModels = true) }
        viewModelScope.launch {
            val status = modelManager.ensureModelsDownloaded(wifiOnly = false)
            _uiState.update {
                it.copy(
                    ocrStatus = status,
                    isDownloadingOcrModels = false,
                    statusMessage = if (status.anyReady) {
                        "Офлайн-модели OCR готовы"
                    } else {
                        "Не удалось скачать модели OCR (нужно подключение один раз)"
                    }
                )
            }
        }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }
}
