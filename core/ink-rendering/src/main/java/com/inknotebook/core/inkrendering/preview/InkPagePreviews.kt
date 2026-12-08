package com.inknotebook.core.inkrendering.preview

import android.graphics.Color
import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.inknotebook.core.data.model.PaperStyle
import com.inknotebook.core.data.model.RulingTemplate
import com.inknotebook.core.inkrendering.canvas.PaperRenderer

@Composable
private fun PaperAndRulingPreviewCard(
    paperStyle: PaperStyle,
    rulingTemplate: RulingTemplate,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        tonalElevation = 2.dp
    ) {
        Column(modifier = Modifier.padding(6.dp)) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.71f)
            ) {
                val nativeCanvas = drawContext.canvas.nativeCanvas
                // 1. Paper background
                PaperRenderer.drawPaperBackground(nativeCanvas, size.width, size.height, paperStyle)

                // 2. Sample simulated stroke to demonstrate translucent ruling rendered ON TOP
                val sampleStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(26, 27, 30)
                    strokeWidth = 6f
                    style = Paint.Style.STROKE
                    strokeCap = Paint.Cap.ROUND
                }
                nativeCanvas.drawLine(
                    size.width * 0.14f,
                    size.height * 0.35f,
                    size.width * 0.82f,
                    size.height * 0.42f,
                    sampleStrokePaint
                )

                // 4. Translucent ruling ON TOP
                PaperRenderer.drawRulingOverlay(nativeCanvas, size.width, size.height, rulingTemplate)
            }
            Text(
                text = "${paperStyle.displayNameRu} • ${rulingTemplate.displayNameRu}",
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 720, name = "Paper Styles")
@Composable
private fun PaperStylesPreview() {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(8.dp)
    ) {
        PaperStyle.entries.forEach { style ->
            PaperAndRulingPreviewCard(
                paperStyle = style,
                rulingTemplate = RulingTemplate.LINED,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 900, name = "Ruling Templates Over Ink")
@Composable
private fun RulingTemplatesPreview() {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(8.dp)
    ) {
        RulingTemplate.entries.forEach { template ->
            PaperAndRulingPreviewCard(
                paperStyle = PaperStyle.OFFSET,
                rulingTemplate = template,
                modifier = Modifier.weight(1f)
            )
        }
    }
}
