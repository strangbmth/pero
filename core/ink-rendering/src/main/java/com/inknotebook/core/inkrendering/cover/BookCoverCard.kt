package com.inknotebook.core.inkrendering.cover

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.inknotebook.core.data.model.CoverTexture
import com.inknotebook.core.data.model.PaperStyle
import com.inknotebook.core.inkrendering.canvas.PaperRenderer
import androidx.compose.ui.graphics.nativeCanvas
import kotlin.random.Random

/**
 * Shared tactile notebook cover preview used across Onboarding, Library, and CoverSplash.
 */
@Composable
fun BookCoverCard(
    title: String,
    coverColorArgb: Long,
    coverTexture: CoverTexture,
    logoUri: String?,
    modifier: Modifier = Modifier,
    subtitle: String? = null
) {
    val baseColor = Color(coverColorArgb)
    val luminance = (0.299f * baseColor.red + 0.587f * baseColor.green + 0.114f * baseColor.blue)
    val contentColor = if (luminance > 0.58f) Color(0xFF1F1B16) else Color(0xFFF9F4EC)
    val shape = RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp, topEnd = 16.dp, bottomEnd = 16.dp)

    Surface(
        modifier = modifier.aspectRatio(0.72f),
        shape = shape,
        shadowElevation = 8.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(baseColor)
        ) {
            // Tactile texture overlay
            Canvas(modifier = Modifier.fillMaxSize()) {
                when (coverTexture) {
                    CoverTexture.CLASSIC_LEATHER -> {
                        val rng = Random(42)
                        repeat(420) {
                            val x = rng.nextFloat() * size.width
                            val y = rng.nextFloat() * size.height
                            drawCircle(
                                color = Color.Black.copy(alpha = 0.08f),
                                radius = 2.2f,
                                center = Offset(x, y)
                            )
                        }
                        drawRect(
                            brush = Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.10f),
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.18f)
                                )
                            )
                        )
                    }
                    CoverTexture.LINEN_FABRIC -> {
                        val step = 10f
                        var x = 0f
                        while (x < size.width) {
                            drawLine(
                                color = Color.White.copy(alpha = 0.07f),
                                start = Offset(x, 0f),
                                end = Offset(x, size.height),
                                strokeWidth = 1f
                            )
                            x += step
                        }
                        var y = 0f
                        while (y < size.height) {
                            drawLine(
                                color = Color.Black.copy(alpha = 0.07f),
                                start = Offset(0f, y),
                                end = Offset(size.width, y),
                                strokeWidth = 1f
                            )
                            y += step
                        }
                    }
                    CoverTexture.KRAFT_CARD -> {
                        val rng = Random(99)
                        repeat(500) {
                            val x = rng.nextFloat() * size.width
                            val y = rng.nextFloat() * size.height
                            drawLine(
                                color = Color(0xFF4A3219).copy(alpha = 0.12f),
                                start = Offset(x, y),
                                end = Offset(x + 8f, y + 3f),
                                strokeWidth = 1.5f
                            )
                        }
                    }
                    CoverTexture.MINIMAL_MATTE -> {
                        drawRect(
                            brush = Brush.linearGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.05f),
                                    Color.Black.copy(alpha = 0.06f)
                                )
                            )
                        )
                    }
                }
            }

            // Spine binding strip
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(20.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                Color.Black.copy(alpha = 0.28f),
                                Color.Black.copy(alpha = 0.06f),
                                Color.Transparent
                            )
                        )
                    )
            )

            // Center title + optional custom logo
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 28.dp, end = 20.dp, top = 24.dp, bottom = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                if (!logoUri.isNullOrBlank()) {
                    AsyncImage(
                        model = logoUri,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(72.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                }
                Text(
                    text = title.ifBlank { "Без названия" },
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = contentColor,
                    textAlign = TextAlign.Center,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = contentColor.copy(alpha = 0.78f),
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * 3D cover-opening animation revealing paper underneath when opening a notebook
 * or previewing completion in onboarding step 4.
 */
@Composable
fun BookOpenReveal(
    title: String,
    coverColorArgb: Long,
    coverTexture: CoverTexture,
    logoUri: String?,
    paperStyle: PaperStyle,
    isOpening: Boolean,
    onOpened: () -> Unit,
    modifier: Modifier = Modifier,
    autoLoopPreview: Boolean = false,
    animationsEnabled: Boolean = true
) {
    val openProgress = remember { Animatable(0f) }
    val density = LocalDensity.current.density

    LaunchedEffect(isOpening, autoLoopPreview, animationsEnabled) {
        if (!animationsEnabled) {
            openProgress.snapTo(0f)
            if (isOpening) {
                onOpened()
            }
            return@LaunchedEffect
        }
        if (autoLoopPreview) {
            while (true) {
                openProgress.snapTo(0f)
                openProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 1200, easing = FastOutSlowInEasing)
                )
                kotlinx.coroutines.delay(900L)
            }
        } else if (isOpening) {
            openProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing)
            )
            onOpened()
        }
    }

    Box(
        modifier = modifier.aspectRatio(0.72f),
        contentAlignment = Alignment.Center
    ) {
        // First paper sheet revealed underneath
        Surface(
            shape = RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp, topEnd = 14.dp, bottomEnd = 14.dp),
            shadowElevation = 4.dp,
            modifier = Modifier.fillMaxSize()
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                PaperRenderer.drawPaperBackground(
                    canvas = drawContext.canvas.nativeCanvas,
                    width = size.width,
                    height = size.height,
                    paperStyle = paperStyle
                )
            }
        }

        // Hinged cover rotating open around its left spine
        val angle = -105f * openProgress.value
        val coverAlpha = (1f - (openProgress.value - 0.65f).coerceAtLeast(0f) / 0.35f).coerceIn(0f, 1f)
        BookCoverCard(
            title = title,
            coverColorArgb = coverColorArgb,
            coverTexture = coverTexture,
            logoUri = logoUri,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    rotationY = angle
                    cameraDistance = 14f * density
                    transformOrigin = TransformOrigin(0f, 0.5f)
                    alpha = coverAlpha
                }
        )
    }
}
