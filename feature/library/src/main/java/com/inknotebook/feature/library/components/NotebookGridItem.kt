package com.inknotebook.feature.library.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.inknotebook.core.data.model.Notebook
import com.inknotebook.core.inkrendering.cover.BookCoverCard
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NotebookGridItem(
    notebook: Notebook,
    isListMode: Boolean,
    canMoveEarlier: Boolean,
    canMoveLater: Boolean,
    onOpen: () -> Unit,
    onRename: () -> Unit,
    onDuplicate: () -> Unit,
    onExportPdfSave: () -> Unit,
    onExportPdfShare: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDelete: () -> Unit,
    onMoveEarlier: () -> Unit,
    onMoveLater: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showContextMenu by remember { mutableStateOf(false) }
    var swipeOffsetX by remember { mutableFloatStateOf(0f) }
    val animatedOffsetX by animateFloatAsState(targetValue = swipeOffsetX, label = "swipeAction")
    val formattedDate = remember(notebook.updatedAtMillis) {
        SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).format(Date(notebook.updatedAtMillis))
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
    ) {
        // Revealed quick-action strip when swiping left
        if (animatedOffsetX < -12f) {
            Row(
                modifier = Modifier
                    .matchParentSize()
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        swipeOffsetX = 0f
                        onToggleFavorite()
                    }
                ) {
                    Icon(
                        imageVector = if (notebook.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                        contentDescription = "Избранное",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(
                    onClick = {
                        swipeOffsetX = 0f
                        onDelete()
                    }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Delete,
                        contentDescription = "Удалить",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(16.dp),
            tonalElevation = 1.dp,
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(animatedOffsetX.roundToInt(), 0) }
                .pointerInput(notebook.id) {
                    detectHorizontalDragGestures(
                        onHorizontalDrag = { _, dragAmount ->
                            swipeOffsetX = (swipeOffsetX + dragAmount).coerceIn(-168f, 0f)
                        },
                        onDragEnd = {
                            swipeOffsetX = if (swipeOffsetX < -72f) -152f else 0f
                        },
                        onDragCancel = {
                            swipeOffsetX = 0f
                        }
                    )
                }
                .combinedClickable(
                    onClick = {
                        if (swipeOffsetX < -10f) {
                            swipeOffsetX = 0f
                        } else {
                            onOpen()
                        }
                    },
                    onLongClick = { showContextMenu = true }
                )
        ) {
            if (isListMode) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BookCoverCard(
                        title = notebook.title,
                        coverColorArgb = notebook.coverColorArgb,
                        coverTexture = notebook.coverTexture,
                        logoUri = notebook.logoUri,
                        modifier = Modifier.width(68.dp)
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = notebook.title,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1
                            )
                            if (notebook.isFavorite) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.Rounded.Star,
                                    contentDescription = "Избранное",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${notebook.paperStyle.displayNameRu} • ${notebook.rulingTemplate.displayNameRu}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Обновлён: $formattedDate",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { showContextMenu = true }) {
                        Icon(Icons.Rounded.MoreVert, contentDescription = "Меню блокнота")
                    }
                }
            } else {
                Column(
                    modifier = Modifier.padding(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        BookCoverCard(
                            title = notebook.title,
                            coverColorArgb = notebook.coverColorArgb,
                            coverTexture = notebook.coverTexture,
                            logoUri = notebook.logoUri,
                            subtitle = formattedDate,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (notebook.isFavorite) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Star,
                                    contentDescription = "Избранное",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier
                                        .padding(4.dp)
                                        .size(16.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${notebook.paperStyle.displayNameRu} • ${notebook.rulingTemplate.displayNameRu}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                            maxLines = 1
                        )
                        IconButton(
                            onClick = { showContextMenu = true },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                Icons.Rounded.MoreVert,
                                contentDescription = "Действия",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            DropdownMenu(
                expanded = showContextMenu,
                onDismissRequest = { showContextMenu = false }
            ) {
                DropdownMenuItem(
                    text = { Text(if (notebook.isFavorite) "Убрать из избранного" else "В избранное") },
                    leadingIcon = {
                        Icon(
                            if (notebook.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                            contentDescription = null
                        )
                    },
                    onClick = {
                        showContextMenu = false
                        onToggleFavorite()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Переименовать") },
                    leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                    onClick = {
                        showContextMenu = false
                        onRename()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Дублировать") },
                    leadingIcon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null) },
                    onClick = {
                        showContextMenu = false
                        onDuplicate()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Экспорт в PDF (сохранить)") },
                    leadingIcon = { Icon(Icons.Rounded.PictureAsPdf, contentDescription = null) },
                    onClick = {
                        showContextMenu = false
                        onExportPdfSave()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Поделиться PDF") },
                    leadingIcon = { Icon(Icons.Rounded.Share, contentDescription = null) },
                    onClick = {
                        showContextMenu = false
                        onExportPdfShare()
                    }
                )
                if (canMoveEarlier) {
                    DropdownMenuItem(
                        text = { Text("Переместить раньше") },
                        leadingIcon = { Icon(Icons.Rounded.ArrowBack, contentDescription = null) },
                        onClick = {
                            showContextMenu = false
                            onMoveEarlier()
                        }
                    )
                }
                if (canMoveLater) {
                    DropdownMenuItem(
                        text = { Text("Переместить позже") },
                        leadingIcon = { Icon(Icons.Rounded.ArrowForward, contentDescription = null) },
                        onClick = {
                            showContextMenu = false
                            onMoveLater()
                        }
                    )
                }
                DropdownMenuItem(
                    text = { Text("Удалить", color = MaterialTheme.colorScheme.error) },
                    leadingIcon = {
                        Icon(
                            Icons.Rounded.Delete,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error
                        )
                    },
                    onClick = {
                        showContextMenu = false
                        onDelete()
                    }
                )
            }
        }
    }
}
