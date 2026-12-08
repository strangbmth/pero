package com.inknotebook.core.inkrendering.canvas

import android.graphics.Canvas
import android.graphics.Matrix
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.core.graphics.withMatrix
import androidx.ink.rendering.android.canvas.CanvasStrokeRenderer
import com.inknotebook.core.data.model.PageEmbed
import com.inknotebook.core.data.model.PaperStyle
import com.inknotebook.core.data.model.RulingTemplate

/**
 * Renders finalized dry strokes onto any Android Canvas (screen or PDF)
 * using androidx.ink.rendering.android.canvas.CanvasStrokeRenderer.
 */
class DryInkLayerRenderer(
    private val strokeRenderer: CanvasStrokeRenderer = CanvasStrokeRenderer.create()
) {
    fun drawDryStrokes(
        canvas: Canvas,
        strokes: List<RenderableStroke>,
        pageToTargetTransform: Matrix
    ) {
        if (strokes.isEmpty()) return
        for (item in strokes) {
            strokeRenderer.draw(canvas, item.stroke, pageToTargetTransform)
        }
    }

    fun drawRawStrokes(
        canvas: Canvas,
        strokes: List<androidx.ink.strokes.Stroke>,
        pageToTargetTransform: Matrix
    ) {
        if (strokes.isEmpty()) return
        for (stroke in strokes) {
            strokeRenderer.draw(canvas, stroke, pageToTargetTransform)
        }
    }
}

/**
 * Lightweight static 4-layer page renderer used for peeking/background pages during PageCurl.
 */
@Composable
fun StaticPageCanvas(
    paperStyle: PaperStyle,
    rulingTemplate: RulingTemplate,
    pageWidthPx: Float,
    pageHeightPx: Float,
    strokes: List<RenderableStroke>,
    embeds: List<PageEmbed>,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val dryRenderer = remember { DryInkLayerRenderer() }
    val embedLoader = remember(context) { EmbedBitmapLoader(context) }
    val viewportState = remember(pageWidthPx, pageHeightPx) {
        PageViewportState(pageWidthPx = pageWidthPx, pageHeightPx = pageHeightPx)
    }
    val pageToViewMatrix = remember { Matrix() }
    val identityMatrix = remember { Matrix() }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { size ->
                viewportState.updateViewportSize(size.width.toFloat(), size.height.toFloat())
            }
    ) {
        val nativeCanvas = drawContext.canvas.nativeCanvas
        viewportState.populatePageToViewMatrix(pageToViewMatrix)
        nativeCanvas.withMatrix(pageToViewMatrix) {
            PaperRenderer.drawPaperBackground(nativeCanvas, pageWidthPx, pageHeightPx, paperStyle)
            dryRenderer.drawDryStrokes(nativeCanvas, strokes, identityMatrix)
            EmbedRenderer.drawEmbeds(nativeCanvas, embeds) { embedLoader.getCachedOrLoad(it) }
            PaperRenderer.drawRulingOverlay(nativeCanvas, pageWidthPx, pageHeightPx, rulingTemplate)
        }
    }
}
