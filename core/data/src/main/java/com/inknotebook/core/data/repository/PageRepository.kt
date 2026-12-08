package com.inknotebook.core.data.repository

import androidx.room.withTransaction
import com.inknotebook.core.data.db.InkNotebookDatabase
import com.inknotebook.core.data.db.dao.NotebookDao
import com.inknotebook.core.data.db.dao.PageDao
import com.inknotebook.core.data.db.dao.PageEmbedDao
import com.inknotebook.core.data.db.dao.StrokeDao
import com.inknotebook.core.data.db.entity.PageEntity
import com.inknotebook.core.data.db.toDomain
import com.inknotebook.core.data.db.toEntity
import com.inknotebook.core.data.model.Page
import com.inknotebook.core.data.model.PageEmbed
import com.inknotebook.core.data.model.PageWithContent
import com.inknotebook.core.data.model.StoredStroke
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

interface PageRepository {
    fun observePages(notebookId: String): Flow<List<Page>>
    fun observePagesWithContent(notebookId: String): Flow<List<PageWithContent>>
    fun observePageContent(pageId: String): Flow<PageWithContent?>
    suspend fun getPageContent(pageId: String): PageWithContent?
    suspend fun getOrCreatePageAt(notebookId: String, pageIndex: Int): Page
    suspend fun appendPage(notebookId: String): Page
    suspend fun updatePageTitle(pageId: String, title: String)
    suspend fun saveStroke(stroke: StoredStroke)
    suspend fun deleteStrokes(pageId: String, strokeIds: List<String>)
    suspend fun replacePageStrokes(pageId: String, strokes: List<StoredStroke>)
    suspend fun updateStrokesColor(pageId: String, strokeIds: List<String>, colorArgb: Long)
    suspend fun addEmbed(embed: PageEmbed)
    suspend fun updateEmbedBounds(embedId: String, pageId: String, x: Float, y: Float, width: Float, height: Float)
    suspend fun deleteEmbed(embedId: String, pageId: String)
    suspend fun markPageOcrDirty(pageId: String)
    suspend fun markNotebookOcrDirty(notebookId: String)
    suspend fun updatePageOcrResult(pageId: String, ocrText: String, updatedAtMillis: Long)
    suspend fun getOcrDirtyPages(): List<Page>
}

