package com.inknotebook.feature.notebook.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.inknotebook.core.data.model.CoverColorPalette
import com.inknotebook.core.data.model.CoverTexture
import com.inknotebook.core.data.model.Notebook
import com.inknotebook.core.data.model.PaperStyle
import com.inknotebook.core.data.model.RulingTemplate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotebookSettingsSheet(
    notebook: Notebook,
    isReindexingOcr: Boolean,
    isExportingPdf: Boolean,
    onApplyChanges: (
        title: String,
        coverColorArgb: Long,
        coverTexture: CoverTexture,
        logoUri: String?,
        paperStyle: PaperStyle,
        rulingTemplate: RulingTemplate
    ) -> Unit,
    onPickCoverLogo: () -> Unit,
    onClearCoverLogo: () -> Unit,
    onReindexOcr: () -> Unit,
    onExportPdfSave: () -> Unit,
    onExportPdfShare: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        NotebookSettingsContent(
            notebook = notebook,
            isReindexingOcr = isReindexingOcr,
            isExportingPdf = isExportingPdf,
            onApplyChanges = { title, color, texture, logoUri, paper, ruling ->
                onApplyChanges(title, color, texture, logoUri, paper, ruling)
                onDismiss()
            },
            onPickCoverLogo = onPickCoverLogo,
            onClearCoverLogo = onClearCoverLogo,
            onReindexOcr = onReindexOcr,
            onExportPdfSave = onExportPdfSave,
            onExportPdfShare = onExportPdfShare,
            onCancel = onDismiss
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NotebookSettingsContent(
    notebook: Notebook,
    isReindexingOcr: Boolean,
    isExportingPdf: Boolean,
    onApplyChanges: (
        title: String,
        coverColorArgb: Long,
        coverTexture: CoverTexture,
        logoUri: String?,
        paperStyle: PaperStyle,
        rulingTemplate: RulingTemplate
    ) -> Unit,
    onPickCoverLogo: () -> Unit,
    onClearCoverLogo: () -> Unit,
    onReindexOcr: () -> Unit,
    onExportPdfSave: () -> Unit,
    onExportPdfShare: () -> Unit,
    onCancel: () -> Unit
) {
    var title by remember(notebook.id, notebook.title) { mutableStateOf(notebook.title) }
    var colorArgb by remember(notebook.id, notebook.coverColorArgb) { mutableLongStateOf(notebook.coverColorArgb) }
    var texture by remember(notebook.id, notebook.coverTexture) { mutableStateOf(notebook.coverTexture) }
    var paperStyle by remember(notebook.id, notebook.paperStyle) { mutableStateOf(notebook.paperStyle) }
    var ruling by remember(notebook.id, notebook.rulingTemplate) { mutableStateOf(notebook.rulingTemplate) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Настройки блокнота", style = MaterialTheme.typography.titleLarge)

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
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(opt.argb))
                        .border(
                            width = if (selected) 3.dp else 1.dp,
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

        Text("Текстура обложки", style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CoverTexture.entries.forEach { item ->
                FilterChip(
                    selected = texture == item,
                    onClick = { texture = item },
                    label = { Text(item.displayNameRu) }
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onPickCoverLogo) {
                Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Лого обложки")
            }
            TextButton(onClick = onClearCoverLogo, enabled = notebook.logoUri != null) {
                Text("Сбросить лого")
            }
        }

        Text("Тип бумаги", style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PaperStyle.entries.forEach { item ->
                FilterChip(
                    selected = paperStyle == item,
                    onClick = { paperStyle = item },
                    label = { Text(item.displayNameRu) }
                )
            }
        }

        Text("Разлиновка", style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RulingTemplate.entries.forEach { item ->
                FilterChip(
                    selected = ruling == item,
                    onClick = { ruling = item },
                    label = { Text(item.displayNameRu) }
                )
            }
        }

        HorizontalDivider()

        Text("Индексация и экспорт", style = MaterialTheme.typography.titleSmall)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onExportPdfSave,
                enabled = !isExportingPdf,
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Сохранить PDF")
            }
            OutlinedButton(
                onClick = onExportPdfShare,
                enabled = !isExportingPdf,
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Поделиться")
            }
        }

        OutlinedButton(
            onClick = onReindexOcr,
            enabled = !isReindexingOcr,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (isReindexingOcr) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Индексация почерка...")
            } else {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Переиндексировать OCR вручную")
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            horizontalArrangement = Arrangement.End
        ) {
            TextButton(onClick = onCancel) { Text("Отмена") }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = {
                    onApplyChanges(
                        title.trim().ifEmpty { notebook.title },
                        colorArgb,
                        texture,
                        notebook.logoUri,
                        paperStyle,
                        ruling
                    )
                }
            ) {
                Text("Применить")
            }
        }
    }
}
