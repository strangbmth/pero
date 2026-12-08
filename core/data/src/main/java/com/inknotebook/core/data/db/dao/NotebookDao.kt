package com.inknotebook.core.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.inknotebook.core.data.db.entity.NotebookEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface NotebookDao {

    @Query("SELECT * FROM notebooks ORDER BY sort_order ASC, updated_at_millis DESC")
    fun observeAll(): Flow<List<NotebookEntity>>

    @Query("SELECT * FROM notebooks ORDER BY sort_order ASC, updated_at_millis DESC")
    suspend fun getAll(): List<NotebookEntity>

    @Query("SELECT * FROM notebooks WHERE id = :id")
    fun observeById(id: String): Flow<NotebookEntity?>

    @Query("SELECT * FROM notebooks WHERE id = :id")
    suspend fun getById(id: String): NotebookEntity?

    @Query("SELECT COALESCE(MAX(sort_order), -1) FROM notebooks")
    suspend fun getMaxSortOrder(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(notebook: NotebookEntity)

    @Update
    suspend fun update(notebook: NotebookEntity)

    @Query("UPDATE notebooks SET title = :title, updated_at_millis = :updatedAtMillis WHERE id = :id")
    suspend fun rename(id: String, title: String, updatedAtMillis: Long)

    @Query("UPDATE notebooks SET is_favorite = :isFavorite, updated_at_millis = :updatedAtMillis WHERE id = :id")
    suspend fun setFavorite(id: String, isFavorite: Boolean, updatedAtMillis: Long)

    @Query("UPDATE notebooks SET sort_order = :sortOrder WHERE id = :id")
    suspend fun updateSortOrder(id: String, sortOrder: Int)

    @Query("UPDATE notebooks SET updated_at_millis = :updatedAtMillis WHERE id = :id")
    suspend fun touchUpdatedAt(id: String, updatedAtMillis: Long)

    @Query("DELETE FROM notebooks WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query(
        """
        SELECT * FROM notebooks
        WHERE (:text = '' OR title LIKE '%' || :text || '%' ESCAPE '\')
          AND (:createdFrom IS NULL OR created_at_millis >= :createdFrom)
          AND (:createdTo IS NULL OR created_at_millis <= :createdTo)
          AND (:updatedFrom IS NULL OR updated_at_millis >= :updatedFrom)
          AND (:updatedTo IS NULL OR updated_at_millis <= :updatedTo)
        ORDER BY sort_order ASC, updated_at_millis DESC
        """
    )
    suspend fun searchByTitleOrDates(
        text: String,
        createdFrom: Long?,
        createdTo: Long?,
        updatedFrom: Long?,
        updatedTo: Long?
    ): List<NotebookEntity>
}
