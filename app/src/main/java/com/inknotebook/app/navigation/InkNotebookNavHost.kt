package com.inknotebook.app.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.inknotebook.feature.library.LibraryRoute
import com.inknotebook.feature.notebook.NotebookRoute
import com.inknotebook.feature.onboarding.OnboardingRoute

@Composable
fun InkNotebookNavHost(
    startDestination: AppRoute = AppRoute.Onboarding
) {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        composable<AppRoute.Onboarding> {
            OnboardingRoute(
                onCompleted = { notebookId ->
                    navController.navigate(
                        AppRoute.Notebook(
                            notebookId = notebookId,
                            showCoverFirst = false,
                            initialPageIndex = 0
                        )
                    ) {
                        popUpTo<AppRoute.Onboarding> { inclusive = true }
                    }
                }
            )
        }
        composable<AppRoute.Library> {
            LibraryRoute(
                onOpenNotebook = { notebookId, showCoverFirst, initialPageIndex ->
                    navController.navigate(
                        AppRoute.Notebook(
                            notebookId = notebookId,
                            showCoverFirst = showCoverFirst,
                            initialPageIndex = initialPageIndex
                        )
                    )
                }
            )
        }
        composable<AppRoute.Notebook> { backStackEntry ->
            val route = backStackEntry.toRoute<AppRoute.Notebook>()
            NotebookRoute(
                notebookId = route.notebookId,
                showCoverFirst = route.showCoverFirst,
                initialPageIndex = route.initialPageIndex,
                onBackToLibrary = {
                    val popped = navController.popBackStack<AppRoute.Library>(inclusive = false)
                    if (!popped) {
                        navController.navigate(AppRoute.Library) {
                            popUpTo<AppRoute.Notebook> { inclusive = true }
                        }
                    }
                }
            )
        }
    }
}
