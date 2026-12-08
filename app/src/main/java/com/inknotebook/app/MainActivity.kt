package com.inknotebook.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.inknotebook.app.navigation.AppRoute
import com.inknotebook.app.navigation.InkNotebookNavHost
import com.inknotebook.app.theme.InkNotebookTheme
import dagger.hilt.android.AndroidEntryPoint

/**
 * Single-activity Compose host for InkNotebook.
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val rootViewModel: AppRootViewModel = hiltViewModel()
            val rootState by rootViewModel.uiState.collectAsStateWithLifecycle()

            InkNotebookTheme(themePreference = rootState.themePreference) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    if (!rootState.isLoaded) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    } else {
                        InkNotebookNavHost(
                            startDestination = if (rootState.onboardingCompleted) {
                                AppRoute.Library
                            } else {
                                AppRoute.Onboarding
                            }
                        )
                    }
                }
            }
        }
    }
}
