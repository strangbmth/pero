package com.inknotebook.core.pagecurl

import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import eu.wewox.pagecurl.ExperimentalPageCurlApi
import eu.wewox.pagecurl.config.rememberPageCurlConfig
import eu.wewox.pagecurl.page.PageCurl
import eu.wewox.pagecurl.page.rememberPageCurlState
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlin.math.abs

/**
 * Adapts oleksandrbalan/pagecurl to InkNotebook's page model:
 * - Curls (or switches instantly when animations are disabled) ONLY on single-finger center swipes.
 * - Never intercepts stylus, multi-touch, or 32dp side edges.
 * - Automatically appends a new page when turning forward past the last page.
 * - Plays SoundPool page-turn audio unless disabled in settings.
 */
@OptIn(ExperimentalPageCurlApi::class)
@Composable
fun PageCurlHost(
    pageCount: Int,
    currentPageIndex: Int,
    backPageColor: Color,
    soundEnabled: Boolean,
    soundIds: PageTurnSoundIds?,
    isZoomedIn: () -> Boolean,
    isFingerFallbackActive: () -> Boolean,
    onPageSelected: (Int) -> Unit,
    onAppendNewPage: () -> Unit,
    modifier: Modifier = Modifier,
    animationsEnabled: Boolean = true,
    pageContent: @Composable (pageIndex: Int) -> Unit
) {
    val context = LocalContext.current
    val edgeExclusionPx = with(LocalDensity.current) { 32.dp.toPx() }
    val swipeThresholdPx = with(LocalDensity.current) { 72.dp.toPx() }

    val soundPlayer = remember(context, soundIds) {
        soundIds?.let { PageTurnSoundPlayer(context, it) }
    }
    DisposableEffect(soundPlayer) {
        onDispose { soundPlayer?.release() }
    }

    val virtualCount = PageCurlStateAdapter.virtualPageCount(pageCount)
    val safeCurrent = currentPageIndex.coerceIn(0, (virtualCount - 1).coerceAtLeast(0))

    if (!animationsEnabled) {
        var totalDragX by remember { mutableFloatStateOf(0f) }
        var dragStartMillis by remember { mutableLongStateOf(0L) }
        var dragValid by remember { mutableIntStateOf(0) }

        Box(
            modifier = modifier
                .fillMaxSize()
                .pointerInput(edgeExclusionPx, safeCurrent, pageCount, soundEnabled) {
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            totalDragX = 0f
                            dragStartMillis = System.currentTimeMillis()
                            val inSideEdge = offset.x <= edgeExclusionPx ||
                                offset.x >= size.width - edgeExclusionPx
                            dragValid = if (!inSideEdge && !isZoomedIn() && !isFingerFallbackActive()) 1 else 0
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            if (change.type == PointerType.Stylus || change.type == PointerType.Eraser || change.isConsumed) {
                                dragValid = 0
                                return@detectHorizontalDragGestures
                            }
                            if (dragValid == 1) {
                                totalDragX += dragAmount
                            }
                        },
                        onDragEnd = {
                            if (dragValid == 1 && abs(totalDragX) >= swipeThresholdPx) {
                                val elapsed = (System.currentTimeMillis() - dragStartMillis).coerceAtLeast(16L)
                                if (totalDragX < 0f) {
                                    val next = safeCurrent + 1
                                    soundPlayer?.play(
                                        PageTurnSoundSelector.selectSoundType(elapsed, 1),
                                        soundEnabled
                                    )
                                    if (PageCurlStateAdapter.shouldAppendNewPage(next, pageCount)) {
                                        onAppendNewPage()
                                    } else {
                                        onPageSelected(next)
                                    }
                                } else if (safeCurrent > 0) {
                                    soundPlayer?.play(
                                        PageTurnSoundSelector.selectSoundType(elapsed, -1),
                                        soundEnabled
                                    )
                                    onPageSelected(safeCurrent - 1)
                                }
                            }
                            dragValid = 0
                            totalDragX = 0f
                        },
                        onDragCancel = {
                            dragValid = 0
                            totalDragX = 0f
                        }
                    )
                }
        ) {
            pageContent(currentPageIndex.coerceIn(0, (pageCount - 1).coerceAtLeast(0)))
        }
        return
    }

    val curlState = rememberPageCurlState(initialCurrent = safeCurrent)
    val curlConfig = rememberPageCurlConfig(
        backPageColor = backPageColor,
        backPageContentAlpha = 0.12f,
        dragForwardEnabled = true,
        dragBackwardEnabled = true,
        tapForwardEnabled = false,
        tapBackwardEnabled = false,
        tapCustomEnabled = false
    )

    var lastObservedPage by remember { mutableIntStateOf(safeCurrent) }
    var gestureStartMillis by remember { mutableLongStateOf(0L) }

    LaunchedEffect(safeCurrent) {
        if (curlState.current != safeCurrent) {
            lastObservedPage = safeCurrent
            curlState.snapTo(safeCurrent)
        }
    }

    LaunchedEffect(curlState, pageCount, soundEnabled) {
        snapshotFlow { curlState.current }
            .distinctUntilChanged()
            .collect { newIndex ->
                val delta = newIndex - lastObservedPage
                if (delta != 0) {
                    val elapsed = if (gestureStartMillis > 0L) {
                        (System.currentTimeMillis() - gestureStartMillis).coerceAtLeast(0L)
                    } else {
                        200L
                    }
                    gestureStartMillis = 0L
                    val soundType = PageTurnSoundSelector.selectSoundType(elapsed, delta)
                    soundPlayer?.play(soundType, soundEnabled)

                    lastObservedPage = newIndex
                    if (PageCurlStateAdapter.shouldAppendNewPage(newIndex, pageCount)) {
                        onAppendNewPage()
                    } else {
                        onPageSelected(newIndex)
                    }
                }
            }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(edgeExclusionPx) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val changes = event.changes
                        val primary = changes.firstOrNull()
                        val hasStylus = changes.any {
                            it.type == PointerType.Stylus || it.type == PointerType.Eraser
                        }
                        val isMultiTouch = changes.size > 1
                        val inSideEdge = primary != null && (
                            primary.position.x <= edgeExclusionPx ||
                                primary.position.x >= size.width - edgeExclusionPx
                            )
                        val allowCurl = !hasStylus &&
                            !isMultiTouch &&
                            !inSideEdge &&
                            !isZoomedIn() &&
                            !isFingerFallbackActive()

                        curlConfig.dragForwardEnabled = allowCurl
                        curlConfig.dragBackwardEnabled = allowCurl && curlState.current > 0

                        if (allowCurl && primary != null && primary.pressed && !primary.previousPressed) {
                            gestureStartMillis = System.currentTimeMillis()
                        }
                    }
                }
            }
    ) {
        PageCurl(
            count = virtualCount,
            state = curlState,
            config = curlConfig,
            modifier = Modifier.fillMaxSize()
        ) { index ->
            pageContent(index)
        }
    }
}
