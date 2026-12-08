package com.inknotebook.feature.library.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.inknotebook.core.data.model.AppSettings
import com.inknotebook.core.data.model.ThemeMode
import com.inknotebook.core.data.ocr.OcrModelStatus

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsDialog(
    settings: AppSettings,
    ocrStatus: OcrModelStatus,
    isDownloadingOcr: Boolean,
    onThemeChange: (ThemeMode) -> Unit,
    onSoundToggle: (Boolean) -> Unit,
    onAnimationsToggle: (Boolean) -> Unit,
    onDownloadOcrClick: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Настройки приложения") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("Тема оформления", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeChoiceChip(
                        label = "Системная",
                        selected = settings.themeMode == ThemeMode.SYSTEM,
                        onClick = { onThemeChange(ThemeMode.SYSTEM) }
                    )
                    ThemeChoiceChip(
                        label = "Светлая",
                        selected = settings.themeMode == ThemeMode.LIGHT,
                        onClick = { onThemeChange(ThemeMode.LIGHT) }
                    )
                    ThemeChoiceChip(
                        label = "Тёмная",
                        selected = settings.themeMode == ThemeMode.DARK,
                        onClick = { onThemeChange(ThemeMode.DARK) }
                    )
                }

                HorizontalDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Звук перелистывания", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "Воспроизводить шелест бумаги",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = settings.pageTurnSoundEnabled,
                        onCheckedChange = onSoundToggle
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Анимации", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "Раскрытие обложки и перелистывание страниц",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = settings.animationsEnabled,
                        onCheckedChange = onAnimationsToggle
                    )
                }

                HorizontalDivider()

                Text("Распознавание рукописного текста (OCR)", style = MaterialTheme.typography.titleSmall)
                Text(
                    text = buildString {
                        append("Русский (ru-RU): ")
                        append(if (ocrStatus.russianDownloaded) "загружена" else "не загружена")
                        append("\nАнглийский (en-US): ")
                        append(if (ocrStatus.englishDownloaded) "загружена" else "не загружена")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(2.dp))
                OutlinedButton(
                    onClick = onDownloadOcrClick,
                    enabled = !isDownloadingOcr,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (isDownloadingOcr) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Text("Проверить / загрузить офлайн-модели")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Готово") }
        }
    )
}

@Composable
private fun ThemeChoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) }
    )
}
