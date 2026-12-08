package com.inknotebook.feature.library

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.tooling.preview.Preview
import com.inknotebook.core.data.model.CoverColorPalette
import com.inknotebook.core.data.model.CoverTexture
import com.inknotebook.core.data.model.Notebook
import com.inknotebook.core.data.model.PaperStyle
import com.inknotebook.core.data.model.RulingTemplate

@Preview(showBackground = true, widthDp = 960, heightDp = 640, name = "Library - Grid")
@Composable
private fun LibraryGridPreview() {
    val samples = listOf(
        Notebook(
            id = "1",
            title = "Заметки архитектора",
            coverColorArgb = CoverColorPalette.options[2].argb,
            coverTexture = CoverTexture.CLASSIC_LEATHER,
            logoUri = null,
            paperStyle = PaperStyle.OFFSET,
            rulingTemplate = RulingTemplate.GRID,
            sortOrder = 0,
            isFavorite = true,
            createdAtMillis = 1_700_000_000_000L,
            updatedAtMillis = 1_700_100_000_000L
        ),
        Notebook(
            id = "2",
            title = "Планнер на месяц",
            coverColorArgb = CoverColorPalette.options[1].argb,
            coverTexture = CoverTexture.LINEN_FABRIC,
            logoUri = null,
            paperStyle = PaperStyle.COATED,
            rulingTemplate = RulingTemplate.PLANNER,
            sortOrder = 1,
            isFavorite = false,
            createdAtMillis = 1_700_000_000_000L,
            updatedAtMillis = 1_700_050_000_000L
        )
    )
    LibraryScreen(
        uiState = LibraryUiState(notebooks = samples),
        snackbarHostState = remember { SnackbarHostState() },
        onOpenNotebook = {},
        onOpenSearchHit = {},
        onSearchTextChange = {},
        onSelectDateFilter = {},
        onToggleLayout = {},
        onOpenSettings = {},
        onDismissSettings = {},
        onThemeChange = {},
        onSoundToggle = {},
        onAnimationsToggle = {},
        onDownloadOcrClick = {},
        onOpenCreateDialog = {},
        onDismissCreateDialog = {},
        onCreateNotebook = { _, _, _, _, _ -> },
        onRequestRename = {},
        onDismissRename = {},
        onConfirmRename = {},
        onDuplicate = {},
        onExportPdfSave = {},
        onExportPdfShare = {},
        onToggleFavorite = {},
        onRequestDelete = {},
        onDismissDelete = {},
        onConfirmDelete = {},
        onMoveNotebook = { _, _ -> }
    )
}
