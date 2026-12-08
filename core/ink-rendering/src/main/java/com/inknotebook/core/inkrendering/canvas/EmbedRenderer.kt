package com.inknotebook.core.inkrendering.canvas

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.util.LruCache
import com.inknotebook.core.data.model.EmbedType
import com.inknotebook.core.data.model.PageEmbed
import java.io.File
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Loads, caches, and draws image/PDF-page embeds in page coordinates.
 * Shared by interactive screen rendering and core:pdf-export.
 */
class EmbedBitmapLoader(
    private val context: Context,
    maxMemoryKb: Int = 32 * 1024
) {
    private val cache = object : LruCache<String, Bitmap>(maxMemoryKb) {
        override fun sizeOf(key: String, value: Bitmap): Int =
            (value.allocationByteCount / 1024).coerceAtLeast(1)
    }

    fun getCachedOrLoad(embed: PageEmbed): Bitmap? {
        val cacheKey = "${embed.id}_${embed.uri}_${embed.pdfPageIndex}"
        cache.get(cacheKey)?.let { return it }

        val loaded = when (embed.type) {
            EmbedType.IMAGE -> decodeImage(embed.uri, maxEdgePx = 2048)
            EmbedType.PDF_PAGE -> renderPdfPage(embed.uri, embed.pdfPageIndex, targetWidthPx = 1400)
        }
        if (loaded != null) {
            cache.put(cacheKey, loaded)
        }
        return loaded
    }

    fun clear() {
        cache.evictAll()
    }

    private fun decodeImage(uriString: String, maxEdgePx: Int): Bitmap? {
        return runCatching {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            openStream(uriString)?.use { BitmapFactory.decodeStream(it, null, boundsOpts) }
            val sampleSize = computeSampleSize(boundsOpts.outWidth, boundsOpts.outHeight, maxEdgePx)
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            openStream(uriString)?.use { BitmapFactory.decodeStream(it, null, decodeOpts) }
        }.getOrNull()
    }

    private fun renderPdfPage(uriString: String, pageIndex: Int, targetWidthPx: Int): Bitmap? {
        return runCatching {
            openFileDescriptor(uriString)?.use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    if (renderer.pageCount == 0) return null
                    val safeIndex = pageIndex.coerceIn(0, renderer.pageCount - 1)
                    renderer.openPage(safeIndex).use { page ->
                        val aspect = page.height.toFloat() / page.width.coerceAtLeast(1).toFloat()
                        val w = targetWidthPx.coerceAtLeast(1)
                        val h = (w * aspect).roundToInt().coerceAtLeast(1)
                        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                        bmp.eraseColor(Color.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bmp
                    }
                }
            }
        }.getOrNull()
    }

    private fun openStream(uriString: String) =
        if (uriString.startsWith("/")) {
            File(uriString).takeIf { it.exists() }?.inputStream()
        } else {
            context.contentResolver.openInputStream(Uri.parse(uriString))
        }

    private fun openFileDescriptor(uriString: String): ParcelFileDescriptor? =
        if (uriString.startsWith("/")) {
            val file = File(uriString)
            if (file.exists()) ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY) else null
        } else {
            context.contentResolver.openFileDescriptor(Uri.parse(uriString), "r")
        }

    private fun computeSampleSize(width: Int, height: Int, maxEdgePx: Int): Int {
        var sample = 1
        val maxDim = max(width, height)
        while (maxDim / sample > maxEdgePx) {
            sample *= 2
        }
        return sample
    }
}

object EmbedRenderer {

    private val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val placeholderBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2f
        color = Color.argb(120, 120, 120, 120)
    }

    fun drawEmbeds(
        canvas: Canvas,
        embeds: List<PageEmbed>,
        bitmapProvider: (PageEmbed) -> Bitmap?
    ) {
        if (embeds.isEmpty()) return
        val destRect = RectF()
        for (embed in embeds.sortedBy { it.zOrder }) {
            destRect.set(embed.x, embed.y, embed.x + embed.width, embed.y + embed.height)
            val bmp = bitmapProvider(embed)
            if (bmp != null && !bmp.isRecycled) {
                canvas.drawBitmap(bmp, null, destRect, bitmapPaint)
            } else {
                canvas.drawRect(destRect, placeholderBorderPaint)
            }
        }
    }
}
