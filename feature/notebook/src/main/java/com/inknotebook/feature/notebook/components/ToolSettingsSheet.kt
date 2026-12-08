package com.inknotebook.feature.notebook.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.inknotebook.core.data.model.EraserMode
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ToolSettingsSheet(
    pressureSensitivity: Float,
    thicknessScale: Float,
    eraserMode: EraserMode,
    onPressureChange: (Float) -> Unit,
    onThicknessChange: (Float) -> Unit,
    onEraserModeChange: (EraserMode) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        ToolSettingsContent(
            pressureSensitivity = pressureSensitivity,
            thicknessScale = thicknessScale,
            eraserMode = eraserMode,
            onPressureChange = onPressureChange,
            onThicknessChange = onThicknessChange,
            onEraserModeChange = onEraserModeChange
        )
    }
}

@Composable
internal fun ToolSettingsContent(
    pressureSensitivity: Float,
    thicknessScale: Float,
    eraserMode: EraserMode,
    onPressureChange: (Float) -> Unit,
    onThicknessChange: (Float) -> Unit,
    onEraserModeChange: (EraserMode) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 16.dp)
    ) {
        Text(
            text = "Чувствительность пера и ластик",
            style = MaterialTheme.typography.titleMedium
        )
        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Сила нажима: ${(pressureSensitivity * 100).roundToInt()}%",
            style = MaterialTheme.typography.bodyMedium
        )
        Slider(
            value = pressureSensitivity,
            onValueChange = onPressureChange,
            valueRange = 0.25f..2.0f
        )

        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Толщина линии: ${(thicknessScale * 100).roundToInt()}%",
            style = MaterialTheme.typography.bodyMedium
        )
        Slider(
            value = thicknessScale,
            onValueChange = onThicknessChange,
            valueRange = 0.4f..2.5f
        )

        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Режим ластика",
            style = MaterialTheme.typography.bodyMedium
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            FilterChip(
                selected = eraserMode == EraserMode.BY_STROKE,
                onClick = { onEraserModeChange(EraserMode.BY_STROKE) },
                label = { Text("По штриху") }
            )
            FilterChip(
                selected = eraserMode == EraserMode.BY_AREA,
                onClick = { onEraserModeChange(EraserMode.BY_AREA) },
                label = { Text("По области") }
            )
        }
        Spacer(modifier = Modifier.height(24.dp))
    }
}
