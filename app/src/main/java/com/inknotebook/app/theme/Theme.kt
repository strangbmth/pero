package com.inknotebook.app.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.material3.Text

enum class ThemePreference {
    LIGHT,
    DARK,
    SYSTEM
}

private val LightColorScheme = lightColorScheme(
    primary = InkPrimaryLight,
    onPrimary = InkOnPrimaryLight,
    primaryContainer = InkPrimaryContainerLight,
    onPrimaryContainer = InkOnPrimaryContainerLight,
    secondary = InkSecondaryLight,
    onSecondary = InkOnSecondaryLight,
    background = InkBackgroundLight,
    surface = InkSurfaceLight,
    onSurface = InkOnSurfaceLight
)

private val DarkColorScheme = darkColorScheme(
    primary = InkPrimaryDark,
    onPrimary = InkOnPrimaryDark,
    primaryContainer = InkPrimaryContainerDark,
    onPrimaryContainer = InkOnPrimaryContainerDark,
    secondary = InkSecondaryDark,
    onSecondary = InkOnSecondaryDark,
    background = InkBackgroundDark,
    surface = InkSurfaceDark,
    onSurface = InkOnSurfaceDark
)

/**
 * Material 3 theme for InkNotebook supporting explicit Light, Dark, or System appearance.
 */
@Composable
fun InkNotebookTheme(
    themePreference: ThemePreference = ThemePreference.SYSTEM,
    content: @Composable () -> Unit
) {
    val useDarkTheme = when (themePreference) {
        ThemePreference.LIGHT -> false
        ThemePreference.DARK -> true
        ThemePreference.SYSTEM -> isSystemInDarkTheme()
    }

    MaterialTheme(
        colorScheme = if (useDarkTheme) DarkColorScheme else LightColorScheme,
        typography = InkNotebookTypography,
        content = content
    )
}

@Preview(showBackground = true, name = "Light Theme")
@Composable
private fun InkNotebookLightThemePreview() {
    InkNotebookTheme(themePreference = ThemePreference.LIGHT) {
        Text("InkNotebook Light")
    }
}

@Preview(showBackground = true, name = "Dark Theme")
@Composable
private fun InkNotebookDarkThemePreview() {
    InkNotebookTheme(themePreference = ThemePreference.DARK) {
        Text("InkNotebook Dark")
    }
}
