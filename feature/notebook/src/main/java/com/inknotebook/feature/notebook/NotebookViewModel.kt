package com.inknotebook.feature.notebook

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.ink.brush.Brush
import androidx.ink.strokes.Stroke
import androidx.ink.strokes.StrokeInput
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.inknotebook.core.data.model.AppSettings
import com.inknotebook.core.data.model.EmbedType
import com.inknotebook.core.data.model.EraserMode
import com.inknotebook.core.data.model.CoverTexture
import com.inknotebook.core.data.model.InkColorPalette
import com.inknotebook.core.data.model.Notebook
import com.inknotebook.core.data.model.NotebookToolMode
import com.inknotebook.core.data.model.Page
import com.inknotebook.core.data.model.PageEmbed
import com.inknotebook.core.data.model.PaperStyle
import com.inknotebook.core.data.model.PenPreset
import com.inknotebook.core.data.model.PenPresets
import com.inknotebook.core.data.model.RulingTemplate
import com.inknotebook.core.data.model.StoredStroke
import com.inknotebook.core.pdfexport.PdfExporter
import com.inknotebook.core.data.ocr.OcrIndexScheduler
import com.inknotebook.core.data.preferences.UserPreferencesRepository
import com.inknotebook.core.data.repository.NotebookRepository
import com.inknotebook.core.data.repository.PageRepository
import com.inknotebook.core.data.serialization.StrokeSerializer
import com.inknotebook.core.inkrendering.brush.BrushPresetProvider
import com.inknotebook.core.inkrendering.canvas.RenderableStroke
import com.inknotebook.core.inkrendering.canvas.toRenderableStroke
import com.inknotebook.core.inkrendering.tools.EraserEngine
import com.inknotebook.core.inkrendering.tools.LassoClipboard
import com.inknotebook.core.inkrendering.tools.LassoEngine
import com.inknotebook.core.inkrendering.tools.LassoSelectionState
import com.inknotebook.core.inkrendering.tools.PageHistorySnapshot
import com.inknotebook.core.inkrendering.tools.UndoRedoStack
import com.inknotebook.core.input.InputSessionMode
import com.inknotebook.core.input.NotebookGestureAction
import com.inknotebook.core.input.StrokePoint2D
import com.inknotebook.core.input.ZigzagStrikeDetector
import com.inknotebook.core.pagecurl.PageTurnSoundIds
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import javax.inject.Inject
import kotlin.math.hypot

data class NotebookUiState(
    val notebook: Notebook? = null,
    val pages: List<Page> = emptyList(),
    val currentPageIndex: Int = 0,
    val currentPageStrokes: List<RenderableStroke> = emptyList(),
    val currentPageEmbeds: List<PageEmbed> = emptyList(),
    val activeToolMode: NotebookToolMode = NotebookToolMode.PEN,
    val selectedPreset: PenPreset = PenPresets.defaultPreset,
    val selectedColorArgb: Long = InkColorPalette.defaultColorArgb,
    val settings: AppSettings = AppSettings(),
    val lassoSelection: LassoSelectionState = LassoSelectionState(),
    val activeLassoContour: List<StrokePoint2D> = emptyList(),
    val hasClipboard: Boolean = false,
    val showLassoContextMenu: Boolean = false,
    val toolbarVisible: Boolean = true,
    val showToolSettings: Boolean = false,
    val showNotebookSettings: Boolean = false,
    val isReindexingOcr: Boolean = false,
    val isExportingPdf: Boolean = false,
    val statusMessage: String? = null,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val overlayVersion: Int = 0,
    val inputSessionMode: InputSessionMode = InputSessionMode.FINGER_FALLBACK,
    val pageSnapshotsById: Map<String, Pair<List<RenderableStroke>, List<PageEmbed>>> = emptyMap()
) {
    val currentPage: Page? get() = pages.getOrNull(currentPageIndex)
}

