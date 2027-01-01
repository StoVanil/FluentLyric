package io.github.zennmn.fluentplayer.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/**
 * Pure animation constants, curves, and geometry helpers ported from MeiloX (`MeiloX/MeiloX`):
 * - `PlayerSheetMotion.kt` (container transform, rigid pull-down, dual-channel release springs)
 * - `AppleMusicArtworkMotion.kt` (lyric morph spring, playback-scale artwork folding, dual-origin info handoff)
 * - `AppleMusicPlaybackMotion.kt` (cover play/pause spring & easing, icon morph timings)
 * - `PlayerFavoriteMotion.kt` (heart overshoot + damped spring settle)
 *
 * All press feedback uses Android native ripple (`LocalIndication.current`), with no custom press-light overlay.
 */
object MeiloXMotionConstants {
    const val PlayerSheetStiffness = 300f
    const val PlayerSheetDamping = Spring.DampingRatioNoBouncy // 1.0f
    const val PlayerReleasePositionDamping = 0.90f

    const val PlayerBackgroundHandoffEnd = 0.99f
    const val PlayerMiniContentFadeEnd = 0.80f
    const val PlayerMiniTextFadeEnd = 0.25f
    const val PlayerContentAppearStart = 0.30f
    const val PlayerContentAppearEnd = 0.90f

    const val PlayerClosingMaxCornerDp = 24f
    const val PlayerClosingDragRangeFraction = 0.42f

    const val LyricMorphDamping = 0.98f
    const val LyricMorphStiffness = 800f
    const val LyricMorphVisibilityThreshold = 0.001f

    const val CoverPlayDamping = 0.65f
    const val CoverPlayStiffness = 150f
    const val CoverPauseDurationMs = 480

    const val PlayIconShrinkMs = 60
    const val PlayIconGrowMs = 220
    const val PlayIconMidScale = 0.3f

    const val FavoriteGrowMs = 200
    const val FavoritePeakScale = 1.3f
    const val FavoriteSettleDamping = 0.6f
    const val FavoriteSettleStiffness = 300f

    const val SkipKickDp = 5f

    val EaseOutQuad = CubicBezierEasing(0.25f, 0.46f, 0.45f, 0.94f)
    val CoverPauseEasing = CubicBezierEasing(0.25f, 1f, 0.5f, 1f)
}

fun meiloXEaseInCubic(t: Float): Float {
    val x = t.coerceIn(0f, 1f)
    return x * x * x
}

fun meiloXEaseOutCubic(t: Float): Float {
    val u = 1f - t.coerceIn(0f, 1f)
    return 1f - u * u * u
}

/**
 * Asymmetric fade-in for the full-screen player backdrop inside the stretching container.
 * Uses `easeInCubic(p / 0.99f)` so the mini surface remains solid early while stretching.
 */
