package com.inknotebook.feature.library

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.inknotebook.core.data.model.CoverColorPalette
import com.inknotebook.core.data.model.CoverTexture
import com.inknotebook.core.data.model.Notebook
import com.inknotebook.core.data.model.NotebookSearchHit
import com.inknotebook.core.data.model.PaperStyle
import com.inknotebook.core.data.model.RulingTemplate
import com.inknotebook.core.data.model.ThemeMode
import com.inknotebook.feature.library.components.NotebookGridItem
import com.inknotebook.feature.library.components.SearchResultsList
import com.inknotebook.feature.library.components.SettingsDialog

@Composable
fun LibraryRoute(
    onOpenNotebook: (notebookId: String, showCoverFirst: Boolean, initialPageIndex: Int) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: LibraryViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val pdfSaveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            viewModel.exportNotebookToUri(uri)
        }
    }

    LaunchedEffect(uiState.statusMessage) {
        val msg = uiState.statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearStatusMessage()
    }

    LibraryScreen(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onOpenNotebook = { notebook -> onOpenNotebook(notebook.id, true, 0) },
        onOpenSearchHit = { hit ->
            val targetPage = hit.pageIndex ?: 0
            onOpenNotebook(hit.notebook.id, hit.pageIndex == null, targetPage)
        },
        onSearchTextChange = viewModel::updateSearchText,
        onSelectDateFilter = viewModel::selectDateFilter,
        onToggleLayout = viewModel::toggleLayoutMode,
        onOpenSettings = viewModel::openSettings,
        onDismissSettings = viewModel::dismissSettings,
        onThemeChange = viewModel::setThemeMode,
        onSoundToggle = viewModel::setPageTurnSoundEnabled,
        onAnimationsToggle = viewModel::setAnimationsEnabled,
        onDownloadOcrClick = viewModel::downloadOcrModels,
        onOpenCreateDialog = viewModel::openCreateDialog,
        onDismissCreateDialog = viewModel::dismissCreateDialog,
        onCreateNotebook = { title, colorArgb, texture, paper, ruling ->
            viewModel.createNotebook(title, colorArgb, texture, paper, ruling) { created ->
                onOpenNotebook(created.id, true, 0)
            }
        },
        onRequestRename = viewModel::requestRename,
        onDismissRename = viewModel::dismissRename,
        onConfirmRename = viewModel::confirmRename,
        onDuplicate = viewModel::duplicateNotebook,
        onExportPdfSave = { notebook ->
            viewModel.setPendingPdfExportNotebook(notebook)
            pdfSaveLauncher.launch("${notebook.title.ifBlank { "notebook" }}.pdf")
        },
        onExportPdfShare = { notebook ->
            viewModel.shareNotebookAsPdf(notebook) { file ->
                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    file
                )
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/pdf"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_SUBJECT, notebook.title)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(shareIntent, "Поделиться PDF"))
            }
        },
        onToggleFavorite = viewModel::toggleFavorite,
        onRequestDelete = viewModel::requestDelete,
        onDismissDelete = viewModel::dismissDelete,
        onConfirmDelete = viewModel::confirmDelete,
        onMoveNotebook = viewModel::moveNotebook,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    uiState: LibraryUiState,
    snackbarHostState: SnackbarHostState,
    onOpenNotebook: (Notebook) -> Unit,
    onOpenSearchHit: (NotebookSearchHit) -> Unit,
    onSearchTextChange: (String) -> Unit,
    onSelectDateFilter: (DateFilterPreset) -> Unit,
    onToggleLayout: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismissSettings: () -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
    onSoundToggle: (Boolean) -> Unit,
    onAnimationsToggle: (Boolean) -> Unit,
    onDownloadOcrClick: () -> Unit,
    onOpenCreateDialog: () -> Unit,
    onDismissCreateDialog: () -> Unit,
    onCreateNotebook: (String, Long, CoverTexture, PaperStyle, RulingTemplate) -> Unit,
    onRequestRename: (Notebook) -> Unit,
    onDismissRename: () -> Unit,
    onConfirmRename: (String) -> Unit,
    onDuplicate: (Notebook) -> Unit,
    onExportPdfSave: (Notebook) -> Unit,
    onExportPdfShare: (Notebook) -> Unit,
    onToggleFavorite: (Notebook) -> Unit,
    onRequestDelete: (Notebook) -> Unit,
    onDismissDelete: () -> Unit,
    onConfirmDelete: () -> Unit,
    onMoveNotebook: (fromId: String, toId: String) -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Библиотека блокнотов") },
                actions = {
                    IconButton(onClick = onToggleLayout) {
                        Icon(
                            imageVector = if (uiState.layoutMode == LibraryLayoutMode.GRID) {
                                Icons.Rounded.ViewList
                            } else {
                                Icons.Rounded.GridView
                            },
                            contentDescription = "Переключить вид"
                        )
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Rounded.Settings, contentDescription = "Настройки")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onOpenCreateDialog) {
                Icon(Icons.Rounded.Add, contentDescription = "Новый блокнот")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            OutlinedTextField(
                value = uiState.searchText,
                onValueChange = onSearchTextChange,
                placeholder = { Text("Поиск по блокнотам, страницам и рукописному тексту...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (uiState.searchText.isNotEmpty()) {
                        IconButton(onClick = { onSearchTextChange("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Очистить")
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            )

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(DateFilterPreset.entries) { preset ->
                    FilterChip(
                        selected = uiState.dateFilter == preset,
                        onClick = { onSelectDateFilter(preset) },
                        label = { Text(preset.labelRu) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            if (uiState.isSearchActive) {
                SearchResultsList(
                    hits = uiState.searchHits,
                    onHitClick = onOpenSearchHit,
                    modifier = Modifier.weight(1f)
                )
            } else if (uiState.notebooks.isEmpty()) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text("Пока нет ни одного блокнота", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(onClick = onOpenCreateDialog) { Text("Создать блокнот") }
                }
            } else if (uiState.layoutMode == LibraryLayoutMode.GRID) {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 180.dp),
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    itemsIndexed(uiState.notebooks, key = { _, nb -> nb.id }) { index, nb ->
                        NotebookGridItem(
                            notebook = nb,
                            isListMode = false,
                            canMoveEarlier = index > 0,
                            canMoveLater = index < uiState.notebooks.lastIndex,
                            onOpen = { onOpenNotebook(nb) },
                            onRename = { onRequestRename(nb) },
                            onDuplicate = { onDuplicate(nb) },
                            onExportPdfSave = { onExportPdfSave(nb) },
                            onExportPdfShare = { onExportPdfShare(nb) },
                            onToggleFavorite = { onToggleFavorite(nb) },
                            onDelete = { onRequestDelete(nb) },
                            onMoveEarlier = {
                                if (index > 0) onMoveNotebook(nb.id, uiState.notebooks[index - 1].id)
                            },
                            onMoveLater = {
                                if (index < uiState.notebooks.lastIndex) {
                                    onMoveNotebook(nb.id, uiState.notebooks[index + 1].id)
                                }
                            }
                        )
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    itemsIndexed(uiState.notebooks, key = { _, nb -> nb.id }) { index, nb ->
                        NotebookGridItem(
                            notebook = nb,
                            isListMode = true,
                            canMoveEarlier = index > 0,
                            canMoveLater = index < uiState.notebooks.lastIndex,
                            onOpen = { onOpenNotebook(nb) },
                            onRename = { onRequestRename(nb) },
                            onDuplicate = { onDuplicate(nb) },
                            onExportPdfSave = { onExportPdfSave(nb) },
                            onExportPdfShare = { onExportPdfShare(nb) },
                            onToggleFavorite = { onToggleFavorite(nb) },
                            onDelete = { onRequestDelete(nb) },
                            onMoveEarlier = {
                                if (index > 0) onMoveNotebook(nb.id, uiState.notebooks[index - 1].id)
                            },
                            onMoveLater = {
                                if (index < uiState.notebooks.lastIndex) {
                                    onMoveNotebook(nb.id, uiState.notebooks[index + 1].id)
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    if (uiState.showSettingsDialog) {
        SettingsDialog(
            settings = uiState.settings,
            ocrStatus = uiState.ocrStatus,
            isDownloadingOcr = uiState.isDownloadingOcrModels,
            onThemeChange = onThemeChange,
            onSoundToggle = onSoundToggle,
            onAnimationsToggle = onAnimationsToggle,
            onDownloadOcrClick = onDownloadOcrClick,
            onDismiss = onDismissSettings
        )
    }

    if (uiState.showCreateDialog) {
        CreateNotebookDialog(
            onConfirm = onCreateNotebook,
            onDismiss = onDismissCreateDialog
        )
    }

    val renameTarget = uiState.renameTarget
    if (renameTarget != null) {
        RenameNotebookDialog(
            initialTitle = renameTarget.title,
            onConfirm = onConfirmRename,
            onDismiss = onDismissRename
        )
    }

    val deleteTarget = uiState.deleteTarget
    if (deleteTarget != null) {
        AlertDialog(
            onDismissRequest = onDismissDelete,
            title = { Text("Удалить блокнот?") },
            text = { Text("Блокнот «${deleteTarget.title}» и все его страницы будут удалены без возможности восстановления.") },
            confirmButton = {
                Button(
                    onClick = onConfirmDelete,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Удалить")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissDelete) { Text("Отмена") }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreateNotebookDialog(
    onConfirm: (String, Long, CoverTexture, PaperStyle, RulingTemplate) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf("Новый блокнот") }
    var colorArgb by remember { mutableLongStateOf(CoverColorPalette.defaultColor.argb) }
    var texture by remember { mutableStateOf(CoverTexture.CLASSIC_LEATHER) }
    var paperStyle by remember { mutableStateOf(PaperStyle.OFFSET) }
    var ruling by remember { mutableStateOf(RulingTemplate.LINED) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Новый блокнот") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Название") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Цвет обложки", style = MaterialTheme.typography.titleSmall)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CoverColorPalette.options.forEach { opt ->
                        val selected = colorArgb == opt.argb
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(Color(opt.argb))
                                .border(
                                    width = if (selected) 2.5.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                    shape = CircleShape
                                )
                                .clickable { colorArgb = opt.argb },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(
                                    Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
                Text("Текстура", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CoverTexture.entries.forEach { t ->
                        FilterChip(
                            selected = texture == t,
                            onClick = { texture = t },
                            label = { Text(t.displayNameRu) }
                        )
                    }
                }
                Text("Бумага", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PaperStyle.entries.forEach { p ->
                        FilterChip(
                            selected = paperStyle == p,
                            onClick = { paperStyle = p },
                            label = { Text(p.displayNameRu) }
                        )
                    }
                }
                Text("Разлиновка", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    RulingTemplate.entries.forEach { r ->
                        FilterChip(
                            selected = ruling == r,
                            onClick = { ruling = r },
                            label = { Text(r.displayNameRu) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(title, colorArgb, texture, paperStyle, ruling) }) {
                Text("Создать")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        }
    )
}

@Composable
private fun RenameNotebookDialog(
    initialTitle: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf(initialTitle) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Переименовать блокнот") },
        text = {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                singleLine = true,
                label = { Text("Название") },
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(onClick = { onConfirm(title) }, enabled = title.isNotBlank()) {
                Text("Сохранить")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        }
    )
}
