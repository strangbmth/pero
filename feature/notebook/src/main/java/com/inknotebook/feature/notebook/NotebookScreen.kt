package com.inknotebook.feature.notebook

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.inknotebook.core.data.model.CoverTexture
import com.inknotebook.core.data.model.Page
import com.inknotebook.core.data.model.PaperStyle
import com.inknotebook.core.data.model.RulingTemplate
import com.inknotebook.core.inkrendering.canvas.InkPageSurface
import com.inknotebook.core.inkrendering.canvas.PageViewportState
import com.inknotebook.core.inkrendering.canvas.StaticPageCanvas
import com.inknotebook.core.inkrendering.tools.LassoEngine
import com.inknotebook.core.input.InputSessionMode
import com.inknotebook.core.input.NotebookGestureAction
import com.inknotebook.core.input.StrokePoint2D
import com.inknotebook.core.pagecurl.PageCurlHost
import com.inknotebook.core.pagecurl.PageTurnSoundIds
import com.inknotebook.feature.notebook.components.LassoContextMenuDialog
import com.inknotebook.feature.notebook.components.NotebookSettingsSheet
import com.inknotebook.feature.notebook.components.NotebookToolbar
import com.inknotebook.feature.notebook.components.ToolSettingsSheet

@Composable
fun NotebookRoute(
    notebookId: String,
    onBackToLibrary: () -> Unit,
    modifier: Modifier = Modifier,
    showCoverFirst: Boolean = false,
    initialPageIndex: Int = 0,
    viewModel: NotebookViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var showingCoverSplash by remember(notebookId, showCoverFirst) { mutableStateOf(showCoverFirst) }

    LaunchedEffect(notebookId, initialPageIndex) {
        viewModel.loadNotebook(notebookId, initialPageIndex)
    }

    LaunchedEffect(uiState.statusMessage) {
        val message = uiState.statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        viewModel.clearStatusMessage()
    }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) viewModel.insertImageEmbed(uri)
    }

    val pdfPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.insertPdfPageEmbed(uri)
    }

    val logoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) viewModel.importCoverLogo(uri)
    }

    val exportPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) viewModel.exportPdfToUri(uri)
    }

    val loadedNotebook = uiState.notebook
    if (showingCoverSplash && loadedNotebook != null) {
        CoverSplashScreen(
            notebook = loadedNotebook,
            onBackToLibrary = onBackToLibrary,
            onOpened = { showingCoverSplash = false },
            animationsEnabled = uiState.settings.animationsEnabled,
            modifier = modifier
        )
        return
    }

    NotebookScreen(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        soundIds = viewModel.pageTurnSoundIds,
        activeBrushProvider = { viewModel.currentBrush() },
        onBackToLibrary = onBackToLibrary,
        onPageSelected = viewModel::selectPage,
        onAppendNewPage = viewModel::appendPageAndSelect,
        onStrokesFinished = viewModel::onStrokesFinished,
        onToolStrokeStart = viewModel::onToolStrokeStart,
        onToolStrokeMove = viewModel::onToolStrokeMove,
        onToolStrokeEnd = viewModel::onToolStrokeEnd,
        onInputSessionModeChanged = viewModel::updateInputSessionMode,
        onGestureAction = viewModel::onGestureAction,
        onSelectPreset = viewModel::selectPreset,
        onSelectColor = viewModel::selectColor,
        onSelectToolMode = viewModel::selectToolMode,
        onUndo = viewModel::undo,
        onRedo = viewModel::redo,
        onPaste = viewModel::pasteClipboard,
        onInsertImageClick = {
            imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        },
        onInsertPdfClick = {
            pdfPicker.launch(arrayOf("application/pdf"))
        },
        onOpenToolSettings = { viewModel.setShowToolSettings(true) },
        onDismissToolSettings = { viewModel.setShowToolSettings(false) },
        onPressureChange = viewModel::setPressureSensitivity,
        onThicknessChange = viewModel::setThicknessScale,
        onEraserModeChange = viewModel::setEraserMode,
        onOpenNotebookSettings = { viewModel.setShowNotebookSettings(true) },
        onDismissNotebookSettings = { viewModel.setShowNotebookSettings(false) },
        onApplyNotebookSettings = viewModel::updateNotebookSettings,
        onPickCoverLogo = {
            logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        },
        onClearCoverLogo = viewModel::clearCoverLogo,
        onReindexOcr = viewModel::reindexCurrentNotebookOcr,
        onExportPdfSave = {
            val filename = "${loadedNotebook?.title?.ifBlank { "notebook" } ?: "notebook"}.pdf"
            exportPdfLauncher.launch(filename)
        },
        onExportPdfShare = {
            viewModel.exportPdfToCacheFile { file ->
                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    file
                )
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/pdf"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_SUBJECT, loadedNotebook?.title ?: "Блокнот")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(shareIntent, "Поделиться PDF"))
            }
        },
        onHideToolbar = viewModel::toggleToolbarVisibility,
        onCopySelection = viewModel::copySelection,
        onCutSelection = viewModel::cutSelection,
        onDeleteSelection = viewModel::deleteSelection,
        onRecolorSelection = viewModel::recolorSelection,
        onDismissLassoMenu = viewModel::dismissLassoContextMenu,
        modifier = modifier
    )
}

