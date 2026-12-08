package com.inknotebook.core.data.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import com.inknotebook.core.data.model.EraserMode
import com.inknotebook.core.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UserPreferencesRepositoryTest {

    @Test
    fun `persists and clamps user preferences`() = runTest {
        val dataStore = InMemoryPreferencesDataStore()
        val repo = DataStoreUserPreferencesRepository(dataStore)

        val initial = repo.settings.first()
        assertEquals(ThemeMode.SYSTEM, initial.themeMode)
        assertTrue(initial.pageTurnSoundEnabled)
        assertTrue(initial.animationsEnabled)
        assertFalse(initial.onboardingCompleted)

        repo.setThemeMode(ThemeMode.DARK)
        repo.setPageTurnSoundEnabled(false)
        repo.setAnimationsEnabled(false)
        repo.setPressureSensitivity(5.0f)
        repo.setThicknessScale(0.1f)
        repo.setEraserMode(EraserMode.BY_AREA)
        repo.setOnboardingCompleted(true)

        val updated = repo.settings.first()
        assertEquals(ThemeMode.DARK, updated.themeMode)
        assertFalse(updated.pageTurnSoundEnabled)
        assertFalse(updated.animationsEnabled)
        assertEquals(2.0f, updated.pressureSensitivity, 0.001f)
        assertEquals(0.4f, updated.thicknessScale, 0.001f)
        assertEquals(EraserMode.BY_AREA, updated.eraserMode)
        assertTrue(updated.onboardingCompleted)
    }

    private class InMemoryPreferencesDataStore : DataStore<Preferences> {
        private val state = MutableStateFlow(emptyPreferences())
        private val mutex = Mutex()

        override val data: Flow<Preferences> = state

        override suspend fun updateData(
            transform: suspend (t: Preferences) -> Preferences
        ): Preferences = mutex.withLock {
            val next = transform(state.value)
            state.value = next
            next
        }
    }
}
