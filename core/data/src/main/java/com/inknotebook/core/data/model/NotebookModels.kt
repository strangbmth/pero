package com.inknotebook.core.data.model

data class Notebook(
    val id: String,
    val title: String,
    val coverColorArgb: Long,
    val coverTexture: CoverTexture,
    val logoUri: String?,
    val paperStyle: PaperStyle,
    val rulingTemplate: RulingTemplate,
    val sortOrder: Int,
    val isFavorite: Boolean,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)

data class Page(
    val id: String,
    val notebookId: String,
    val pageIndex: Int,
    val title: String,
    val widthPx: Int,
    val heightPx: Int,
    val ocrText: String,
    val ocrDirty: Boolean,
    val ocrUpdatedAtMillis: Long?,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
) {
    companion object {
        const val DEFAULT_WIDTH_PX = 1600
        const val DEFAULT_HEIGHT_PX = 2260
    }
}

data class StoredStroke(
    val id: String,
    val pageId: String,
    val orderIndex: Int,
    val brushPresetId: String,
    val colorArgb: Long,
    val sizePx: Float,
    val pressureSensitivity: Float,
    val thicknessScale: Float,
    val inputBatchBytes: ByteArray,
    val createdAtMillis: Long
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is StoredStroke) return false
        return id == other.id &&
            pageId == other.pageId &&
            orderIndex == other.orderIndex &&
            brushPresetId == other.brushPresetId &&
            colorArgb == other.colorArgb &&
            sizePx == other.sizePx &&
            pressureSensitivity == other.pressureSensitivity &&
            thicknessScale == other.thicknessScale &&
            inputBatchBytes.contentEquals(other.inputBatchBytes) &&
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
        result = 31 * result + inputBatchBytes.contentHashCode()
        result = 31 * result + createdAtMillis.hashCode()
        return result
    }
}

enum class EmbedType(val id: String) {
    IMAGE("image"),
    PDF_PAGE("pdf_page");

    companion object {
        fun fromId(id: String): EmbedType =
            entries.firstOrNull { it.id == id } ?: IMAGE
    }
}

data class PageEmbed(
    val id: String,
    val pageId: String,
    val type: EmbedType,
    val uri: String,
    val pdfPageIndex: Int,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val zOrder: Int,
    val createdAtMillis: Long
)

data class PageWithContent(
    val page: Page,
    val strokes: List<StoredStroke>,
    val embeds: List<PageEmbed>
)
