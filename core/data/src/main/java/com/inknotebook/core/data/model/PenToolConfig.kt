package com.inknotebook.core.data.model

/**
 * Seven writing instruments per section 2.3 of TECHNICAL_SPECIFICATION.md.
 */
enum class PenToolCategory(
    val id: String,
    val displayNameRu: String,
    val displayNameEn: String
) {
    GEL("gel", "Гелевая ручка", "Gel pen"),
    BALLPOINT("ballpoint", "Шариковая ручка", "Ballpoint pen"),
    FOUNTAIN("fountain", "Перьевая ручка", "Fountain pen"),
    PENCIL("pencil", "Карандаш", "Pencil"),
    MECHANICAL_PENCIL("mechanical_pencil", "Механический карандаш", "Mechanical pencil"),
    MARKER("marker", "Маркер / Хайлайтер", "Marker / Highlighter"),
    FINELINER("fineliner", "Линер", "Fineliner")
}

enum class BrushStyleKind {
    PRESSURE_PEN,
    MARKER,
    HIGHLIGHTER
}

/**
 * Named pen preset using stylized Russian names only (no real brand names).
 */
data class PenPreset(
    val id: String,
    val category: PenToolCategory,
    val displayNameRu: String,
    val displayNameEn: String,
    val baseSizePx: Float,
    val baseAlpha: Float,
    val brushStyleKind: BrushStyleKind,
    val pressureWeight: Float
)

enum class NotebookToolMode {
    PEN,
    ERASER,
    LASSO
}

data class InkColorOption(
    val id: String,
    val argb: Long,
    val displayNameRu: String
)

object InkColorPalette {
    val options: List<InkColorOption> = listOf(
        InkColorOption("obsidian", 0xFF1A1B1E, "Чёрные чернила"),
        InkColorOption("cobalt", 0xFF1B437A, "Синие чернила"),
        InkColorOption("crimson", 0xFF9E2A2B, "Бордово-красный"),
        InkColorOption("pine", 0xFF215E41, "Тёмно-зелёный"),
        InkColorOption("graphite", 0xFF5C6066, "Графитовый"),
        InkColorOption("sepia", 0xFF6E472B, "Сепия"),
        InkColorOption("violet", 0xFF5A3E7A, "Фиолетовый"),
        InkColorOption("sun_highlight", 0xFFFFDF4D, "Жёлтый маркер"),
        InkColorOption("mint_highlight", 0xFF7BE0AD, "Мятный маркер"),
        InkColorOption("rose_highlight", 0xFFF79AD3, "Розовый маркер")
    )

    val defaultColorArgb: Long = options.first().argb
}

