package com.inknotebook.core.pdfexport

import android.content.Context
import android.graphics.Canvas
import android.graphics.Matrix
import androidx.core.graphics.withScale
import com.inknotebook.core.data.model.PageEmbed
import com.inknotebook.core.data.model.PaperStyle
import com.inknotebook.core.data.model.RulingTemplate
import com.inknotebook.core.data.model.StoredStroke
import com.inknotebook.core.data.serialization.StrokeSerializer
import com.inknotebook.core.inkrendering.brush.BrushPresetProvider
import com.inknotebook.core.inkrendering.canvas.DryInkLayerRenderer
import com.inknotebook.core.inkrendering.canvas.EmbedBitmapLoader
import com.inknotebook.core.inkrendering.canvas.EmbedRenderer
import com.inknotebook.core.inkrendering.canvas.PaperRenderer
import com.inknotebook.core.inkrendering.canvas.toRenderableStroke
import javax.inject.Inject

/**
 * Abstraction for drawing page layers onto a PdfDocument Canvas in strict order:
 * 1. Paper background
 * 2. Dry ink strokes
 * 3. Baked image/PDF embeds
 * 4. Translucent ruling ON TOP
 */
interface PdfPageLayerDrawer {
    fun drawPage(
        canvas: Canvas,
        pageWidthPx: Int,
        pageHeightPx: Int,
        targetPdfWidthPt: Int,
        targetPdfHeightPt: Int,
        paperStyle: PaperStyle,
        rulingTemplate: RulingTemplate,
        strokes: List<StoredStroke>,
        embeds: List<PageEmbed>
    )
}

class AndroidPdfPageLayerDrawer @Inject constructor(
    private val strokeSerializer: StrokeSerializer,
    private val brushPresetProvider: BrushPresetProvider
) : PdfPageLayerDrawer {

    private val dryRenderer: DryInkLayerRenderer by lazy { DryInkLayerRenderer() }

    override fun drawPage(
        canvas: Canvas,
        pageWidthPx: Int,
        pageHeightPx: Int,
        targetPdfWidthPt: Int,
        targetPdfHeightPt: Int,
        paperStyle: PaperStyle,
        rulingTemplate: RulingTemplate,
        strokes: List<StoredStroke>,
        embeds: List<PageEmbed>
    ) {
        error("Use drawPageWithLoader(context, ...) for embed bitmap decoding")
    }

    fun drawPageWithContext(
        context: Context,
        canvas: Canvas,
        pageWidthPx: Int,
        pageHeightPx: Int,
        targetPdfWidthPt: Int,
        targetPdfHeightPt: Int,
        paperStyle: PaperStyle,
        rulingTemplate: RulingTemplate,
        strokes: List<StoredStroke>,
        embeds: List<PageEmbed>
    ) {
        val scaleX = targetPdfWidthPt.toFloat() / pageWidthPx.coerceAtLeast(1).toFloat()
        val scaleY = targetPdfHeightPt.toFloat() / pageHeightPx.coerceAtLeast(1).toFloat()
        val embedLoader = if (embeds.isNotEmpty()) EmbedBitmapLoader(context) else null

        try {
            canvas.withScale(scaleX, scaleY) {
                // 1. Paper background
                PaperRenderer.drawPaperBackground(
                    canvas = canvas,
                    width = pageWidthPx.toFloat(),
                    height = pageHeightPx.toFloat(),
                    paperStyle = paperStyle
                )

                // 2. Dry strokes (only reconstruct Ink objects if strokes exist)
                if (strokes.isNotEmpty()) {
                    val renderables = strokes.map {
                        it.toRenderableStroke(strokeSerializer, brushPresetProvider)
                    }
                    dryRenderer.drawDryStrokes(
                        canvas = canvas,
                        strokes = renderables,
                        pageToTargetTransform = Matrix()
                    )
                }

                // 3. Baked image / PDF embeds
                if (embeds.isNotEmpty() && embedLoader != null) {
                    EmbedRenderer.drawEmbeds(
                        canvas = canvas,
                        embeds = embeds,
                        bitmapProvider = { embed -> embedLoader.getCachedOrLoad(embed) }
                    )
                }

                // 4. Translucent ruling ON TOP
                PaperRenderer.drawRulingOverlay(
                    canvas = canvas,
                    width = pageWidthPx.toFloat(),
                    height = pageHeightPx.toFloat(),
                    rulingTemplate = rulingTemplate
                )
            }
        } finally {
            embedLoader?.clear()
        }
    }
}
