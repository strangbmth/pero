package com.inknotebook.core.inkrendering.canvas

import android.annotation.SuppressLint
import android.graphics.Matrix
import android.view.MotionEvent
import android.widget.FrameLayout
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.graphics.withMatrix
import androidx.ink.authoring.InProgressStrokeId
import androidx.ink.authoring.InProgressStrokesFinishedListener
import androidx.ink.authoring.InProgressStrokesView
import androidx.ink.brush.Brush
import androidx.ink.strokes.Stroke
import com.inknotebook.core.data.model.NotebookToolMode
import com.inknotebook.core.data.model.PageEmbed
import com.inknotebook.core.data.model.PaperStyle
import com.inknotebook.core.data.model.RulingTemplate
import com.inknotebook.core.input.AndroidMotionPredictionAdapter
import com.inknotebook.core.input.GestureCoordinator
import com.inknotebook.core.input.InputSessionMode
import com.inknotebook.core.input.NotebookGestureAction
import com.inknotebook.core.input.PalmFilterDecision
import com.inknotebook.core.input.PalmRejectionFilter
import com.inknotebook.core.input.PointerSample
import com.inknotebook.core.input.StrokePoint2D
import com.inknotebook.core.input.classifyMotionToolType
import com.inknotebook.core.input.isStylus
import kotlin.math.atan2
import kotlin.math.hypot

/**
 * Interactive notebook page surface enforcing the fixed render order (spec 2.2):
 * 1. Paper background
 * 2. Dry strokes
 * 3. Inserted images / PDF embeds
 * 4. Translucent ruling ON TOP
 * + Front-buffered wet ink overlay (InProgressStrokesView) during stylus writing.
 * Page zooming is disabled; viewport stays fitted cleanly to page width.
 */