object PenPresets {
    val all: List<PenPreset> = listOf(
        // 1. Гелевая ручка
        PenPreset(
            id = "gel_classic",
            category = PenToolCategory.GEL,
            displayNameRu = "Классическая гелевая",
            displayNameEn = "Classic gel",
            baseSizePx = 4.2f,
            baseAlpha = 1.0f,
            brushStyleKind = BrushStyleKind.PRESSURE_PEN,
            pressureWeight = 0.55f
        ),
        PenPreset(
            id = "gel_studio",
            category = PenToolCategory.GEL,
            displayNameRu = "Студийная гелевая",
            displayNameEn = "Studio gel",
            baseSizePx = 6.0f,
            baseAlpha = 1.0f,
            brushStyleKind = BrushStyleKind.PRESSURE_PEN,
            pressureWeight = 0.65f
        ),
        // 2. Шариковая ручка
        PenPreset(
            id = "ballpoint_classic",
            category = PenToolCategory.BALLPOINT,
            displayNameRu = "Классическая шариковая",
            displayNameEn = "Classic ballpoint",
            baseSizePx = 4.6f,
            baseAlpha = 0.92f,
            brushStyleKind = BrushStyleKind.MARKER,
            pressureWeight = 0.25f
        ),
        PenPreset(
            id = "ballpoint_fast",
            category = PenToolCategory.BALLPOINT,
            displayNameRu = "Быстрая шариковая",
            displayNameEn = "Fast ballpoint",
            baseSizePx = 3.4f,
            baseAlpha = 0.94f,
            brushStyleKind = BrushStyleKind.MARKER,
            pressureWeight = 0.20f
        ),
        // 3. Перьевая ручка
        PenPreset(
            id = "fountain_classic",
            category = PenToolCategory.FOUNTAIN,
            displayNameRu = "Классическое перо",
            displayNameEn = "Classic fountain",
            baseSizePx = 5.4f,
            baseAlpha = 0.96f,
            brushStyleKind = BrushStyleKind.PRESSURE_PEN,
            pressureWeight = 1.0f
        ),
        PenPreset(
            id = "fountain_calligraphy",
            category = PenToolCategory.FOUNTAIN,
            displayNameRu = "Каллиграфическое перо",
            displayNameEn = "Calligraphic fountain",
            baseSizePx = 8.4f,
            baseAlpha = 0.97f,
            brushStyleKind = BrushStyleKind.PRESSURE_PEN,
            pressureWeight = 1.25f
        ),
        // 4. Карандаш
        PenPreset(
            id = "pencil_soft",
            category = PenToolCategory.PENCIL,
            displayNameRu = "Мягкий карандаш (2B)",
            displayNameEn = "Soft pencil (2B)",
            baseSizePx = 5.2f,
            baseAlpha = 0.68f,
            brushStyleKind = BrushStyleKind.PRESSURE_PEN,
            pressureWeight = 0.85f
        ),
        PenPreset(
            id = "pencil_hard",
            category = PenToolCategory.PENCIL,
            displayNameRu = "Твёрдый карандаш (HB)",
            displayNameEn = "Hard pencil (HB)",
            baseSizePx = 3.5f,
            baseAlpha = 0.56f,
            brushStyleKind = BrushStyleKind.PRESSURE_PEN,
            pressureWeight = 0.60f
        ),
        // 5. Механический карандаш
        PenPreset(
            id = "mech_pencil_thin",
            category = PenToolCategory.MECHANICAL_PENCIL,
            displayNameRu = "Тонкий грифель",
            displayNameEn = "Fine lead",
            baseSizePx = 2.6f,
            baseAlpha = 0.78f,
            brushStyleKind = BrushStyleKind.PRESSURE_PEN,
            pressureWeight = 0.35f
        ),
        PenPreset(
            id = "mech_pencil_dense",
            category = PenToolCategory.MECHANICAL_PENCIL,
            displayNameRu = "Плотный грифель",
            displayNameEn = "Dense lead",
            baseSizePx = 3.8f,
            baseAlpha = 0.84f,
            brushStyleKind = BrushStyleKind.PRESSURE_PEN,
            pressureWeight = 0.45f
        ),
        // 6. Маркер / Хайлайтер
        PenPreset(
            id = "marker_classic",
            category = PenToolCategory.MARKER,
            displayNameRu = "Классический маркер",
            displayNameEn = "Classic marker",
            baseSizePx = 14.0f,
            baseAlpha = 0.88f,
            brushStyleKind = BrushStyleKind.MARKER,
            pressureWeight = 0.15f
        ),
        PenPreset(
            id = "highlighter_soft",
            category = PenToolCategory.MARKER,
            displayNameRu = "Мягкий хайлайтер",
            displayNameEn = "Soft highlighter",
            baseSizePx = 24.0f,
            baseAlpha = 0.40f,
            brushStyleKind = BrushStyleKind.HIGHLIGHTER,
            pressureWeight = 0.10f
        ),
        // 7. Линер
        PenPreset(
            id = "fineliner_thin",
            category = PenToolCategory.FINELINER,
            displayNameRu = "Тонкий линер",
            displayNameEn = "Thin fineliner",
            baseSizePx = 2.0f,
            baseAlpha = 1.0f,
            brushStyleKind = BrushStyleKind.MARKER,
            pressureWeight = 0.05f
        ),
        PenPreset(
            id = "fineliner_dense",
            category = PenToolCategory.FINELINER,
            displayNameRu = "Плотный линер",
            displayNameEn = "Dense fineliner",
            baseSizePx = 3.2f,
            baseAlpha = 1.0f,
            brushStyleKind = BrushStyleKind.MARKER,
            pressureWeight = 0.08f
        )
    )

    val defaultPreset: PenPreset = all.first()

    fun byId(id: String): PenPreset = all.firstOrNull { it.id == id } ?: defaultPreset

    fun byCategory(category: PenToolCategory): List<PenPreset> =
        all.filter { it.category == category }
}
