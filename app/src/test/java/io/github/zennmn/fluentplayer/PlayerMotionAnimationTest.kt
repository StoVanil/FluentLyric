package io.github.zennmn.fluentplayer

import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.ui.geometry.Offset
import io.github.zennmn.fluentplayer.ui.components.FLUENT_HERO_COLLAPSE_TRAVEL_DP
import io.github.zennmn.fluentplayer.ui.components.MeiloXMotionConstants
import io.github.zennmn.fluentplayer.ui.components.MorphRect
import io.github.zennmn.fluentplayer.ui.components.MotionCurvePreset
import io.github.zennmn.fluentplayer.ui.components.computeHeroCollapseDelta
import io.github.zennmn.fluentplayer.ui.components.computeHeroConveyorStaggerMs
import io.github.zennmn.fluentplayer.ui.components.computeHeroConveyorTargetXs
import io.github.zennmn.fluentplayer.ui.components.computeHeroHeaderCollapseMetrics
import io.github.zennmn.fluentplayer.ui.components.computeHeroTitleHandoff
import io.github.zennmn.fluentplayer.ui.components.computeHeroTokenMotion
import io.github.zennmn.fluentplayer.ui.components.computeTrackCardSwipeSpacingPx
import io.github.zennmn.fluentplayer.ui.components.computeXProfileHeaderMetrics
import io.github.zennmn.fluentplayer.ui.components.fluentDrillTransition
import io.github.zennmn.fluentplayer.ui.components.fluentTabSlideTransition
import io.github.zennmn.fluentplayer.ui.components.lerpMorphRect
import io.github.zennmn.fluentplayer.ui.components.meiloXArtworkVisualFrame
import io.github.zennmn.fluentplayer.ui.components.meiloXBackgroundAlpha
import io.github.zennmn.fluentplayer.ui.components.meiloXClosingDragFrame
import io.github.zennmn.fluentplayer.ui.components.meiloXContainerRect
import io.github.zennmn.fluentplayer.ui.components.meiloXContainerSyncedRect
import io.github.zennmn.fluentplayer.ui.components.meiloXCoverBloomAlpha
import io.github.zennmn.fluentplayer.ui.components.meiloXCoverPlaybackSpec
import io.github.zennmn.fluentplayer.ui.components.meiloXFlyingTitleArcRect
import io.github.zennmn.fluentplayer.ui.components.meiloXFullContentAlpha
import io.github.zennmn.fluentplayer.ui.components.meiloXLyricMorphSpring
import io.github.zennmn.fluentplayer.ui.components.meiloXLyricsAlpha
import io.github.zennmn.fluentplayer.ui.components.meiloXLyricsCardBackdropAlpha
import io.github.zennmn.fluentplayer.ui.components.meiloXLyricsTranslationY
import io.github.zennmn.fluentplayer.ui.components.meiloXMiniContentAlpha
import io.github.zennmn.fluentplayer.ui.components.meiloXMiniTextAlpha
import io.github.zennmn.fluentplayer.ui.components.meiloXReleaseFrame
import io.github.zennmn.fluentplayer.ui.components.meiloXSharedInfoOffset
import io.github.zennmn.fluentplayer.ui.components.meiloXSheetFrame
import io.github.zennmn.fluentplayer.ui.components.meiloXSheetSpring
import io.github.zennmn.fluentplayer.ui.components.meiloXShellElevationDp
import io.github.zennmn.fluentplayer.ui.components.normalizeRootRectToLocal
import io.github.zennmn.fluentplayer.ui.components.profile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerMotionAnimationTest {

    @Test
    fun lerpMorphRectInterpolatesEndpointsAndMidpoint() {
        val start = MorphRect(left = 20f, top = 800f, width = 42f, height = 42f, cornerDp = 6f)
        val end = MorphRect(left = 100f, top = 200f, width = 300f, height = 300f, cornerDp = 14f)

        val at0 = lerpMorphRect(start, end, 0f)
        assertEquals(20f, at0.left, 1e-4f)
        assertEquals(800f, at0.top, 1e-4f)
        assertEquals(42f, at0.width, 1e-4f)
        assertEquals(6f, at0.cornerDp, 1e-4f)

        val atMid = lerpMorphRect(start, end, 0.5f)
        assertEquals(60f, atMid.left, 1e-4f)
        assertEquals(500f, atMid.top, 1e-4f)
        assertEquals(171f, atMid.width, 1e-4f)
        assertEquals(10f, atMid.cornerDp, 1e-4f)

        val at1 = lerpMorphRect(start, end, 1f)
        assertEquals(100f, at1.left, 1e-4f)
        assertEquals(200f, at1.top, 1e-4f)
        assertEquals(300f, at1.width, 1e-4f)
        assertEquals(14f, at1.cornerDp, 1e-4f)
    }

    @Test
    fun lerpMorphRectAllowsSpringOvershootAndClampsDegenerateSizes() {
        val start = MorphRect(left = 0f, top = 0f, width = 100f, height = 100f, cornerDp = 12f)
        val end = MorphRect(left = 100f, top = 200f, width = 40f, height = 40f, cornerDp = 6f)

        val overshoot = lerpMorphRect(start, end, 1.06f)
        assertTrue(overshoot.left > 100f)
        assertTrue(overshoot.top > 200f)
        assertTrue(overshoot.width < 40f && overshoot.width >= 1f)
        assertTrue(overshoot.cornerDp < 6f && overshoot.cornerDp >= 0f)

        val extremeNeg = lerpMorphRect(end, start, -2.5f)
        assertEquals(1f, extremeNeg.width, 1e-4f)
        assertEquals(1f, extremeNeg.height, 1e-4f)
        assertEquals(0f, extremeNeg.cornerDp, 1e-4f)
    }

    @Test
    fun briskSpringPresetUsesUnderdampedPhysicsSpecsAndBuildsTransitions() {
        val brisk = MotionCurvePreset.CURVE_DEMO_SPRING.profile()
        val fluent = MotionCurvePreset.FLUENT_2.profile()

        val briskSpatial = brisk.spatialSpring<Float>()
        val briskBounce = brisk.bounceSpring<Float>()
        val briskDetent = brisk.detentSpring<Float>()
        assertTrue(briskSpatial is SpringSpec<Float>)
        assertTrue(briskBounce is SpringSpec<Float>)
        assertTrue(briskDetent is SpringSpec<Float>)
        assertTrue((briskSpatial as SpringSpec<Float>).dampingRatio < 0.7f)
        assertTrue((briskBounce as SpringSpec<Float>).dampingRatio < 0.65f)
        assertTrue((briskDetent as SpringSpec<Float>).dampingRatio < 0.75f)
        assertTrue(fluent.spatialSpring<Float>() is TweenSpec<Float>)

        assertNotNull(fluentTabSlideTransition(forward = true, preset = MotionCurvePreset.CURVE_DEMO_SPRING))
        assertNotNull(fluentTabSlideTransition(forward = false, preset = MotionCurvePreset.FLUENT_2))
        assertNotNull(fluentDrillTransition(drillingIn = true, preset = MotionCurvePreset.CURVE_DEMO_SPRING))
        assertNotNull(fluentDrillTransition(drillingIn = false, preset = MotionCurvePreset.CURVE_DEMO_POWER))
    }

    @Test
    fun xProfileHeaderMetricsHandlesPullScrollStickyAndReversibleHandoff() {
        val baseBanner = 200f
        val stickyBar = 80f // collapseRange = 120f

        // 1. Pull-down overscroll stretches banner, scales > 1, blurs linearly, triggers spinner past threshold
        val pulled = computeXProfileHeaderMetrics(
            scrollOffsetPx = 0f,
            pullOffsetPx = 80f,
            baseBannerHeightPx = baseBanner,
            stickyBarHeightPx = stickyBar,
            maxPullPx = 160f,
            refreshThresholdPx = 68f,
            postStickyBlurRangePx = 120f,
            titleHandoffStartPx = 160f,
            titleHandoffEndPx = 200f,
            stickyTitleSlidePx = 26f,
        )
        assertEquals(280f, pulled.bannerHeightPx, 1e-4f)
        assertEquals(0f, pulled.bannerOffsetYPx, 1e-4f)
        assertTrue(pulled.bannerScale > 1.15f)
        assertTrue(pulled.bannerBlurDp > 9f)
        assertEquals(false, pulled.isBannerOnTop)
        assertEquals(1f, pulled.pullIndicatorAlpha, 1e-4f)
        assertTrue(pulled.pullIndicatorSpinning)

        // 2. Scroll-up before sticky: avatar shrinks 1.0 -> 0.65, banner still below avatar
        val midScroll = computeXProfileHeaderMetrics(
            scrollOffsetPx = 60f,
            pullOffsetPx = 0f,
            baseBannerHeightPx = baseBanner,
            stickyBarHeightPx = stickyBar,
            maxPullPx = 160f,
            refreshThresholdPx = 68f,
            postStickyBlurRangePx = 120f,
            titleHandoffStartPx = 160f,
            titleHandoffEndPx = 200f,
            stickyTitleSlidePx = 26f,
        )
        assertEquals(-60f, midScroll.bannerOffsetYPx, 1e-4f)
        assertEquals(0.825f, midScroll.avatarScale, 1e-4f)
        assertEquals(false, midScroll.isBannerOnTop)
        assertEquals(0f, midScroll.titleHandoffProgress, 1e-4f)

        // 3. Exact sticky boundary: banner flips on top, avatar reaches 0.65
        val stickyEdge = computeXProfileHeaderMetrics(
            scrollOffsetPx = 120f,
            pullOffsetPx = 0f,
            baseBannerHeightPx = baseBanner,
            stickyBarHeightPx = stickyBar,
            maxPullPx = 160f,
            refreshThresholdPx = 68f,
            postStickyBlurRangePx = 120f,
            titleHandoffStartPx = 160f,
            titleHandoffEndPx = 200f,
            stickyTitleSlidePx = 26f,
        )
        assertEquals(-120f, stickyEdge.bannerOffsetYPx, 1e-4f)
        assertEquals(0.65f, stickyEdge.avatarScale, 1e-4f)
        assertTrue(stickyEdge.isBannerOnTop)

        // 4. Post-sticky blur/scrim & title handoff slide up and reverse cleanly
        val midHandoff = computeXProfileHeaderMetrics(
            scrollOffsetPx = 180f,
            pullOffsetPx = 0f,
            baseBannerHeightPx = baseBanner,
            stickyBarHeightPx = stickyBar,
            maxPullPx = 160f,
            refreshThresholdPx = 68f,
            postStickyBlurRangePx = 120f,
            titleHandoffStartPx = 160f,
            titleHandoffEndPx = 200f,
            stickyTitleSlidePx = 26f,
        )
        assertTrue(midHandoff.bannerBlurDp > 8f)
        assertTrue(midHandoff.bannerScrimAlpha > stickyEdge.bannerScrimAlpha)
        assertEquals(0.5f, midHandoff.titleHandoffProgress, 1e-4f)
        assertEquals(13f, midHandoff.stickyTitleTranslationYPx, 1e-4f)

        val fullHandoff = computeXProfileHeaderMetrics(
            scrollOffsetPx = 240f,
            pullOffsetPx = 0f,
            baseBannerHeightPx = baseBanner,
            stickyBarHeightPx = stickyBar,
            maxPullPx = 160f,
            refreshThresholdPx = 68f,
            postStickyBlurRangePx = 120f,
            titleHandoffStartPx = 160f,
            titleHandoffEndPx = 200f,
            stickyTitleSlidePx = 26f,
        )
        assertEquals(1f, fullHandoff.titleHandoffProgress, 1e-4f)
        assertEquals(0f, fullHandoff.stickyTitleTranslationYPx, 1e-4f)
    }

    @Test
    fun heroTitleHandoffAndRootNormalizationAreAccurate() {
        assertEquals(0f, computeHeroTitleHandoff(0f), 1e-4f)
        assertEquals(0f, computeHeroTitleHandoff(0.5f), 1e-4f)
        assertEquals(0.5f, computeHeroTitleHandoff(0.76f), 1e-4f)
        assertEquals(1f, computeHeroTitleHandoff(1f), 1e-4f)

        val local = normalizeRootRectToLocal(
            left = 40f,
            top = 900f,
            right = 124f,
            bottom = 984f,
            containerOriginX = 10f,
            containerOriginY = 100f,
            cornerDp = 6f,
        )
        assertEquals(30f, local.left, 1e-4f)
        assertEquals(800f, local.top, 1e-4f)
        assertEquals(84f, local.width, 1e-4f)
        assertEquals(84f, local.height, 1e-4f)
        assertEquals(6f, local.cornerDp, 1e-4f)
    }

    @Test
    fun meiloXApplePresetAndHybridSpringsMatchSpec() {
        val meiloX = MotionCurvePreset.MEILOX_APPLE.profile()
        assertEquals("meilox_apple", MotionCurvePreset.MEILOX_APPLE.id)
        assertTrue(meiloX.spatialSpring<Float>() is SpringSpec<Float>)
        assertTrue(meiloX.bounceSpring<Float>() is SpringSpec<Float>)
        assertTrue(meiloX.detentSpring<Float>() is SpringSpec<Float>)
        assertEquals(0.98f, (meiloX.spatialSpring<Float>() as SpringSpec<Float>).dampingRatio, 1e-4f)
        assertEquals(1.0f, (meiloX.detentSpring<Float>() as SpringSpec<Float>).dampingRatio, 1e-4f)

        // Hybrid container & lyric morph springs
        val fluentSheet = meiloXSheetSpring<Float>(MotionCurvePreset.FLUENT_2) as SpringSpec<Float>
        val meiloXSheet = meiloXSheetSpring<Float>(MotionCurvePreset.MEILOX_APPLE) as SpringSpec<Float>
        val briskSheet = meiloXSheetSpring<Float>(MotionCurvePreset.CURVE_DEMO_SPRING) as SpringSpec<Float>
        assertEquals(1.0f, fluentSheet.dampingRatio, 1e-4f)
        assertEquals(1.0f, meiloXSheet.dampingRatio, 1e-4f)
        assertEquals(0.78f, briskSheet.dampingRatio, 1e-4f)
        assertEquals(MeiloXMotionConstants.PlayerSheetStiffness, briskSheet.stiffness, 1e-4f)

        val fluentLyric = meiloXLyricMorphSpring<Float>(MotionCurvePreset.FLUENT_2) as SpringSpec<Float>
        val briskLyric = meiloXLyricMorphSpring<Float>(MotionCurvePreset.CURVE_DEMO_SPRING) as SpringSpec<Float>
        assertEquals(0.98f, fluentLyric.dampingRatio, 1e-4f)
        assertEquals(800f, fluentLyric.stiffness, 1e-4f)
        assertEquals(0.70f, briskLyric.dampingRatio, 1e-4f)
        assertEquals(420f, briskLyric.stiffness, 1e-4f)

        assertTrue(meiloXCoverPlaybackSpec(isPlaying = true, preset = MotionCurvePreset.MEILOX_APPLE) is SpringSpec<Float>)
        assertTrue(meiloXCoverPlaybackSpec(isPlaying = false, preset = MotionCurvePreset.MEILOX_APPLE) is TweenSpec<Float>)
        assertNotNull(fluentTabSlideTransition(forward = true, preset = MotionCurvePreset.MEILOX_APPLE))
        assertNotNull(fluentDrillTransition(drillingIn = true, preset = MotionCurvePreset.MEILOX_APPLE))
    }

    @Test
    fun meiloXContainerTransformAndAsymmetricAlphasAreAccurate() {
        val mini = MorphRect(left = 24f, top = 1800f, width = 952f, height = 128f, cornerDp = 8f)
        val host = MorphRect(left = 0f, top = 0f, width = 1000f, height = 2000f, cornerDp = 0f)

        val rectMid = meiloXContainerRect(mini, host, 0.5f)
        assertEquals(12f, rectMid.left, 1e-4f)
        assertEquals(900f, rectMid.top, 1e-4f)
        assertEquals(976f, rectMid.width, 1e-4f)
        assertEquals(1064f, rectMid.height, 1e-4f)
        assertEquals(4f, rectMid.cornerDp, 1e-4f)

        // Asymmetric fade curves match smooth zero-border handoff
        assertEquals(0f, meiloXBackgroundAlpha(0f), 1e-4f)
        assertEquals(1f, meiloXBackgroundAlpha(0.72f), 1e-4f)
        assertEquals(1f, meiloXBackgroundAlpha(0.99f), 1e-4f)
        assertEquals(1f, meiloXMiniContentAlpha(0f), 1e-4f)
        assertEquals(0f, meiloXMiniContentAlpha(0.80f), 1e-4f)
        assertEquals(0f, meiloXFullContentAlpha(0.30f), 1e-4f)
        assertTrue(meiloXFullContentAlpha(0.60f) in 0.05f..0.3f)
        assertEquals(1f, meiloXFullContentAlpha(0.90f), 1e-4f)

        val frameMid = meiloXSheetFrame(mini, host, 0.5f)
        assertEquals(0.976f, frameMid.fullContentScale, 1e-4f)

        // Rigid pull-down drag keeps full host size and rounds top corners 0..24.dp
        val drag = meiloXClosingDragFrame(host, dragOffsetY = 280f)
        assertEquals(1000f, drag.container.width, 1e-4f)
        assertEquals(2000f, drag.container.height, 1e-4f)
        assertEquals(280f, drag.container.top, 1e-4f)
        assertEquals(24f, drag.container.cornerDp, 1e-4f)
        assertEquals(1f, drag.fullContentScale, 1e-4f)
        assertEquals(1f, drag.backgroundAlpha, 1e-4f)

        // Dual-channel release preserves independent topY while morph shrinks container
        // Corner uses quadratic convergence (clamped * clamped) to settle cleanly onto MiniPlayer corner.
        val release = meiloXReleaseFrame(mini, host, morph = 0.5f, topY = 420f, startCornerDp = 24f)
        assertEquals(420f, release.container.top, 1e-4f)
        assertEquals(976f, release.container.width, 1e-4f)
        assertEquals(12f, release.container.cornerDp, 1e-4f)
        val settled = meiloXReleaseFrame(mini, host, morph = 0f, topY = mini.top, startCornerDp = 24f)
        assertEquals(8f, settled.container.cornerDp, 1e-4f)
    }

    @Test
    fun meiloXArtworkVisualFrameAndSharedInfoOffsetFoldPausedScale() {
        val rawAlbum = MorphRect(left = 100f, top = 200f, width = 400f, height = 400f, cornerDp = 12f)
        val paused = meiloXArtworkVisualFrame(rawAlbum, playbackScale = 0.88f)
        // Center stays pinned at (300, 400) while width/height shrink 12%
        assertEquals(300f, paused.left + paused.width * 0.5f, 1e-3f)
        assertEquals(400f, paused.top + paused.height * 0.5f, 1e-3f)
        assertEquals(352f, paused.width, 1e-3f)
        assertEquals(352f, paused.height, 1e-3f)
        assertEquals(10.56f, paused.cornerDp, 1e-3f)

        val infoMid = meiloXSharedInfoOffset(Offset(24f, 620f), Offset(78f, 110f), 0.5f)
        assertEquals(51f, infoMid.x, 1e-4f)
        assertEquals(365f, infoMid.y, 1e-4f)

        assertEquals(0f, meiloXLyricsAlpha(0.02f), 1e-4f)
        assertEquals(1f, meiloXLyricsAlpha(0.72f), 1e-4f)
        assertEquals(14f, meiloXLyricsTranslationY(0.5f, 28f), 1e-4f)
        assertEquals(0f, meiloXLyricsTranslationY(1f, 28f), 1e-4f)
    }

    @Test
    fun meiloXCoverBloomAlphaRampsSmoothly() {
        assertEquals(0f, meiloXCoverBloomAlpha(0f), 1e-4f)
        assertEquals(0f, meiloXCoverBloomAlpha(0.05f), 1e-4f)
        val p50 = meiloXCoverBloomAlpha(0.50f)
        val p75 = meiloXCoverBloomAlpha(0.75f)
        assertTrue(p50 in 0.45f..0.60f)
        assertTrue(p75 > p50 && p75 < 1f)
        assertEquals(1f, meiloXCoverBloomAlpha(0.92f), 1e-4f)
        assertEquals(1f, meiloXCoverBloomAlpha(1f), 1e-4f)
    }

    @Test
    fun meiloXShellElevationAndContainerSyncedRectPreventPopsAndTeleports() {
        assertEquals(0f, meiloXShellElevationDp(0f, isClosingDrag = false, closingCornerDp = 8f), 1e-4f)
        assertEquals(0f, meiloXShellElevationDp(0.5f, isClosingDrag = false, closingCornerDp = 4f), 1e-4f)
        assertEquals(0f, meiloXShellElevationDp(1f, isClosingDrag = false, closingCornerDp = 0f), 1e-4f)
        assertEquals(7f, meiloXShellElevationDp(0.9f, isClosingDrag = true, closingCornerDp = 12f), 1e-4f)

        val startCover = MorphRect(left = 30f, top = 1820f, width = 84f, height = 84f, cornerDp = 4f)
        val endCover = MorphRect(left = 100f, top = 300f, width = 600f, height = 600f, cornerDp = 12f)
        val atIdle = meiloXContainerSyncedRect(startCover, endCover, startContainerTop = 1800f, endContainerTop = 0f, currentContainerTop = 1800f, progress = 0f)
        assertEquals(1820f, atIdle.top, 1e-4f)

        // During pull-down release (`morph = 1f`, shell top shifted down to 320px), cover stays glued to shell
        val atRelease = meiloXContainerSyncedRect(startCover, endCover, startContainerTop = 1800f, endContainerTop = 0f, currentContainerTop = 320f, progress = 1f)
        assertEquals(620f, atRelease.top, 1e-4f)
        assertEquals(600f, atRelease.width, 1e-4f)
    }

    @Test
    fun heroCollapseDeltaConsumesStrictlyOneToOne() {
        val (up1, consumedUp1) = computeHeroCollapseDelta(currentOffsetPx = 0f, maxCollapsePx = 300f, deltaY = -120f)
        assertEquals(120f, up1, 1e-4f)
        assertEquals(-120f, consumedUp1, 1e-4f)

        val (up2, consumedUp2) = computeHeroCollapseDelta(currentOffsetPx = 250f, maxCollapsePx = 300f, deltaY = -120f)
        assertEquals(300f, up2, 1e-4f)
        assertEquals(-50f, consumedUp2, 1e-4f)

        val (down1, consumedDown1) = computeHeroCollapseDelta(currentOffsetPx = 80f, maxCollapsePx = 300f, deltaY = 120f)
        assertEquals(0f, down1, 1e-4f)
        assertEquals(80f, consumedDown1, 1e-4f)
    }

    @Test
    fun heroHeaderCollapseMetricsAreStrictlyLinearWithNoFinalDiscontinuity() {
        val m0 = computeHeroHeaderCollapseMetrics(0f, heroEnabled = true)
        val m50 = computeHeroHeaderCollapseMetrics(0.5f, heroEnabled = true)
        val m85 = computeHeroHeaderCollapseMetrics(0.85f, heroEnabled = true)
        val m95 = computeHeroHeaderCollapseMetrics(0.95f, heroEnabled = true)
        val m100 = computeHeroHeaderCollapseMetrics(1f, heroEnabled = true)

        assertEquals(FLUENT_HERO_COLLAPSE_TRAVEL_DP, m0.extraHeightDp, 1e-4f)
        assertEquals(FLUENT_HERO_COLLAPSE_TRAVEL_DP * 0.5f, m50.extraHeightDp, 1e-4f)
        assertEquals(FLUENT_HERO_COLLAPSE_TRAVEL_DP * 0.15f, m85.extraHeightDp, 1e-4f)
        assertEquals(FLUENT_HERO_COLLAPSE_TRAVEL_DP * 0.05f, m95.extraHeightDp, 1e-4f)
        assertEquals(0f, m100.extraHeightDp, 1e-4f)

        // Smooth fade/blend progression with zero sudden jump
        assertEquals(1f, m0.overlayAlpha, 1e-4f)
        assertTrue(m50.overlayAlpha in 0.01f..0.15f)
        assertEquals(0f, m100.overlayAlpha, 1e-4f)
        assertEquals(0f, m0.chromeDarkBlend, 1e-4f)
        assertTrue(m50.chromeDarkBlend in 0.3f..0.6f)
        assertEquals(1f, m100.chromeDarkBlend, 1e-4f)
        assertEquals(0f, m0.topBarBgAlpha, 1e-4f)
        assertTrue(m50.topBarBgAlpha in 0.1f..0.4f)
        assertEquals(1f, m100.topBarBgAlpha, 1e-4f)

        val disabled = computeHeroHeaderCollapseMetrics(0f, heroEnabled = false)
        assertEquals(0f, disabled.extraHeightDp, 1e-4f)
        assertEquals(1f, disabled.bodyTitleAlpha, 1e-4f)
    }

    @Test
    fun meiloXMiniTextAlphaAndLyricsCardBackdropAlphaAreAccurate() {
        assertEquals(1f, meiloXMiniTextAlpha(0f), 1e-4f)
        val t05 = meiloXMiniTextAlpha(0.05f)
        val t12 = meiloXMiniTextAlpha(0.12f)
        val t20 = meiloXMiniTextAlpha(0.20f)
        assertTrue(t05 < 1f && t05 > t12 && t12 > t20 && t20 > 0f)
        assertEquals(0f, meiloXMiniTextAlpha(0.25f), 1e-4f)
        assertEquals(0f, meiloXMiniTextAlpha(0.50f), 1e-4f)
        // Strictly disjoint from full-screen content fade-in (starts at 0.30f)
        assertEquals(0f, meiloXFullContentAlpha(0.25f), 1e-4f)
        assertEquals(0f, meiloXFullContentAlpha(0.30f), 1e-4f)
        assertEquals(1f, meiloXFullContentAlpha(0.90f), 1e-4f)

        assertEquals(0f, meiloXLyricsCardBackdropAlpha(0f), 1e-4f)
        assertEquals(0f, meiloXLyricsCardBackdropAlpha(0.06f), 1e-4f)
        val b30 = meiloXLyricsCardBackdropAlpha(0.30f)
        val b60 = meiloXLyricsCardBackdropAlpha(0.60f)
        assertTrue(b30 > 0f && b60 > b30 && b60 < 1f)
        assertEquals(1f, meiloXLyricsCardBackdropAlpha(0.92f), 1e-4f)
        assertEquals(1f, meiloXLyricsCardBackdropAlpha(1f), 1e-4f)
    }

    @Test
    fun meiloXFlyingTitleArcNeverCollidesWithCoverOrOverflowsShell() {
        val miniContainer = MorphRect(left = 24f, top = 1800f, width = 952f, height = 136f, cornerDp = 8f)
        val host = MorphRect(left = 0f, top = 0f, width = 1000f, height = 2000f, cornerDp = 0f)
        val startCover = MorphRect(left = 44f, top = 1826f, width = 84f, height = 84f, cornerDp = 4f)
        val endCover = MorphRect(left = 100f, top = 320f, width = 800f, height = 800f, cornerDp = 12f)
        val startTitle = MorphRect(left = 148f, top = 1832f, width = 620f, height = 74f, cornerDp = 0f)
        val endTitle = MorphRect(left = 48f, top = 1164f, width = 760f, height = 102f, cornerDp = 0f)
        val hGap = 20f
        val vGap = 28f
        val bottomPad = 16f

        val samples = listOf(0f, 0.02f, 0.05f, 0.10f, 0.15f, 0.20f, 0.30f, 0.45f, 0.60f, 0.80f, 1f)
        for (p in samples) {
            val container = meiloXContainerRect(miniContainer, host, p)
            val cover = meiloXContainerSyncedRect(startCover, endCover, miniContainer.top, host.top, container.top, p)
            val title = meiloXFlyingTitleArcRect(
                startTitle = startTitle,
                endTitle = endTitle,
                flyingCover = cover,
                startContainerTop = miniContainer.top,
                endContainerTop = host.top,
                container = container,
                horizontalGapPx = hGap,
                verticalGapPx = vGap,
                bottomPadPx = bottomPad,
                progress = p,
            )
            if (p == 0f) {
                assertEquals(startTitle.left, title.left, 1e-3f)
                assertEquals(startTitle.top, title.top, 1e-3f)
                assertEquals(startTitle.width, title.width, 1e-3f)
            }
            if (p == 1f) {
                assertEquals(endTitle.left, title.left, 1e-3f)
                assertEquals(endTitle.top, title.top, 1e-3f)
                assertEquals(endTitle.width, title.width, 1e-3f)
            }
            val clearedHorizontally = title.left >= cover.left + cover.width - 0.5f
            val clearedVertically = title.top >= cover.top + cover.height - 0.5f
            assertTrue(
                "Title collided with cover at p=$p: title=$title cover=$cover",
                clearedHorizontally || clearedVertically,
            )
            assertTrue(
                "Title overflowed shell bottom at p=$p: titleBottom=${title.top + title.height} shellBottom=${container.top + container.height}",
                title.top + title.height <= container.top + container.height + 0.5f,
            )
        }
    }

    @Test
    fun heroConveyorStaggerAndTokenMotionFollowSpec() {
        // 5-slot forward stagger: -2->-3 (0ms) .. 3->2 (140ms)
        assertEquals(0L, computeHeroConveyorStaggerMs(fromSlot = -2, toSlot = -3, forward = true))
        assertEquals(28L, computeHeroConveyorStaggerMs(fromSlot = -1, toSlot = -2, forward = true))
        assertEquals(56L, computeHeroConveyorStaggerMs(fromSlot = 0, toSlot = -1, forward = true))
        assertEquals(84L, computeHeroConveyorStaggerMs(fromSlot = 1, toSlot = 0, forward = true))
        assertEquals(112L, computeHeroConveyorStaggerMs(fromSlot = 2, toSlot = 1, forward = true))
        assertEquals(140L, computeHeroConveyorStaggerMs(fromSlot = 3, toSlot = 2, forward = true))

        // Backward stagger mirrors forward sequence
        assertEquals(0L, computeHeroConveyorStaggerMs(fromSlot = 2, toSlot = 3, forward = false))
        assertEquals(28L, computeHeroConveyorStaggerMs(fromSlot = 1, toSlot = 2, forward = false))
        assertEquals(56L, computeHeroConveyorStaggerMs(fromSlot = 0, toSlot = 1, forward = false))
        assertEquals(84L, computeHeroConveyorStaggerMs(fromSlot = -1, toSlot = 0, forward = false))
        assertEquals(112L, computeHeroConveyorStaggerMs(fromSlot = -2, toSlot = -1, forward = false))
        assertEquals(140L, computeHeroConveyorStaggerMs(fromSlot = -3, toSlot = -2, forward = false))

        // Per-token discrete float (lowered to -1.6.dp) with full smoothstep curve + 75ms lead compensation
        val (lift0, alpha0) = computeHeroTokenMotion(mediaMs = 900.0, tokenBeginMs = 1000L, tokenEndMs = 1200L)
        assertEquals(0f, lift0, 1e-4f)
        assertEquals(0.54f, alpha0, 1e-4f)

        val (liftOnBeat, alphaOnBeat) = computeHeroTokenMotion(mediaMs = 1000.0, tokenBeginMs = 1000L, tokenEndMs = 1200L)
        assertTrue("Expected smooth lead-in motion right on beat (1000ms), got $liftOnBeat", liftOnBeat < -0.25f && liftOnBeat > -1.1f)
        assertTrue("Expected smooth lead-in alpha right on beat (1000ms), got $alphaOnBeat", alphaOnBeat > 0.65f && alphaOnBeat < 0.88f)

        val (liftEnd, alphaEnd) = computeHeroTokenMotion(mediaMs = 1200.0, tokenBeginMs = 1000L, tokenEndMs = 1200L)
        assertEquals(-1.6f, liftEnd, 1e-4f)
        assertEquals(1f, alphaEnd, 1e-4f)
    }

    @Test
    fun heroConveyorPixelLayoutPreventsOverlapAcrossWidthChanges() {
        val viewportW = 390f
        val gapPx = 12f
        val offscreenPad = 64f

        // 1. Short 5-slot lyrics fit completely inside viewport (both prev2 & next2 visible)
        val shortWidths = mapOf(-2 to 56f, -1 to 56f, 0 to 56f, 1 to 56f, 2 to 56f)
        val shortXs = computeHeroConveyorTargetXs(viewportW, gapPx, offscreenPad, shortWidths)
        assertEquals((viewportW - 56f) * 0.5f, shortXs.getValue(0), 1e-3f)
        assertTrue("prev2 must be visible on screen", shortXs.getValue(-2) >= 0f)
        assertTrue("next2 must be visible on screen", shortXs.getValue(2) + 56f <= viewportW)

        // 2. Mixed long/short transition (220px center -> 56px center) stays strictly non-overlapping
        val beforeWidths = mapOf(-2 to 72f, -1 to 96f, 0 to 220f, 1 to 56f, 2 to 180f)
        val afterWidths = mapOf(-3 to 72f, -2 to 96f, -1 to 220f, 0 to 56f, 1 to 180f, 2 to 88f, 3 to 88f)
        val beforeXs = computeHeroConveyorTargetXs(viewportW, gapPx, offscreenPad, beforeWidths)
        val afterXs = computeHeroConveyorTargetXs(viewportW, gapPx, offscreenPad, afterWidths)

        fun easeFastOutSlowIn(t: Float): Float {
            val u = t.coerceIn(0f, 1f)
            return u * u * (3f - 2f * u)
        }
        val durationMs = 340f
        // Ordered pills from left to right: id = -2, -1, 0, 1, 2
        val pills = listOf(
            Triple(-2, beforeWidths.getValue(-2), computeHeroConveyorStaggerMs(-2, -3, true)),
            Triple(-1, beforeWidths.getValue(-1), computeHeroConveyorStaggerMs(-1, -2, true)),
            Triple(0, beforeWidths.getValue(0), computeHeroConveyorStaggerMs(0, -1, true)),
            Triple(1, beforeWidths.getValue(1), computeHeroConveyorStaggerMs(1, 0, true)),
            Triple(2, beforeWidths.getValue(2), computeHeroConveyorStaggerMs(2, 1, true)),
        )
        for (tMs in 0..515 step 10) {
            val positions = pills.map { (origSlot, w, stagger) ->
                val startX = beforeXs.getValue(origSlot)
                val endX = afterXs.getValue(origSlot - 1)
                val prog = easeFastOutSlowIn((tMs - stagger) / durationMs)
                val x = startX + (endX - startX) * prog
                x to (x + w)
            }
            for (i in 0 until positions.lastIndex) {
                val gap = positions[i + 1].first - positions[i].second
                assertTrue(
                    "Overlap detected at t=${tMs}ms between pill $i and ${i + 1}: gap=$gap",
                    gap >= gapPx - 0.5f,
                )
            }
        }
    }

    @Test
    fun trackCardSwipeSpacingKeepsNeighborsOffScreenAtRest() {
        val viewportW = 390f
        val cardGap = 14f
        val clearance = 4f
        for (pad in listOf(12f, 16f)) {
            val spacing = computeTrackCardSwipeSpacingPx(viewportW, pad, cardGap, clearance)
            val cardW = viewportW - pad * 2f
            val prevRight = -spacing + pad + cardW
            val nextLeft = spacing + pad
            val curLeft = pad
            val curRight = pad + cardW
            assertTrue("Prev card must be strictly off-screen left for pad=$pad (prevRight=$prevRight)", prevRight <= -clearance + 1e-3f)
            assertTrue("Next card must be strictly off-screen right for pad=$pad (nextLeft=$nextLeft)", nextLeft >= viewportW + clearance - 1e-3f)
            assertTrue("Visual gap between prev and current must be >= cardGap (gap=${curLeft - prevRight})", curLeft - prevRight >= cardGap - 1e-3f)
            assertTrue("Visual gap between current and next must be >= cardGap (gap=${nextLeft - curRight})", nextLeft - curRight >= cardGap - 1e-3f)
        }
    }
}
