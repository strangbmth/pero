package com.inknotebook.core.data.repository

import androidx.room.withTransaction
import com.inknotebook.core.data.db.InkNotebookDatabase
import com.inknotebook.core.data.db.dao.NotebookDao
import com.inknotebook.core.data.db.dao.PageDao
import com.inknotebook.core.data.db.dao.PageEmbedDao
import com.inknotebook.core.data.db.dao.StrokeDao
import com.inknotebook.core.data.db.entity.NotebookEntity
import com.inknotebook.core.data.db.entity.PageEntity
import com.inknotebook.core.data.db.toDomain
import com.inknotebook.core.data.db.toEntity
import com.inknotebook.core.data.model.CoverColorPalette
import com.inknotebook.core.data.model.CoverTexture
import com.inknotebook.core.data.model.Notebook
import com.inknotebook.core.data.model.Page
import com.inknotebook.core.data.model.PaperStyle
import com.inknotebook.core.data.model.RulingTemplate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

interface NotebookRepository {
    fun observeNotebooks(): Flow<List<Notebook>>
    fun observeNotebook(notebookId: String): Flow<Notebook?>
    suspend fun getNotebook(notebookId: String): Notebook?
    suspend fun createNotebook(
        title: String,
        coverColorArgb: Long = CoverColorPalette.defaultColor.argb,
        coverTexture: CoverTexture = CoverTexture.CLASSIC_LEATHER,
        logoUri: String? = null,
        paperStyle: PaperStyle = PaperStyle.OFFSET,
        rulingTemplate: RulingTemplate = RulingTemplate.LINED
    ): Notebook
    suspend fun updateNotebook(notebook: Notebook)
    suspend fun renameNotebook(notebookId: String, title: String)
    suspend fun duplicateNotebook(notebookId: String, copySuffix: String = " (копия)"): Notebook?
    suspend fun deleteNotebook(notebookId: String)
    suspend fun toggleFavorite(notebookId: String)
    suspend fun reorderNotebooks(orderedNotebookIds: List<String>)
}

@Singleton
class RoomNotebookRepository @Inject constructor(
    private val database: InkNotebookDatabase,
    private val notebookDao: NotebookDao,
    private val pageDao: PageDao,
    private val strokeDao: StrokeDao,
    private val pageEmbedDao: PageEmbedDao
) : NotebookRepository {

    override fun observeNotebooks(): Flow<List<Notebook>> =
        notebookDao.observeAll().map { entities -> entities.map { it.toDomain() } }

    override fun observeNotebook(notebookId: String): Flow<Notebook?> =
        notebookDao.observeById(notebookId).map { it?.toDomain() }

    override suspend fun getNotebook(notebookId: String): Notebook? =
        notebookDao.getById(notebookId)?.toDomain()

    override suspend fun createNotebook(
        title: String,
        coverColorArgb: Long,
        coverTexture: CoverTexture,
        logoUri: String?,
        paperStyle: PaperStyle,
        rulingTemplate: RulingTemplate
    ): Notebook {
        val now = System.currentTimeMillis()
        val notebookId = UUID.randomUUID().toString()
        val trimmedTitle = title.trim().ifEmpty { "Мой блокнот" }

        return database.withTransaction {
            val nextSortOrder = notebookDao.getMaxSortOrder() + 1
            val entity = NotebookEntity(
                id = notebookId,
                title = trimmedTitle,
                coverColorArgb = coverColorArgb,
                coverTexture = coverTexture.id,
                logoUri = logoUri,
                paperStyle = paperStyle.id,
                rulingTemplate = rulingTemplate.id,
                sortOrder = nextSortOrder,
                isFavorite = false,
                createdAtMillis = now,
                updatedAtMillis = now
            )
            notebookDao.insert(entity)

            // Every notebook starts with page 0 ready to write.
            val firstPage = PageEntity(
                id = UUID.randomUUID().toString(),
                notebookId = notebookId,
                pageIndex = 0,
                title = "",
                widthPx = Page.DEFAULT_WIDTH_PX,
                heightPx = Page.DEFAULT_HEIGHT_PX,
                ocrText = "",
                ocrDirty = false,
                ocrUpdatedAtMillis = null,
                createdAtMillis = now,
                updatedAtMillis = now
            )
            pageDao.insert(firstPage)
            entity.toDomain()
        }
    }

    override suspend fun updateNotebook(notebook: Notebook) {
        notebookDao.update(notebook.copy(updatedAtMillis = System.currentTimeMillis()).toEntity())
    }

    override suspend fun renameNotebook(notebookId: String, title: String) {
        val sanitized = title.trim()
        if (sanitized.isEmpty()) return
        notebookDao.rename(notebookId, sanitized, System.currentTimeMillis())
    }

    override suspend fun duplicateNotebook(notebookId: String, copySuffix: String): Notebook? {
        return database.withTransaction {
            val source = notebookDao.getById(notebookId) ?: return@withTransaction null
            val now = System.currentTimeMillis()
            val newNotebookId = UUID.randomUUID().toString()
            val nextSortOrder = notebookDao.getMaxSortOrder() + 1
            val copiedNotebook = source.copy(
                id = newNotebookId,
                title = "${source.title}$copySuffix",
                sortOrder = nextSortOrder,
                isFavorite = false,
                createdAtMillis = now,
                updatedAtMillis = now
            )
            notebookDao.insert(copiedNotebook)

            val sourcePages = pageDao.getByNotebook(notebookId)
            for (sourcePage in sourcePages) {
                val newPageId = UUID.randomUUID().toString()
                pageDao.insert(
                    sourcePage.copy(
                        id = newPageId,
                        notebookId = newNotebookId,
                        createdAtMillis = now,
                        updatedAtMillis = now
                    )
                )
                val strokes = strokeDao.getByPage(sourcePage.id).map { stroke ->
                    stroke.copy(
                        id = UUID.randomUUID().toString(),
                        pageId = newPageId,
                        createdAtMillis = now
                    )
                }
                if (strokes.isNotEmpty()) {
                    strokeDao.insertAll(strokes)
                }
                val embeds = pageEmbedDao.getByPage(sourcePage.id).map { embed ->
                    embed.copy(
                        id = UUID.randomUUID().toString(),
                        pageId = newPageId,
                        createdAtMillis = now
                    )
                }
                if (embeds.isNotEmpty()) {
                    pageEmbedDao.insertAll(embeds)
                }
            }
            copiedNotebook.toDomain()
        }
    }

    override suspend fun deleteNotebook(notebookId: String) {
        notebookDao.deleteById(notebookId)
    }

    override suspend fun toggleFavorite(notebookId: String) {
        val current = notebookDao.getById(notebookId) ?: return
        notebookDao.setFavorite(notebookId, !current.isFavorite, System.currentTimeMillis())
    }

    override suspend fun reorderNotebooks(orderedNotebookIds: List<String>) {
        database.withTransaction {
            orderedNotebookIds.forEachIndexed { index, id ->
                notebookDao.updateSortOrder(id, index)
            }
        }
    }
}
