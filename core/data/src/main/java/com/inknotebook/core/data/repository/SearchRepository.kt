package com.inknotebook.core.data.repository

import com.inknotebook.core.data.db.dao.NotebookDao
import com.inknotebook.core.data.db.dao.PageDao
import com.inknotebook.core.data.db.toDomain
import com.inknotebook.core.data.model.Notebook
import com.inknotebook.core.data.model.NotebookSearchHit
import com.inknotebook.core.data.model.SearchMatchSource
import com.inknotebook.core.data.model.SearchQuery
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

interface SearchRepository {
    fun observeSearch(query: SearchQuery): Flow<List<NotebookSearchHit>>
    suspend fun search(query: SearchQuery): List<NotebookSearchHit>
}

@Singleton
class RoomSearchRepository @Inject constructor(
    private val notebookDao: NotebookDao,
    private val pageDao: PageDao
) : SearchRepository {

    override fun observeSearch(query: SearchQuery): Flow<List<NotebookSearchHit>> =
        combine(
            notebookDao.observeAll(),
            pageDao.observeLastPageUpdateMillis()
        ) { _, _ ->
            search(query)
        }

    override suspend fun search(query: SearchQuery): List<NotebookSearchHit> =
        withContext(Dispatchers.IO) {
            if (query.isEmpty) return@withContext emptyList()

            val trimmed = query.text.trim()
            val escaped = escapeLikeQuery(trimmed)
            val allNotebooks = notebookDao.getAll().map { it.toDomain() }
            val notebooksById = allNotebooks.associateBy { it.id }

            val dateMatchingNotebooks = allNotebooks.filter { matchesDateRange(it, query) }
            val dateMatchingIds = dateMatchingNotebooks.mapTo(HashSet()) { it.id }

            val hits = mutableListOf<NotebookSearchHit>()

            if (trimmed.isEmpty()) {
                // Pure date filter search
                for (nb in dateMatchingNotebooks) {
                    hits += NotebookSearchHit(
                        notebook = nb,
                        pageId = null,
                        pageIndex = null,
                        matchSource = SearchMatchSource.DATE,
                        snippet = nb.title
                    )
                }
                return@withContext hits
            }

            val titleMatches = notebookDao.searchByTitleOrDates(
                text = escaped,
                createdFrom = query.createdFromMillis,
                createdTo = query.createdToMillis,
                updatedFrom = query.updatedFromMillis,
                updatedTo = query.updatedToMillis
            ).map { it.toDomain() }

            for (nb in titleMatches) {
                hits += NotebookSearchHit(
                    notebook = nb,
                    pageId = null,
                    pageIndex = null,
                    matchSource = SearchMatchSource.NOTEBOOK_TITLE,
                    snippet = nb.title
                )
            }

            val pageMatches = pageDao.searchByTitleOrOcr(escaped)
            for (page in pageMatches) {
                val notebook = notebooksById[page.notebookId] ?: continue
                if (page.notebookId !in dateMatchingIds) continue

                val titleContains = page.title.contains(trimmed, ignoreCase = true)
                val ocrContains = page.ocrText.contains(trimmed, ignoreCase = true)

                if (titleContains) {
                    hits += NotebookSearchHit(
                        notebook = notebook,
                        pageId = page.id,
                        pageIndex = page.pageIndex,
                        matchSource = SearchMatchSource.PAGE_TITLE,
                        snippet = page.title
                    )
                }
                if (ocrContains) {
                    hits += NotebookSearchHit(
                        notebook = notebook,
                        pageId = page.id,
                        pageIndex = page.pageIndex,
                        matchSource = SearchMatchSource.OCR_TEXT,
                        snippet = extractSnippet(page.ocrText, trimmed)
                    )
                }
            }

            hits
        }

    private fun matchesDateRange(notebook: Notebook, query: SearchQuery): Boolean {
        if (query.createdFromMillis != null && notebook.createdAtMillis < query.createdFromMillis) {
            return false
        }
        if (query.createdToMillis != null && notebook.createdAtMillis > query.createdToMillis) {
            return false
        }
        if (query.updatedFromMillis != null && notebook.updatedAtMillis < query.updatedFromMillis) {
            return false
        }
        if (query.updatedToMillis != null && notebook.updatedAtMillis > query.updatedToMillis) {
            return false
        }
        return true
    }

    internal companion object {
        fun escapeLikeQuery(raw: String): String =
            raw.replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_")

        fun extractSnippet(text: String, query: String, radius: Int = 32): String {
            val normalized = text.replace('\n', ' ').trim()
            val idx = normalized.indexOf(query, ignoreCase = true)
            if (idx < 0) return normalized.take(radius * 2)
            val start = (idx - radius).coerceAtLeast(0)
            val end = (idx + query.length + radius).coerceAtMost(normalized.length)
            val prefix = if (start > 0) "…" else ""
            val suffix = if (end < normalized.length) "…" else ""
            return "$prefix${normalized.substring(start, end)}$suffix"
        }
    }
}