@SuppressLint("ClickableViewAccessibility")
@Composable
fun InkPageSurface(
    paperStyle: PaperStyle,
    rulingTemplate: RulingTemplate,
    strokes: List<RenderableStroke>,
    embeds: List<PageEmbed>,
    viewportState: PageViewportState,
    activeToolMode: NotebookToolMode,
    activeBrush: Brush,
    onStrokesFinished: (List<Stroke>) -> Unit,
    modifier: Modifier = Modifier,
    onGestureAction: (NotebookGestureAction) -> Unit = {},
    onToolStrokeStart: (pageX: Float, pageY: Float, isEraserTip: Boolean) -> Unit = { _, _, _ -> },
    onToolStrokeMove: (pageX: Float, pageY: Float, isEraserTip: Boolean) -> Unit = { _, _, _ -> },
    onToolStrokeEnd: (pointsPageSpace: List<StrokePoint2D>, isEraserTip: Boolean) -> Unit = { _, _ -> },
    onInputSessionModeChanged: (InputSessionMode) -> Unit = {},
    overlayVersion: Int = 0,
    overlayDrawer: ((android.graphics.Canvas, Matrix) -> Unit)? = null
) {
    val context = LocalContext.current
    val density = LocalDensity.current.density

    val dryRenderer = remember { DryInkLayerRenderer() }
    val embedLoader = remember(context) { EmbedBitmapLoader(context) }
    val palmFilter = remember(density) { PalmRejectionFilter(density = density) }
    val gestureCoordinator = remember(density) { GestureCoordinator(density = density) }

    val pageToViewMatrix = remember { Matrix() }
    val identityMatrix = remember { Matrix() }

    // Redraw tick incremented when viewport size initializes or overlays change.
    var viewportVersion by remember { mutableIntStateOf(0) }

    // Synchronous wet-to-dry handoff buffer (prevents 1-frame flicker / dropped handoffs between InProgressStrokesView and ViewModel StateFlow).
    var pendingStrokes by remember { mutableStateOf<List<Stroke>>(emptyList()) }

    SideEffect {
        if (pendingStrokes.isNotEmpty()) {
            pendingStrokes = if (strokes.isEmpty()) {
                emptyList()
            } else {
                pendingStrokes.filter { pending -> strokes.none { it.stroke === pending } }
            }
        }
    }

    val latestBrush by rememberUpdatedState(activeBrush)
    val latestToolMode by rememberUpdatedState(activeToolMode)
    val latestOnStrokesFinished by rememberUpdatedState(onStrokesFinished)
    val latestOnGestureAction by rememberUpdatedState(onGestureAction)
    val latestOnToolStrokeStart by rememberUpdatedState(onToolStrokeStart)
    val latestOnToolStrokeMove by rememberUpdatedState(onToolStrokeMove)
    val latestOnToolStrokeEnd by rememberUpdatedState(onToolStrokeEnd)
    val latestOnInputSessionModeChanged by rememberUpdatedState(onInputSessionModeChanged)

    DisposableEffect(embedLoader) {
        onDispose { embedLoader.clear() }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { size ->
                viewportState.updateViewportSize(size.width.toFloat(), size.height.toFloat())
                viewportState.fitToWidth()
                viewportVersion++
            }
    ) {
        // Fixed 4-layer static + dry ink + embeds + translucent ruling Canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
            @Suppress("UNUSED_EXPRESSION")
            viewportVersion
            @Suppress("UNUSED_EXPRESSION")
            overlayVersion
            val nativeCanvas = drawContext.canvas.nativeCanvas
            viewportState.populatePageToViewMatrix(pageToViewMatrix)

            nativeCanvas.withMatrix(pageToViewMatrix) {
                // Layer 1: Paper background
                PaperRenderer.drawPaperBackground(
                    canvas = nativeCanvas,
                    width = viewportState.pageWidthPx,
                    height = viewportState.pageHeightPx,
                    paperStyle = paperStyle
                )

                // Layer 2: Dry strokes + synchronous pending handoff strokes
                dryRenderer.drawDryStrokes(
                    canvas = nativeCanvas,
                    strokes = strokes,
                    pageToTargetTransform = identityMatrix
                )
                if (pendingStrokes.isNotEmpty()) {
                    val handoffOnly = pendingStrokes.filter { pending ->
                        strokes.none { it.stroke === pending }
                    }
                    dryRenderer.drawRawStrokes(
                        canvas = nativeCanvas,
                        strokes = handoffOnly,
                        pageToTargetTransform = identityMatrix
                    )
                }

                // Layer 3: Inserted images / PDF pages
                EmbedRenderer.drawEmbeds(
                    canvas = nativeCanvas,
                    embeds = embeds,
                    bitmapProvider = { embed -> embedLoader.getCachedOrLoad(embed) }
                )

                // Layer 4: Translucent ruling ON TOP of ink & embeds
                PaperRenderer.drawRulingOverlay(
                    canvas = nativeCanvas,
                    width = viewportState.pageWidthPx,
                    height = viewportState.pageHeightPx,
                    rulingTemplate = rulingTemplate
                )

                // Optional tool overlay (lasso selection / active eraser ring)
                overlayDrawer?.invoke(nativeCanvas, identityMatrix)
            }
        }

        // Layer 5: Low-latency wet ink overlay + MotionEvent palm/gesture dispatcher
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                val container = FrameLayout(ctx)
                val strokesView = InProgressStrokesView(ctx).apply {
                    layoutParams = FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        FrameLayout.LayoutParams.MATCH_PARENT
                    )
                    eagerInit()
                }
                container.addView(strokesView)

                val predictor = AndroidMotionPredictionAdapter(strokesView)
                val activeInkIds = HashMap<Int, InProgressStrokeId>()
                val activeRawPoints = HashMap<Int, MutableList<StrokePoint2D>>()
                var activeToolPointerId: Int? = null
                var activeStylusEraserTip = false

                // Multi-touch finger gesture tracking state (Undo/Redo, top-edge reveal, lasso transform)
                var fingerStartX = 0f
                var fingerStartY = 0f
                var fingerStartTime = 0L
                var maxFingerSpread = 0f
                var maxFingerCount = 0
                var prevCentroidX = 0f
                var prevCentroidY = 0f
                var prevSpan = 0f
                var prevAngle = 0f

                var stylusStartX = 0f
                var stylusStartY = 0f
                var stylusStartTime = 0L
                var stylusMaxDisp = 0f

                val listener = object : InProgressStrokesFinishedListener {
                    override fun onStrokesFinished(strokes: Map<InProgressStrokeId, Stroke>) {
                        if (strokes.isNotEmpty()) {
                            val finished = strokes.values.toList()
                            pendingStrokes = pendingStrokes + finished
                            latestOnStrokesFinished(finished)
                            strokesView.removeFinishedStrokes(strokes.keys)
                        }
                    }
                }
                strokesView.addFinishedStrokesListener(listener)

                container.setOnHoverListener { _, event ->
                    palmFilter.processMotionEvent(event)
                    latestOnInputSessionModeChanged(palmFilter.currentSessionMode())
                    false
                }

                container.setOnTouchListener { view, event ->
                    val action = event.actionMasked
                    val actionIdx = event.actionIndex
                    val pointerId = event.getPointerId(actionIdx)

                    when (action) {
                        MotionEvent.ACTION_DOWN,
                        MotionEvent.ACTION_POINTER_DOWN -> {
                            val decision = palmFilter.processSample(
                                sample = event.toPointerSample(actionIdx),
                                actionMasked = action,
                                pointerCount = event.pointerCount
                            )
                            latestOnInputSessionModeChanged(palmFilter.currentSessionMode())

                            when (decision) {
                                is PalmFilterDecision.RejectedPalm -> {
                                    // Disallow PageCurl from treating resting palm as a page turn.
                                    view.parent?.requestDisallowInterceptTouchEvent(true)
                                    true
                                }
                                is PalmFilterDecision.DrawWithStylus,
                                is PalmFilterDecision.DrawWithFingerFallback -> {
                                    // Critical: prevent ancestor PageCurl/Compose from consuming move events & cancelling stroke.
                                    view.parent?.requestDisallowInterceptTouchEvent(true)

                                    val isEraserTip = (decision as? PalmFilterDecision.DrawWithStylus)?.isEraserTip == true
                                    if (decision is PalmFilterDecision.DrawWithStylus && decision.cancelActiveFingerStroke) {
                                        strokesView.cancelUnfinishedStrokes()
                                        activeInkIds.clear()
                                        activeRawPoints.clear()
                                        activeToolPointerId = null
                                    }

                                    val toolMode = latestToolMode
                                    val shouldUseWetInk = toolMode == NotebookToolMode.PEN && !isEraserTip

                                    if (shouldUseWetInk) {
                                        activeInkIds.remove(pointerId)?.let { staleId ->
                                            strokesView.finishStroke(event, pointerId, staleId)
                                        }
                                        predictor.record(event)
                                        val currentPageToView = viewportState.populatePageToViewMatrix(Matrix())
                                        val strokeId = strokesView.startStroke(
                                            event = event,
                                            pointerId = pointerId,
                                            brush = latestBrush,
                                            motionEventToWorldTransform = identityMatrix,
                                            strokeToWorldTransform = currentPageToView
                                        )
                                        activeInkIds[pointerId] = strokeId
                                        val (px, py) = viewportState.screenToPage(
                                            event.getX(actionIdx),
                                            event.getY(actionIdx)
                                        )
                                        activeRawPoints[pointerId] = mutableListOf(
                                            StrokePoint2D(px, py, event.eventTime)
                                        )
                                    } else {
                                        activeToolPointerId = pointerId
                                        activeStylusEraserTip = isEraserTip
                                        stylusStartX = event.getX(actionIdx)
                                        stylusStartY = event.getY(actionIdx)
                                        stylusStartTime = event.eventTime
                                        stylusMaxDisp = 0f
                                        val (px, py) = viewportState.screenToPage(stylusStartX, stylusStartY)
                                        activeRawPoints[pointerId] = mutableListOf(
                                            StrokePoint2D(px, py, event.eventTime)
                                        )
                                        latestOnToolStrokeStart(px, py, activeStylusEraserTip)
                                    }
                                    true
                                }
                                PalmFilterDecision.NavigateWithFinger -> {
                                    if (action == MotionEvent.ACTION_DOWN) {
                                        fingerStartX = event.x
                                        fingerStartY = event.y
                                        fingerStartTime = event.eventTime
                                        maxFingerSpread = 0f
                                        maxFingerCount = 1
                                        view.parent?.requestDisallowInterceptTouchEvent(false)
                                    } else {
                                        maxFingerCount = maxOf(maxFingerCount, event.pointerCount)
                                        if (event.pointerCount >= 2) {
                                            view.parent?.requestDisallowInterceptTouchEvent(true)
                                            val (cx, cy, span, angle) = computeTouchMetrics(event)
                                            prevCentroidX = cx
                                            prevCentroidY = cy
                                            prevSpan = span
                                            prevAngle = angle
                                        }
                                    }
                                    event.pointerCount >= 2
                                }
                            }
                        }

                        MotionEvent.ACTION_MOVE -> {
                            // Keep stylus state updated even when palm is resting at pointer index 0.
                            for (i in 0 until event.pointerCount) {
                                if (classifyMotionToolType(event.getToolType(i)).isStylus()) {
                                    palmFilter.processSample(
                                        sample = event.toPointerSample(i),
                                        actionMasked = MotionEvent.ACTION_MOVE,
                                        pointerCount = event.pointerCount
                                    )
                                }
                            }
                            latestOnInputSessionModeChanged(palmFilter.currentSessionMode())

                            if (activeInkIds.isNotEmpty()) {
                                view.parent?.requestDisallowInterceptTouchEvent(true)
                                predictor.record(event)
                                val predicted = runCatching { predictor.predictRawEvent() }.getOrNull()
                                try {
                                    for (i in 0 until event.pointerCount) {
                                        val pId = event.getPointerId(i)
                                        val strokeId = activeInkIds[pId] ?: continue
                                        strokesView.addToStroke(event, pId, strokeId, predicted)
                                        val (px, py) = viewportState.screenToPage(event.getX(i), event.getY(i))
                                        activeRawPoints[pId]?.add(StrokePoint2D(px, py, event.eventTime))
                                    }
                                } finally {
                                    predicted?.recycle()
                                }
                                true
                            } else if (activeToolPointerId != null) {
                                view.parent?.requestDisallowInterceptTouchEvent(true)
                                val toolIdx = event.findPointerIndex(activeToolPointerId!!)
                                if (toolIdx >= 0) {
                                    val sx = event.getX(toolIdx)
                                    val sy = event.getY(toolIdx)
                                    stylusMaxDisp = maxOf(
                                        stylusMaxDisp,
                                        hypot(sx - stylusStartX, sy - stylusStartY)
                                    )
                                    val (px, py) = viewportState.screenToPage(sx, sy)
                                    activeRawPoints[activeToolPointerId]?.add(StrokePoint2D(px, py, event.eventTime))
                                    latestOnToolStrokeMove(px, py, activeStylusEraserTip)
                                }
                                true
                            } else {
                                val decision = palmFilter.processMotionEvent(event)
                                when (decision) {
                                    is PalmFilterDecision.RejectedPalm -> true
                                    PalmFilterDecision.NavigateWithFinger -> {
                                        maxFingerSpread = maxOf(
                                            maxFingerSpread,
                                            hypot(event.x - fingerStartX, event.y - fingerStartY)
                                        )
                                        if (event.pointerCount >= 2) {
                                            view.parent?.requestDisallowInterceptTouchEvent(true)
                                            val (cx, cy, span, angle) = computeTouchMetrics(event)
                                            val panX = cx - prevCentroidX
                                            val panY = cy - prevCentroidY
                                            val zoomChange = if (prevSpan > 1f) span / prevSpan else 1f
                                            val rotDelta = angle - prevAngle

                                            // Page zoom is disabled; 2-finger pinch/rotate only transforms active Lasso selection.
                                            if (maxFingerSpread > gestureCoordinator.touchSlopPx &&
                                                latestToolMode == NotebookToolMode.LASSO
                                            ) {
                                                latestOnGestureAction(
                                                    NotebookGestureAction.TransformViewport(
                                                        centroidX = cx,
                                                        centroidY = cy,
                                                        panX = panX,
                                                        panY = panY,
                                                        zoomChange = zoomChange,
                                                        rotationDegrees = rotDelta
                                                    )
                                                )
                                            }
                                            prevCentroidX = cx
                                            prevCentroidY = cy
                                            prevSpan = span
                                            prevAngle = angle
                                        }
                                        event.pointerCount >= 2
                                    }
                                    else -> true
                                }
                            }
                        }

                        MotionEvent.ACTION_UP,
                        MotionEvent.ACTION_POINTER_UP -> {
                            palmFilter.processSample(
                                sample = event.toPointerSample(actionIdx),
                                actionMasked = action,
                                pointerCount = event.pointerCount
                            )
                            latestOnInputSessionModeChanged(palmFilter.currentSessionMode())

                            if (action == MotionEvent.ACTION_UP) {
                                view.parent?.requestDisallowInterceptTouchEvent(false)
                            }

                            when {
                                activeInkIds.containsKey(pointerId) -> {
                                    val isCanceledPointer = action == MotionEvent.ACTION_POINTER_UP &&
                                        (event.flags and MotionEvent.FLAG_CANCELED) != 0
                                    activeInkIds.remove(pointerId)?.let { strokeId ->
                                        if (isCanceledPointer) {
                                            strokesView.cancelStroke(strokeId, event)
                                        } else {
                                            strokesView.finishStroke(event, pointerId, strokeId)
                                        }
                                    }
                                    activeRawPoints.remove(pointerId)
                                    true
                                }
                                activeToolPointerId == pointerId -> {
                                    val points = activeRawPoints.remove(pointerId).orEmpty()
                                    val gesture = gestureCoordinator.classifyStylusRelease(
                                        startX = stylusStartX,
                                        startY = stylusStartY,
                                        maxDisplacementPx = stylusMaxDisp,
                                        durationMillis = event.eventTime - stylusStartTime
                                    )
                                    if (gesture != null) {
                                        val (px, py) = viewportState.screenToPage(stylusStartX, stylusStartY)
                                        val pageGesture = when (gesture) {
                                            is NotebookGestureAction.StylusTap ->
                                                NotebookGestureAction.StylusTap(px, py)
                                            is NotebookGestureAction.StylusLongPress ->
                                                NotebookGestureAction.StylusLongPress(px, py)
                                            else -> gesture
                                        }
                                        latestOnGestureAction(pageGesture)
                                    }
                                    if (points.isNotEmpty()) {
                                        latestOnToolStrokeEnd(points, activeStylusEraserTip)
                                    }
                                    activeToolPointerId = null
                                    true
                                }
                                action == MotionEvent.ACTION_UP -> {
                                    val duration = event.eventTime - fingerStartTime
                                    val tapAction = gestureCoordinator.registerFingerTap(
                                        fingerCount = maxFingerCount,
                                        x = event.x,
                                        y = event.y,
                                        tapDurationMillis = duration,
                                        maxSpreadDisplacementPx = maxFingerSpread,
                                        nowMillis = event.eventTime
                                    )
                                    if (tapAction != null) {
                                        latestOnGestureAction(tapAction)
                                    } else if (maxFingerCount == 1) {
                                        val swipeAction = gestureCoordinator.classifyOneFingerSwipe(
                                            startX = fingerStartX,
                                            startY = fingerStartY,
                                            endX = event.x,
                                            endY = event.y,
                                            durationMillis = duration,
                                            viewportWidthPx = view.width.toFloat(),
                                            currentZoomScale = 1.0f
                                        )
                                        if (swipeAction != null) {
                                            latestOnGestureAction(swipeAction)
                                        }
                                    }
                                    maxFingerCount = 0
                                    false
                                }
                                else -> false
                            }
                        }

                        MotionEvent.ACTION_CANCEL -> {
                            activeInkIds.remove(pointerId)?.let { strokeId ->
                                strokesView.cancelStroke(strokeId, event)
                            }
                            if (activeInkIds.isNotEmpty() && event.pointerCount <= 1) {
                                strokesView.cancelUnfinishedStrokes()
                                activeInkIds.clear()
                            }
                            activeRawPoints.remove(pointerId)
                            if (activeToolPointerId == pointerId) {
                                activeToolPointerId = null
                            }
                            palmFilter.processSample(
                                sample = event.toPointerSample(actionIdx),
                                actionMasked = MotionEvent.ACTION_CANCEL,
                                pointerCount = event.pointerCount
                            )
                            latestOnInputSessionModeChanged(palmFilter.currentSessionMode())
                            view.parent?.requestDisallowInterceptTouchEvent(false)
                            true
                        }

                        else -> false
                    }
                }
                container
            },
            update = { /* viewportVersion & updatedState keep callbacks current without recreating InProgressStrokesView */ }
        )
    }
}

