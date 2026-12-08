package com.inknotebook.core.pdfexport

import android.content.Context
import android.graphics.Canvas
import android.graphics.pdf.PdfDocument
import android.net.Uri
import com.inknotebook.core.data.repository.NotebookRepository
import com.inknotebook.core.data.repository.PageRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.Closeable
import java.io.File
import java.io.OutputStream
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt

data class PdfExportResult(
    val pageCount: Int,
    val outputFile: File? = null
)

interface PdfDocumentSession : Closeable {
    fun renderPage(widthPt: Int, heightPt: Int, pageNumberOneBased: Int, draw: (Canvas) -> Unit)
    fun writeTo(outputStream: OutputStream)
}

interface PdfDocumentFactory {
    fun openSession(): PdfDocumentSession
}

@Singleton
class AndroidPdfDocumentFactory @Inject constructor() : PdfDocumentFactory {
    override fun openSession(): PdfDocumentSession = object : PdfDocumentSession {
        private val document = PdfDocument()

        override fun renderPage(
            widthPt: Int,
            heightPt: Int,
            pageNumberOneBased: Int,
            draw: (Canvas) -> Unit
        ) {
            val pageInfo = PdfDocument.PageInfo.Builder(widthPt, heightPt, pageNumberOneBased).create()
            val page = document.startPage(pageInfo)
            try {
                draw(page.canvas)
            } finally {
                document.finishPage(page)
            }
        }

        override fun writeTo(outputStream: OutputStream) {
            document.writeTo(outputStream)
        }

        override fun close() {
            document.close()
        }
    }
}

interface PdfExporter {
    suspend fun exportToStream(
        notebookId: String,
        outputStream: OutputStream,
        targetWidthPt: Int = DEFAULT_PDF_WIDTH_PT
    ): PdfExportResult

    suspend fun exportToUri(
        notebookId: String,
        destinationUri: Uri,
        targetWidthPt: Int = DEFAULT_PDF_WIDTH_PT
    ): PdfExportResult

    suspend fun exportToCacheFile(
        notebookId: String,
        targetWidthPt: Int = DEFAULT_PDF_WIDTH_PT
    ): PdfExportResult

    companion object {
        // A4 width in PostScript points (1/72 inch)
        const val DEFAULT_PDF_WIDTH_PT = 595
    }
}

/**
 * Exports notebooks to PDF using android.graphics.pdf.PdfDocument (never PrintedPdfDocument)
 * with exact visual parity to on-screen layer ordering. Export only (no PDF import).
 */
@Singleton
class PdfNotebookExporter @Inject constructor(
    @ApplicationContext private val context: Context,
    private val notebookRepository: NotebookRepository,
    private val pageRepository: PageRepository,
    private val pageLayerDrawer: AndroidPdfPageLayerDrawer,
    private val documentFactory: PdfDocumentFactory
) : PdfExporter {

    override suspend fun exportToStream(
        notebookId: String,
        outputStream: OutputStream,
        targetWidthPt: Int
    ): PdfExportResult = withContext(Dispatchers.IO) {
        val notebook = requireNotNull(notebookRepository.getNotebook(notebookId)) {
            "Notebook $notebookId not found"
        }
        val pages = pageRepository.observePagesWithContent(notebookId).first()
            .sortedBy { it.page.pageIndex }

        documentFactory.openSession().use { session ->
            pages.forEachIndexed { idx, content ->
                val pageW = content.page.widthPx.coerceAtLeast(1)
                val pageH = content.page.heightPx.coerceAtLeast(1)
                val pdfW = targetWidthPt.coerceAtLeast(72)
                val pdfH = (pdfW * (pageH.toFloat() / pageW.toFloat())).roundToInt().coerceAtLeast(72)

                session.renderPage(pdfW, pdfH, idx + 1) { canvas ->
                    pageLayerDrawer.drawPageWithContext(
                        context = context,
                        canvas = canvas,
                        pageWidthPx = pageW,
                        pageHeightPx = pageH,
                        targetPdfWidthPt = pdfW,
                        targetPdfHeightPt = pdfH,
                        paperStyle = notebook.paperStyle,
                        rulingTemplate = notebook.rulingTemplate,
                        strokes = content.strokes,
                        embeds = content.embeds
                    )
                }
            }
            session.writeTo(outputStream)
        }
        PdfExportResult(pageCount = pages.size)
    }

    override suspend fun exportToUri(
        notebookId: String,
        destinationUri: Uri,
        targetWidthPt: Int
    ): PdfExportResult = withContext(Dispatchers.IO) {
        val stream = requireNotNull(context.contentResolver.openOutputStream(destinationUri)) {
            "Unable to open output stream for $destinationUri"
        }
        stream.use { out ->
            exportToStream(notebookId, out, targetWidthPt)
        }
    }

    override suspend fun exportToCacheFile(
        notebookId: String,
        targetWidthPt: Int
    ): PdfExportResult = withContext(Dispatchers.IO) {
        val notebook = requireNotNull(notebookRepository.getNotebook(notebookId)) {
            "Notebook $notebookId not found"
        }
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val safeTitle = notebook.title
            .replace(Regex("[\\\\/:*?\"<>|]"), "_")
            .ifBlank { "notebook" }
        val file = File(exportDir, "${safeTitle}_${System.currentTimeMillis()}.pdf")
        val result = file.outputStream().use { out ->
            exportToStream(notebookId, out, targetWidthPt)
        }
        result.copy(outputFile = file)
    }
}
