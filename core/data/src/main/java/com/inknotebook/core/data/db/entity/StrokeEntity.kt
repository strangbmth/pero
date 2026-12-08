package com.inknotebook.core.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "strokes",
    foreignKeys = [
        ForeignKey(
            entity = PageEntity::class,
            parentColumns = ["id"],
            childColumns = ["page_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["page_id", "order_index"])
    ]
)
data class StrokeEntity(
    @PrimaryKey
    val id: String,
    @ColumnInfo(name = "page_id")
    val pageId: String,
    @ColumnInfo(name = "order_index")
    val orderIndex: Int,
    @ColumnInfo(name = "brush_preset_id")
    val brushPresetId: String,
    @ColumnInfo(name = "color_argb")
    val colorArgb: Long,
    @ColumnInfo(name = "size_px")
    val sizePx: Float,
    @ColumnInfo(name = "pressure_sensitivity")
    val pressureSensitivity: Float,
    @ColumnInfo(name = "thickness_scale")
    val thicknessScale: Float,
    @ColumnInfo(name = "stroke_input_blob", typeAffinity = ColumnInfo.BLOB)
    val strokeInputBlob: ByteArray,
    @ColumnInfo(name = "created_at_millis")
    val createdAtMillis: Long
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is StrokeEntity) return false
        return id == other.id &&
            pageId == other.pageId &&
            orderIndex == other.orderIndex &&
            brushPresetId == other.brushPresetId &&
            colorArgb == other.colorArgb &&
            sizePx == other.sizePx &&
            pressureSensitivity == other.pressureSensitivity &&
            thicknessScale == other.thicknessScale &&
            strokeInputBlob.contentEquals(other.strokeInputBlob) &&
            createdAtMillis == other.createdAtMillis
    }

    override fun hashCode(): Int {
        var result = id.hashCode()
        result = 31 * result + pageId.hashCode()
        result = 31 * result + orderIndex
        result = 31 * result + brushPresetId.hashCode()
        result = 31 * result + colorArgb.hashCode()
        result = 31 * result + sizePx.hashCode()
        result = 31 * result + pressureSensitivity.hashCode()
        result = 31 * result + thicknessScale.hashCode()
        result = 31 * result + strokeInputBlob.contentHashCode()
        result = 31 * result + createdAtMillis.hashCode()
        return result
    }
}
