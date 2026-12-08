package com.inknotebook.core.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "page_embeds",
    foreignKeys = [
        ForeignKey(
            entity = PageEntity::class,
            parentColumns = ["id"],
            childColumns = ["page_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["page_id"])
    ]
)
data class PageEmbedEntity(
    @PrimaryKey
    val id: String,
    @ColumnInfo(name = "page_id")
    val pageId: String,
    val type: String,
    val uri: String,
    @ColumnInfo(name = "pdf_page_index")
    val pdfPageIndex: Int,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    @ColumnInfo(name = "z_order")
    val zOrder: Int,
    @ColumnInfo(name = "created_at_millis")
    val createdAtMillis: Long
)
