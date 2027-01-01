package io.github.zennmn.fluentplayer.ui.components

import android.graphics.Bitmap
import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Immutable visual snapshot for a card slot inside [FullCardTrackSwipeCarousel] so
 * mid-drag queue or artwork updates never flicker neighbor cards.
 */
data class SwipeCardSnapshot(
    val trackId: String,
    val title: String,
    val artist: String,
    val subtitle: String = artist,
    val artwork: Bitmap? = null,
)

private data class CardCarouselSession(
    val baseKey: String,
    val prev: SwipeCardSnapshot?,
    val current: SwipeCardSnapshot,
    val next: SwipeCardSnapshot?,
)

/**
 * Computes horizontal slot spacing for [FullCardTrackSwipeCarousel] so neighboring cards keep at
 * least [cardGapPx] visual gap AND sit strictly off-screen beyond the viewport edges when resting.
 */
fun computeTrackCardSwipeSpacingPx(
    viewportWidthPx: Float,
    horizontalPaddingPx: Float,
    cardGapPx: Float,
    offscreenClearancePx: Float,
): Float {
    val cardWidthPx = (viewportWidthPx - horizontalPaddingPx * 2f).coerceAtLeast(1f)
    val minByGap = cardWidthPx + cardGapPx
    val minOffscreen = viewportWidthPx - horizontalPaddingPx + offscreenClearancePx
    return maxOf(minByGap, minOffscreen).coerceAtLeast(1f)
}

/**
 * Full-card 3-panel horizontal swipe carousel (modeled after Album Cover [CoverSwipeCarousel]):
 * - Renders `prev / current / next` complete cards (artwork, title, artist, action buttons).
 * - Direction-locked gesture recognizer cleanly forwards vertical drag up (MiniPlayer expand)
 *   or vertical drag down (NowPlaying pull-down dismiss) without fighting horizontal skips.
 * - Uses [VelocityTracker] + physics `bounceSpring` for velocity-aware commit & snap-back.
 * - Zero-flash handoff: promotes target card snapshot to center on the exact reset frame.
 */
