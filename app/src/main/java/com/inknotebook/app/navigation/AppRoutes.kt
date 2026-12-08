package com.inknotebook.app.navigation

import kotlinx.serialization.Serializable

sealed interface AppRoute {
    @Serializable
    data object Onboarding : AppRoute

    @Serializable
    data object Library : AppRoute

    @Serializable
    data class Notebook(
        val notebookId: String,
        val showCoverFirst: Boolean = false,
        val initialPageIndex: Int = 0
    ) : AppRoute
}
