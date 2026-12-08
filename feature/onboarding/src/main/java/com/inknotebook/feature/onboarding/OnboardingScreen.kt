package com.inknotebook.feature.onboarding

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.inknotebook.core.data.model.CoverColorPalette
import com.inknotebook.core.data.model.CoverTexture
import com.inknotebook.core.data.model.PaperStyle
import com.inknotebook.core.data.model.RulingTemplate
import com.inknotebook.core.inkrendering.canvas.PaperRenderer
import com.inknotebook.core.inkrendering.cover.BookCoverCard
import com.inknotebook.core.inkrendering.cover.BookOpenReveal
import kotlin.math.roundToInt

@Composable
fun OnboardingRoute(
    onCompleted: (notebookId: String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: OnboardingViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val logoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) viewModel.importCoverLogo(uri)
    }

    OnboardingScreen(
        uiState = uiState,
        onNext = viewModel::nextStep,
        onPrevious = viewModel::previousStep,
        onTitleChange = viewModel::updateTitle,
        onSelectColor = viewModel::selectCoverColor,
        onSelectTexture = viewModel::selectCoverTexture,
        onPickLogo = {
            logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        },
        onClearLogo = viewModel::clearLogo,
        onSelectPaperStyle = viewModel::selectPaperStyle,
        onSelectRulingTemplate = viewModel::selectRulingTemplate,
        onSkipPaperToDefault = viewModel::skipPaperToDefaultsAndFinish,
        onSoundToggle = viewModel::setPageTurnSoundEnabled,
        onAnimationsToggle = viewModel::setAnimationsEnabled,
        onFinish = { viewModel.completeOnboarding(onCompleted) },
        modifier = modifier
    )
}

@Composable
fun OnboardingScreen(
    uiState: OnboardingUiState,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onTitleChange: (String) -> Unit,
    onSelectColor: (Long) -> Unit,
    onSelectTexture: (CoverTexture) -> Unit,
    onPickLogo: () -> Unit,
    onClearLogo: () -> Unit,
    onSelectPaperStyle: (PaperStyle) -> Unit,
    onSelectRulingTemplate: (RulingTemplate) -> Unit,
    onSkipPaperToDefault: () -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
    onSoundToggle: (Boolean) -> Unit = {},
    onAnimationsToggle: (Boolean) -> Unit = {}
) {
    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(24.dp)
        ) {
            if (uiState.step != OnboardingStep.WELCOME) {
                LinearProgressIndicator(
                    progress = { (uiState.step.index + 1) / OnboardingStep.entries.size.toFloat() },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(16.dp))
            }

            AnimatedContent(
                targetState = uiState.step,
                transitionSpec = {
                    if (uiState.animationsEnabled) {
                        fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(180))
                    } else {
                        EnterTransition.None togetherWith ExitTransition.None
                    }
                },
                modifier = Modifier.weight(1f),
                label = "onboardingStep"
            ) { step ->
                when (step) {
                    OnboardingStep.WELCOME -> WelcomeStep(
                        soundEnabled = uiState.pageTurnSoundEnabled,
                        animationsEnabled = uiState.animationsEnabled,
                        onSoundToggle = onSoundToggle,
                        onAnimationsToggle = onAnimationsToggle,
                        onNext = onNext
                    )
                    OnboardingStep.COVER_SETUP -> CoverSetupStep(
                        uiState = uiState,
                        onTitleChange = onTitleChange,
                        onSelectColor = onSelectColor,
                        onSelectTexture = onSelectTexture,
                        onPickLogo = onPickLogo,
                        onClearLogo = onClearLogo,
                        onBack = onPrevious,
                        onNext = onNext
                    )
                    OnboardingStep.PAPER_AND_RULING -> PaperAndRulingStep(
                        uiState = uiState,
                        onSelectPaperStyle = onSelectPaperStyle,
                        onSelectRulingTemplate = onSelectRulingTemplate,
                        onSkipPaperToDefault = onSkipPaperToDefault,
                        onBack = onPrevious,
                        onNext = onNext
                    )
                    OnboardingStep.READY -> ReadyStep(
                        uiState = uiState,
                        onBack = onPrevious,
                        onFinish = onFinish
                    )
                }
            }
        }
    }
}

