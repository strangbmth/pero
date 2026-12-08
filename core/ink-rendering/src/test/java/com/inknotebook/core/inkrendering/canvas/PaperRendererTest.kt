package com.inknotebook.core.inkrendering.canvas

import android.graphics.Bitmap
import android.graphics.Canvas
import com.inknotebook.core.data.model.PaperStyle
import com.inknotebook.core.data.model.RulingTemplate
import org.junit.Assert.assertNotEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PaperRendererTest {

    @Test
    fun `all paper styles and ruling templates render onto bitmap canvas`() {
        PaperStyle.entries.forEach { style ->
            RulingTemplate.entries.forEach { template ->
                val bmp = Bitmap.createBitmap(400, 560, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bmp)
                PaperRenderer.drawPaperBackground(canvas, 400f, 560f, style)
                PaperRenderer.drawRulingOverlay(canvas, 400f, 560f, template)
                assertNotEquals(0, bmp.getPixel(10, 10))
                bmp.recycle()
            }
        }
    }
}