fun meiloXBackgroundAlpha(progress: Float): Float {
    val t = (progress / 0.72f).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

/**
 * Asymmetric fade-out for the mini player inline controls inside the stretching container.
 * Finishes disappearing at `p = 0.80f` so controls never ghost behind the full layout.
 */
fun meiloXMiniContentAlpha(progress: Float): Float {
    val norm = (progress / MeiloXMotionConstants.PlayerMiniContentFadeEnd).coerceIn(0f, 1f)
    return 1f - meiloXEaseOutCubic(norm)
}

/**
 * Rapid fade-out for the mini player title/subtitle inside Shell Layer 1 during drag/expand.
 * Completes at `p = 0.25f`, strictly before full-screen content starts fading in (`0.30f`),
 * preventing text overlap or double-vision ghosting.
 */
fun meiloXMiniTextAlpha(progress: Float): Float {
    val norm = (progress / MeiloXMotionConstants.PlayerMiniTextFadeEnd).coerceIn(0f, 1f)
    return 1f - meiloXEaseOutCubic(norm)
}

/**
 * Smooth S-curve fade for the moving lyrics header card backdrop during Album <-> Lyrics morph.
 * Stays transparent at rest on Album view (`<= 0.06f`) and reaches `1f` by `0.92f` so the handoff
 * to settled `FullCardTrackSwipeCarousel` has zero brightness pop.
 */
fun meiloXLyricsCardBackdropAlpha(tabMorph: Float): Float {
    val t = ((tabMorph - 0.06f) / 0.86f).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

/**
 * Asymmetric fade-in for the full player UI content inside the stretching container.
 * Stays hidden until `p = 0.30f`, then glides in cleanly through `p = 0.90f`.
 */
fun meiloXFullContentAlpha(progress: Float): Float {
    val span = MeiloXMotionConstants.PlayerContentAppearEnd - MeiloXMotionConstants.PlayerContentAppearStart
    val norm = ((progress - MeiloXMotionConstants.PlayerContentAppearStart) / span).coerceIn(0f, 1f)
    return meiloXEaseInCubic(norm)
}

/**
 * Smoothstep edge aura (bloom) ramp for the flying album cover during MiniPlayer -> NowPlaying expansion.
 * Starts cleanly at `0f` (`<= 0.05f`), reaches ~50% midway, and finishes smoothly at `0.92f` so the
 * aura blooms continuously throughout the lift instead of surging at the very end.
 */
fun meiloXCoverBloomAlpha(progress: Float): Float {
    val t = ((progress - 0.05f) / 0.87f).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

/**
 * Shell elevation curve: `0.dp` throughout expansion (zero RenderNode outline ring on translucent shell),
 * softly elevating up to `14.dp` only during pull-down dismiss drag.
 */
fun meiloXShellElevationDp(
    progress: Float,
    isClosingDrag: Boolean,
    closingCornerDp: Float,
): Float = if (isClosingDrag) {
    14f * (closingCornerDp / MeiloXMotionConstants.PlayerClosingMaxCornerDp).coerceIn(0f, 1f)
} else {
    0f
}

/**
 * Container-relative vertical interpolation for flying cover & title overlays:
 * pins vertical coordinates to `currentContainerTop` so dual-channel pull-down releases
 * never teleport vertically when `morph` hands ownership back to the full player.
 */
fun meiloXContainerSyncedRect(
    startRect: MorphRect,
    endRect: MorphRect,
    startContainerTop: Float,
    endContainerTop: Float,
    currentContainerTop: Float,
    progress: Float,
): MorphRect {
    val base = lerpMorphRect(startRect, endRect, progress)
    val startLocalTop = startRect.top - startContainerTop
    val endLocalTop = endRect.top - endContainerTop
    val syncedTop = currentContainerTop + startLocalTop + (endLocalTop - startLocalTop) * progress
    return base.copy(top = syncedTop)
}

/**
 * Two-stage collision-free arc for the single flying MiniPlayer title/artist block:
 * - While beside the expanding cover (`titleTop < coverBottom`), `titleLeft >= cover.right + horizontalGapPx`
 *   and `belowMask == 0f` so text mathematically never overlaps the cover.
 * - Once `titleTop` clears below the cover bottom edge, it glides smoothly left to `endTitle.left`
 *   and scales up cleanly to land at `endTitle` with `0.0px` diff.
 */
fun meiloXFlyingTitleArcRect(
    startTitle: MorphRect,
    endTitle: MorphRect,
    flyingCover: MorphRect,
    startContainerTop: Float,
    endContainerTop: Float,
    container: MorphRect,
    horizontalGapPx: Float,
    verticalGapPx: Float,
    bottomPadPx: Float,
    progress: Float,
    targetBesideCover: Boolean = false,
): MorphRect {
    val p = progress.coerceIn(0f, 1f)
    if (targetBesideCover) {
        return meiloXContainerSyncedRect(
            startRect = startTitle,
            endRect = endTitle,
            startContainerTop = startContainerTop,
            endContainerTop = endContainerTop,
            currentContainerTop = container.top,
            progress = p,
        )
    }
    if (p <= 0f) {
        return startTitle.copy(cornerDp = 0f)
    }
    if (p >= 1f) {
        return endTitle.copy(top = container.top + (endTitle.top - endContainerTop), cornerDp = 0f)
    }

    val yEase = 1f - (1f - p) * (1f - p)
    val startLocalTop = startTitle.top - startContainerTop
    val endLocalTop = endTitle.top - endContainerTop
    val currentHeight = startTitle.height + (endTitle.height - startTitle.height) * p
    val rawTop = container.top + startLocalTop + (endLocalTop - startLocalTop) * yEase
    val minTop = container.top + 8f
    val maxSafeTop = (container.top + container.height - currentHeight - bottomPadPx).coerceAtLeast(minTop)
    val clampedTop = rawTop.coerceIn(minTop, maxSafeTop)
    val endPin = ((p - 0.85f) / 0.15f).coerceIn(0f, 1f)
    val titleTop = clampedTop + (rawTop - clampedTop) * endPin

    val coverBottom = flyingCover.top + flyingCover.height
    val clearRaw = ((titleTop - (coverBottom + verticalGapPx * 0.25f)) / (currentHeight * 0.55f).coerceAtLeast(1f)).coerceIn(0f, 1f)
    val belowMask = clearRaw * clearRaw * (3f - 2f * clearRaw)

    val besideLeft = maxOf(startTitle.left, flyingCover.left + flyingCover.width + horizontalGapPx)
    val xT = ((p - 0.35f) / 0.65f).coerceIn(0f, 1f)
    val xEase = xT * xT * (3f - 2f * xT)
    val targetLeft = startTitle.left + (endTitle.left - startTitle.left) * xEase
    val titleLeft = besideLeft * (1f - belowMask) + targetLeft * belowMask

    val besideRight = (startTitle.left + startTitle.width).coerceAtMost(container.left + container.width - horizontalGapPx)
    val besideW = (besideRight - besideLeft).coerceAtLeast(48f)
    val targetW = besideW + (endTitle.width - besideW) * xEase
    val titleWidth = (besideW * (1f - belowMask) + targetW * belowMask).coerceAtLeast(48f)

    return MorphRect(
        left = titleLeft,
        top = titleTop,
        width = titleWidth,
        height = currentHeight,
        cornerDp = 0f,
    )
}

/**
 * Hybrid container-transform spring:
 * - In `FLUENT_2`, `CURVE_DEMO_POWER`, and `MEILOX_APPLE`: MeiloX native no-bounce (`1.0 / 300f`).
 * - In `CURVE_DEMO_SPRING`: relaxed damping (`0.78 / 300f`) so brisk spring rebound stays perceptible.
 */
fun <T> meiloXSheetSpring(
    preset: MotionCurvePreset,
    visibilityThreshold: T? = null,
): FiniteAnimationSpec<T> = if (preset == MotionCurvePreset.CURVE_DEMO_SPRING) {
    spring(
        dampingRatio = 0.78f,
        stiffness = MeiloXMotionConstants.PlayerSheetStiffness,
        visibilityThreshold = visibilityThreshold,
    )
} else {
    spring(
        dampingRatio = MeiloXMotionConstants.PlayerSheetDamping,
        stiffness = MeiloXMotionConstants.PlayerSheetStiffness,
        visibilityThreshold = visibilityThreshold,
    )
}

/**
 * Velocity-preserving top-edge spring for dual-channel pull-down release.
 */
fun meiloXReleaseTopSpring(
    preset: MotionCurvePreset,
    visibilityThreshold: Float = 0.5f,
): FiniteAnimationSpec<Float> = if (preset == MotionCurvePreset.CURVE_DEMO_SPRING) {
    spring(
        dampingRatio = 0.78f,
        stiffness = MeiloXMotionConstants.PlayerSheetStiffness,
        visibilityThreshold = visibilityThreshold,
    )
} else {
    spring(
        dampingRatio = MeiloXMotionConstants.PlayerReleasePositionDamping,
        stiffness = MeiloXMotionConstants.PlayerSheetStiffness,
        visibilityThreshold = visibilityThreshold,
    )
}

/**
 * Hybrid Apple Music lyric/cover morph spring:
 * - In `FLUENT_2`, `CURVE_DEMO_POWER`, and `MEILOX_APPLE`: MeiloX exact (`1.2 / 800f`).
 * - In `CURVE_DEMO_SPRING`: brisk underdamped (`0.70 / 420f`).
 */
fun <T> meiloXLyricMorphSpring(
    preset: MotionCurvePreset,
    visibilityThreshold: T? = null,
): FiniteAnimationSpec<T> = if (preset == MotionCurvePreset.CURVE_DEMO_SPRING) {
    spring(
        dampingRatio = 0.70f,
        stiffness = 420f,
        visibilityThreshold = visibilityThreshold,
    )
} else {
    spring(
        dampingRatio = MeiloXMotionConstants.LyricMorphDamping,
        stiffness = MeiloXMotionConstants.LyricMorphStiffness,
        visibilityThreshold = visibilityThreshold,
    )
}

/**
 * MeiloX Apple Music cover scale spec for playing vs. paused breathing feedback.
 */
fun meiloXCoverPlaybackSpec(
    isPlaying: Boolean,
    preset: MotionCurvePreset,
): FiniteAnimationSpec<Float> = if (isPlaying) {
    spring(
        dampingRatio = if (preset == MotionCurvePreset.CURVE_DEMO_SPRING) 0.58f else MeiloXMotionConstants.CoverPlayDamping,
        stiffness = MeiloXMotionConstants.CoverPlayStiffness,
        visibilityThreshold = 0.001f,
    )
} else {
    tween(
        durationMillis = MeiloXMotionConstants.CoverPauseDurationMs,
        easing = MeiloXMotionConstants.CoverPauseEasing,
    )
}

/**
 * Complete per-frame state of the stretching MiniPlayer <-> NowPlaying container shell.
 */
data class MeiloXSheetFrame(
    val container: MorphRect,
    val progress: Float,
    val backgroundAlpha: Float,
    val miniContentAlpha: Float,
    val fullContentAlpha: Float,
    val fullContentScale: Float,
)

/**
 * Stretches the MiniPlayer capsule bounds directly to full-screen host bounds.
 */
fun meiloXContainerRect(
    miniBounds: MorphRect,
    hostBounds: MorphRect,
    progress: Float,
): MorphRect = lerpMorphRect(miniBounds, hostBounds, progress)

/**
 * Computes the complete container transform frame for normal expand/collapse progress.
 */
fun meiloXSheetFrame(
    miniBounds: MorphRect,
    hostBounds: MorphRect,
    progress: Float,
): MeiloXSheetFrame {
    val container = meiloXContainerRect(miniBounds, hostBounds, progress)
    val clamped = progress.coerceIn(0f, 1f)
    val widthScale = (container.width / hostBounds.width.coerceAtLeast(1f)).coerceAtLeast(0.05f)
    return MeiloXSheetFrame(
        container = container,
        progress = clamped,
        backgroundAlpha = meiloXBackgroundAlpha(clamped),
        miniContentAlpha = meiloXMiniContentAlpha(clamped),
        fullContentAlpha = meiloXFullContentAlpha(clamped),
        fullContentScale = widthScale,
    )
}

/**
 * Rigid pull-down drag frame: full player keeps full width & height while top corners round `0..24.dp`.
 */
fun meiloXClosingDragFrame(
    hostBounds: MorphRect,
    dragOffsetY: Float,
    maxCornerDp: Float = MeiloXMotionConstants.PlayerClosingMaxCornerDp,
): MeiloXSheetFrame {
    val safeDrag = dragOffsetY.coerceAtLeast(0f)
    val dragRange = (hostBounds.height * MeiloXMotionConstants.PlayerClosingDragRangeFraction).coerceAtLeast(1f)
    val cornerFrac = (safeDrag / (hostBounds.height * 0.14f).coerceAtLeast(1f)).coerceIn(0f, 1f)
    val cornerDp = hostBounds.cornerDp + (maxCornerDp - hostBounds.cornerDp) * cornerFrac
    val progress = (1f - (safeDrag / dragRange) * 0.18f).coerceIn(0.82f, 1f)
    return MeiloXSheetFrame(
        container = MorphRect(
            left = hostBounds.left,
            top = hostBounds.top + safeDrag,
            width = hostBounds.width,
            height = hostBounds.height,
            cornerDp = cornerDp,
        ),
        progress = progress,
        backgroundAlpha = 1f,
        miniContentAlpha = 0f,
        fullContentAlpha = 1f,
        fullContentScale = 1f,
    )
}

/**
 * Dual-channel release frame: `morph` drives container width/height/left/corner while `topY`
 * follows its own velocity-carrying spring so pull-down release never snaps or stalls.
 */
fun meiloXReleaseFrame(
    miniBounds: MorphRect,
    hostBounds: MorphRect,
    morph: Float,
    topY: Float,
    startCornerDp: Float,
): MeiloXSheetFrame {
    val raw = lerpMorphRect(miniBounds, hostBounds, morph)
    val clamped = morph.coerceIn(0f, 1f)
    val cornerCurve = (clamped * clamped).coerceIn(0f, 1f)
    val cornerDp = miniBounds.cornerDp + (startCornerDp - miniBounds.cornerDp) * cornerCurve
    val container = raw.copy(
        top = topY,
        cornerDp = cornerDp.coerceAtLeast(0f),
    )
    val widthScale = (container.width / hostBounds.width.coerceAtLeast(1f)).coerceAtLeast(0.05f)
    return MeiloXSheetFrame(
        container = container,
        progress = clamped,
        backgroundAlpha = meiloXBackgroundAlpha(clamped),
        miniContentAlpha = meiloXMiniContentAlpha(clamped),
        fullContentAlpha = meiloXFullContentAlpha(clamped),
        fullContentScale = widthScale,
    )
}

/**
 * Dual-channel spring controller for MeiloX release animations (size morph + top velocity).
 */
@Stable
class MeiloXSheetRelease {
    val morph = Animatable(1f)
    val top = Animatable(0f)

    suspend fun snap(morphValue: Float, topValue: Float) {
        morph.snapTo(morphValue)
        top.snapTo(topValue)
    }

    suspend fun animateTo(
        targetMorph: Float,
        targetTop: Float,
        initialTopVelocity: Float,
        preset: MotionCurvePreset,
    ) = coroutineScope {
        val mJob = launch {
            morph.animateTo(
                targetValue = targetMorph,
                animationSpec = meiloXSheetSpring(preset = preset, visibilityThreshold = 0.001f),
            )
        }
        val tJob = launch {
            top.animateTo(
                targetValue = targetTop,
                initialVelocity = initialTopVelocity,
                animationSpec = meiloXReleaseTopSpring(preset = preset, visibilityThreshold = 0.5f),
            )
        }
        mJob.join()
        tJob.join()
    }
}

/**
 * Folds live playback scale (e.g. `0.88f` while paused, `1.0f` while playing) directly into the
 * artwork bounding rect (anchored at its center) so the shared-element flying cover lands
 * pixel-exact with zero jump when ownership hands off.
 */
fun meiloXArtworkVisualFrame(
    rect: MorphRect,
    playbackScale: Float,
): MorphRect {
    val safeScale = playbackScale.coerceIn(0.5f, 1.25f)
    val newW = (rect.width * safeScale).coerceAtLeast(1f)
    val newH = (rect.height * safeScale).coerceAtLeast(1f)
    val cx = rect.left + rect.width * 0.5f
    val cy = rect.top + rect.height * 0.5f
    return MorphRect(
        left = cx - newW * 0.5f,
        top = cy - newH * 0.5f,
        width = newW,
        height = newH,
        cornerDp = rect.cornerDp * safeScale,
    )
}

/**
 * Dual-origin text handoff offset matching MeiloX `appleMusicInfoOffset`.
 */
fun meiloXSharedInfoOffset(
    albumOrigin: Offset,
    lyricsOrigin: Offset,
    morph: Float,
): Offset = Offset(
    x = albumOrigin.x + (lyricsOrigin.x - albumOrigin.x) * morph,
    y = albumOrigin.y + (lyricsOrigin.y - albumOrigin.y) * morph,
)

/**
 * Opacity ramp for the Lyrics list emerging during Album <-> Lyrics morph (`AppleMusicArtworkMotion.kt`).
 */
fun meiloXLyricsAlpha(morph: Float): Float =
    ((morph - 0.02f) / 0.70f).coerceIn(0f, 1f)

/**
 * Vertical glide offset for the Lyrics list emerging during Album <-> Lyrics morph.
 */
fun meiloXLyricsTranslationY(morph: Float, maxShiftPx: Float): Float =
    (1f - morph) * maxShiftPx

/**
 * Skip Previous / Next icon button with MeiloX directional `±5.dp` kick + spring rebound
 * and Android native ripple (`LocalIndication.current`).
 */
@Composable
fun MeiloXSkipIconButton(
    onClick: () -> Unit,
    imageVector: ImageVector,
    contentDescription: String?,
    direction: Int, // -1 = previous, +1 = next
    tint: Color,
    modifier: Modifier = Modifier,
    containerColor: Color = Color.Transparent,
    size: Dp = 44.dp,
    iconSize: Dp = 22.dp,
    shape: androidx.compose.ui.graphics.Shape = CircleShape,
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val kickPx = with(density) { (MeiloXMotionConstants.SkipKickDp * direction).dp.toPx() }
    val kickOffset = remember { Animatable(0f) }
    val interactionSource = remember { MutableInteractionSource() }
    val preset = LocalMotionCurvePreset.current

    Box(
        modifier = modifier
            .fluentPressSpringScale(interactionSource, pressedScale = 0.88f)
            .size(size)
            .clip(shape)
            .background(containerColor, shape)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = {
                    scope.launch {
                        kickOffset.snapTo(kickPx)
                        kickOffset.animateTo(
                            targetValue = 0f,
                            animationSpec = spring(
                                dampingRatio = if (preset == MotionCurvePreset.CURVE_DEMO_SPRING) 0.50f else 0.62f,
                                stiffness = 440f,
                                visibilityThreshold = 0.1f,
                            ),
                        )
                    }
                    onClick()
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        FluentIcon(
            imageVector = imageVector,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier
                .size(iconSize)
                .graphicsLayer { translationX = kickOffset.value },
        )
    }
}