private fun MotionEvent.toPointerSample(index: Int): PointerSample = PointerSample(
    pointerId = getPointerId(index),
    toolKind = classifyMotionToolType(getToolType(index)),
    x = getX(index),
    y = getY(index),
    pressure = getPressure(index),
    touchMajorPx = getTouchMajor(index),
    touchMinorPx = getTouchMinor(index),
    eventTimeMillis = eventTime
)

private data class TouchMetrics(
    val centroidX: Float,
    val centroidY: Float,
    val span: Float,
    val angleDegrees: Float
)

private fun computeTouchMetrics(event: MotionEvent): TouchMetrics {
    val count = event.pointerCount.coerceAtLeast(1)
    var sumX = 0f
    var sumY = 0f
    for (i in 0 until count) {
        sumX += event.getX(i)
        sumY += event.getY(i)
    }
    val cx = sumX / count
    val cy = sumY / count
    val span = if (count >= 2) {
        hypot(event.getX(1) - event.getX(0), event.getY(1) - event.getY(0))
    } else {
        0f
    }
    val angle = if (count >= 2) {
        Math.toDegrees(
            atan2(
                (event.getY(1) - event.getY(0)).toDouble(),
                (event.getX(1) - event.getX(0)).toDouble()
            )
        ).toFloat()
    } else {
        0f
    }
    return TouchMetrics(cx, cy, span, angle)
}
