package com.inknotebook.feature.notebook.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Gesture
import androidx.compose.material.icons.filled.Highlight
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.inknotebook.core.data.model.InkColorPalette
import com.inknotebook.core.data.model.NotebookToolMode
import com.inknotebook.core.data.model.PenPreset
import com.inknotebook.core.data.model.PenPresets
import com.inknotebook.core.data.model.PenToolCategory

@Composable
fun NotebookToolbar(
    visible: Boolean,
    activeToolMode: NotebookToolMode,
    selectedPreset: PenPreset,
    selectedColorArgb: Long,
    canUndo: Boolean,
    canRedo: Boolean,
    hasClipboard: Boolean,
    onBackToLibrary: () -> Unit,
    onSelectPreset: (PenPreset) -> Unit,
    onSelectColor: (Long) -> Unit,
    onSelectToolMode: (NotebookToolMode) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onPaste: () -> Unit,
    onInsertImageClick: () -> Unit,
    onInsertPdfClick: () -> Unit,
    onOpenToolSettings: () -> Unit,
    onOpenNotebookSettings: () -> Unit,
    onHideToolbar: () -> Unit,
    modifier: Modifier = Modifier,
    animationsEnabled: Boolean = true
) {
    var expandedCategory by remember { mutableStateOf<PenToolCategory?>(null) }
    var showInsertMenu by remember { mutableStateOf(false) }

    AnimatedVisibility(
        visible = visible,
        enter = if (animationsEnabled) slideInVertically { -it } else EnterTransition.None,
        exit = if (animationsEnabled) slideOutVertically { -it } else ExitTransition.None,
        modifier = modifier
    ) {
        Surface(
            tonalElevation = 4.dp,
            shadowElevation = 6.dp,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                // Row 1: Navigation, 7 writing tools, eraser, lasso, undo/redo, settings
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    IconButton(onClick = onBackToLibrary) {
                        Icon(Icons.Default.FolderOpen, contentDescription = "Библиотека")
                    }

                    // 7 Pen tools with 2-preset selector dropdown
                    PenToolCategory.entries.forEach { category ->
                        val isCategoryActive = activeToolMode == NotebookToolMode.PEN &&
                            selectedPreset.category == category
                        Box {
                            FilterChip(
                                selected = isCategoryActive,
                                onClick = {
                                    if (isCategoryActive) {
                                        expandedCategory = category
                                    } else {
                                        onSelectPreset(PenPresets.byCategory(category).first())
                                        expandedCategory = category
                                    }
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = categoryIcon(category),
                                        contentDescription = category.displayNameRu,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                label = {
                                    val label = if (isCategoryActive) {
                                        selectedPreset.displayNameRu
                                    } else {
                                        category.displayNameRu
                                    }
                                    Text(label, maxLines = 1)
                                }
                            )
                            DropdownMenu(
                                expanded = expandedCategory == category,
                                onDismissRequest = { expandedCategory = null }
                            ) {
                                PenPresets.byCategory(category).forEach { preset ->
                                    DropdownMenuItem(
                                        text = { Text(preset.displayNameRu) },
                                        onClick = {
                                            onSelectPreset(preset)
                                            expandedCategory = null
                                        }
                                    )
                                }
                            }
                        }
                    }

                    FilterChip(
                        selected = activeToolMode == NotebookToolMode.ERASER,
                        onClick = { onSelectToolMode(NotebookToolMode.ERASER) },
                        leadingIcon = {
                            Icon(Icons.Default.AutoFixHigh, contentDescription = "Ластик", modifier = Modifier.size(18.dp))
                        },
                        label = { Text("Ластик") }
                    )

                    FilterChip(
                        selected = activeToolMode == NotebookToolMode.LASSO,
                        onClick = { onSelectToolMode(NotebookToolMode.LASSO) },
                        leadingIcon = {
                            Icon(Icons.Default.SelectAll, contentDescription = "Лассо", modifier = Modifier.size(18.dp))
                        },
                        label = { Text("Лассо") }
                    )

                    if (hasClipboard) {
                        IconButton(onClick = onPaste) {
                            Icon(Icons.Default.ContentPaste, contentDescription = "Вставить")
                        }
                    }

                    Box {
                        IconButton(onClick = { showInsertMenu = true }) {
                            Icon(Icons.Default.AddPhotoAlternate, contentDescription = "Вставить объект")
                        }
                        DropdownMenu(
                            expanded = showInsertMenu,
                            onDismissRequest = { showInsertMenu = false }
                        ) {
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Default.AddPhotoAlternate, contentDescription = null) },
                                text = { Text("Вставить изображение") },
                                onClick = {
                                    showInsertMenu = false
                                    onInsertImageClick()
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Default.PictureAsPdf, contentDescription = null) },
                                text = { Text("Вставить PDF") },
                                onClick = {
                                    showInsertMenu = false
                                    onInsertPdfClick()
                                }
                            )
                        }
                    }

                    IconButton(onClick = onUndo, enabled = canUndo) {
                        Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Отменить")
                    }
                    IconButton(onClick = onRedo, enabled = canRedo) {
                        Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = "Повторить")
                    }
                    IconButton(onClick = onOpenToolSettings) {
                        Icon(Icons.Default.Tune, contentDescription = "Чувствительность и ластик")
                    }
                    IconButton(onClick = onOpenNotebookSettings) {
                        Icon(Icons.Default.Settings, contentDescription = "Настройки блокнота")
                    }
                    IconButton(onClick = onHideToolbar) {
                        Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Скрыть панель")
                    }
                }

                // Row 2: On-the-fly ink color palette (available immediately while writing)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, start = 6.dp, end = 6.dp)
                        .horizontalScroll(rememberScrollState())
                ) {
                    Text(
                        text = "Цвет:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    InkColorPalette.options.forEach { option ->
                        val isSelected = option.argb == selectedColorArgb
                        Box(
                            modifier = Modifier
                                .size(if (isSelected) 28.dp else 24.dp)
                                .clip(CircleShape)
                                .background(Color(option.argb))
                                .border(
                                    width = if (isSelected) 2.5.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Gray.copy(alpha = 0.5f),
                                    shape = CircleShape
                                )
                                .clickable { onSelectColor(option.argb) }
                        )
                    }
                }
            }
        }
    }
}

private fun categoryIcon(category: PenToolCategory): ImageVector = when (category) {
    PenToolCategory.GEL -> Icons.Default.Create
    PenToolCategory.BALLPOINT -> Icons.Default.Edit
    PenToolCategory.FOUNTAIN -> Icons.Default.Draw
    PenToolCategory.PENCIL -> Icons.Default.Brush
    PenToolCategory.MECHANICAL_PENCIL -> Icons.Default.Gesture
    PenToolCategory.MARKER -> Icons.Default.Highlight
    PenToolCategory.FINELINER -> Icons.Default.Edit
}
