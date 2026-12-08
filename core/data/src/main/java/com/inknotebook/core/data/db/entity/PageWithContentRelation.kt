package com.inknotebook.core.data.db.entity

import androidx.room.Embedded
import androidx.room.Relation

data class PageWithContentRelation(
    @Embedded val page: PageEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "page_id"
    )
    val strokes: List<StrokeEntity>,
    @Relation(
        parentColumn = "id",
        entityColumn = "page_id"
    )
    val embeds: List<PageEmbedEntity>
)