@Singleton
class RoomPageRepository @Inject constructor(
    private val database: InkNotebookDatabase,
    private val notebookDao: NotebookDao,
    private val pageDao: PageDao,
    private val strokeDao: StrokeDao,
    private val pageEmbedDao: PageEmbedDao
) : PageRepository {

    override fun observePages(notebookId: String): Flow<List<Page>> =
        pageDao.observeByNotebook(notebookId).map { list -> list.map { it.toDomain() } }

    override fun observePagesWithContent(notebookId: String): Flow<List<PageWithContent>> =
        pageDao.observePagesWithContent(notebookId).map { list -> list.map { it.toDomain() } }

    override fun observePageContent(pageId: String): Flow<PageWithContent?> =
        pageDao.observePageWithContent(pageId).map { it?.toDomain() }

    override suspend fun getPageContent(pageId: String): PageWithContent? =
        pageDao.getPageWithContent(pageId)?.toDomain()

    override suspend fun getOrCreatePageAt(notebookId: String, pageIndex: Int): Page {
        require(pageIndex >= 0) { "pageIndex must be non-negative" }
        return database.withTransaction {
            val existing = pageDao.getByIndex(notebookId, pageIndex)
            if (existing != null) return@withTransaction existing.toDomain()

            val now = System.currentTimeMillis()
            val entity = PageEntity(
                id = UUID.randomUUID().toString(),
                notebookId = notebookId,
                pageIndex = pageIndex,
                title = "",
                widthPx = Page.DEFAULT_WIDTH_PX,
                heightPx = Page.DEFAULT_HEIGHT_PX,
                ocrText = "",
                ocrDirty = false,
                ocrUpdatedAtMillis = null,
                createdAtMillis = now,
                updatedAtMillis = now
            )
            pageDao.insert(entity)
            notebookDao.touchUpdatedAt(notebookId, now)
            entity.toDomain()
        }
    }

    override suspend fun appendPage(notebookId: String): Page {
        return database.withTransaction {
            val nextIndex = pageDao.getMaxPageIndex(notebookId) + 1
            val now = System.currentTimeMillis()
            val entity = PageEntity(
                id = UUID.randomUUID().toString(),
                notebookId = notebookId,
                pageIndex = nextIndex,
                title = "",
                widthPx = Page.DEFAULT_WIDTH_PX,
                heightPx = Page.DEFAULT_HEIGHT_PX,
                ocrText = "",
                ocrDirty = false,
                ocrUpdatedAtMillis = null,
                createdAtMillis = now,
                updatedAtMillis = now
            )
            pageDao.insert(entity)
            notebookDao.touchUpdatedAt(notebookId, now)
            entity.toDomain()
        }
    }

    override suspend fun updatePageTitle(pageId: String, title: String) {
        val now = System.currentTimeMillis()
        pageDao.updateTitle(pageId, title.trim(), now)
        touchParentNotebook(pageId, now)
    }

    override suspend fun saveStroke(stroke: StoredStroke) {
        val now = System.currentTimeMillis()
        database.withTransaction {
            val orderIndex = if (stroke.orderIndex >= 0) {
                stroke.orderIndex
            } else {
                strokeDao.getMaxOrderIndex(stroke.pageId) + 1
            }
            strokeDao.insert(stroke.copy(orderIndex = orderIndex).toEntity())
            pageDao.markOcrDirty(stroke.pageId, now)
            touchParentNotebook(stroke.pageId, now)
        }
    }

    override suspend fun deleteStrokes(pageId: String, strokeIds: List<String>) {
        if (strokeIds.isEmpty()) return
        val now = System.currentTimeMillis()
        database.withTransaction {
            strokeDao.deleteByIds(strokeIds)
            pageDao.markOcrDirty(pageId, now)
            touchParentNotebook(pageId, now)
        }
    }

    override suspend fun replacePageStrokes(pageId: String, strokes: List<StoredStroke>) {
        val now = System.currentTimeMillis()
        database.withTransaction {
            strokeDao.deleteAllForPage(pageId)
            if (strokes.isNotEmpty()) {
                strokeDao.insertAll(
                    strokes.mapIndexed { index, item ->
                        item.copy(pageId = pageId, orderIndex = index).toEntity()
                    }
                )
            }
            pageDao.markOcrDirty(pageId, now)
            touchParentNotebook(pageId, now)
        }
    }

    override suspend fun updateStrokesColor(
        pageId: String,
        strokeIds: List<String>,
        colorArgb: Long
    ) {
        if (strokeIds.isEmpty()) return
        val now = System.currentTimeMillis()
        database.withTransaction {
            strokeDao.updateColorForIds(strokeIds, colorArgb)
            touchParentNotebook(pageId, now)
        }
    }

    override suspend fun addEmbed(embed: PageEmbed) {
        val now = System.currentTimeMillis()
        database.withTransaction {
            val zOrder = if (embed.zOrder >= 0) {
                embed.zOrder
            } else {
                pageEmbedDao.getMaxZOrder(embed.pageId) + 1
            }
            pageEmbedDao.insert(embed.copy(zOrder = zOrder).toEntity())
            touchParentNotebook(embed.pageId, now)
        }
    }

    override suspend fun updateEmbedBounds(
        embedId: String,
        pageId: String,
        x: Float,
        y: Float,
        width: Float,
        height: Float
    ) {
        val now = System.currentTimeMillis()
        database.withTransaction {
            pageEmbedDao.updateBounds(embedId, x, y, width, height)
            touchParentNotebook(pageId, now)
        }
    }

    override suspend fun deleteEmbed(embedId: String, pageId: String) {
        val now = System.currentTimeMillis()
        database.withTransaction {
            pageEmbedDao.deleteById(embedId)
            touchParentNotebook(pageId, now)
        }
    }

    override suspend fun markPageOcrDirty(pageId: String) {
        pageDao.markOcrDirty(pageId, System.currentTimeMillis())
    }

    override suspend fun markNotebookOcrDirty(notebookId: String) {
        pageDao.markNotebookPagesOcrDirty(notebookId)
    }

    override suspend fun updatePageOcrResult(
        pageId: String,
        ocrText: String,
        updatedAtMillis: Long
    ) {
        pageDao.updateOcrResult(pageId, ocrText, updatedAtMillis)
    }

    override suspend fun getOcrDirtyPages(): List<Page> =
        pageDao.getOcrDirtyPages().map { it.toDomain() }

    private suspend fun touchParentNotebook(pageId: String, timestamp: Long) {
        val page = pageDao.getPageWithContent(pageId)?.page ?: return
        notebookDao.touchUpdatedAt(page.notebookId, timestamp)
    }
}