@Composable
fun NotebookScreen(
    uiState: NotebookUiState,
    soundIds: PageTurnSoundIds?,
    activeBrushProvider: () -> androidx.ink.brush.Brush,
    onBackToLibrary: () -> Unit,
    onPageSelected: (Int) -> Unit,
    onAppendNewPage: () -> Unit,
    onStrokesFinished: (List<androidx.ink.strokes.Stroke>) -> Unit,
    onToolStrokeStart: (Float, Float, Boolean) -> Unit,
    onToolStrokeMove: (Float, Float, Boolean) -> Unit,
    onToolStrokeEnd: (List<StrokePoint2D>, Boolean) -> Unit,
    onInputSessionModeChanged: (InputSessionMode) -> Unit,
    onGestureAction: (NotebookGestureAction) -> Unit,
    onSelectPreset: (com.inknotebook.core.data.model.PenPreset) -> Unit,
    onSelectColor: (Long) -> Unit,
    onSelectToolMode: (com.inknotebook.core.data.model.NotebookToolMode) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onPaste: () -> Unit,
    onInsertImageClick: () -> Unit,
    onInsertPdfClick: () -> Unit,
    onOpenToolSettings: () -> Unit,
    onDismissToolSettings: () -> Unit,
    onPressureChange: (Float) -> Unit,
    onThicknessChange: (Float) -> Unit,
    onEraserModeChange: (com.inknotebook.core.data.model.EraserMode) -> Unit,
    onOpenNotebookSettings: () -> Unit,
    onHideToolbar: () -> Unit,
    onCopySelection: () -> Unit,
    onCutSelection: () -> Unit,
    onDeleteSelection: () -> Unit,
    onRecolorSelection: (Long) -> Unit,
    onDismissLassoMenu: () -> Unit,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    onDismissNotebookSettings: () -> Unit = {},
    onApplyNotebookSettings: (String, Long, CoverTexture, String?, PaperStyle, RulingTemplate) -> Unit = { _, _, _, _, _, _ -> },
    onPickCoverLogo: () -> Unit = {},
    onClearCoverLogo: () -> Unit = {},
    onReindexOcr: () -> Unit = {},
    onExportPdfSave: () -> Unit = {},
    onExportPdfShare: () -> Unit = {}
) {
    val activePage = uiState.currentPage
    val viewportState = remember(activePage?.id) {
        PageViewportState(
            pageWidthPx = (activePage?.widthPx ?: Page.DEFAULT_WIDTH_PX).toFloat(),
            pageHeightPx = (activePage?.heightPx ?: Page.DEFAULT_HEIGHT_PX).toFloat()
        )
    }

    val paperStyle = uiState.notebook?.paperStyle ?: PaperStyle.OFFSET
    val rulingTemplate = uiState.notebook?.rulingTemplate ?: RulingTemplate.LINED

    Box(modifier = modifier.fillMaxSize()) {
        PageCurlHost(
            pageCount = uiState.pages.size,
            currentPageIndex = uiState.currentPageIndex,
            backPageColor = Color(paperStyle.baseColorArgb),
            soundEnabled = uiState.settings.pageTurnSoundEnabled,
            animationsEnabled = uiState.settings.animationsEnabled,
            soundIds = soundIds,
            isZoomedIn = { false },
            isFingerFallbackActive = { uiState.inputSessionMode == InputSessionMode.FINGER_FALLBACK },
            onPageSelected = onPageSelected,
            onAppendNewPage = onAppendNewPage,
            modifier = Modifier.fillMaxSize()
        ) { pageIndex ->
            if (pageIndex == uiState.currentPageIndex) {
                InkPageSurface(
                    paperStyle = paperStyle,
                    rulingTemplate = rulingTemplate,
                    strokes = uiState.currentPageStrokes,
                    embeds = uiState.currentPageEmbeds,
                    viewportState = viewportState,
                    activeToolMode = uiState.activeToolMode,
                    activeBrush = activeBrushProvider(),
                    onStrokesFinished = onStrokesFinished,
                    onGestureAction = onGestureAction,
                    onToolStrokeStart = onToolStrokeStart,
                    onToolStrokeMove = onToolStrokeMove,
                    onToolStrokeEnd = onToolStrokeEnd,
                    onInputSessionModeChanged = onInputSessionModeChanged,
                    overlayVersion = uiState.overlayVersion,
                    overlayDrawer = { canvas, _ ->
                        LassoEngine.drawLassoOverlay(
                            canvas = canvas,
                            activeContour = uiState.activeLassoContour,
                            selection = uiState.lassoSelection
                        )
                    }
                )
            } else {
                val peekPage = uiState.pages.getOrNull(pageIndex)
                val cached = peekPage?.let { uiState.pageSnapshotsById[it.id] }
                StaticPageCanvas(
                    paperStyle = paperStyle,
                    rulingTemplate = rulingTemplate,
                    pageWidthPx = (peekPage?.widthPx ?: Page.DEFAULT_WIDTH_PX).toFloat(),
                    pageHeightPx = (peekPage?.heightPx ?: Page.DEFAULT_HEIGHT_PX).toFloat(),
                    strokes = cached?.first.orEmpty(),
                    embeds = cached?.second.orEmpty()
                )
            }
        }

        NotebookToolbar(
            visible = uiState.toolbarVisible,
            activeToolMode = uiState.activeToolMode,
            selectedPreset = uiState.selectedPreset,
            selectedColorArgb = uiState.selectedColorArgb,
            canUndo = uiState.canUndo,
            canRedo = uiState.canRedo,
            hasClipboard = uiState.hasClipboard,
            onBackToLibrary = onBackToLibrary,
            onSelectPreset = onSelectPreset,
            onSelectColor = onSelectColor,
            onSelectToolMode = onSelectToolMode,
            onUndo = onUndo,
            onRedo = onRedo,
            onPaste = onPaste,
            onInsertImageClick = onInsertImageClick,
            onInsertPdfClick = onInsertPdfClick,
            onOpenToolSettings = onOpenToolSettings,
            onOpenNotebookSettings = onOpenNotebookSettings,
            onHideToolbar = onHideToolbar,
            animationsEnabled = uiState.settings.animationsEnabled,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
        )

        if (uiState.pages.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                tonalElevation = 2.dp,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
            ) {
                Text(
                    text = "Стр. ${uiState.currentPageIndex + 1} / ${uiState.pages.size}",
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        if (uiState.showToolSettings) {
            ToolSettingsSheet(
                pressureSensitivity = uiState.settings.pressureSensitivity,
                thicknessScale = uiState.settings.thicknessScale,
                eraserMode = uiState.settings.eraserMode,
                onPressureChange = onPressureChange,
                onThicknessChange = onThicknessChange,
                onEraserModeChange = onEraserModeChange,
                onDismiss = onDismissToolSettings
            )
        }

        val currentNotebook = uiState.notebook
        if (uiState.showNotebookSettings && currentNotebook != null) {
            NotebookSettingsSheet(
                notebook = currentNotebook,
                isReindexingOcr = uiState.isReindexingOcr,
                isExportingPdf = uiState.isExportingPdf,
                onApplyChanges = onApplyNotebookSettings,
                onPickCoverLogo = onPickCoverLogo,
                onClearCoverLogo = onClearCoverLogo,
                onReindexOcr = onReindexOcr,
                onExportPdfSave = onExportPdfSave,
                onExportPdfShare = onExportPdfShare,
                onDismiss = onDismissNotebookSettings
            )
        }

        if (uiState.showLassoContextMenu) {
            LassoContextMenuDialog(
                onCopy = onCopySelection,
                onCut = onCutSelection,
                onDelete = onDeleteSelection,
                onRecolor = onRecolorSelection,
                onDismiss = onDismissLassoMenu
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
        )
    }
}