@Composable
private fun WelcomeStep(
    soundEnabled: Boolean,
    animationsEnabled: Boolean,
    onSoundToggle: (Boolean) -> Unit,
    onAnimationsToggle: (Boolean) -> Unit,
    onNext: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_pero_logo),
            contentDescription = "Логотип Перо",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .size(132.dp)
                .clip(RoundedCornerShape(28.dp))
        )
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = "Перо",
            style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "Рукописные заметки с ощущением настоящей бумаги",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Низкая задержка стилуса, тактильные обложки, перелистывание страниц и офлайн-поиск по почерку.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(24.dp))

        Surface(
            shape = RoundedCornerShape(16.dp),
            tonalElevation = 2.dp,
            modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Звуки перелистывания", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "Шелест страниц при перелистывании",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = soundEnabled, onCheckedChange = onSoundToggle)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Анимации", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "Раскрытие обложки и перелистывание страниц",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = animationsEnabled, onCheckedChange = onAnimationsToggle)
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
        Button(onClick = onNext) {
            Text(text = "Начать", modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CoverSetupStep(
    uiState: OnboardingUiState,
    onTitleChange: (String) -> Unit,
    onSelectColor: (Long) -> Unit,
    onSelectTexture: (CoverTexture) -> Unit,
    onPickLogo: () -> Unit,
    onClearLogo: () -> Unit,
    onBack: () -> Unit,
    onNext: () -> Unit
) {
    var showCustomColorDialog by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = "Настройте обложку",
            style = MaterialTheme.typography.headlineMedium
        )
        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(24.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .weight(0.42f)
                    .fillMaxHeight(),
                contentAlignment = Alignment.Center
            ) {
                BookCoverCard(
                    title = uiState.title,
                    coverColorArgb = uiState.coverColorArgb,
                    coverTexture = uiState.coverTexture,
                    logoUri = uiState.logoUri,
                    modifier = Modifier.fillMaxWidth(0.85f)
                )
            }

            Column(
                modifier = Modifier
                    .weight(0.58f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                OutlinedTextField(
                    value = uiState.title,
                    onValueChange = onTitleChange,
                    label = { Text("Название блокнота") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "Цвет обложки",
                    style = MaterialTheme.typography.titleSmall
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CoverColorPalette.options.forEach { option ->
                        val selected = uiState.coverColorArgb == option.argb
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color(option.argb))
                                .border(
                                    width = if (selected) 3.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                    shape = CircleShape
                                )
                                .clickable { onSelectColor(option.argb) },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = option.displayNameRu,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    OutlinedButton(onClick = { showCustomColorDialog = true }) {
                        Icon(Icons.Rounded.Palette, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Свой цвет")
                    }
                }

                Text(
                    text = "Текстура обложки",
                    style = MaterialTheme.typography.titleSmall
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CoverTexture.entries.forEach { texture ->
                        FilterChip(
                            selected = uiState.coverTexture == texture,
                            onClick = { onSelectTexture(texture) },
                            label = { Text(texture.displayNameRu) }
                        )
                    }
                }

                Text(
                    text = "Кастомное лого",
                    style = MaterialTheme.typography.titleSmall
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = onPickLogo) {
                        Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Выбрать из галереи")
                    }
                    TextButton(onClick = onClearLogo, enabled = uiState.logoUri != null) {
                        Text("Оставить по умолчанию")
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            OutlinedButton(onClick = onBack) { Text("Назад") }
            Button(onClick = onNext) { Text("Далее") }
        }
    }

    if (showCustomColorDialog) {
        CustomCoverColorDialog(
            initialArgb = uiState.coverColorArgb,
            onConfirm = { chosen ->
                onSelectColor(chosen)
                showCustomColorDialog = false
            },
            onDismiss = { showCustomColorDialog = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PaperAndRulingStep(
    uiState: OnboardingUiState,
    onSelectPaperStyle: (PaperStyle) -> Unit,
    onSelectRulingTemplate: (RulingTemplate) -> Unit,
    onSkipPaperToDefault: () -> Unit,
    onBack: () -> Unit,
    onNext: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = "Бумага и разлиновка",
            style = MaterialTheme.typography.headlineMedium
        )
        Text(
            text = "Вы всегда сможете изменить это в настройках блокнота",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(24.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .weight(0.42f)
                    .fillMaxHeight(),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .fillMaxWidth(0.85f)
                        .aspectRatio(0.72f)
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val nativeCanvas = drawContext.canvas.nativeCanvas
                        PaperRenderer.drawPaperBackground(
                            canvas = nativeCanvas,
                            width = size.width,
                            height = size.height,
                            paperStyle = uiState.paperStyle
                        )
                        PaperRenderer.drawRulingOverlay(
                            canvas = nativeCanvas,
                            width = size.width,
                            height = size.height,
                            rulingTemplate = uiState.rulingTemplate
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(0.58f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "Тип бумаги",
                    style = MaterialTheme.typography.titleSmall
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PaperStyle.entries.forEach { style ->
                        FilterChip(
                            selected = uiState.paperStyle == style,
                            onClick = { onSelectPaperStyle(style) },
                            label = { Text(style.displayNameRu) }
                        )
                    }
                }

                Text(
                    text = "Разлиновка",
                    style = MaterialTheme.typography.titleSmall
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RulingTemplate.entries.forEach { ruling ->
                        FilterChip(
                            selected = uiState.rulingTemplate == ruling,
                            onClick = { onSelectRulingTemplate(ruling) },
                            label = { Text(ruling.displayNameRu) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))
                TextButton(onClick = onSkipPaperToDefault) {
                    Text("Выбрать позже в настройках")
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            OutlinedButton(onClick = onBack) { Text("Назад") }
            Button(onClick = onNext) { Text("Далее") }
        }
    }
}

@Composable
private fun ReadyStep(
    uiState: OnboardingUiState,
    onBack: () -> Unit,
    onFinish: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "Ваш блокнот готов",
                style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "${uiState.title.ifBlank { "Мой блокнот" }} • ${uiState.paperStyle.displayNameRu} • ${uiState.rulingTemplate.displayNameRu}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }

        BookOpenReveal(
            title = uiState.title,
            coverColorArgb = uiState.coverColorArgb,
            coverTexture = uiState.coverTexture,
            logoUri = uiState.logoUri,
            paperStyle = uiState.paperStyle,
            isOpening = false,
            onOpened = {},
            autoLoopPreview = uiState.animationsEnabled,
            animationsEnabled = uiState.animationsEnabled,
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 20.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            OutlinedButton(onClick = onBack, enabled = !uiState.isCreating) {
                Text("Назад")
            }
            Button(onClick = onFinish, enabled = !uiState.isCreating) {
                Text("Открыть блокнот")
            }
        }
    }
}

@Composable
private fun CustomCoverColorDialog(
    initialArgb: Long,
    onConfirm: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val initialColor = Color(initialArgb)
    var red by remember { mutableFloatStateOf(initialColor.red) }
    var green by remember { mutableFloatStateOf(initialColor.green) }
    var blue by remember { mutableFloatStateOf(initialColor.blue) }
    val previewColor = Color(red = red, green = green, blue = blue, alpha = 1f)

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.ColorLens, contentDescription = null) },
        title = { Text("Свой цвет обложки") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(previewColor)
                )
                Text("R: ${(red * 255).roundToInt()}")
                Slider(value = red, onValueChange = { red = it })
                Text("G: ${(green * 255).roundToInt()}")
                Slider(value = green, onValueChange = { green = it })
                Text("B: ${(blue * 255).roundToInt()}")
                Slider(value = blue, onValueChange = { blue = it })
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(previewColor.toArgb().toLong() and 0xFFFFFFFFL) }) {
                Text("Выбрать")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        }
    )
}
