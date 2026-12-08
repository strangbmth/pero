package com.inknotebook.core.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.inknotebook.core.data.db.entity.PageEntity
import com.inknotebook.core.data.db.entity.PageWithContentRelation
import kotlinx.coroutines.flow.Flow

@Dao
interface PageDao {

    @Query("SELECT MAX(COALESCE(ocr_updated_at_millis, updated_at_millis)) FROM pages")
    fun observeLastPageUpdateMillis(): Flow<Long?>

    @Query("SELECT * FROM pages WHERE notebook_id = :notebookId ORDER BY page_index ASC")
    fun observeByNotebook(notebookId: String): Flow<List<PageEntity>>

    @Transaction
    @Query("SELECT * FROM pages WHERE notebook_id = :notebookId ORDER BY page_index ASC")
    fun observePagesWithContent(notebookId: String): Flow<List<PageWithContentRelation>>

    @Transaction
    @Query("SELECT * FROM pages WHERE id = :pageId")
    fun observePageWithContent(pageId: String): Flow<PageWithContentRelation?>

    @Transaction
    @Query("SELECT * FROM pages WHERE id = :pageId")
    suspend fun getPageWithContent(pageId: String): PageWithContentRelation?

    @Query("SELECT * FROM pages WHERE notebook_id = :notebookId ORDER BY page_index ASC")
    suspend fun getByNotebook(notebookId: String): List<PageEntity>

    @Query("SELECT * FROM pages WHERE notebook_id = :notebookId AND page_index = :pageIndex LIMIT 1")
    suspend fun getByIndex(notebookId: String, pageIndex: Int): PageEntity?

    @Query("SELECT COALESCE(MAX(page_index), -1) FROM pages WHERE notebook_id = :notebookId")
    suspend fun getMaxPageIndex(notebookId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(page: PageEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(pages: List<PageEntity>)

    @Query("UPDATE pages SET title = :title, updated_at_millis = :updatedAtMillis WHERE id = :pageId")
    suspend fun updateTitle(pageId: String, title: String, updatedAtMillis: Long)

    @Query("UPDATE pages SET ocr_dirty = 1, updated_at_millis = :updatedAtMillis WHERE id = :pageId")
    suspend fun markOcrDirty(pageId: String, updatedAtMillis: Long)

    @Query("UPDATE pages SET ocr_dirty = 1 WHERE notebook_id = :notebookId")
    suspend fun markNotebookPagesOcrDirty(notebookId: String)

    @Query(
        """
        UPDATE pages
        SET ocr_text = :ocrText, ocr_dirty = 0, ocr_updated_at_millis = :ocrUpdatedAtMillis
        WHERE id = :pageId
        """
    )
    suspend fun updateOcrResult(pageId: String, ocrText: String, ocrUpdatedAtMillis: Long)

    @Query("SELECT * FROM pages WHERE ocr_dirty = 1 ORDER BY updated_at_millis DESC")
    suspend fun getOcrDirtyPages(): List<PageEntity>

    @Query(
        """
        SELECT * FROM pages
        WHERE (title LIKE '%' || :query || '%' ESCAPE '\'
               OR ocr_text LIKE '%' || :query || '%' ESCAPE '\')
        ORDER BY updated_at_millis DESC
        """
    )
    suspend fun searchByTitleOrOcr(query: String): List<PageEntity>
}
