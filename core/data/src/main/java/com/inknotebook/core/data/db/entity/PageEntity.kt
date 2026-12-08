package com.inknotebook.core.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "pages",
    foreignKeys = [
        ForeignKey(
            entity = NotebookEntity::class,
            parentColumns = ["id"],
            childColumns = ["notebook_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["notebook_id"]),
        Index(value = ["notebook_id", "page_index"], unique = true)
    ]
)
data class PageEntity(
    @PrimaryKey
    val id: String,
    @ColumnInfo(name = "notebook_id")
    val notebookId: String,
    @ColumnInfo(name = "page_index")
    val pageIndex: Int,
    val title: String,
    @ColumnInfo(name = "width_px")
    val widthPx: Int,
    @ColumnInfo(name = "height_px")
    val heightPx: Int,
    @ColumnInfo(name = "ocr_text")
    val ocrText: String,
    @ColumnInfo(name = "ocr_dirty")
    val ocrDirty: Boolean,
    @ColumnInfo(name = "ocr_updated_at_millis")
    val ocrUpdatedAtMillis: Long?,
    @ColumnInfo(name = "created_at_millis")
    val createdAtMillis: Long,
    @ColumnInfo(name = "updated_at_millis")
    val updatedAtMillis: Long
)
