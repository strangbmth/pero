package com.inknotebook.core.data.model

/**
 * Paper background styles applied uniformly across all pages of a notebook.
 */
enum class PaperStyle(
    val id: String,
    val displayNameRu: String,
    val displayNameEn: String,
    val baseColorArgb: Long,
    val grainAlpha: Float
) {
    COATED(
        id = "coated",
        displayNameRu = "Мелованная",
        displayNameEn = "Coated",
        baseColorArgb = 0xFFFAF9F5,
        grainAlpha = 0.02f
    ),
    KRAFT(
        id = "kraft",
        displayNameRu = "Крафтовая",
        displayNameEn = "Kraft",
        baseColorArgb = 0xFFDCC6A0,
        grainAlpha = 0.09f
    ),
    OFFSET(
        id = "offset",
        displayNameRu = "Офсетная",
        displayNameEn = "Offset",
        baseColorArgb = 0xFFF3EFE3,
        grainAlpha = 0.05f
    ),
    SMOOTH_WHITE(
        id = "smooth_white",
        displayNameRu = "Чистый белый",
        displayNameEn = "Smooth White",
        baseColorArgb = 0xFFFFFFFF,
        grainAlpha = 0.0f
    );

    companion object {
        fun fromId(id: String): PaperStyle =
            entries.firstOrNull { it.id == id } ?: OFFSET
    }
}

/**
 * Translucent ruling templates rendered above strokes and embeds.
 */
enum class RulingTemplate(
    val id: String,
    val displayNameRu: String,
    val displayNameEn: String
) {
    LINED(
        id = "lined",
        displayNameRu = "Линия",
        displayNameEn = "Lined"
    ),
    GRID(
        id = "grid",
        displayNameRu = "Клетка",
        displayNameEn = "Grid"
    ),
    DOTS(
        id = "dots",
        displayNameRu = "Точки",
        displayNameEn = "Dotted"
    ),
    PLANNER(
        id = "planner",
        displayNameRu = "Планнер",
        displayNameEn = "Planner"
    ),
    BLANK(
        id = "blank",
        displayNameRu = "Чистый лист",
        displayNameEn = "Blank"
    );

    companion object {
        fun fromId(id: String): RulingTemplate =
            entries.firstOrNull { it.id == id } ?: LINED
    }
}
