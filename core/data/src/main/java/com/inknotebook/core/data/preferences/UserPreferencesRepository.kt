package com.inknotebook.core.data.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.inknotebook.core.data.model.AppSettings
import com.inknotebook.core.data.model.EraserMode
import com.inknotebook.core.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

interface UserPreferencesRepository {
    val settings: Flow<AppSettings>
    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun setPageTurnSoundEnabled(enabled: Boolean)
    suspend fun setAnimationsEnabled(enabled: Boolean)
    suspend fun setPressureSensitivity(value: Float)
    suspend fun setThicknessScale(value: Float)
    suspend fun setEraserMode(mode: EraserMode)
    suspend fun setOnboardingCompleted(completed: Boolean)
}

@Singleton
class DataStoreUserPreferencesRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>
) : UserPreferencesRepository {

    override val settings: Flow<AppSettings> = dataStore.data.map { prefs ->
        AppSettings(
            themeMode = ThemeMode.fromId(prefs[KEY_THEME_MODE]),
            pageTurnSoundEnabled = prefs[KEY_PAGE_TURN_SOUND] ?: true,
            animationsEnabled = prefs[KEY_ANIMATIONS_ENABLED] ?: true,
            pressureSensitivity = (prefs[KEY_PRESSURE_SENSITIVITY] ?: 1.0f).coerceIn(0.25f, 2.0f),
            thicknessScale = (prefs[KEY_THICKNESS_SCALE] ?: 1.0f).coerceIn(0.4f, 2.5f),
            eraserMode = EraserMode.fromId(prefs[KEY_ERASER_MODE]),
            onboardingCompleted = prefs[KEY_ONBOARDING_COMPLETED] ?: false
        )
    }

    override suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[KEY_THEME_MODE] = mode.id }
    }

    override suspend fun setPageTurnSoundEnabled(enabled: Boolean) {
        dataStore.edit { it[KEY_PAGE_TURN_SOUND] = enabled }
    }

    override suspend fun setAnimationsEnabled(enabled: Boolean) {
        dataStore.edit { it[KEY_ANIMATIONS_ENABLED] = enabled }
    }

    override suspend fun setPressureSensitivity(value: Float) {
        dataStore.edit { it[KEY_PRESSURE_SENSITIVITY] = value.coerceIn(0.25f, 2.0f) }
    }

    override suspend fun setThicknessScale(value: Float) {
        dataStore.edit { it[KEY_THICKNESS_SCALE] = value.coerceIn(0.4f, 2.5f) }
    }

    override suspend fun setEraserMode(mode: EraserMode) {
        dataStore.edit { it[KEY_ERASER_MODE] = mode.id }
    }

    override suspend fun setOnboardingCompleted(completed: Boolean) {
        dataStore.edit { it[KEY_ONBOARDING_COMPLETED] = completed }
    }

    private companion object {
        val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        val KEY_PAGE_TURN_SOUND = booleanPreferencesKey("page_turn_sound")
        val KEY_ANIMATIONS_ENABLED = booleanPreferencesKey("animations_enabled")
        val KEY_PRESSURE_SENSITIVITY = floatPreferencesKey("pressure_sensitivity")
        val KEY_THICKNESS_SCALE = floatPreferencesKey("thickness_scale")
        val KEY_ERASER_MODE = stringPreferencesKey("eraser_mode")
        val KEY_ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
    }
}
