package com.inknotebook.feature.onboarding

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.inknotebook.core.data.model.CoverColorPalette
import com.inknotebook.core.data.model.CoverTexture
import com.inknotebook.core.data.model.PaperStyle
import com.inknotebook.core.data.model.RulingTemplate

@Preview(showBackground = true, widthDp = 960, heightDp = 600, name = "Onboarding - Welcome")
@Composable
private fun OnboardingWelcomePreview() {
    OnboardingScreen(
        uiState = OnboardingUiState(step = OnboardingStep.WELCOME),
        onNext = {},
        onPrevious = {},
        onTitleChange = {},
        onSelectColor = {},
        onSelectTexture = {},
        onPickLogo = {},
        onClearLogo = {},
        onSelectPaperStyle = {},
        onSelectRulingTemplate = {},
        onSkipPaperToDefault = {},
        onFinish = {}
    )
}

@Preview(showBackground = true, widthDp = 960, heightDp = 600, name = "Onboarding - Cover")
@Composable
private fun OnboardingCoverPreview() {
    OnboardingScreen(
        uiState = OnboardingUiState(
            step = OnboardingStep.COVER_SETUP,
            title = "Заметки архитектора",
            coverColorArgb = CoverColorPalette.options[1].argb,
            coverTexture = CoverTexture.LINEN_FABRIC
        ),
        onNext = {},
        onPrevious = {},
        onTitleChange = {},
        onSelectColor = {},
        onSelectTexture = {},
        onPickLogo = {},
        onClearLogo = {},
        onSelectPaperStyle = {},
        onSelectRulingTemplate = {},
        onSkipPaperToDefault = {},
        onFinish = {}
    )
}

@Preview(showBackground = true, widthDp = 960, heightDp = 600, name = "Onboarding - Paper")
@Composable
private fun OnboardingPaperPreview() {
    OnboardingScreen(
        uiState = OnboardingUiState(
            step = OnboardingStep.PAPER_AND_RULING,
            paperStyle = PaperStyle.KRAFT,
            rulingTemplate = RulingTemplate.DOTS
        ),
        onNext = {},
        onPrevious = {},
        onTitleChange = {},
        onSelectColor = {},
        onSelectTexture = {},
        onPickLogo = {},
        onClearLogo = {},
        onSelectPaperStyle = {},
        onSelectRulingTemplate = {},
        onSkipPaperToDefault = {},
        onFinish = {}
    )
}

@Preview(showBackground = true, widthDp = 960, heightDp = 600, name = "Onboarding - Ready")
@Composable
private fun OnboardingReadyPreview() {
    OnboardingScreen(
        uiState = OnboardingUiState(step = OnboardingStep.READY),
        onNext = {},
        onPrevious = {},
        onTitleChange = {},
        onSelectColor = {},
        onSelectTexture = {},
        onPickLogo = {},
        onClearLogo = {},
        onSelectPaperStyle = {},
        onSelectRulingTemplate = {},
        onSkipPaperToDefault = {},
        onFinish = {}
    )
}
