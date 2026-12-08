package com.inknotebook.core.data.model

/**
 * Tactile cover textures available in onboarding and notebook settings.
 */
enum class CoverTexture(
    val id: String,
    val displayNameRu: String,
    val displayNameEn: String
) {
    CLASSIC_LEATHER(
        id = "classic_leather",
        displayNameRu = "Классическая кожа",
        displayNameEn = "Classic leather"
    ),
    LINEN_FABRIC(
        id = "linen_fabric",
        displayNameRu = "Ткань (лён)",
        displayNameEn = "Linen fabric"
    ),
    KRAFT_CARD(
        id = "kraft_card",
        displayNameRu = "Крафт-картон",
        displayNameEn = "Kraft cardboard"
    ),
    MINIMAL_MATTE(
        id = "minimal_matte",
        displayNameRu = "Минималистичная матовая",
        displayNameEn = "Minimalist matte"
    );

    companion object {
        fun fromId(id: String): CoverTexture =
            entries.firstOrNull { it.id == id } ?: CLASSIC_LEATHER
    }
}

data class CoverColorOption(
    val id: String,
    val argb: Long,
    val displayNameRu: String,
    val displayNameEn: String
)

object CoverColorPalette {
    val options: List<CoverColorOption> = listOf(
        CoverColorOption("graphite", 0xFF2F3437, "Графит", "Graphite"),
        CoverColorOption("burgundy", 0xFF6B2D36, "Бордо", "Burgundy"),
        CoverColorOption("emerald", 0xFF254D3E, "Изумруд", "Emerald"),
        CoverColorOption("sapphire", 0xFF253B59, "Тёмный сапфир", "Dark sapphire"),
        CoverColorOption("kraft_ochre", 0xFF9C7A54, "Крафт-охра", "Kraft ochre"),
        CoverColorOption("plum", 0xFF4C3552, "Сливовый", "Plum"),
        CoverColorOption("warm_sand", 0xFFC5B398, "Тёплый песок", "Warm sand"),
        CoverColorOption("terracotta", 0xFF9E4B3A, "Терракота", "Terracotta")
    )

    val defaultColor: CoverColorOption = options[2]
}
