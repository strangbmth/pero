package com.inknotebook.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.inknotebook.app.theme.ThemePreference
import com.inknotebook.core.data.model.ThemeMode
import com.inknotebook.core.data.preferences.UserPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class AppRootUiState(
    val isLoaded: Boolean = false,
    val onboardingCompleted: Boolean = false,
    val themePreference: ThemePreference = ThemePreference.SYSTEM
)

@HiltViewModel
class AppRootViewModel @Inject constructor(
    userPreferencesRepository: UserPreferencesRepository
) : ViewModel() {

    val uiState: StateFlow<AppRootUiState> = userPreferencesRepository.settings
        .map { settings ->
            val theme = when (settings.themeMode) {
                ThemeMode.LIGHT -> ThemePreference.LIGHT
                ThemeMode.DARK -> ThemePreference.DARK
                ThemeMode.SYSTEM -> ThemePreference.SYSTEM
            }
            AppRootUiState(
                isLoaded = true,
                onboardingCompleted = settings.onboardingCompleted,
                themePreference = theme
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = AppRootUiState()
        )
}