@Composable
fun FullCardTrackSwipeCarousel(
    current: SwipeCardSnapshot,
    prev: SwipeCardSnapshot?,
    next: SwipeCardSnapshot?,
    canSkip: Boolean,
    onSwipeNext: () -> Unit,
    onSwipePrevious: () -> Unit,
    modifier: Modifier = Modifier,
    cardGap: Dp = 14.dp,
    horizontalContentPadding: Dp = 0.dp,
    swipeBlurEnabled: Boolean = true,
    onVerticalDragUp: ((Float) -> Unit)? = null,
    onVerticalDragDown: ((Float) -> Unit)? = null,
    onVerticalRelease: ((Float) -> Unit)? = null,
    onDragIdleChanged: ((Boolean) -> Unit)? = null,
    cardContent: @Composable (snapshot: SwipeCardSnapshot, isCenter: Boolean, isIdle: Boolean) -> Unit,
) {
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val motionProfile = LocalMotionCurvePreset.current.profile()
    val gapPx = with(density) { cardGap.toPx() }
    val flingVelThresholdPx = with(density) { 560.dp.toPx() }

    var cardWidthPx by remember { mutableFloatStateOf(0f) }
    val offsetX = remember { Animatable(0f) }
    var activeSession by remember { mutableStateOf<CardCarouselSession?>(null) }
    var isCommitting by remember { mutableStateOf(false) }
    var isDraggingH by remember { mutableStateOf(false) }
    var pinnedSnapshot by remember { mutableStateOf<SwipeCardSnapshot?>(null) }
    var lastSeenKey by remember { mutableStateOf(current.trackId) }

    val latestCurrent = rememberUpdatedState(current)
    val latestPrev = rememberUpdatedState(prev)
    val latestNext = rememberUpdatedState(next)
    val latestCanSkip = rememberUpdatedState(canSkip)
    val latestOnNext = rememberUpdatedState(onSwipeNext)
    val latestOnPrev = rememberUpdatedState(onSwipePrevious)
    val latestMotionProfile = rememberUpdatedState(motionProfile)
    val latestVertUp = rememberUpdatedState(onVerticalDragUp)
    val latestVertDown = rememberUpdatedState(onVerticalDragDown)
    val latestVertRelease = rememberUpdatedState(onVerticalRelease)

    val isIdle = !isDraggingH && !isCommitting && activeSession == null && abs(offsetX.value) < 0.5f
    LaunchedEffect(isIdle) {
        onDragIdleChanged?.invoke(isIdle)
    }

    LaunchedEffect(current.trackId) {
        if (lastSeenKey != current.trackId) {
            lastSeenKey = current.trackId
            offsetX.snapTo(0f)
            activeSession = null
            isCommitting = false
            isDraggingH = false
            pinnedSnapshot = null
        }
    }

    val effectivePrev = activeSession?.prev ?: prev
    val effectiveCurrent = if (isCommitting && activeSession != null) {
        activeSession!!.current
    } else {
        pinnedSnapshot ?: current
    }
    val effectiveNext = activeSession?.next ?: next
    val horizontalPadPx = with(density) { horizontalContentPadding.toPx() }
    val offscreenClearancePx = with(density) { 4.dp.toPx() }
    val spacingPx = if (cardWidthPx > 1f) {
        computeTrackCardSwipeSpacingPx(cardWidthPx, horizontalPadPx, gapPx, offscreenClearancePx)
    } else {
        1f
    }
    val latestSpacingPx = rememberUpdatedState(spacingPx)
    val activeDrag = abs(offsetX.value) > 0.5f || activeSession != null || isCommitting
    val showNeighbors = canSkip && activeDrag && cardWidthPx > 1f

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clipToBounds()
            .onSizeChanged { size ->
                if (size.width > 0) cardWidthPx = size.width.toFloat()
            }
            .pointerInput(current.trackId, canSkip) {
                val tracker = VelocityTracker()
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    tracker.resetTracking()
                    tracker.addPosition(down.uptimeMillis, down.position)
                    var lockedMode = 0 // 0=undecided, 1=horizontal, 2=vertical
                    var totalH = 0f

                    val dragChange = awaitTouchSlopOrCancellation(down.id) { change, over ->
                        val wantH = abs(over.x) > abs(over.y)
                        val allowUp = over.y < 0f && latestVertUp.value != null && latestVertRelease.value != null
                        val allowDown = over.y > 0f && latestVertDown.value != null && latestVertRelease.value != null
                        when {
                            wantH && !isCommitting -> {
                                lockedMode = 1
                                change.consume()
                                tracker.addPosition(change.uptimeMillis, change.position)
                                isDraggingH = true
                                if (activeSession == null) {
                                    activeSession = CardCarouselSession(
                                        baseKey = latestCurrent.value.trackId,
                                        prev = latestPrev.value,
                                        current = latestCurrent.value,
                                        next = latestNext.value,
                                    )
                                }
                                totalH = over.x
                                val clamped = if (latestCanSkip.value) over.x else over.x * 0.28f
                                scope.launch { offsetX.snapTo(clamped) }
                            }
                            !wantH && allowUp -> {
                                lockedMode = 2
                                change.consume()
                                tracker.addPosition(change.uptimeMillis, change.position)
                                latestVertUp.value?.invoke(over.y)
                            }
                            !wantH && allowDown -> {
                                lockedMode = 2
                                change.consume()
                                tracker.addPosition(change.uptimeMillis, change.position)
                                latestVertDown.value?.invoke(over.y)
                            }
                        }
                    }

                    if (dragChange != null && lockedMode != 0) {
                        val completed = drag(dragChange.id) { change ->
                            val delta = change.positionChange()
                            if (lockedMode == 1) {
                                change.consume()
                                tracker.addPosition(change.uptimeMillis, change.position)
                                totalH += delta.x
                                val clamped = if (latestCanSkip.value) totalH else totalH * 0.28f
                                scope.launch { offsetX.snapTo(clamped) }
                            } else if (lockedMode == 2) {
                                change.consume()
                                tracker.addPosition(change.uptimeMillis, change.position)
                                if (latestVertUp.value != null) {
                                    latestVertUp.value?.invoke(delta.y)
                                } else {
                                    latestVertDown.value?.invoke(delta.y)
                                }
                            }
                        }

                        if (lockedMode == 1) {
                            isDraggingH = false
                            val vx = if (completed) tracker.calculateVelocity().x else 0f
                            val width = (cardWidthPx - horizontalPadPx * 2f).coerceAtLeast(1f)
                            val threshold = (width * 0.28f).coerceAtLeast(with(density) { 64.dp.toPx() })
                            val session = activeSession
                            val canMove = latestCanSkip.value && session != null
                            val goNext = completed && canMove && (totalH < -threshold || vx < -flingVelThresholdPx)
                            val goPrev = completed && canMove && (totalH > threshold || vx > flingVelThresholdPx)
                            val stepPx = latestSpacingPx.value

                            if (goNext) {
                                isCommitting = true
                                val targetSnap = session.next
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                scope.launch {
                                    offsetX.animateTo(
                                        targetValue = -stepPx,
                                        initialVelocity = vx,
                                        animationSpec = latestMotionProfile.value.bounceSpring(visibilityThreshold = 1f),
                                    )
                                    if (targetSnap != null) pinnedSnapshot = targetSnap
                                    offsetX.snapTo(0f)
                                    activeSession = null
                                    isCommitting = false
                                    latestOnNext.value()
                                }
                            } else if (goPrev) {
                                isCommitting = true
                                val targetSnap = session.prev
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                scope.launch {
                                    offsetX.animateTo(
                                        targetValue = stepPx,
                                        initialVelocity = vx,
                                        animationSpec = latestMotionProfile.value.bounceSpring(visibilityThreshold = 1f),
                                    )
                                    if (targetSnap != null) pinnedSnapshot = targetSnap
                                    offsetX.snapTo(0f)
                                    activeSession = null
                                    isCommitting = false
                                    latestOnPrev.value()
                                }
                            } else {
                                scope.launch {
                                    offsetX.animateTo(
                                        targetValue = 0f,
                                        initialVelocity = vx,
                                        animationSpec = latestMotionProfile.value.bounceSpring(visibilityThreshold = 0.5f),
                                    )
                                    activeSession = null
                                }
                            }
                        } else if (lockedMode == 2) {
                            val vy = if (completed) tracker.calculateVelocity().y else 0f
                            latestVertRelease.value?.invoke(vy)
                        }
                    }
                }
            },
    ) {
        val currentOffset = offsetX.value
        val norm = (abs(currentOffset) / spacingPx).coerceIn(0f, 1f)
        val allowBlur = swipeBlurEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

        @Composable
        fun RenderSlot(snapshot: SwipeCardSnapshot, baseOffset: Float, isCenter: Boolean) {
            val slotOffset = baseOffset + currentOffset
            val dist = (abs(slotOffset) / spacingPx).coerceIn(0f, 1f)
            val scale = 1f - 0.045f * dist
            val alpha = 1f - 0.36f * dist
            val blurDp = if (allowBlur && dist > 0.03f) (dist * 3.5f).dp else 0.dp
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        translationX = slotOffset
                        scaleX = scale
                        scaleY = scale
                        this.alpha = alpha
                    }
                    .then(
                        if (blurDp > 0.dp) Modifier.blur(blurDp, edgeTreatment = BlurredEdgeTreatment.Rectangle)
                        else Modifier,
                    )
                    .padding(horizontal = horizontalContentPadding),
            ) {
                cardContent(snapshot, isCenter, isCenter && isIdle)
            }
        }

        if (showNeighbors && effectivePrev != null) {
            RenderSlot(effectivePrev, -spacingPx, isCenter = false)
        }
        RenderSlot(effectiveCurrent, 0f, isCenter = true)
        if (showNeighbors && effectiveNext != null) {
            RenderSlot(effectiveNext, spacingPx, isCenter = false)
        }
    }
}
