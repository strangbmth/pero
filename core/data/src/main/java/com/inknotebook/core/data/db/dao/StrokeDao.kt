package com.inknotebook.core.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.inknotebook.core.data.db.entity.StrokeEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface StrokeDao {

    @Query("SELECT * FROM strokes WHERE page_id = :pageId ORDER BY order_index ASC")
    fun observeByPage(pageId: String): Flow<List<StrokeEntity>>

    @Query("SELECT * FROM strokes WHERE page_id = :pageId ORDER BY order_index ASC")
    suspend fun getByPage(pageId: String): List<StrokeEntity>

    @Query("SELECT COALESCE(MAX(order_index), -1) FROM strokes WHERE page_id = :pageId")
    suspend fun getMaxOrderIndex(pageId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(stroke: StrokeEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(strokes: List<StrokeEntity>)

    @Query("DELETE FROM strokes WHERE id IN (:strokeIds)")
    suspend fun deleteByIds(strokeIds: List<String>)

    @Query("DELETE FROM strokes WHERE page_id = :pageId")
    suspend fun deleteAllForPage(pageId: String)

    @Query("UPDATE strokes SET color_argb = :colorArgb WHERE id IN (:strokeIds)")
    suspend fun updateColorForIds(strokeIds: List<String>, colorArgb: Long)
}