@HiltViewModel
class NotebookViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val notebookRepository: NotebookRepository,
    private val pageRepository: PageRepository,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val strokeSerializer: StrokeSerializer,
    private val brushPresetProvider: BrushPresetProvider,
    private val ocrIndexScheduler: OcrIndexScheduler,
    private val pdfExporter: PdfExporter,
    val pageTurnSoundIds: PageTurnSoundIds
) : ViewModel() {

    private val _uiState = MutableStateFlow(NotebookUiState())
    val uiState: StateFlow<NotebookUiState> = _uiState.asStateFlow()

    private val zigzagDetector = ZigzagStrikeDetector()
    private val undoRedoStacks = HashMap<String, UndoRedoStack>()

    private var activeNotebookId: String? = null
    private var loadedPageId: String? = null
    private var notebookObserveJob: Job? = null
    private var pagesObserveJob: Job? = null
    private var pageContentLoadJob: Job? = null
    private val persistenceMutex = Mutex()

    private var cachedStoredStrokes: List<StoredStroke> = emptyList()
    private var clipboard: LassoClipboard? = null

    // Transient tool-gesture state
    private var pendingEraserBeforeSnapshot: PageHistorySnapshot? = null
    private var eraserModifiedDuringDrag: Boolean = false
    private var isDraggingSelection: Boolean = false
    private var pendingDragBeforeSnapshot: PageHistorySnapshot? = null
    private var lastToolPageX: Float = 0f
    private var lastToolPageY: Float = 0f

    init {
        viewModelScope.launch {
            userPreferencesRepository.settings.collect { settings ->
                _uiState.update { it.copy(settings = settings) }
            }
        }
    }

    fun loadNotebook(notebookId: String, initialPageIndex: Int = 0) {
        if (activeNotebookId == notebookId) {
            if (initialPageIndex > 0 && initialPageIndex in _uiState.value.pages.indices) {
                selectPage(initialPageIndex)
            }
            return
        }
        activeNotebookId = notebookId
        _uiState.update { it.copy(currentPageIndex = initialPageIndex.coerceAtLeast(0)) }

        notebookObserveJob?.cancel()
        pagesObserveJob?.cancel()

        notebookObserveJob = viewModelScope.launch {
            val loaded = notebookRepository.getNotebook(notebookId)
            if (loaded == null && notebookId == "default-notebook") {
                val created = notebookRepository.createNotebook("Мой первый блокнот")
                activeNotebookId = created.id
                observeNotebookInternal(created.id)
                return@launch
            }
            observeNotebookInternal(notebookId)
        }
    }

    private fun observeNotebookInternal(notebookId: String) {
        notebookObserveJob = viewModelScope.launch {
            notebookRepository.observeNotebook(notebookId).collect { nb ->
                _uiState.update { it.copy(notebook = nb) }
            }
        }
        pagesObserveJob = viewModelScope.launch {
            pageRepository.observePages(notebookId).collect { pages ->
                val ensuredPages = if (pages.isEmpty()) {
                    listOf(pageRepository.getOrCreatePageAt(notebookId, 0))
                } else {
                    pages
                }
                val prevIndex = _uiState.value.currentPageIndex
                val safeIndex = prevIndex.coerceIn(0, ensuredPages.lastIndex)
                val targetPage = ensuredPages[safeIndex]
                val currentLoadedPageId = _uiState.value.currentPage?.id
                _uiState.update {
                    it.copy(
                        pages = ensuredPages,
                        currentPageIndex = safeIndex
                    )
                }
                if (loadedPageId != targetPage.id) {
                    loadPageContentOnce(targetPage.id)
                }
            }
        }
    }

    fun selectPage(index: Int) {
        val pages = _uiState.value.pages
        if (index !in pages.indices) return
        val target = pages[index]
        _uiState.update {
            it.copy(
                currentPageIndex = index,
                lassoSelection = LassoSelectionState(),
                activeLassoContour = emptyList(),
                showLassoContextMenu = false
            )
        }
        loadPageContentOnce(target.id)
    }

    fun appendPageAndSelect() {
        val notebookId = _uiState.value.notebook?.id ?: return
        viewModelScope.launch {
            val newPage = pageRepository.appendPage(notebookId)
            val newIndex = _uiState.value.pages.indexOfFirst { it.id == newPage.id }
                .takeIf { it >= 0 } ?: _uiState.value.pages.size
            selectPage(newIndex)
        }
    }

    private fun loadPageContentOnce(pageId: String) {
        loadedPageId = pageId
        pageContentLoadJob?.cancel()
        pageContentLoadJob = viewModelScope.launch {
            val content = persistenceMutex.withLock {
                withContext(Dispatchers.IO) {
                    pageRepository.getPageContent(pageId)
                } ?: pageRepository.observePageContent(pageId).firstOrNull()
            } ?: return@launch
            if (loadedPageId != pageId) return@launch
            cachedStoredStrokes = content.strokes
            val renderables = withContext(Dispatchers.Default) {
                content.strokes.map { it.toRenderableStroke(strokeSerializer, brushPresetProvider) }
            }
            if (loadedPageId != pageId) return@launch
            val stack = stackFor(pageId)
            _uiState.update {
                it.copy(
                    currentPageStrokes = renderables,
                    currentPageEmbeds = content.embeds,
                    canUndo = stack.canUndo,
                    canRedo = stack.canRedo,
                    overlayVersion = it.overlayVersion + 1,
                    pageSnapshotsById = it.pageSnapshotsById + (pageId to (renderables to content.embeds))
                )
            }
        }
    }

    fun currentBrush(): Brush {
        val state = _uiState.value
        return brushPresetProvider.createBrush(
            preset = state.selectedPreset,
            colorArgb = state.selectedColorArgb,
            pressureSensitivity = state.settings.pressureSensitivity,
            thicknessScale = state.settings.thicknessScale
        )
    }

    fun updateInputSessionMode(mode: InputSessionMode) {
        if (_uiState.value.inputSessionMode != mode) {
            _uiState.update { it.copy(inputSessionMode = mode) }
        }
    }

    fun selectPreset(preset: PenPreset) {
        _uiState.update {
            it.copy(
                selectedPreset = preset,
                activeToolMode = NotebookToolMode.PEN,
                lassoSelection = LassoSelectionState(),
                showLassoContextMenu = false
            )
        }
    }

    fun selectColor(colorArgb: Long) {
        _uiState.update { it.copy(selectedColorArgb = colorArgb) }
    }

    fun selectToolMode(mode: NotebookToolMode) {
        _uiState.update {
            it.copy(
                activeToolMode = mode,
                lassoSelection = if (mode == NotebookToolMode.LASSO) it.lassoSelection else LassoSelectionState(),
                activeLassoContour = emptyList(),
                showLassoContextMenu = false,
                overlayVersion = it.overlayVersion + 1
            )
        }
    }

    fun toggleToolbarVisibility() {
        _uiState.update { it.copy(toolbarVisible = !it.toolbarVisible) }
    }

    fun setShowToolSettings(visible: Boolean) {
        _uiState.update { it.copy(showToolSettings = visible) }
    }

    fun setEraserMode(mode: EraserMode) {
        viewModelScope.launch { userPreferencesRepository.setEraserMode(mode) }
    }

    fun setPressureSensitivity(value: Float) {
        viewModelScope.launch { userPreferencesRepository.setPressureSensitivity(value) }
    }

    fun setThicknessScale(value: Float) {
        viewModelScope.launch { userPreferencesRepository.setThicknessScale(value) }
    }

    fun onStrokesFinished(finishedStrokes: List<Stroke>) {
        val state = _uiState.value
        val page = state.currentPage ?: return
        if (finishedStrokes.isEmpty()) return

        val beforeSnapshot = PageHistorySnapshot(cachedStoredStrokes, state.currentPageEmbeds)

        val currentRenderables = state.currentPageStrokes.toMutableList()
        val currentStored = cachedStoredStrokes.toMutableList()
        var reusable: StrokeInput? = null
        val now = System.currentTimeMillis()
        var mutatedByStrikeThrough = false

        for (inkStroke in finishedStrokes) {
            val count = inkStroke.inputs.size
            if (count > 0) {
                val tmp = reusable ?: StrokeInput().also { reusable = it }
                val points = ArrayList<StrokePoint2D>(count)
                for (i in 0 until count) {
                    inkStroke.inputs.populate(i, tmp)
                    points += StrokePoint2D(tmp.x, tmp.y, tmp.elapsedTimeMillis)
                }

                val zigzag = zigzagDetector.analyze(points)
                if (zigzag.isStrikeThrough) {
                    val hitIds = EraserEngine.findStrokesIntersectingBox(
                        strokes = currentRenderables,
                        left = zigzag.bounds.left,
                        top = zigzag.bounds.top,
                        right = zigzag.bounds.right,
                        bottom = zigzag.bounds.bottom
                    )
                    if (hitIds.isNotEmpty()) {
                        currentRenderables.removeAll { it.id in hitIds }
                        currentStored.removeAll { it.id in hitIds }
                        mutatedByStrikeThrough = true
                        continue
                    }
                }
            }

            val id = UUID.randomUUID().toString()
            val stored = StoredStroke(
                id = id,
                pageId = page.id,
                orderIndex = currentStored.size,
                brushPresetId = state.selectedPreset.id,
                colorArgb = state.selectedColorArgb,
                sizePx = state.selectedPreset.baseSizePx,
                pressureSensitivity = state.settings.pressureSensitivity,
                thicknessScale = state.settings.thicknessScale,
                inputBatchBytes = strokeSerializer.encode(inkStroke.inputs),
                createdAtMillis = now
            )
            currentStored += stored
            currentRenderables += RenderableStroke(
                id = id,
                brushPresetId = stored.brushPresetId,
                colorArgb = stored.colorArgb,
                sizePx = stored.sizePx,
                pressureSensitivity = stored.pressureSensitivity,
                thicknessScale = stored.thicknessScale,
                stroke = inkStroke
            )
        }

        val afterSnapshot = PageHistorySnapshot(currentStored, state.currentPageEmbeds)
        val stack = stackFor(page.id)
        stack.record(beforeSnapshot, afterSnapshot)
        cachedStoredStrokes = currentStored
        val newlyAdded = if (mutatedByStrikeThrough) emptyList() else currentStored.drop(beforeSnapshot.strokes.size)
        val snapshotCopy = currentStored.toList()

        _uiState.update {
            it.copy(
                currentPageStrokes = currentRenderables,
                canUndo = stack.canUndo,
                canRedo = stack.canRedo,
                overlayVersion = it.overlayVersion + 1,
                pageSnapshotsById = it.pageSnapshotsById + (page.id to (currentRenderables to state.currentPageEmbeds))
            )
        }

        viewModelScope.launch {
            persistenceMutex.withLock {
                if (mutatedByStrikeThrough) {
                    pageRepository.replacePageStrokes(page.id, snapshotCopy)
                } else {
                    for (item in newlyAdded) {
                        pageRepository.saveStroke(item)
                    }
                }
            }
            ocrIndexScheduler.scheduleDebouncedPageIndex(page.id)
        }
    }

    fun onToolStrokeStart(pageX: Float, pageY: Float, isEraserTip: Boolean) {
        val state = _uiState.value
        lastToolPageX = pageX
        lastToolPageY = pageY

        if (isEraserTip || state.activeToolMode == NotebookToolMode.ERASER) {
            pendingEraserBeforeSnapshot = PageHistorySnapshot(cachedStoredStrokes, state.currentPageEmbeds)
            eraserModifiedDuringDrag = false
            applyEraserStep(pageX, pageY)
        } else if (state.activeToolMode == NotebookToolMode.LASSO) {
            if (!state.lassoSelection.isEmpty && state.lassoSelection.containsPoint(pageX, pageY)) {
                isDraggingSelection = true
                pendingDragBeforeSnapshot = PageHistorySnapshot(cachedStoredStrokes, state.currentPageEmbeds)
            } else {
                isDraggingSelection = false
                _uiState.update {
                    it.copy(
                        lassoSelection = LassoSelectionState(),
                        activeLassoContour = listOf(StrokePoint2D(pageX, pageY)),
                        showLassoContextMenu = false,
                        overlayVersion = it.overlayVersion + 1
                    )
                }
            }
        }
    }

    fun onToolStrokeMove(pageX: Float, pageY: Float, isEraserTip: Boolean) {
        val state = _uiState.value
        val dx = pageX - lastToolPageX
        val dy = pageY - lastToolPageY
        lastToolPageX = pageX
        lastToolPageY = pageY

        if (isEraserTip || state.activeToolMode == NotebookToolMode.ERASER) {
            applyEraserStep(pageX, pageY)
        } else if (state.activeToolMode == NotebookToolMode.LASSO) {
            if (isDraggingSelection) {
                translateSelection(dx, dy)
            } else {
                _uiState.update {
                    it.copy(
                        activeLassoContour = it.activeLassoContour + StrokePoint2D(pageX, pageY),
                        overlayVersion = it.overlayVersion + 1
                    )
                }
            }
        }
    }

    fun onToolStrokeEnd(pointsPageSpace: List<StrokePoint2D>, isEraserTip: Boolean) {
        val state = _uiState.value
        val page = state.currentPage ?: return

        if (isEraserTip || state.activeToolMode == NotebookToolMode.ERASER) {
            val before = pendingEraserBeforeSnapshot
            pendingEraserBeforeSnapshot = null
            if (before != null && eraserModifiedDuringDrag) {
                val updatedStored = rebuildStoredStrokes(page.id, state.currentPageStrokes)
                cachedStoredStrokes = updatedStored
                val after = PageHistorySnapshot(updatedStored, state.currentPageEmbeds)
                val stack = stackFor(page.id)
                stack.record(before, after)
                _uiState.update { it.copy(canUndo = stack.canUndo, canRedo = stack.canRedo) }
                viewModelScope.launch {
                    persistenceMutex.withLock {
                        pageRepository.replacePageStrokes(page.id, updatedStored)
                    }
                    ocrIndexScheduler.scheduleDebouncedPageIndex(page.id)
                }
            }
            eraserModifiedDuringDrag = false
            return
        }

        if (state.activeToolMode == NotebookToolMode.LASSO) {
            if (isDraggingSelection) {
                isDraggingSelection = false
                val before = pendingDragBeforeSnapshot
                pendingDragBeforeSnapshot = null
                if (before != null) {
                    val updatedStored = rebuildStoredStrokes(page.id, state.currentPageStrokes)
                    cachedStoredStrokes = updatedStored
                    val after = PageHistorySnapshot(updatedStored, state.currentPageEmbeds)
                    val stack = stackFor(page.id)
                    stack.record(before, after)
                    _uiState.update { it.copy(canUndo = stack.canUndo, canRedo = stack.canRedo) }
                    viewModelScope.launch {
                        persistenceMutex.withLock {
                            pageRepository.replacePageStrokes(page.id, updatedStored)
                            for (embed in state.currentPageEmbeds) {
                                if (embed.id in state.lassoSelection.selectedEmbedIds) {
                                    pageRepository.updateEmbedBounds(
                                        embed.id,
                                        page.id,
                                        embed.x,
                                        embed.y,
                                        embed.width,
                                        embed.height
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                val contour = state.activeLassoContour.ifEmpty { pointsPageSpace }
                val selection = LassoEngine.selectInsideContour(
                    contour = contour,
                    strokes = state.currentPageStrokes,
                    embeds = state.currentPageEmbeds
                )
                _uiState.update {
                    it.copy(
                        lassoSelection = selection,
                        activeLassoContour = emptyList(),
                        overlayVersion = it.overlayVersion + 1
                    )
                }
            }
        }
    }

    fun onGestureAction(action: NotebookGestureAction) {
        val state = _uiState.value
        when (action) {
            NotebookGestureAction.Undo -> undo()
            NotebookGestureAction.Redo -> redo()
            NotebookGestureAction.RevealToolbar -> _uiState.update { it.copy(toolbarVisible = true) }
            is NotebookGestureAction.StylusTap -> {
                if (state.activeToolMode == NotebookToolMode.LASSO &&
                    !state.lassoSelection.containsPoint(action.x, action.y)
                ) {
                    _uiState.update {
                        it.copy(
                            lassoSelection = LassoSelectionState(),
                            showLassoContextMenu = false,
                            overlayVersion = it.overlayVersion + 1
                        )
                    }
                }
            }
            is NotebookGestureAction.StylusLongPress -> {
                if (state.activeToolMode == NotebookToolMode.LASSO &&
                    !state.lassoSelection.isEmpty &&
                    state.lassoSelection.containsPoint(action.x, action.y)
                ) {
                    _uiState.update { it.copy(showLassoContextMenu = true) }
                }
            }
            is NotebookGestureAction.TransformViewport -> {
                if (state.activeToolMode == NotebookToolMode.LASSO && !state.lassoSelection.isEmpty) {
                    transformSelectionInPlace(action.zoomChange, action.rotationDegrees)
                }
            }
            is NotebookGestureAction.PageCurlSwipe,
            is NotebookGestureAction.ToggleZoom -> Unit
        }
    }

    fun undo() {
        val page = _uiState.value.currentPage ?: return
        val snapshot = stackFor(page.id).undo() ?: return
        applyHistorySnapshot(page.id, snapshot)
    }

    fun redo() {
        val page = _uiState.value.currentPage ?: return
        val snapshot = stackFor(page.id).redo() ?: return
        applyHistorySnapshot(page.id, snapshot)
    }

    fun dismissLassoContextMenu() {
        _uiState.update { it.copy(showLassoContextMenu = false) }
    }

    fun copySelection() {
        val state = _uiState.value
        if (state.lassoSelection.isEmpty) return
        val copiedStrokes = cachedStoredStrokes.filter { it.id in state.lassoSelection.selectedStrokeIds }
        val copiedEmbeds = state.currentPageEmbeds.filter { it.id in state.lassoSelection.selectedEmbedIds }
        clipboard = LassoClipboard(copiedStrokes, copiedEmbeds)
        _uiState.update { it.copy(hasClipboard = true, showLassoContextMenu = false) }
    }

    fun cutSelection() {
        copySelection()
        deleteSelection()
    }

    fun deleteSelection() {
        val state = _uiState.value
        val page = state.currentPage ?: return
        if (state.lassoSelection.isEmpty) return

        val before = PageHistorySnapshot(cachedStoredStrokes, state.currentPageEmbeds)
        val remainingRenderables = state.currentPageStrokes.filterNot { it.id in state.lassoSelection.selectedStrokeIds }
        val remainingStored = cachedStoredStrokes.filterNot { it.id in state.lassoSelection.selectedStrokeIds }
        val deletedEmbedIds = state.lassoSelection.selectedEmbedIds
        val remainingEmbeds = state.currentPageEmbeds.filterNot { it.id in deletedEmbedIds }

        val after = PageHistorySnapshot(remainingStored, remainingEmbeds)
        val stack = stackFor(page.id)
        stack.record(before, after)
        cachedStoredStrokes = remainingStored

        _uiState.update {
            it.copy(
                currentPageStrokes = remainingRenderables,
                currentPageEmbeds = remainingEmbeds,
                lassoSelection = LassoSelectionState(),
                showLassoContextMenu = false,
                canUndo = stack.canUndo,
                canRedo = stack.canRedo,
                overlayVersion = it.overlayVersion + 1
            )
        }

        viewModelScope.launch {
            persistenceMutex.withLock {
                pageRepository.replacePageStrokes(page.id, remainingStored)
                for (embedId in deletedEmbedIds) {
                    pageRepository.deleteEmbed(embedId, page.id)
                }
            }
            ocrIndexScheduler.scheduleDebouncedPageIndex(page.id)
        }
    }

    fun recolorSelection(colorArgb: Long) {
        val state = _uiState.value
        val page = state.currentPage ?: return
        val targetIds = state.lassoSelection.selectedStrokeIds
        if (targetIds.isEmpty()) return

        val before = PageHistorySnapshot(cachedStoredStrokes, state.currentPageEmbeds)
        val updatedStored = cachedStoredStrokes.map { s ->
            if (s.id in targetIds) s.copy(colorArgb = colorArgb) else s
        }
        val updatedRenderables = updatedStored.map {
            it.toRenderableStroke(strokeSerializer, brushPresetProvider)
        }
        val after = PageHistorySnapshot(updatedStored, state.currentPageEmbeds)
        val stack = stackFor(page.id)
        stack.record(before, after)
        cachedStoredStrokes = updatedStored

        _uiState.update {
            it.copy(
                currentPageStrokes = updatedRenderables,
                showLassoContextMenu = false,
                canUndo = stack.canUndo,
                canRedo = stack.canRedo,
                overlayVersion = it.overlayVersion + 1
            )
        }

        viewModelScope.launch {
            persistenceMutex.withLock {
                pageRepository.updateStrokesColor(page.id, targetIds.toList(), colorArgb)
            }
        }
    }

    fun pasteClipboard() {
        val state = _uiState.value
        val page = state.currentPage ?: return
        val clip = clipboard ?: return
        if (clip.isEmpty) return

        val offset = 48f
        val now = System.currentTimeMillis()
        val before = PageHistorySnapshot(cachedStoredStrokes, state.currentPageEmbeds)

        val newRenderables = state.currentPageStrokes.toMutableList()
        val newStored = cachedStoredStrokes.toMutableList()
        val newSelectedStrokeIds = HashSet<String>()

        for (s in clip.strokes) {
            val decoded = strokeSerializer.decode(s.inputBatchBytes)
            val shifted = LassoEngine.transformStrokeInputs(decoded, dx = offset, dy = offset)
            val newId = UUID.randomUUID().toString()
            val storedCopy = s.copy(
                id = newId,
                pageId = page.id,
                orderIndex = newStored.size,
                inputBatchBytes = strokeSerializer.encode(shifted),
                createdAtMillis = now
            )
            newStored += storedCopy
            newRenderables += storedCopy.toRenderableStroke(strokeSerializer, brushPresetProvider)
            newSelectedStrokeIds += newId
        }

        val newEmbeds = state.currentPageEmbeds.toMutableList()
        val newSelectedEmbedIds = HashSet<String>()
        for (e in clip.embeds) {
            val newId = UUID.randomUUID().toString()
            val embedCopy = e.copy(
                id = newId,
                pageId = page.id,
                x = e.x + offset,
                y = e.y + offset,
                zOrder = newEmbeds.size,
                createdAtMillis = now
            )
            newEmbeds += embedCopy
            newSelectedEmbedIds += newId
        }

        val selection = LassoEngine.recomputeSelectionBounds(
            LassoSelectionState(newSelectedStrokeIds, newSelectedEmbedIds),
            newRenderables,
            newEmbeds
        )
        val after = PageHistorySnapshot(newStored, newEmbeds)
        val stack = stackFor(page.id)
        stack.record(before, after)
        cachedStoredStrokes = newStored

        _uiState.update {
            it.copy(
                currentPageStrokes = newRenderables,
                currentPageEmbeds = newEmbeds,
                activeToolMode = NotebookToolMode.LASSO,
                lassoSelection = selection,
                canUndo = stack.canUndo,
                canRedo = stack.canRedo,
                overlayVersion = it.overlayVersion + 1
            )
        }

        viewModelScope.launch {
            persistenceMutex.withLock {
                pageRepository.replacePageStrokes(page.id, newStored)
                for (e in newEmbeds.filter { it.id in newSelectedEmbedIds }) {
                    pageRepository.addEmbed(e)
                }
            }
            ocrIndexScheduler.scheduleDebouncedPageIndex(page.id)
        }
    }

    fun setShowNotebookSettings(visible: Boolean) {
        _uiState.update { it.copy(showNotebookSettings = visible) }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    fun updateNotebookSettings(
        title: String,
        coverColorArgb: Long,
        coverTexture: CoverTexture,
        logoUri: String?,
        paperStyle: PaperStyle,
        rulingTemplate: RulingTemplate
    ) {
        val current = _uiState.value.notebook ?: return
        val updated = current.copy(
            title = title.trim().ifEmpty { current.title },
            coverColorArgb = coverColorArgb,
            coverTexture = coverTexture,
            logoUri = logoUri,
            paperStyle = paperStyle,
            rulingTemplate = rulingTemplate
        )
        viewModelScope.launch {
            notebookRepository.updateNotebook(updated)
            _uiState.update { it.copy(statusMessage = "Настройки блокнота сохранены") }
        }
    }

    fun importCoverLogo(sourceUri: Uri) {
        val current = _uiState.value.notebook ?: return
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
            } ?: return@launch
            notebookRepository.updateNotebook(current.copy(logoUri = savedPath))
        }
    }

    fun clearCoverLogo() {
        val current = _uiState.value.notebook ?: return
        viewModelScope.launch {
            notebookRepository.updateNotebook(current.copy(logoUri = null))
        }
    }

    fun exportPdfToUri(destinationUri: Uri) {
        val notebookId = _uiState.value.notebook?.id ?: return
        if (_uiState.value.isExportingPdf) return
        _uiState.update { it.copy(isExportingPdf = true) }
        viewModelScope.launch {
            runCatching {
                pdfExporter.exportToUri(notebookId, destinationUri)
            }.onSuccess { result ->
                _uiState.update {
                    it.copy(
                        isExportingPdf = false,
                        statusMessage = "PDF сохранён (${result.pageCount} стр.)"
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isExportingPdf = false,
                        statusMessage = "Ошибка экспорта PDF: ${err.message ?: "неизвестно"}"
                    )
                }
            }
        }
    }

    fun exportPdfToCacheFile(onReady: (File) -> Unit) {
        val notebookId = _uiState.value.notebook?.id ?: return
        if (_uiState.value.isExportingPdf) return
        _uiState.update { it.copy(isExportingPdf = true) }
        viewModelScope.launch {
            runCatching {
                pdfExporter.exportToCacheFile(notebookId)
            }.onSuccess { result ->
                _uiState.update { it.copy(isExportingPdf = false) }
                val file = result.outputFile
                if (file != null) {
                    onReady(file)
                } else {
                    _uiState.update { it.copy(statusMessage = "Не удалось создать PDF") }
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isExportingPdf = false,
                        statusMessage = "Ошибка экспорта PDF: ${err.message ?: "неизвестно"}"
                    )
                }
            }
        }
    }

    fun reindexCurrentNotebookOcr() {
        val notebookId = _uiState.value.notebook?.id ?: return
        if (_uiState.value.isReindexingOcr) return
        _uiState.update { it.copy(isReindexingOcr = true) }
        viewModelScope.launch {
            val pagesProcessed = runCatching {
                ocrIndexScheduler.reindexNotebookNow(notebookId)
            }.getOrDefault(0)
            _uiState.update {
                it.copy(
                    isReindexingOcr = false,
                    statusMessage = "Индексация OCR завершена (стр.: $pagesProcessed)"
                )
            }
        }
    }

    fun insertImageEmbed(sourceUri: Uri) {
        insertEmbedInternal(sourceUri, EmbedType.IMAGE)
    }

    fun insertPdfPageEmbed(sourceUri: Uri, pdfPageIndex: Int = 0) {
        insertEmbedInternal(sourceUri, EmbedType.PDF_PAGE, pdfPageIndex)
    }

    private fun insertEmbedInternal(sourceUri: Uri, type: EmbedType, pdfPageIndex: Int = 0) {
        val page = _uiState.value.currentPage ?: return
        viewModelScope.launch {
            val localFile = withContext(Dispatchers.IO) {
                copyUriToLocalEmbedFile(sourceUri, if (type == EmbedType.IMAGE) "img" else "pdf")
            } ?: return@launch

            val (w, h) = withContext(Dispatchers.IO) {
                measureEmbedDisplaySize(localFile, type, pdfPageIndex)
            }
            val embed = PageEmbed(
                id = UUID.randomUUID().toString(),
                pageId = page.id,
                type = type,
                uri = localFile.absolutePath,
                pdfPageIndex = pdfPageIndex,
                x = (page.widthPx - w) * 0.5f,
                y = (page.heightPx - h) * 0.25f,
                width = w,
                height = h,
                zOrder = _uiState.value.currentPageEmbeds.size,
                createdAtMillis = System.currentTimeMillis()
            )
            _uiState.update { current ->
                val updatedEmbeds = current.currentPageEmbeds + embed
                current.copy(
                    currentPageEmbeds = updatedEmbeds,
                    overlayVersion = current.overlayVersion + 1,
                    pageSnapshotsById = current.pageSnapshotsById + (page.id to (current.currentPageStrokes to updatedEmbeds))
                )
            }
            persistenceMutex.withLock {
                pageRepository.addEmbed(embed)
            }
        }
    }

    private fun applyEraserStep(pageX: Float, pageY: Float) {
        val state = _uiState.value
        val radius = when (state.settings.eraserMode) {
            EraserMode.BY_STROKE -> 18f
            EraserMode.BY_AREA -> 34f
        }
        val outcome = EraserEngine.applyEraserAt(
            strokes = state.currentPageStrokes,
            mode = state.settings.eraserMode,
            pageX = pageX,
            pageY = pageY,
            radiusPx = radius
        )
        if (outcome.modified) {
            eraserModifiedDuringDrag = true
            _uiState.update {
                it.copy(
                    currentPageStrokes = outcome.updatedStrokes,
                    overlayVersion = it.overlayVersion + 1
                )
            }
        }
    }

    private fun translateSelection(dx: Float, dy: Float) {
        if (hypot(dx, dy) < 0.1f) return
        val state = _uiState.value
        val sel = state.lassoSelection
        if (sel.isEmpty) return

        val updatedStrokes = state.currentPageStrokes.map { item ->
            if (item.id in sel.selectedStrokeIds) {
                LassoEngine.transformStroke(item, dx = dx, dy = dy)
            } else {
                item
            }
        }
        val updatedEmbeds = state.currentPageEmbeds.map { embed ->
            if (embed.id in sel.selectedEmbedIds) {
                embed.copy(x = embed.x + dx, y = embed.y + dy)
            } else {
                embed
            }
        }
        val updatedSelection = LassoEngine.recomputeSelectionBounds(sel, updatedStrokes, updatedEmbeds)
        _uiState.update {
            it.copy(
                currentPageStrokes = updatedStrokes,
                currentPageEmbeds = updatedEmbeds,
                lassoSelection = updatedSelection,
                overlayVersion = it.overlayVersion + 1
            )
        }
    }

    private fun transformSelectionInPlace(scaleFactor: Float, rotationDegrees: Float) {
        val state = _uiState.value
        val page = state.currentPage ?: return
        val sel = state.lassoSelection
        val bounds = sel.bounds ?: return
        val pivotX = (bounds.left + bounds.right) * 0.5f
        val pivotY = (bounds.top + bounds.bottom) * 0.5f

        val updatedStrokes = state.currentPageStrokes.map { item ->
            if (item.id in sel.selectedStrokeIds) {
                LassoEngine.transformStroke(
                    item = item,
                    dx = 0f,
                    dy = 0f,
                    pivotX = pivotX,
                    pivotY = pivotY,
                    scale = scaleFactor,
                    rotationDegrees = rotationDegrees
                )
            } else {
                item
            }
        }
        val updatedEmbeds = state.currentPageEmbeds.map { embed ->
            if (embed.id in sel.selectedEmbedIds) {
                val newW = (embed.width * scaleFactor).coerceIn(80f, page.widthPx.toFloat())
                val newH = (embed.height * scaleFactor).coerceIn(80f, page.heightPx.toFloat())
                val cx = embed.x + embed.width * 0.5f
                val cy = embed.y + embed.height * 0.5f
                embed.copy(x = cx - newW * 0.5f, y = cy - newH * 0.5f, width = newW, height = newH)
            } else {
                embed
            }
        }
        val updatedSelection = LassoEngine.recomputeSelectionBounds(sel, updatedStrokes, updatedEmbeds)
        val updatedStored = rebuildStoredStrokes(page.id, updatedStrokes)
        cachedStoredStrokes = updatedStored

        _uiState.update {
            it.copy(
                currentPageStrokes = updatedStrokes,
                currentPageEmbeds = updatedEmbeds,
                lassoSelection = updatedSelection,
                overlayVersion = it.overlayVersion + 1
            )
        }
    }

    private fun applyHistorySnapshot(pageId: String, snapshot: PageHistorySnapshot) {
        val renderables = snapshot.strokes.map {
            it.toRenderableStroke(strokeSerializer, brushPresetProvider)
        }
        cachedStoredStrokes = snapshot.strokes
        val stack = stackFor(pageId)
        _uiState.update {
            it.copy(
                currentPageStrokes = renderables,
                currentPageEmbeds = snapshot.embeds,
                lassoSelection = LassoSelectionState(),
                showLassoContextMenu = false,
                canUndo = stack.canUndo,
                canRedo = stack.canRedo,
                overlayVersion = it.overlayVersion + 1,
                pageSnapshotsById = it.pageSnapshotsById + (pageId to (renderables to snapshot.embeds))
            )
        }
        viewModelScope.launch {
            persistenceMutex.withLock {
                pageRepository.replacePageStrokes(pageId, snapshot.strokes)
            }
            ocrIndexScheduler.scheduleDebouncedPageIndex(pageId)
        }
    }

    private fun rebuildStoredStrokes(
        pageId: String,
        renderables: List<RenderableStroke>
    ): List<StoredStroke> {
        val byId = cachedStoredStrokes.associateBy { it.id }
        val now = System.currentTimeMillis()
        return renderables.mapIndexed { index, r ->
            val prev = byId[r.id]
            StoredStroke(
                id = r.id,
                pageId = pageId,
                orderIndex = index,
                brushPresetId = r.brushPresetId,
                colorArgb = r.colorArgb,
                sizePx = r.sizePx,
                pressureSensitivity = r.pressureSensitivity,
                thicknessScale = r.thicknessScale,
                inputBatchBytes = strokeSerializer.encode(r.stroke.inputs),
                createdAtMillis = prev?.createdAtMillis ?: now
            )
        }
    }

    private fun stackFor(pageId: String): UndoRedoStack =
        undoRedoStacks.getOrPut(pageId) { UndoRedoStack() }

    private fun copyUriToLocalEmbedFile(uri: Uri, prefix: String): File? {
        return runCatching {
            val dir = File(appContext.filesDir, "embeds").apply { mkdirs() }
            val ext = if (prefix == "pdf") "pdf" else "bin"
            val target = File(dir, "${prefix}_${UUID.randomUUID()}.$ext")
            appContext.contentResolver.openInputStream(uri)?.use { input ->
                target.outputStream().use { output -> input.copyTo(output) }
            } ?: return null
            target
        }.getOrNull()
    }

    private fun measureEmbedDisplaySize(
        file: File,
        type: EmbedType,
        pdfPageIndex: Int
    ): Pair<Float, Float> {
        val defaultSize = 680f to 480f
        return runCatching {
            when (type) {
                EmbedType.IMAGE -> {
                    val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeFile(file.absolutePath, opts)
                    val w = opts.outWidth.coerceAtLeast(1).toFloat()
                    val h = opts.outHeight.coerceAtLeast(1).toFloat()
                    val targetW = 720f
                    targetW to (targetW * (h / w)).coerceIn(140f, 1400f)
                }
                EmbedType.PDF_PAGE -> {
                    ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                        PdfRenderer(pfd).use { renderer ->
                            if (renderer.pageCount == 0) return defaultSize
                            renderer.openPage(pdfPageIndex.coerceIn(0, renderer.pageCount - 1)).use { page ->
                                val w = page.width.coerceAtLeast(1).toFloat()
                                val h = page.height.coerceAtLeast(1).toFloat()
                                val targetW = 860f
                                targetW to (targetW * (h / w)).coerceIn(200f, 1800f)
                            }
                        }
                    }
                }
            }
        }.getOrElse { defaultSize }
    }
}
