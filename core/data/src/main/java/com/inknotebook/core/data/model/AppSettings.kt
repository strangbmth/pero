package com.inknotebook.core.data.model

enum class ThemeMode(val id: String) {
    LIGHT("light"),
    DARK("dark"),
    SYSTEM("system");

    companion object {
        fun fromId(id: String?): ThemeMode =
            entries.firstOrNull { it.id == id } ?: SYSTEM
    }
}

enum class EraserMode(val id: String) {
    BY_STROKE("by_stroke"),
    BY_AREA("by_area");

    companion object {
        fun fromId(id: String?): EraserMode =
            entries.firstOrNull { it.id == id } ?: BY_STROKE
    }
}

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val pageTurnSoundEnabled: Boolean = true,
    val animationsEnabled: Boolean = true,
    val pressureSensitivity: Float = 1.0f,
    val thicknessScale: Float = 1.0f,
    val eraserMode: EraserMode = EraserMode.BY_STROKE,
    val onboardingCompleted: Boolean = false
)
