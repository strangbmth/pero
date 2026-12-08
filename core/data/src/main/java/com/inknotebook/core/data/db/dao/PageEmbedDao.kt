package com.inknotebook.core.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.inknotebook.core.data.db.entity.PageEmbedEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PageEmbedDao {

    @Query("SELECT * FROM page_embeds WHERE page_id = :pageId ORDER BY z_order ASC")
    fun observeByPage(pageId: String): Flow<List<PageEmbedEntity>>

    @Query("SELECT * FROM page_embeds WHERE page_id = :pageId ORDER BY z_order ASC")
    suspend fun getByPage(pageId: String): List<PageEmbedEntity>

    @Query("SELECT COALESCE(MAX(z_order), -1) FROM page_embeds WHERE page_id = :pageId")
    suspend fun getMaxZOrder(pageId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(embed: PageEmbedEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(embeds: List<PageEmbedEntity>)

    @Query(
        """
        UPDATE page_embeds
        SET x = :x, y = :y, width = :width, height = :height
        WHERE id = :embedId
        """
    )
    suspend fun updateBounds(embedId: String, x: Float, y: Float, width: Float, height: Float)

    @Query("DELETE FROM page_embeds WHERE id = :embedId")
    suspend fun deleteById(embedId: String)
}
