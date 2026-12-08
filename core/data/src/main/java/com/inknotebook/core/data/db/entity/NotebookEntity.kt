package com.inknotebook.core.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "notebooks")
data class NotebookEntity(
    @PrimaryKey
    val id: String,
    val title: String,
    @ColumnInfo(name = "cover_color_argb")
    val coverColorArgb: Long,
    @ColumnInfo(name = "cover_texture")
    val coverTexture: String,
    @ColumnInfo(name = "logo_uri")
    val logoUri: String?,
    @ColumnInfo(name = "paper_style")
    val paperStyle: String,
    @ColumnInfo(name = "ruling_template")
    val rulingTemplate: String,
    @ColumnInfo(name = "sort_order")
    val sortOrder: Int,
    @ColumnInfo(name = "is_favorite")
    val isFavorite: Boolean,
    @ColumnInfo(name = "created_at_millis")
    val createdAtMillis: Long,
    @ColumnInfo(name = "updated_at_millis")
    val updatedAtMillis: Long
)
