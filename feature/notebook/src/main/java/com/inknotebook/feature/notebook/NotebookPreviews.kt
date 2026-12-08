package com.inknotebook.feature.notebook

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.inknotebook.core.data.model.CoverColorPalette
import com.inknotebook.core.data.model.CoverTexture
import com.inknotebook.core.data.model.EraserMode
import com.inknotebook.core.data.model.InkColorPalette
import com.inknotebook.core.data.model.Notebook
import com.inknotebook.core.data.model.NotebookToolMode
import com.inknotebook.core.data.model.PaperStyle
import com.inknotebook.core.data.model.PenPresets
import com.inknotebook.core.data.model.RulingTemplate
import com.inknotebook.feature.notebook.components.LassoContextMenuDialog
import com.inknotebook.feature.notebook.components.NotebookSettingsContent
import com.inknotebook.feature.notebook.components.NotebookToolbar
import com.inknotebook.feature.notebook.components.ToolSettingsContent

@Preview(showBackground = true, widthDp = 1000, name = "Notebook Toolbar")
@Composable
private fun NotebookToolbarPreview() {
    MaterialTheme {
        NotebookToolbar(
            visible = true,
            activeToolMode = NotebookToolMode.PEN,
            selectedPreset = PenPresets.defaultPreset,
            selectedColorArgb = InkColorPalette.defaultColorArgb,
            canUndo = true,
            canRedo = false,
            hasClipboard = true,
            onBackToLibrary = {},
            onSelectPreset = {},
            onSelectColor = {},
            onSelectToolMode = {},
            onUndo = {},
            onRedo = {},
            onPaste = {},
            onInsertImageClick = {},
            onInsertPdfClick = {},
            onOpenToolSettings = {},
            onOpenNotebookSettings = {},
            onHideToolbar = {}
        )
    }
}

@Preview(showBackground = true, widthDp = 480, name = "Tool Settings")
@Composable
private fun ToolSettingsPreview() {
    MaterialTheme {
        ToolSettingsContent(
            pressureSensitivity = 1.15f,
            thicknessScale = 1.0f,
            eraserMode = EraserMode.BY_STROKE,
            onPressureChange = {},
            onThicknessChange = {},
            onEraserModeChange = {}
        )
    }
}

@Preview(showBackground = true, name = "Lasso Context Menu")
@Composable
private fun LassoContextMenuPreview() {
    MaterialTheme {
        LassoContextMenuDialog(
            onCopy = {},
            onCut = {},
            onDelete = {},
            onRecolor = {},
            onDismiss = {}
        )
    }
}

@Preview(showBackground = true, widthDp = 640, heightDp = 540, name = "Cover Splash")
@Composable
private fun CoverSplashPreview() {
    MaterialTheme {
        CoverSplashScreen(
            notebook = Notebook(
                id = "preview",
                title = "Заметки архитектора",
                coverColorArgb = CoverColorPalette.options[2].argb,
                coverTexture = CoverTexture.CLASSIC_LEATHER,
                logoUri = null,
                paperStyle = PaperStyle.OFFSET,
                rulingTemplate = RulingTemplate.GRID,
                sortOrder = 0,
                isFavorite = true,
                createdAtMillis = 1L,
                updatedAtMillis = 1L
            ),
            onBackToLibrary = {},
            onOpened = {}
        )
    }
}

@Preview(showBackground = true, widthDp = 480, name = "Notebook Settings")
@Composable
private fun NotebookSettingsPreview() {
    MaterialTheme {
        NotebookSettingsContent(
            notebook = Notebook(
                id = "preview",
                title = "Планнер",
                coverColorArgb = CoverColorPalette.options[1].argb,
                coverTexture = CoverTexture.LINEN_FABRIC,
                logoUri = null,
                paperStyle = PaperStyle.COATED,
                rulingTemplate = RulingTemplate.PLANNER,
                sortOrder = 0,
                isFavorite = false,
                createdAtMillis = 1L,
                updatedAtMillis = 1L
            ),
            isReindexingOcr = false,
            isExportingPdf = false,
            onApplyChanges = { _, _, _, _, _, _ -> },
            onPickCoverLogo = {},
            onClearCoverLogo = {},
            onReindexOcr = {},
            onExportPdfSave = {},
            onExportPdfShare = {},
            onCancel = {}
        )
    }
}
