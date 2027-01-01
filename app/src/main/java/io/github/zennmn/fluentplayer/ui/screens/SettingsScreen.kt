package io.github.zennmn.fluentplayer.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.text.selection.SelectionContainer
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.ui.text.font.FontFamily
import io.github.zennmn.fluentplayer.CrashSafeModeActivity
import io.github.zennmn.fluentplayer.core.CrashLogStore
import io.github.zennmn.fluentplayer.ui.components.FluentBottomSheet
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import dev.chrisbanes.haze.rememberHazeState
import io.github.zennmn.fluentplayer.core.OnlineLyricSource
import io.github.zennmn.fluentplayer.core.PreloadMode
import io.github.zennmn.fluentplayer.service.StatusBarLyricConfig
import io.github.zennmn.fluentplayer.core.dsp.ViperDspConfig
import io.github.zennmn.fluentplayer.core.dsp.ViperDspPreset
import io.github.zennmn.fluentplayer.core.source.ScriptSourceRecord
import io.github.zennmn.fluentplayer.ui.components.FluentPluginSettingsSheet
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.zennmn.fluentplayer.BuildConfig
import io.github.zennmn.fluentplayer.PlayerUiState
import io.github.zennmn.fluentplayer.PlayerViewModel
import io.github.zennmn.fluentplayer.formatFileSize
import io.github.zennmn.fluentplayer.formatTime
import io.github.zennmn.fluentplayer.core.AppStartDestination
import io.github.zennmn.fluentplayer.core.PseudoWordGranularity
import io.github.zennmn.fluentplayer.core.ncm.NcmAudioQuality
import io.github.zennmn.fluentplayer.core.update.ApkUpdateInstaller
import io.github.zennmn.fluentplayer.core.update.GitHubMirrorPreset
import io.github.zennmn.fluentplayer.core.update.UpdateChannel
import io.github.zennmn.fluentplayer.core.update.UpdateStatus
import io.github.zennmn.fluentplayer.service.AudioOutputPipeline
import io.github.zennmn.fluentplayer.ui.components.BlurPipeline
import io.github.zennmn.fluentplayer.ui.components.CardRevealOrigin
import io.github.zennmn.fluentplayer.ui.components.FLUENT_HERO_COLLAPSE_TRAVEL_DP
import io.github.zennmn.fluentplayer.ui.components.FluentAboutPageContent
import io.github.zennmn.fluentplayer.ui.components.conditionalHazeSource
import io.github.zennmn.fluentplayer.ui.components.FluentAccentButton
import io.github.zennmn.fluentplayer.ui.components.FluentBadge
import io.github.zennmn.fluentplayer.ui.components.FluentCard
import io.github.zennmn.fluentplayer.ui.components.FluentCollapsingHeroHeader
import io.github.zennmn.fluentplayer.ui.components.FluentComboBox
import io.github.zennmn.fluentplayer.ui.components.FluentComboOption
import io.github.zennmn.fluentplayer.ui.components.FluentDivider
import io.github.zennmn.fluentplayer.ui.components.FluentExpanderRow
import io.github.zennmn.fluentplayer.ui.components.FluentIcon
import io.github.zennmn.fluentplayer.ui.components.FluentInfoBar
import io.github.zennmn.fluentplayer.ui.components.FluentPivotTabs
import io.github.zennmn.fluentplayer.ui.components.FluentSectionHeader
import io.github.zennmn.fluentplayer.ui.components.FluentSettingsExpander
import io.github.zennmn.fluentplayer.ui.components.FluentSlider
import io.github.zennmn.fluentplayer.ui.components.FluentStandardButton
import io.github.zennmn.fluentplayer.ui.components.FluentSubtleIconButton
import io.github.zennmn.fluentplayer.ui.components.FluentText
import io.github.zennmn.fluentplayer.ui.components.FluentTextField
import io.github.zennmn.fluentplayer.ui.components.FluentToggleSwitch
import io.github.zennmn.fluentplayer.ui.components.FluentWinUiToggleSwitch
import io.github.zennmn.fluentplayer.ui.components.HeroBannerMode
import io.github.zennmn.fluentplayer.ui.components.LiveHeroLyric
import io.github.zennmn.fluentplayer.ui.components.rememberLiveHeroLyric
import io.github.zennmn.fluentplayer.ui.components.LocalMotionCurvePreset
import io.github.zennmn.fluentplayer.ui.components.rememberPlaybackProgress
import io.github.zennmn.fluentplayer.ui.components.MotionCurvePreset
import io.github.zennmn.fluentplayer.ui.components.PlayerBackgroundConfig
import io.github.zennmn.fluentplayer.ui.components.PlayerBackgroundMode
import io.github.zennmn.fluentplayer.ui.components.PlayerControlsStyle
import io.github.zennmn.fluentplayer.ui.components.PlayerLayoutStyle
import io.github.zennmn.fluentplayer.ui.components.androidNativeDetailTransition
import io.github.zennmn.fluentplayer.ui.components.androidNativeTabTransition
import io.github.zennmn.fluentplayer.ui.components.fluentDrillTransition
import io.github.zennmn.fluentplayer.ui.components.profile
import io.github.zennmn.fluentplayer.ui.components.rememberFluentHeroCollapseState
import io.github.zennmn.fluentplayer.ui.theme.FluentAccentPresets
import io.github.zennmn.fluentplayer.ui.theme.FluentIcons
import io.github.zennmn.fluentplayer.ui.theme.FluentTheme
import io.github.zennmn.fluentplayer.ui.theme.LocalFluentWindowInfo
import io.github.zennmn.lyrickt.LyricBlendMode
import java.util.Locale

enum class SettingsCategory(
    val id: String,
    val title: String,
    val subtitle: String,
) {
    APPEARANCE("appearance", "外观与主题", "深浅色、强调色、Mica/模糊、标题栏头图、列表排版与动效"),
    PLAYER_AND_LYRICS("player_and_lyrics", "播放页与歌词", "歌词实时预览、排版控件、背景引擎、自定义按钮与动效"),
    AUDIO_DSP("audio_dsp", "音频与调音", "音频输出管线、AAudio 独占、预加载策略与 ViPER4Android"),
    VIPER_DSP("viper_dsp", "ViPER4Android 调音", "ViPERDSP v2 · 10/15/25/31 段 EQ、VSE、三段成像与压缩器"),
    ACCOUNTS("accounts", "账户管理", "管理自带网易云账号、VIP 分流与已安装插件账户"),
    PLUGINS("plugins", "插件管理", "安装、测试与管理 MyGo Music、LX 与 MusicFree 音源插件"),
    STORAGE("storage", "存储与备份", "听歌统计、下载管理、音/图/歌词缓存清理与数据迁移备份"),
    ABOUT("about", "关于与更新", "v${BuildConfig.VERSION_NAME} · GitHub 更新与安全模式");

    companion object {
        val homeCategories: List<SettingsCategory> = entries.filter { it != VIPER_DSP }
    }
}

/**
 * Pure state-action bag decoupling Settings UI from [PlayerViewModel] so both
 * real-device rendering and Android Compose Preview render the exact same composables 1:1.
 */
data class SettingsActions(
    // Navigation & external sheets
    val onOpenCustomizeButtons: () -> Unit = {},
    val onOpenNcmLogin: () -> Unit = {},
    val onOpenVipLogin: () -> Unit = {},
    val onOpenAbout: () -> Unit = {},
    val onOpenDownloads: () -> Unit = {},
    val onOpenSleepTimer: () -> Unit = {},
    val onOpenListeningStats: () -> Unit = {},
    val onExportBackup: () -> Unit = {},
    val onImportBackup: () -> Unit = {},
    val onImportScriptSource: () -> Unit = {},
    val onPickHeroImage: () -> Unit = {},
    val onOpenErrorLogSheet: () -> Unit = {},
    // Appearance
    val onSetHeroTitleBarEnabled: (Boolean) -> Unit = {},
    val onSetHeroDefaultCollapsed: (Boolean) -> Unit = {},
    val onSetHeroBannerMode: (HeroBannerMode) -> Unit = {},
    val onClearHeroBannerCustomImage: () -> Unit = {},
    val onSetColorSchemeMode: (Int) -> Unit = {},
    val onSetMicaTintEnabled: (Boolean) -> Unit = {},
    val onSetCoverSwipeBlurEnabled: (Boolean) -> Unit = {},
    val onSetUseArtworkColor: (Boolean) -> Unit = {},
    val onSetAccentPreset: (Int) -> Unit = {},
    val onSetBlurPipeline: (BlurPipeline) -> Unit = {},
    val onSetMotionCurvePreset: (MotionCurvePreset) -> Unit = {},
    val onSetCardRevealOrigin: (CardRevealOrigin) -> Unit = {},
    val onSetSongListDoubleColumn: (Boolean) -> Unit = {},
    val onSetPlaylistDoubleColumn: (Boolean) -> Unit = {},
    val onSetAppStartDestination: (AppStartDestination) -> Unit = {},
    // Player UI & background
    val onSetPlayerLayoutStyle: (PlayerLayoutStyle) -> Unit = {},
    val onSetPlayerControlsStyle: (PlayerControlsStyle) -> Unit = {},
    val onSetAlbumDetailStyleId: (String) -> Unit = {},
    val onSetHidePlayerTabBar: (Boolean) -> Unit = {},
    val onSetRememberPlaybackProgress: (Boolean) -> Unit = {},
    val onUpdatePlayerBackgroundConfig: (PlayerBackgroundConfig) -> Unit = {},
    val onResetPlayerBackgroundConfig: (PlayerBackgroundMode) -> Unit = {},
    // Audio & preload
    val onSetAudioOutputPipeline: (AudioOutputPipeline) -> Unit = {},
    val onSetAaudioExclusiveMode: (Boolean) -> Unit = {},
    val onSetUsbAudioExclusiveMode: (Boolean) -> Unit = {},
    val onSetGaplessEnabled: (Boolean) -> Unit = {},
    val onSetCrossfadeDurationMs: (Int) -> Unit = {},
    val onSetPreloadMode: (PreloadMode) -> Unit = {},
    val onSetPreloadOnCellular: (Boolean) -> Unit = {},
    val onSetCacheLyricsOnPlay: (Boolean) -> Unit = {},
    val onSetAudioCacheLimitMb: (Int) -> Unit = {},
    // ViPER4Android DSP
    val onUpdateViperConfig: ((ViperDspConfig) -> ViperDspConfig) -> Unit = {},
    val onApplyViperPreset: (ViperDspPreset) -> Unit = {},
    val onResetViperConfig: () -> Unit = {},
    // Lyrics
    val onResetLyricAppearance: () -> Unit = {},
    val onSetLyricFontSizeOffsetSp: (Float) -> Unit = {},
    val onSetLyricLineSpacingOffsetDp: (Float) -> Unit = {},
    val onSetLyricFocusCenterRatio: (Float) -> Unit = {},
    val onSetLyricBlurOffsetPx: (Int) -> Unit = {},
    val onSetLyricOffsetMs: (Long) -> Unit = {},
    val onSetLyricFontWeight: (Int) -> Unit = {},
    val onSetLyricBlendMode: (LyricBlendMode) -> Unit = {},
    val onToggleLyricWordSweep: () -> Unit = {},
    val onToggleLyricWordFloat: () -> Unit = {},
    val onDisableLyricWordAnimation: () -> Unit = {},
    val onSetCoverDoubleTapFavorite: (Boolean) -> Unit = {},
    val onSetShowTranslation: (Boolean) -> Unit = {},
    val onSetShowPronunciation: (Boolean) -> Unit = {},
    val onSetLyricPronunciationAsPrimary: (Boolean) -> Unit = {},
    val onSetDistanceBlur: (Boolean) -> Unit = {},
    val onSetLightweightMode: (Boolean) -> Unit = {},
    val onUpdateStatusBarLyricConfig: ((StatusBarLyricConfig) -> StatusBarLyricConfig) -> Unit = {},
    val onSetAutoFetchOnlineLyrics: (Boolean) -> Unit = {},
    val onResetLyricSourcePriority: () -> Unit = {},
    val onMoveLyricSourcePriority: (OnlineLyricSource, Int) -> Unit = { _, _ -> },
    val onSetEnablePseudoWord: (Boolean) -> Unit = {},
    val onSetPseudoWordGranularity: (PseudoWordGranularity) -> Unit = {},
    val onSetEnableCjkSemanticLayout: (Boolean) -> Unit = {},
    // Storage
    val onClearAudioCache: () -> Unit = {},
    val onClearImageCache: () -> Unit = {},
    val onClearOnlineLyricCache: () -> Unit = {},
    val onClearLocalHistory: () -> Unit = {},
    val onClearLocalListeningStats: () -> Unit = {},
    // Plugins
    val onInstallMyGoPluginFromRepo: (String) -> Unit = {},
    val onTestScriptSource: (String) -> Unit = {},
    val onMoveScriptSourceUp: (String) -> Unit = {},
    val onToggleScriptSource: (String, Boolean) -> Unit = { _, _ -> },
    val onRemoveScriptSource: (String) -> Unit = {},
    val onUpdateScriptSourceSettings: (String, Map<String, String>) -> Unit = { _, _ -> },
    // Accounts
    val onLogoutNcm: () -> Unit = {},
    val onSetIncognitoMode: (Boolean) -> Unit = {},
    val onSetReplacePinnedFavoritesWithAccount: (Boolean) -> Unit = {},
    val onSetSharedVipMode: (Boolean) -> Unit = {},
    val onLogoutVipAccount: () -> Unit = {},
    val onSetNcmAudioQuality: (NcmAudioQuality) -> Unit = {},
    val onSetNcmServerConfig: (Boolean, String, Boolean) -> Unit = { _, _, _ -> },
    val onSetNcmTrustLanServer: (Boolean) -> Unit = {},
    // Updates
    val onOpenUpdateDialog: () -> Unit = {},
    val onInstallDownloadedUpdate: (Context) -> Unit = {},
    val onCheckForAppUpdate: (Boolean) -> Unit = {},
    val onSetUpdateAutoCheck: (Boolean) -> Unit = {},
    val onSetUpdateChannel: (UpdateChannel) -> Unit = {},
    val onSetUpdateMirrorPreset: (GitHubMirrorPreset) -> Unit = {},
    val onSetUpdateCustomMirror: (String) -> Unit = {},
    val onSetUpdateGitHubRepo: (String) -> Unit = {},
    val onResetUpdateGitHubRepo: () -> Unit = {},
)

private fun PlayerViewModel.toSettingsActions(
    onOpenCustomizeButtons: () -> Unit,
    onOpenNcmLogin: () -> Unit,
    onOpenVipLogin: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onOpenListeningStats: () -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onImportScriptSource: () -> Unit,
    onPickHeroImage: () -> Unit,
    onOpenErrorLogSheet: () -> Unit,
): SettingsActions = SettingsActions(
    onOpenCustomizeButtons = onOpenCustomizeButtons,
    onOpenNcmLogin = onOpenNcmLogin,
    onOpenVipLogin = onOpenVipLogin,
    onOpenAbout = onOpenAbout,
    onOpenDownloads = onOpenDownloads,
    onOpenSleepTimer = onOpenSleepTimer,
    onOpenListeningStats = onOpenListeningStats,
    onExportBackup = onExportBackup,
    onImportBackup = onImportBackup,
    onImportScriptSource = onImportScriptSource,
    onPickHeroImage = onPickHeroImage,
    onOpenErrorLogSheet = onOpenErrorLogSheet,
    onSetHeroTitleBarEnabled = { setHeroTitleBarEnabled(it) },
    onSetHeroDefaultCollapsed = { setHeroDefaultCollapsed(it) },
    onSetHeroBannerMode = { setHeroBannerMode(it) },
    onClearHeroBannerCustomImage = { clearHeroBannerCustomImage() },
    onSetColorSchemeMode = { setColorSchemeMode(it) },
    onSetMicaTintEnabled = { setMicaTintEnabled(it) },
    onSetCoverSwipeBlurEnabled = { setCoverSwipeBlurEnabled(it) },
    onSetUseArtworkColor = { setUseArtworkColor(it) },
    onSetAccentPreset = { setAccentPreset(it) },
    onSetBlurPipeline = { setBlurPipeline(it) },
    onSetMotionCurvePreset = { setMotionCurvePreset(it) },
    onSetCardRevealOrigin = { setCardRevealOrigin(it) },
    onSetSongListDoubleColumn = { setSongListDoubleColumn(it) },
    onSetPlaylistDoubleColumn = { setPlaylistDoubleColumn(it) },
    onSetAppStartDestination = { setAppStartDestination(it) },
    onSetPlayerLayoutStyle = { setPlayerLayoutStyle(it) },
    onSetPlayerControlsStyle = { setPlayerControlsStyle(it) },
    onSetAlbumDetailStyleId = { setAlbumDetailStyleId(it) },
    onSetHidePlayerTabBar = { setHidePlayerTabBar(it) },
    onSetRememberPlaybackProgress = { setRememberPlaybackProgress(it) },
    onUpdatePlayerBackgroundConfig = { updatePlayerBackgroundConfig(it) },
    onResetPlayerBackgroundConfig = { resetPlayerBackgroundConfig(it) },
    onSetAudioOutputPipeline = { setAudioOutputPipeline(it) },
    onSetAaudioExclusiveMode = { setAaudioExclusiveMode(it) },
    onSetUsbAudioExclusiveMode = { setUsbAudioExclusiveMode(it) },
    onSetGaplessEnabled = { setGaplessEnabled(it) },
    onSetCrossfadeDurationMs = { setCrossfadeDurationMs(it) },
    onSetPreloadMode = { setPreloadMode(it) },
    onSetPreloadOnCellular = { setPreloadOnCellular(it) },
    onSetCacheLyricsOnPlay = { setCacheLyricsOnPlay(it) },
    onSetAudioCacheLimitMb = { setAudioCacheLimitMb(it) },
    onUpdateViperConfig = { updateViperConfig(it) },
    onApplyViperPreset = { applyViperPreset(it) },
    onResetViperConfig = { resetViperConfig() },
    onResetLyricAppearance = { resetLyricAppearance() },
    onSetLyricFontSizeOffsetSp = { setLyricFontSizeOffsetSp(it) },
    onSetLyricLineSpacingOffsetDp = { setLyricLineSpacingOffsetDp(it) },
    onSetLyricFocusCenterRatio = { setLyricFocusCenterRatio(it) },
    onSetLyricBlurOffsetPx = { setLyricBlurOffsetPx(it) },
    onSetLyricOffsetMs = { setLyricOffsetMs(it) },
    onSetLyricFontWeight = { setLyricFontWeight(it) },
    onSetLyricBlendMode = { setLyricBlendMode(it) },
    onToggleLyricWordSweep = { toggleLyricWordSweep() },
    onToggleLyricWordFloat = { toggleLyricWordFloat() },
    onDisableLyricWordAnimation = { disableLyricWordAnimation() },
    onSetCoverDoubleTapFavorite = { setCoverDoubleTapFavorite(it) },
    onSetShowTranslation = { setShowTranslation(it) },
    onSetShowPronunciation = { setShowPronunciation(it) },
    onSetLyricPronunciationAsPrimary = { setLyricPronunciationAsPrimary(it) },
    onSetDistanceBlur = { setDistanceBlur(it) },
    onSetLightweightMode = { setLightweightMode(it) },
    onUpdateStatusBarLyricConfig = { updateStatusBarLyricConfig(it) },
    onSetAutoFetchOnlineLyrics = { setAutoFetchOnlineLyrics(it) },
    onResetLyricSourcePriority = { resetLyricSourcePriority() },
    onMoveLyricSourcePriority = { src, delta -> moveLyricSourcePriority(src, delta) },
    onSetEnablePseudoWord = { setEnablePseudoWord(it) },
    onSetPseudoWordGranularity = { setPseudoWordGranularity(it) },
    onSetEnableCjkSemanticLayout = { setEnableCjkSemanticLayout(it) },
    onClearAudioCache = { clearAudioCache() },
    onClearImageCache = { clearImageCache() },
    onClearOnlineLyricCache = { clearOnlineLyricCache(); refreshStorageUsage() },
    onClearLocalHistory = { clearLocalHistory() },
    onClearLocalListeningStats = { clearLocalListeningStats() },
    onInstallMyGoPluginFromRepo = { installMyGoPluginFromRepo(it) },
    onTestScriptSource = { testScriptSource(it) },
    onMoveScriptSourceUp = { moveScriptSourceUp(it) },
    onToggleScriptSource = { id, en -> toggleScriptSource(id, en) },
    onRemoveScriptSource = { removeScriptSource(it) },
    onUpdateScriptSourceSettings = { id, values -> updateScriptSourceSettings(id, values) },
    onLogoutNcm = { logoutNcm() },
    onSetIncognitoMode = { setIncognitoMode(it) },
    onSetReplacePinnedFavoritesWithAccount = { setReplacePinnedFavoritesWithAccount(it) },
    onSetSharedVipMode = { setSharedVipMode(it) },
    onLogoutVipAccount = { logoutVipAccount() },
    onSetNcmAudioQuality = { setNcmAudioQuality(it) },
    onSetNcmServerConfig = { useExt, url, trust -> setNcmServerConfig(useExt, url, trust) },
    onSetNcmTrustLanServer = { setNcmTrustLanServer(it) },
    onOpenUpdateDialog = { openUpdateDialog() },
    onInstallDownloadedUpdate = { installDownloadedUpdate(it) },
    onCheckForAppUpdate = { checkForAppUpdate(manual = it) },
    onSetUpdateAutoCheck = { setUpdateAutoCheck(it) },
    onSetUpdateChannel = { setUpdateChannel(it) },
    onSetUpdateMirrorPreset = { setUpdateMirrorPreset(it) },
    onSetUpdateCustomMirror = { setUpdateCustomMirror(it) },
    onSetUpdateGitHubRepo = { setUpdateGitHubRepo(it) },
    onResetUpdateGitHubRepo = { resetUpdateGitHubRepo() },
)

@Composable
fun SettingsScreen(
    state: PlayerUiState,
    viewModel: PlayerViewModel,
    selectedCategory: SettingsCategory?,
    onSelectCategory: (SettingsCategory?) -> Unit,
    bottomInsetPadding: PaddingValues,
    onOpenCustomizeButtons: () -> Unit,
    onOpenNcmLogin: () -> Unit,
    onOpenVipLogin: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenDownloads: () -> Unit = {},
    onOpenSleepTimer: () -> Unit = {},
    onOpenListeningStats: () -> Unit = {},
    onExportBackup: () -> Unit = {},
    onImportBackup: () -> Unit = {},
    onImportScriptSource: () -> Unit = {},
    onPickHeroImage: () -> Unit = {},
    onOpenErrorLogSheet: () -> Unit = {},
    heroBannerBitmap: android.graphics.Bitmap? = null,
    onOpenDrawer: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val actions = remember(
        viewModel,
        onOpenCustomizeButtons,
        onOpenNcmLogin,
        onOpenVipLogin,
        onOpenAbout,
        onOpenDownloads,
        onOpenSleepTimer,
        onOpenListeningStats,
        onExportBackup,
        onImportBackup,
        onImportScriptSource,
        onPickHeroImage,
        onOpenErrorLogSheet,
    ) {
        viewModel.toSettingsActions(
            onOpenCustomizeButtons = onOpenCustomizeButtons,
            onOpenNcmLogin = onOpenNcmLogin,
            onOpenVipLogin = onOpenVipLogin,
            onOpenAbout = onOpenAbout,
            onOpenDownloads = onOpenDownloads,
            onOpenSleepTimer = onOpenSleepTimer,
            onOpenListeningStats = onOpenListeningStats,
            onExportBackup = onExportBackup,
            onImportBackup = onImportBackup,
            onImportScriptSource = onImportScriptSource,
            onPickHeroImage = onPickHeroImage,
            onOpenErrorLogSheet = onOpenErrorLogSheet,
        )
    }
    SettingsScreenContent(
        state = state,
        selectedCategory = selectedCategory,
        onSelectCategory = onSelectCategory,
        bottomInsetPadding = bottomInsetPadding,
        actions = actions,
        heroBannerBitmap = heroBannerBitmap,
        onOpenDrawer = onOpenDrawer,
        modifier = modifier,
    )
}

@Composable
fun SettingsScreenContent(
    state: PlayerUiState,
    selectedCategory: SettingsCategory?,
    onSelectCategory: (SettingsCategory?) -> Unit,
    bottomInsetPadding: PaddingValues,
    actions: SettingsActions = SettingsActions(),
    heroBannerBitmap: android.graphics.Bitmap? = null,
    onOpenDrawer: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val colors = FluentTheme.colors
    val windowInfo = LocalFluentWindowInfo.current
    val hPad = if (windowInfo.isWide) 20.dp else 16.dp
    val bottomPad = bottomInsetPadding.calculateBottomPadding() + 18.dp

    if (windowInfo.twoColumnSettings) {
        // Windows 11 split-pane two-level Settings
        val activeCategory = selectedCategory ?: SettingsCategory.APPEARANCE
        Row(
            modifier = modifier
                .fillMaxSize()
                .statusBarsPadding()
                .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.End))
                .padding(horizontal = hPad),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(
                modifier = Modifier
                    .width(292.dp)
                    .fillMaxHeight(),
            ) {
                Spacer(Modifier.height(if (windowInfo.isShortHeight) 8.dp else 14.dp))
                FluentText(
                    text = "设置",
                    style = if (windowInfo.isShortHeight) FluentTheme.typography.titleLarge else FluentTheme.typography.display,
                    color = colors.textPrimary,
                )
                Spacer(Modifier.height(12.dp))
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = bottomPad),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(SettingsCategory.homeCategories, key = { it.id }) { cat ->
                        SettingsCategoryRow(
                            category = cat,
                            state = state,
                            selected = cat == activeCategory || (cat == SettingsCategory.AUDIO_DSP && activeCategory == SettingsCategory.VIPER_DSP),
                            onClick = { onSelectCategory(cat) },
                        )
                    }
                }
            }
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .fillMaxHeight()
                    .padding(vertical = 18.dp)
                    .background(colors.divider),
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            ) {
                Spacer(Modifier.height(if (windowInfo.isShortHeight) 12.dp else 20.dp))
                if (activeCategory == SettingsCategory.VIPER_DSP) {
                    Row(
                        modifier = Modifier.padding(bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FluentStandardButton(
                            onClick = { onSelectCategory(SettingsCategory.AUDIO_DSP) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                FluentIcon(FluentIcons.ChevronLeft, null, tint = colors.textPrimary, modifier = Modifier.size(14.dp))
                                FluentText("返回音频与调音", style = FluentTheme.typography.caption, color = colors.textPrimary)
                            }
                        }
                    }
                }
                FluentText(
                    text = activeCategory.title,
                    style = FluentTheme.typography.titleLarge,
                    color = colors.textPrimary,
                )
                Spacer(Modifier.height(4.dp))
                FluentText(
                    text = activeCategory.subtitle,
                    style = FluentTheme.typography.caption,
                    color = colors.textSecondary,
                )
                Spacer(Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .widthIn(max = 820.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = bottomPad),
                ) {
                    AnimatedContent(
                        targetState = activeCategory,
                        transitionSpec = { androidNativeTabTransition() },
                        contentKey = { it.id },
                        label = "wideSettingsTab",
                    ) { cat ->
                        SettingsCategoryDetail(
                            category = cat,
                            state = state,
                            actions = actions,
                            onSelectCategory = onSelectCategory,
                        )
                    }
                }
            }
        }
        return
    }

    // Phone portrait: NestedScroll-driven non-overlapping Column (zero jitter, zero 1-row jump, 1:1 finger lock)
    val settingsHazeState = rememberHazeState()
    val showSettingsHero = state.heroTitleBarEnabled && selectedCategory == SettingsCategory.ABOUT
    val heroCollapseState = rememberFluentHeroCollapseState(
        initialCollapsed = state.heroDefaultCollapsed,
        enabled = showSettingsHero,
    )
    LaunchedEffect(selectedCategory, state.heroDefaultCollapsed, showSettingsHero) {
        heroCollapseState.snapTo(if (!showSettingsHero) true else state.heroDefaultCollapsed)
    }
    val activeCollapseProgress = heroCollapseState.progress
    val rootListState = androidx.compose.foundation.lazy.rememberLazyListState()
    val detailScrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(heroCollapseState.nestedScrollConnection),
    ) {
        FluentCollapsingHeroHeader(
            title = selectedCategory?.title ?: "应用设置",
            parentTitle = "设置",
            childTitle = selectedCategory?.title,
            parentIcon = FluentIcons.Settings,
            versionText = if (selectedCategory == null) "v${BuildConfig.VERSION_NAME}" else "",
            heroEnabled = showSettingsHero,
            bannerMode = state.heroBannerMode,
            bannerBitmap = heroBannerBitmap,
            liveLyric = rememberLiveHeroLyric(state, enabled = showSettingsHero),
            collapseProgress = activeCollapseProgress,
            showBackButton = selectedCategory != null,
            onParentBreadcrumbClick = if (selectedCategory != null) ({
                onSelectCategory(if (selectedCategory == SettingsCategory.VIPER_DSP) SettingsCategory.AUDIO_DSP else null)
            }) else null,
            onNavigationClick = when {
                selectedCategory != null -> ({
                    onSelectCategory(if (selectedCategory == SettingsCategory.VIPER_DSP) SettingsCategory.AUDIO_DSP else null)
                })
                windowInfo.useSideNavigation -> null
                else -> onOpenDrawer
            },
            onToggleCollapse = if (showSettingsHero) {
                { heroCollapseState.animateTo(!heroCollapseState.isCollapsed) }
            } else null,
            isManuallyCollapsed = heroCollapseState.isCollapsed,
            onBannerDragDelta = if (showSettingsHero) { { heroCollapseState.consumeBannerDrag(it) } } else null,
            onBannerDragStopped = if (showSettingsHero) { { heroCollapseState.settleBannerDrag(it) } } else null,
            hazeState = settingsHazeState,
            acrylicEnabled = false,
            showBottomDivider = selectedCategory != SettingsCategory.ABOUT,
            gradientTransparentTopBar = selectedCategory == SettingsCategory.ABOUT,
            bannerBrandSubtitle = selectedCategory?.subtitle ?: "WinUI 3 / FluentAvalonia 风格 · 全局设置",
            trailingActions = {},
        )

        AnimatedContent(
            targetState = selectedCategory,
            transitionSpec = { androidNativeDetailTransition(opening = targetState != null) },
            contentKey = { it?.id ?: "root" },
            label = "settingsLevelTransition",
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(colors.micaBase)
                .conditionalHazeSource(settingsHazeState)
                .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
                .padding(horizontal = hPad),
        ) { activeCat ->
            if (activeCat == null) {
                LazyColumn(
                    state = rootListState,
                    modifier = Modifier
                        .fillMaxSize()
                        .background(colors.micaBase),
                    contentPadding = PaddingValues(top = 8.dp, bottom = bottomPad),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(SettingsCategory.homeCategories, key = { it.id }) { cat ->
                        SettingsCategoryRow(
                            category = cat,
                            state = state,
                            selected = false,
                            onClick = { onSelectCategory(cat) },
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(colors.micaBase)
                        .verticalScroll(detailScrollState)
                        .padding(top = 8.dp, bottom = bottomPad),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    SettingsCategoryDetail(
                        category = activeCat,
                        state = state,
                        actions = actions,
                        onSelectCategory = onSelectCategory,
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsCategoryRow(
    category: SettingsCategory,
    state: PlayerUiState,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = FluentTheme.colors
    val icon: ImageVector = when (category) {
        SettingsCategory.APPEARANCE -> FluentIcons.ColorPalette
        SettingsCategory.PLAYER_AND_LYRICS -> FluentIcons.Lyrics
        SettingsCategory.AUDIO_DSP -> FluentIcons.Speaker
        SettingsCategory.VIPER_DSP -> FluentIcons.Equalizer
        SettingsCategory.ACCOUNTS -> FluentIcons.Cloud
        SettingsCategory.PLUGINS -> FluentIcons.Sparkles
        SettingsCategory.STORAGE -> FluentIcons.Storage
        SettingsCategory.ABOUT -> FluentIcons.Info
    }
    val statusBadge: String? = when (category) {
        SettingsCategory.APPEARANCE -> state.motionCurvePreset.label
        SettingsCategory.PLAYER_AND_LYRICS -> state.playerLayoutStyle.label
        SettingsCategory.AUDIO_DSP -> state.audioOutputPipeline.label
        SettingsCategory.VIPER_DSP -> if (state.viperConfig.masterEnabled) "已开启" else "已关闭"
        SettingsCategory.ACCOUNTS -> state.ncmAccount?.nickname?.take(6) ?: if (state.incognitoMode) "无痕" else "游客"
        SettingsCategory.PLUGINS -> {
            val enabledCount = state.scriptSources.count { it.enabled }
            if (state.scriptSources.isEmpty()) null else "$enabledCount 已启"
        }
        SettingsCategory.STORAGE -> if (state.rememberPlaybackProgress) "续播开" else null
        SettingsCategory.ABOUT -> "v${BuildConfig.VERSION_NAME}"
    }

    FluentCard(
        modifier = Modifier.fillMaxWidth(),
        backgroundColor = if (selected) colors.accentContainer else colors.cardFill,
        borderColor = if (selected) colors.accent.copy(alpha = 0.45f) else colors.cardStroke,
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (selected) colors.accent else colors.accentContainer),
                contentAlignment = Alignment.Center,
            ) {
                FluentIcon(
                    imageVector = icon,
                    contentDescription = category.title,
                    tint = if (selected) colors.onAccent else colors.accent,
                    modifier = Modifier.size(19.dp),
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                FluentText(
                    text = category.title,
                    style = FluentTheme.typography.bodyStrong,
                    color = colors.textPrimary,
                    maxLines = 1,
                )
                FluentText(
                    text = category.subtitle,
                    style = FluentTheme.typography.badge,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (statusBadge != null) {
                FluentBadge(
                    text = statusBadge,
                    containerColor = if (selected) colors.cardFill else colors.controlFill,
                    contentColor = if (category == SettingsCategory.AUDIO_DSP && state.viperConfig.masterEnabled) colors.accent else colors.textSecondary,
                )
            }
            FluentIcon(
                imageVector = FluentIcons.ChevronRight,
                contentDescription = null,
                tint = colors.textTertiary,
                modifier = Modifier.size(15.dp),
            )
        }
    }
}

@Composable
private fun SettingsCategoryDetail(
    category: SettingsCategory,
    state: PlayerUiState,
    actions: SettingsActions,
    onSelectCategory: (SettingsCategory) -> Unit = {},
) {
    when (category) {
        SettingsCategory.APPEARANCE -> AppearanceSection(
            state = state,
            actions = actions,
        )
        SettingsCategory.PLAYER_AND_LYRICS -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            LiveLyricsPreviewCard(state = state)
            PlayerUiSection(
                state = state,
                actions = actions,
            )
            FluentSectionHeader(title = "歌词与动效", icon = FluentIcons.Lyrics)
            LyricsCategorySection(state = state, actions = actions)
        }
        SettingsCategory.AUDIO_DSP -> AudioDspSection(
            state = state,
            actions = actions,
            onOpenViperPage = { onSelectCategory(SettingsCategory.VIPER_DSP) },
        )
        SettingsCategory.VIPER_DSP -> ViperDspContent(
            config = state.viperConfig,
            onUpdateConfig = actions.onUpdateViperConfig,
            onApplyPreset = actions.onApplyViperPreset,
            onReset = actions.onResetViperConfig,
        )
        SettingsCategory.ACCOUNTS -> AccountManagementSection(
            state = state,
            actions = actions,
            onOpenPluginsPage = { onSelectCategory(SettingsCategory.PLUGINS) },
        )
        SettingsCategory.PLUGINS -> PluginManagementSection(
            state = state,
            actions = actions,
        )
        SettingsCategory.STORAGE -> PlaybackStorageSection(
            state = state,
            actions = actions,
        )
        SettingsCategory.ABOUT -> AboutSection(
            state = state,
            actions = actions,
        )
    }
}

@Composable
private fun AppearanceSection(
    state: PlayerUiState,
    actions: SettingsActions,
) {
    val colors = FluentTheme.colors
    val motionProfile = LocalMotionCurvePreset.current.profile()
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Theme mode card placed FIRST at the top of Appearance
        FluentCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FluentText("主题模式", style = FluentTheme.typography.bodyStrong, color = colors.textPrimary)
                    FluentPivotTabs(
                        tabs = listOf("跟随系统", "浅色 Mica", "深色 Mica"),
                        selectedIndex = state.colorSchemeModeIndex.coerceIn(0, 2),
                        onSelect = actions.onSetColorSchemeMode,
                    )
                }
                FluentDivider()
                SwitchSettingRow(
                    title = "Mica 氛围微染色",
                    subtitle = "在背景层叠加低饱和度主题色渐变",
                    checked = state.micaTintEnabled,
                    onCheckedChange = actions.onSetMicaTintEnabled,
                )
                FluentDivider()
                SwitchSettingRow(
                    title = "封面切换模糊渐变",
                    subtitle = "左右滑动与切歌时叠加失焦→清晰模糊渐变",
                    checked = state.coverSwipeBlurEnabled,
                    onCheckedChange = actions.onSetCoverSwipeBlurEnabled,
                )
                FluentDivider()
                SwitchSettingRow(
                    title = "封面自适应主题色",
                    subtitle = "播放时动态切换 Accent 色（开启后自动隐藏预设强调色）",
                    checked = state.useArtworkColor,
                    onCheckedChange = actions.onSetUseArtworkColor,
                )
                AnimatedVisibility(
                    visible = !state.useArtworkColor,
                    enter = expandVertically(tween(motionProfile.enterDurationMs, easing = motionProfile.enterSpatial)) +
                        fadeIn(tween(motionProfile.enterDurationMs, easing = motionProfile.enterOpacity)),
                    exit = shrinkVertically(tween(motionProfile.exitDurationMs, easing = motionProfile.exit)) +
                        fadeOut(tween(motionProfile.exitDurationMs, easing = motionProfile.exit)),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        FluentDivider()
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            FluentText("预设 Accent 强调色", style = FluentTheme.typography.bodyStrong, color = colors.textPrimary)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                FluentAccentPresets.forEachIndexed { idx, preset ->
                                    val selected = state.accentPresetIndex == idx
                                    val swatch = if (colors.isDark) preset.dark else preset.light
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.clickable { actions.onSetAccentPreset(idx) },
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(32.dp)
                                                .clip(CircleShape)
                                                .background(swatch)
                                                .border(
                                                    width = if (selected) 2.5.dp else 1.dp,
                                                    color = if (selected) colors.textPrimary else colors.controlStroke,
                                                    shape = CircleShape,
                                                ),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            if (selected) {
                                                FluentIcon(
                                                    imageVector = FluentIcons.Check,
                                                    contentDescription = preset.name,
                                                    tint = if (colors.isDark) Color(0xFF101214) else Color.White,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                            }
                                        }
                                        FluentText(
                                            text = preset.name.take(3),
                                            style = FluentTheme.typography.badge,
                                            color = if (selected) colors.textPrimary else colors.textTertiary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                FluentDivider()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FluentText("模糊管线", style = FluentTheme.typography.bodyStrong, color = colors.textPrimary)
                    val pipelines = BlurPipeline.entries
                    FluentPivotTabs(
                        tabs = pipelines.map { it.label },
                        selectedIndex = pipelines.indexOf(state.blurPipeline).coerceAtLeast(0),
                        onSelect = { actions.onSetBlurPipeline(pipelines[it]) },
                    )
                    FluentText(
                        text = state.blurPipeline.desc,
                        style = FluentTheme.typography.badge,
                        color = colors.textSecondary,
                    )
                }
            }
        }

        FluentSectionHeader(title = "全局外壳（WinUI 3 / FluentAvalonia）", icon = FluentIcons.Flash)
        FluentSettingsExpander(
            title = "标题栏与侧边栏",
            description = "全局侧边栏替代底栏，支持抬高头图（可选图片）与紧凑收起样式",
            leadingIcon = FluentIcons.Image,
            initiallyExpanded = true,
        ) {
            FluentExpanderRow {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    FluentText("启用抬高标题栏", style = FluentTheme.typography.bodyStrong, color = colors.textPrimary)
                    FluentText("关闭后全局使用紧凑收起标题栏", style = FluentTheme.typography.caption, color = colors.textSecondary)
                }
                FluentWinUiToggleSwitch(
                    checked = state.heroTitleBarEnabled,
                    onCheckedChange = actions.onSetHeroTitleBarEnabled,
                )
            }
            FluentExpanderRow(showTopDivider = true) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    FluentText("默认收起标题栏", style = FluentTheme.typography.bodyStrong, color = colors.textPrimary)
                    FluentText("进入页面时默认折叠头图，下滑或上滑即可自由展开收起", style = FluentTheme.typography.caption, color = colors.textSecondary)
                }
                FluentWinUiToggleSwitch(
                    checked = state.heroDefaultCollapsed,
                    onCheckedChange = actions.onSetHeroDefaultCollapsed,
                )
            }
            FluentExpanderRow(showTopDivider = true) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    FluentText("标题栏头图来源", style = FluentTheme.typography.bodyStrong, color = colors.textPrimary)
                    FluentText(state.heroBannerMode.desc, style = FluentTheme.typography.caption, color = colors.textSecondary)
                }
                FluentComboBox(
                    options = listOf(
                        FluentComboOption(HeroBannerMode.DEFAULT_RIBBON, "默认流光", FluentIcons.Sparkles),
                        FluentComboOption(HeroBannerMode.CURRENT_ARTWORK, "歌曲封面", FluentIcons.Album),
                        FluentComboOption(HeroBannerMode.CUSTOM_IMAGE, "自定义图", FluentIcons.Image),
                        FluentComboOption(HeroBannerMode.GRADIENT_ONLY, "仅渐变色", FluentIcons.ColorPalette),
                    ),
                    selectedValue = state.heroBannerMode,
                    onSelect = actions.onSetHeroBannerMode,
                )
            }
            FluentExpanderRow(showTopDivider = true) {
                FluentText("自定义本地头图", style = FluentTheme.typography.bodyStrong, color = colors.textPrimary, modifier = Modifier.weight(1f))
                FluentStandardButton(
                    onClick = actions.onPickHeroImage,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    FluentText("选择图片", style = FluentTheme.typography.caption, color = colors.textPrimary)
                }
                if (state.heroCustomImagePath != null) {
                    FluentStandardButton(
                        onClick = actions.onClearHeroBannerCustomImage,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        FluentText("清除", style = FluentTheme.typography.caption, color = colors.danger)
                    }
                }
            }
        }

        FluentCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FluentText("应用动画曲线", style = FluentTheme.typography.bodyStrong, color = colors.textPrimary)
                    val curvePresets = MotionCurvePreset.entries
                    FluentPivotTabs(
                        tabs = curvePresets.map { it.label },
                        selectedIndex = curvePresets.indexOf(state.motionCurvePreset).coerceAtLeast(0),
                        onSelect = { actions.onSetMotionCurvePreset(curvePresets[it]) },
                    )
                    FluentText(
                        text = state.motionCurvePreset.description,
                        style = FluentTheme.typography.caption,
                        color = colors.textSecondary,
                    )
                    MotionCurveDemoBox(preset = state.motionCurvePreset)
                }
                FluentDivider()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FluentText("列表卡片浮现动画", style = FluentTheme.typography.bodyStrong, color = colors.textPrimary)
                    val origins = CardRevealOrigin.entries
                    FluentPivotTabs(
                        tabs = listOf("自上而下", "左上角", "右上角"),
                        selectedIndex = origins.indexOf(state.cardRevealOrigin).coerceAtLeast(0),
                        onSelect = { actions.onSetCardRevealOrigin(origins[it]) },
                    )
                }
                FluentDivider()
                SwitchSettingRow(
                    title = "歌曲列表双列显示",
                    subtitle = "切换曲库与网易云歌曲为双列网格",
                    checked = state.songListDoubleColumn,
                    onCheckedChange = actions.onSetSongListDoubleColumn,
                )
                FluentDivider()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FluentText("专辑详情页样式", style = FluentTheme.typography.bodyStrong, color = colors.textPrimary)
                    val albumStyles = AlbumDetailStyle.entries
                    FluentPivotTabs(
                        tabs = albumStyles.map { it.label },
                        selectedIndex = albumStyles.indexOfFirst { it.id == state.albumDetailStyleId }.coerceAtLeast(0),
                        onSelect = { actions.onSetAlbumDetailStyleId(albumStyles[it].id) },
                    )
                }
                FluentDivider()
                SwitchSettingRow(
                    title = "歌单列表双列显示",
                    subtitle = "切换我的歌单为双列卡片",
                    checked = state.playlistDoubleColumn,
                    onCheckedChange = actions.onSetPlaylistDoubleColumn,
                )
            }
        }

        FluentCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    FluentText("启动时打开界面位置", style = FluentTheme.typography.bodyStrong, color = colors.textPrimary)
                    FluentText(
                        text = state.appStartDestination.desc,
                        style = FluentTheme.typography.caption,
                        color = colors.textSecondary,
                    )
                }
                val destRows = AppStartDestination.entries.chunked(2)
                destRows.forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        rowItems.forEach { dest ->
                            val selected = state.appStartDestination == dest
                            FluentStandardButton(
                                onClick = { actions.onSetAppStartDestination(dest) },
                                backgroundColor = if (selected) colors.accentContainer else colors.controlFill,
                                borderColor = if (selected) colors.accent else colors.controlStroke,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                FluentText(
                                    text = dest.label,
                                    style = FluentTheme.typography.caption,
                                    color = if (selected) colors.accent else colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        if (rowItems.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveLyricsPreviewCard(state: PlayerUiState) {
    val colors = FluentTheme.colors
    val cfg = state.playerBackgroundConfig
    val accent = state.artworkSeedColor ?: colors.accent
    val bgBrush = when (cfg.mode) {
        PlayerBackgroundMode.HYPER_FLUID -> Brush.linearGradient(
            colors = listOf(
                accent.copy(alpha = (0.65f * cfg.fluidSaturation).coerceIn(0.28f, 0.92f)),
                Color(0xFF1D2958),
                Color(0xFF0E1324),
            ),
        )
        PlayerBackgroundMode.COVER_BLUR -> Brush.verticalGradient(
            colors = listOf(
                accent.copy(alpha = (0.55f * cfg.blurSaturation).coerceIn(0.24f, 0.85f)),
                Color(0xFF191D24),
            ),
        )
        PlayerBackgroundMode.APPLE_MESH -> Brush.linearGradient(
            colors = listOf(
                Color(0xFF3E2B6E).copy(alpha = (0.85f * cfg.appleSaturation).coerceIn(0.45f, 1f)),
                accent.copy(alpha = (0.62f * cfg.appleSaturation).coerceIn(0.25f, 0.92f)),
                Color(0xFF13263A),
            ),
        )
    }
    val darkenAlpha = when (cfg.mode) {
        PlayerBackgroundMode.HYPER_FLUID -> cfg.fluidDarken
        PlayerBackgroundMode.COVER_BLUR -> cfg.blurDarken
        PlayerBackgroundMode.APPLE_MESH -> cfg.appleDarken
    }.coerceIn(0.08f, 0.78f)
    val fontWeight = when {
        state.lyricFontWeight <= -100 -> FontWeight.Light
        state.lyricFontWeight >= 200 -> FontWeight.ExtraBold
        state.lyricFontWeight >= 100 -> FontWeight.Bold
        else -> FontWeight.SemiBold
    }
    val focusFontSize = (18f + state.lyricFontSizeOffsetSp * 0.55f).coerceIn(14f, 24f).sp
    val sideFontSize = (13f + state.lyricFontSizeOffsetSp * 0.25f).coerceIn(11f, 16f).sp
    val spacingDp = (8f + state.lyricLineSpacingOffsetDp * 0.45f).coerceIn(3f, 16f).dp
    val sideAlpha = if (state.distanceBlur) 0.42f else 0.62f
    val animLabel = when {
        state.lyricWordSweepEnabled && state.lyricWordFloatEnabled -> "扫光 + 浮起"
        state.lyricWordSweepEnabled -> "逐字扫光"
        state.lyricWordFloatEnabled -> "逐字浮起"
        else -> "静态高亮"
    }
    val blendTint = when (state.lyricBlendMode) {
        LyricBlendMode.OFF -> Color.White
        LyricBlendMode.MEILOX_PLUS -> Color.LerpCompat(Color.White, accent, 0.24f)
        LyricBlendMode.SCREEN_SOFT -> Color(0xFFE9F8FF)
        LyricBlendMode.COVER_TINT -> Color.LerpCompat(Color.White, accent, 0.36f)
    }
    val trackTitle = state.queue.currentTrack?.metadata?.title?.takeIf { it.isNotBlank() } ?: "晨光扫光演示曲"
    val trackArtist = state.queue.currentTrack?.metadata?.artist?.takeIf { it.isNotBlank() } ?: "FluentLyric 实时歌词预览"
    val shape = RoundedCornerShape(FluentTheme.shapes.controlRadius)

    FluentCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(12.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Fluent window-style card header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(colors.accentContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    FluentIcon(
                        imageVector = FluentIcons.Lyrics,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(14.dp),
                    )
                }
                FluentText(
                    text = "歌词页实时预览",
                    style = FluentTheme.typography.bodyStrong,
                    color = colors.textPrimary,
                    modifier = Modifier.weight(1f),
                )
                FluentBadge(
                    text = "${state.playerLayoutStyle.label} · ${cfg.mode.label}",
                    containerColor = colors.accentContainer,
                    contentColor = colors.accent,
                )
            }

            // Inner Fluent rounded viewport
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(198.dp)
                    .clip(shape)
                    .background(bgBrush)
                    .border(1.dp, colors.controlStroke, shape),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = darkenAlpha * 0.72f)),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                colors = listOf(accent.copy(alpha = 0.24f), Color.Transparent),
                            ),
                        ),
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(9.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(accent.copy(alpha = 0.92f), Color(0xFF1A2540)),
                                    ),
                                )
                                .border(0.75.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(5.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            FluentIcon(
                                imageVector = FluentIcons.MusicNote,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            FluentText(
                                text = trackTitle,
                                style = FluentTheme.typography.caption.copy(fontWeight = FontWeight.SemiBold),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            FluentText(
                                text = trackArtist,
                                style = FluentTheme.typography.badge,
                                color = Color.White.copy(alpha = 0.68f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(spacingDp),
                    ) {
                        FluentText(
                            text = "夜色轻轻漫过窗台",
                            style = FluentTheme.typography.caption.copy(fontSize = sideFontSize),
                            color = Color.White.copy(alpha = sideAlpha),
                            maxLines = 1,
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            if (state.showPronunciation) {
                                FluentText(
                                    text = "wēi fēng fú guò liú guāng jiàn qǐ",
                                    style = FluentTheme.typography.badge.copy(fontSize = 10.sp),
                                    color = Color.White.copy(alpha = 0.62f),
                                    maxLines = 1,
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(1.dp),
                            ) {
                                val tokens = listOf("微风", "拂过", "流光", "渐起")
                                tokens.forEachIndexed { idx, token ->
                                    val sung = idx < 2
                                    val active = idx == 2
                                    val floatY = if (state.lyricWordFloatEnabled && active) (-3).dp else 0.dp
                                    val tokenColor = when {
                                        sung -> blendTint
                                        active && state.lyricWordSweepEnabled -> Color.LerpCompat(accent, Color.White, 0.45f)
                                        active -> blendTint
                                        else -> Color.White.copy(alpha = if (state.lyricWordSweepEnabled) 0.44f else 0.85f)
                                    }
                                    FluentText(
                                        text = token,
                                        style = FluentTheme.typography.titleLarge.copy(
                                            fontSize = focusFontSize,
                                            fontWeight = fontWeight,
                                        ),
                                        color = tokenColor,
                                        modifier = Modifier.graphicsLayer {
                                            translationY = floatY.toPx()
                                        },
                                    )
                                }
                            }
                            if (state.showTranslation) {
                                FluentText(
                                    text = "A gentle breeze sweeps across the aurora",
                                    style = FluentTheme.typography.badge.copy(fontSize = 11.sp),
                                    color = Color.White.copy(alpha = 0.72f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        FluentText(
                            text = "每一刻旋律都在此停留",
                            style = FluentTheme.typography.caption.copy(fontSize = sideFontSize),
                            color = Color.White.copy(alpha = sideAlpha),
                            maxLines = 1,
                        )
                    }

                    // Fluent-style slim progress track inside preview viewport
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.18f)),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.56f)
                                .height(3.dp)
                                .clip(CircleShape)
                                .background(colors.accent),
                        )
                    }
                }
            }

            // Fluent footer metadata chips row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FluentBadge(
                    text = "控件：${state.playerControlsStyle.label}",
                    containerColor = colors.controlFill,
                    contentColor = colors.textSecondary,
                )
                FluentBadge(
                    text = animLabel,
                    containerColor = colors.controlFill,
                    contentColor = colors.textSecondary,
                )
                Spacer(Modifier.weight(1f))
                FluentText(
                    text = if (state.distanceBlur) "景深模糊开" else "景深模糊关",
                    style = FluentTheme.typography.badge,
                    color = colors.textTertiary,
                )
            }
        }
    }
}

private fun Color.Companion.LerpCompat(a: Color, b: Color, t: Float): Color {
    val f = t.coerceIn(0f, 1f)
    return Color(
        red = a.red + (b.red - a.red) * f,
        green = a.green + (b.green - a.green) * f,
        blue = a.blue + (b.blue - a.blue) * f,
        alpha = a.alpha + (b.alpha - a.alpha) * f,
    )
}

@Composable
private fun PlayerUiSection(
    state: PlayerUiState,
    actions: SettingsActions,
) {
    val colors = FluentTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        FluentCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FluentText("播放页排版样式", style = FluentTheme.typography.bodyStrong, color = colors.textPrimary)
                    val layouts = PlayerLayoutStyle.entries
                    FluentPivotTabs(
                        tabs = layouts.map { it.label },
                        selectedIndex = layouts.indexOf(state.playerLayoutStyle).coerceAtLeast(0),
                        onSelect = { actions.onSetPlayerLayoutStyle(layouts[it]) },
                    )
                }
                FluentDivider()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FluentText("播放控件样式（全排版通用）", style = FluentTheme.typography.bodyStrong, color = colors.textPrimary)
                    val styles = PlayerControlsStyle.entries
                    FluentPivotTabs(
                        tabs = styles.map { it.label },
                        selectedIndex = styles.indexOf(state.playerControlsStyle).coerceAtLeast(0),
                        onSelect = { actions.onSetPlayerControlsStyle(styles[it]) },
                    )
                    FluentText(
                        text = "Fluent / Apple / 网易云可与任意排版自由组合",
                        style = FluentTheme.typography.badge,
                        color = colors.textSecondary,
                    )
                }
                FluentDivider()
                SwitchSettingRow(
                    title = "隐藏播放页「专辑/歌词」标签栏",
                    subtitle = "仅作用于经典双页模式",
                    checked = state.hidePlayerTabBar,
                    onCheckedChange = actions.onSetHidePlayerTabBar,
                )
                FluentDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = actions.onOpenCustomizeButtons)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        FluentText("自定义播放页按钮", style = FluentTheme.typography.bodyStrong, color = colors.textPrimary)
                        FluentText(
                            text = "全排版与控件样式通用 · 右上角 ${state.topRightActions.size} 个 · 主控两侧 2 个 · 底部 ${state.bottomActions.size} 个",
                            style = FluentTheme.typography.caption,
                            color = colors.textSecondary,
                        )
                    }
                    FluentIcon(
                        imageVector = FluentIcons.ChevronRight,
                        contentDescription = null,
                        tint = colors.textSecondary,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }

        FluentCard(modifier = Modifier.fillMaxWidth()) {
            PlayerBackgroundSettingsBlock(
                config = state.playerBackgroundConfig,
                onUpdate = actions.onUpdatePlayerBackgroundConfig,
                onResetMode = actions.onResetPlayerBackgroundConfig,
            )
        }
    }
}

@Composable
private fun AudioDspSection(
    state: PlayerUiState,
    actions: SettingsActions,
    onOpenViperPage: () -> Unit,
) {
    val colors = FluentTheme.colors
    val motionProfile = LocalMotionCurvePreset.current.profile()
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        FluentCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FluentText("音频输出管线", style = FluentTheme.typography.bodyStrong, color = colors.textPrimary)
                        FluentBadge(
                            text = state.audioOutputPipeline.label,
                            containerColor = colors.accentContainer,
                            contentColor = colors.accent,
                        )
                    }
                    val audioPipelines = AudioOutputPipeline.entries
                    FluentPivotTabs(
                        tabs = audioPipelines.map { it.label },
                        selectedIndex = audioPipelines.indexOf(state.audioOutputPipeline).coerceAtLeast(0),
                        onSelect = { actions.onSetAudioOutputPipeline(audioPipelines[it]) },
                    )
                    FluentText(
                        text = state.activeAudioPipelineStatus.ifBlank { state.audioOutputPipeline.desc },
                        style = FluentTheme.typography.badge,
                        color = colors.textSecondary,
                    )
                }
                AnimatedVisibility(
                    visible = state.audioOutputPipeline == AudioOutputPipeline.AAUDIO,
                    enter = expandVertically(tween(motionProfile.enterDurationMs, easing = motionProfile.enterSpatial)) +
                        fadeIn(tween(motionProfile.enterDurationMs, easing = motionProfile.enterOpacity)),
                    exit = shrinkVertically(tween(motionProfile.exitDurationMs, easing = motionProfile.exit)) +
                        fadeOut(tween(motionProfile.exitDurationMs, easing = motionProfile.exit)),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        FluentDivider()
                        SwitchSettingRow(
                            title = "AAudio 独占模式",
                            subtitle = "请求硬件直通低延迟独占音频流（设备不支持时自动回退共享模式）",
                            checked = state.aaudioExclusiveMode,
                            onCheckedChange = actions.onSetAaudioExclusiveMode,
                        )
                    }
                }
                FluentDivider()
                SwitchSettingRow(
                    title = "USB 独占输出（USB DAC 直通）",
                    subtitle = when {
                        state.usbAudioExclusiveMode && !state.usbAudioDeviceName.isNullOrBlank() ->
                            "已连接：${state.usbAudioDeviceName} · 自动直通定向输出"
                        state.usbAudioExclusiveMode -> "已开启：插入外接 USB DAC / 耳机时自动独占直通"
                        else -> "外接 USB 小尾巴 / 解码器时绕过混音定向输出"
                    },
                    checked = state.usbAudioExclusiveMode,
                    onCheckedChange = actions.onSetUsbAudioExclusiveMode,
                )
                FluentDivider()
                SwitchSettingRow(
                    title = "无缝播放（Gapless）",
                    subtitle = "在原生音频管线复用环形缓冲消除切歌静音间隙（默认关闭）",
                    checked = state.gaplessEnabled,
                    onCheckedChange = actions.onSetGaplessEnabled,
                )
                FluentDivider()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val cfOptions = listOf(0 to "关", 1000 to "1s", 2000 to "2s", 3000 to "3s", 5000 to "5s", 8000 to "8s")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FluentText("交叉淡化时长", style = FluentTheme.typography.bodyStrong, color = colors.textPrimary)
                        FluentText(
                            text = if (state.crossfadeDurationMs <= 0) "已关闭" else "${state.crossfadeDurationMs / 1000}s 等功率",
                            style = FluentTheme.typography.badge,
                            color = colors.accent,
                        )
                    }
                    FluentPivotTabs(
                        tabs = cfOptions.map { it.second },
                        selectedIndex = cfOptions.indexOfFirst { it.first == state.crossfadeDurationMs }.coerceAtLeast(0),
                        onSelect = { actions.onSetCrossfadeDurationMs(cfOptions[it].first) },
                    )
                }
                FluentDivider()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FluentText("媒体预加载策略", style = FluentTheme.typography.bodyStrong, color = colors.textPrimary)
                    val preloadModes = PreloadMode.entries
                    FluentPivotTabs(
                        tabs = preloadModes.map { it.label },
                        selectedIndex = preloadModes.indexOf(state.preloadMode).coerceAtLeast(0),
                        onSelect = { actions.onSetPreloadMode(preloadModes[it]) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    FluentText(
                        text = state.preloadMode.description,
                        style = FluentTheme.typography.badge,
                        color = colors.textSecondary,
                    )
                }
                FluentDivider()
                SwitchSettingRow(
                    title = "移动流量也预加载",
                    subtitle = "开启后在非 Wi-Fi 网络下也提前预加载封面、歌词与下一首音频",
                    checked = state.preloadOnCellular,
                    onCheckedChange = actions.onSetPreloadOnCellular,
                )
                FluentDivider()
                SwitchSettingRow(
                    title = "播放时缓存歌词",
                    subtitle = "在线播放获取到歌词后写入本地磁盘缓存，下次秒开离线可用",
                    checked = state.cacheLyricsOnPlay,
                    onCheckedChange = actions.onSetCacheLyricsOnPlay,
                )
            }
        }
        FluentCard(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenViperPage),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                FluentIcon(
                    imageVector = FluentIcons.Equalizer,
                    contentDescription = null,
                    tint = if (state.viperConfig.masterEnabled) colors.accent else colors.textSecondary,
                    modifier = Modifier.size(20.dp),
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    FluentText("ViPER4Android 调音", style = FluentTheme.typography.bodyStrong, color = colors.textPrimary)
                    FluentText(
                        text = "ViPERDSP v2 · 10/15/25/31 段图形均衡器抽屉、VSE 与压缩器",
                        style = FluentTheme.typography.caption,
                        color = colors.textSecondary,
                    )
                }
                FluentBadge(
                    text = if (state.viperConfig.masterEnabled) "已开启" else "点击进入",
                    containerColor = if (state.viperConfig.masterEnabled) colors.accentContainer else colors.controlFill,
                    contentColor = if (state.viperConfig.masterEnabled) colors.accent else colors.textSecondary,
                )
                FluentIcon(
                    imageVector = FluentIcons.ChevronRight,
                    contentDescription = null,
                    tint = colors.textSecondary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
private fun LyricsCategorySection(
    state: PlayerUiState,
    actions: SettingsActions,
) {
    val colors = FluentTheme.colors
    val motionProfile = LocalMotionCurvePreset.current.profile()
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Appearance & layout sliders
        FluentCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        FluentText("歌词界面调节参数", style = FluentTheme.typography.bodyStrong, color = colors.textPrimary)
                        FluentText(
                            text = "手势：单击切换封面/歌词 · 双击歌词跳转 · 长按复制歌词",
                            style = FluentTheme.typography.badge,
                            color = colors.textSecondary,
                        )
                    }
                    FluentStandardButton(
                        onClick = actions.onResetLyricAppearance,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                    ) {
                        FluentText("重置", style = FluentTheme.typography.badge, color = colors.textPrimary)
                    }
                }
                FluentDivider()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    LyricTuningSliderRow(
                        label = "主歌词字号偏移",
                        valueText = String.format(Locale.US, "%+.1f sp", state.lyricFontSizeOffsetSp),
                        value = state.lyricFontSizeOffsetSp,
                        range = -6f..12f,
                        onChange = actions.onSetLyricFontSizeOffsetSp,
                    )
                    LyricTuningSliderRow(
                        label = "歌词行间距偏移",
                        valueText = String.format(Locale.US, "%+.1f dp", state.lyricLineSpacingOffsetDp),
                        value = state.lyricLineSpacingOffsetDp,
                        range = -8f..16f,
                        onChange = actions.onSetLyricLineSpacingOffsetDp,
                    )
                    LyricTuningSliderRow(
                        label = "焦点行纵向位置",
                        valueText = "${(state.lyricFocusCenterRatio * 100).toInt()}%",
                        value = state.lyricFocusCenterRatio,
                        range = 0.25f..0.60f,
                        onChange = actions.onSetLyricFocusCenterRatio,
                    )
                    LyricTuningSliderRow(
                        label = "景深模糊强度偏移",
                        valueText = "${state.lyricBlurOffsetPx} px",
                        value = state.lyricBlurOffsetPx.toFloat(),
                        range = -3f..6f,
                        onChange = { actions.onSetLyricBlurOffsetPx(it.toInt()) },
                    )
                    LyricTuningSliderRow(
                        label = "歌词时间轴偏移",
                        valueText = String.format(Locale.US, "%+.2f s", state.lyricOffsetMs / 1000.0),
                        value = state.lyricOffsetMs.toFloat(),
                        range = -3_000f..3_000f,
                        onChange = { actions.onSetLyricOffsetMs((it / 50f).toLong() * 50L) },
                    )
                    FluentText("歌词字重偏移", style = FluentTheme.typography.caption, color = colors.textSecondary)
                    val weights = listOf(-200 to "纤细", 0 to "默认", 100 to "加粗", 200 to "特粗")
                    val wIdx = when (state.lyricFontWeight) {
                        -200, -100 -> 0
                        0 -> 1
                        100 -> 2
                        200 -> 3
                        else -> 1
                    }
                    FluentPivotTabs(
                        tabs = weights.map { it.second },
                        selectedIndex = wIdx,
                        onSelect = { actions.onSetLyricFontWeight(weights[it].first) },
                    )
                    Spacer(Modifier.height(2.dp))
                    FluentText("歌词混色（参考 MeiloX）", style = FluentTheme.typography.caption, color = colors.textSecondary)
                    val blendModes = LyricBlendMode.entries
                    FluentPivotTabs(
                        tabs = listOf("关闭", "叠加", "滤色", "封面色"),
                        selectedIndex = blendModes.indexOf(state.lyricBlendMode).coerceAtLeast(0),
                        onSelect = { actions.onSetLyricBlendMode(blendModes[it]) },
                    )
                    FluentText(
                        text = state.lyricBlendMode.desc,
                        style = FluentTheme.typography.badge,
                        color = colors.textSecondary,
                    )
                    Spacer(Modifier.height(6.dp))
                    FluentText("逐字动画效果（扫光 / 浮起可同时开启）", style = FluentTheme.typography.caption, color = colors.textSecondary)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val sweepOn = state.lyricWordSweepEnabled
                        val floatOn = state.lyricWordFloatEnabled
                        val offOn = !sweepOn && !floatOn
                        val chipMod = Modifier.weight(1f)
                        if (sweepOn) {
                            FluentAccentButton(
                                onClick = actions.onToggleLyricWordSweep,
                                modifier = chipMod,
                                contentPadding = PaddingValues(vertical = 8.dp),
                            ) {
                                FluentText("扫光", style = FluentTheme.typography.bodyStrong, color = colors.onAccent)
                            }
                        } else {
                            FluentStandardButton(
                                onClick = actions.onToggleLyricWordSweep,
                                modifier = chipMod,
                                contentPadding = PaddingValues(vertical = 8.dp),
                            ) {
                                FluentText("扫光", style = FluentTheme.typography.body, color = colors.textPrimary)
                            }
                        }
                        if (floatOn) {
                            FluentAccentButton(
                                onClick = actions.onToggleLyricWordFloat,
                                modifier = chipMod,
                                contentPadding = PaddingValues(vertical = 8.dp),
                            ) {
                                FluentText("浮起", style = FluentTheme.typography.bodyStrong, color = colors.onAccent)
                            }
                        } else {
                            FluentStandardButton(
                                onClick = actions.onToggleLyricWordFloat,
                                modifier = chipMod,
                                contentPadding = PaddingValues(vertical = 8.dp),
                            ) {
                                FluentText("浮起", style = FluentTheme.typography.body, color = colors.textPrimary)
                            }
                        }
                        if (offOn) {
                            FluentAccentButton(
                                onClick = actions.onDisableLyricWordAnimation,
                                modifier = chipMod,
                                contentPadding = PaddingValues(vertical = 8.dp),
                            ) {
                                FluentText("关闭", style = FluentTheme.typography.bodyStrong, color = colors.onAccent)
                            }
                        } else {
                            FluentStandardButton(
                                onClick = actions.onDisableLyricWordAnimation,
                                modifier = chipMod,
                                contentPadding = PaddingValues(vertical = 8.dp),
                            ) {
                                FluentText("关闭", style = FluentTheme.typography.body, color = colors.textSecondary)
                            }
                        }
                    }
                    FluentText(
                        text = when {
                            state.lyricWordSweepEnabled && state.lyricWordFloatEnabled -> "已同时开启逐字扫光与逐字浮起"
                            state.lyricWordSweepEnabled -> "仅开启逐字扫光"
                            state.lyricWordFloatEnabled -> "仅开启逐字浮起"
                            else -> "已关闭逐字扫光与浮起动画"
                        },
                        style = FluentTheme.typography.badge,
                        color = colors.textSecondary,
                    )
                    Spacer(Modifier.height(2.dp))
                    FluentText("封面收藏手势", style = FluentTheme.typography.caption, color = colors.textSecondary)
                    FluentPivotTabs(
                        tabs = listOf("长按（0ms 瞬切）", "双击（165ms）"),
                        selectedIndex = if (state.coverDoubleTapFavorite) 1 else 0,
                        onSelect = { actions.onSetCoverDoubleTapFavorite(it == 1) },
                    )
                    FluentText(
                        text = if (state.coverDoubleTapFavorite) {
                            "支持双击或长按封面收藏；单击等待 165ms 判定后切换歌词"
                        } else {
                            "长按封面收藏/取消收藏；单击封面 0ms 零延迟切换歌词"
                        },
                        style = FluentTheme.typography.badge,
                        color = colors.textSecondary,
                    )
                }
            }
        }

        // LyricKt rendering toggles
        FluentCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxWidth()) {
                SwitchSettingRow(
                    title = "显示译文",
                    subtitle = "同时呈现歌词双语翻译行",
                    checked = state.showTranslation,
                    onCheckedChange = actions.onSetShowTranslation,
                )
                FluentDivider()
                SwitchSettingRow(
                    title = "显示注音 / 罗马音",
                    subtitle = "在原文上方展示假名、拼音或罗马字",
                    checked = state.showPronunciation,
                    onCheckedChange = actions.onSetShowPronunciation,
                )
                FluentDivider()
                SwitchSettingRow(
                    title = "音译 / 注音作为主行",
                    subtitle = "将逐字读音为主显示，原文作为小字辅助",
                    checked = state.lyricPronunciationAsPrimary,
                    onCheckedChange = actions.onSetLyricPronunciationAsPrimary,
                )
                FluentDivider()
                SwitchSettingRow(
                    title = "景深模糊",
                    subtitle = "非当前歌词行应用渐进式距离模糊",
                    checked = state.distanceBlur,
                    onCheckedChange = actions.onSetDistanceBlur,
                )
                FluentDivider()
                SwitchSettingRow(
                    title = "轻量渲染模式",
                    subtitle = "关闭光晕与复杂混合，适合省电与低配机型",
                    checked = state.lightweightMode,
                    onCheckedChange = actions.onSetLightweightMode,
                )
            }
        }

        FluentCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    FluentText("状态栏 / 桌面歌词供数", style = FluentTheme.typography.bodyStrong, color = colors.textPrimary)
                    FluentText(
                        text = "向外部状态栏歌词插件广播当前焦点歌词行（全部默认关闭）",
                        style = FluentTheme.typography.caption,
                        color = colors.textSecondary,
                    )
                }
                FluentDivider()
                SwitchSettingRow(
                    title = "Flyme 状态栏歌词",
                    subtitle = "通过通知 ticker 标志输出当前歌词",
                    checked = state.statusBarLyricConfig.flymeEnabled,
                    onCheckedChange = { on -> actions.onUpdateStatusBarLyricConfig { it.copy(flymeEnabled = on) } },
                )
                FluentDivider()
                SwitchSettingRow(
                    title = "ColorOS 状态栏歌词",
                    subtitle = "发送 com.oplus.melody 歌词更新广播",
                    checked = state.statusBarLyricConfig.colorOsEnabled,
                    onCheckedChange = { on -> actions.onUpdateStatusBarLyricConfig { it.copy(colorOsEnabled = on) } },
                )
                FluentDivider()
                SwitchSettingRow(
                    title = "SuperLyric 协议",
                    subtitle = "发送 com.hchen.superlyric 歌词数据广播",
                    checked = state.statusBarLyricConfig.superLyricEnabled,
                    onCheckedChange = { on -> actions.onUpdateStatusBarLyricConfig { it.copy(superLyricEnabled = on) } },
                )
                FluentDivider()
                SwitchSettingRow(
                    title = "Lyricon Provider 协议",
                    subtitle = "发送 io.github.proify.lyricon 歌词更新广播",
                    checked = state.statusBarLyricConfig.lyriconEnabled,
                    onCheckedChange = { on -> actions.onUpdateStatusBarLyricConfig { it.copy(lyriconEnabled = on) } },
                )
            }
        }

        // Folia online matching & enhancement
        FluentCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxWidth()) {
                SwitchSettingRow(
                    title = "无词自动在线匹配",
                    subtitle = "本地无歌词时按优先级检索，同源选评分最高者",
                    checked = state.autoFetchOnlineLyrics,
                    onCheckedChange = actions.onSetAutoFetchOnlineLyrics,
                )
                FluentDivider()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FluentText(
                            text = "默认在线歌词源优先级",
                            style = FluentTheme.typography.bodyStrong,
                            color = colors.textPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        FluentStandardButton(
                            onClick = actions.onResetLyricSourcePriority,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        ) {
                            FluentText("恢复默认", style = FluentTheme.typography.badge, color = colors.textPrimary)
                        }
                    }
                    state.lyricSourcePriority.forEachIndexed { idx, source ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            FluentText(
                                text = "${idx + 1}. ${source.label}",
                                style = FluentTheme.typography.caption,
                                color = colors.textPrimary,
                                modifier = Modifier.weight(1f),
                            )
                            FluentSubtleIconButton(
                                onClick = { actions.onMoveLyricSourcePriority(source, -1) },
                                enabled = idx > 0,
                                imageVector = FluentIcons.ArrowUp,
                                contentDescription = "上移",
                                tint = if (idx > 0) colors.textPrimary else colors.textTertiary,
                                size = 28.dp,
                                iconSize = 14.dp,
                            )
                            FluentSubtleIconButton(
                                onClick = { actions.onMoveLyricSourcePriority(source, 1) },
                                enabled = idx < state.lyricSourcePriority.lastIndex,
                                imageVector = FluentIcons.ArrowDown,
                                contentDescription = "下移",
                                tint = if (idx < state.lyricSourcePriority.lastIndex) colors.textPrimary else colors.textTertiary,
                                size = 28.dp,
                                iconSize = 14.dp,
                            )
                        }
                    }
                }
                FluentDivider()
                SwitchSettingRow(
                    title = "LRC 伪逐字时间轴",
                    subtitle = "将逐行 LRC 拆分为平滑的逐字/逐词扫光效果",
                    checked = state.enablePseudoWord,
                    onCheckedChange = actions.onSetEnablePseudoWord,
                )
                AnimatedVisibility(
                    visible = state.enablePseudoWord,
                    enter = expandVertically(tween(motionProfile.enterDurationMs, easing = motionProfile.enterSpatial)) +
                        fadeIn(tween(motionProfile.enterDurationMs, easing = motionProfile.enterOpacity)),
                    exit = shrinkVertically(tween(motionProfile.exitDurationMs, easing = motionProfile.exit)) +
                        fadeOut(tween(motionProfile.exitDurationMs, easing = motionProfile.exit)),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        FluentText("伪逐字切分粒度", style = FluentTheme.typography.caption, color = colors.textSecondary)
                        val granularities = listOf(
                            PseudoWordGranularity.CJK to "CJK 逐字 + 西文词",
                            PseudoWordGranularity.GRAPHEME to "全部逐字素",
                        )
                        val currentIdx = granularities.indexOfFirst { it.first == state.pseudoWordGranularity }.coerceAtLeast(0)
                        FluentPivotTabs(
                            tabs = granularities.map { it.second },
                            selectedIndex = currentIdx,
                            onSelect = { actions.onSetPseudoWordGranularity(granularities[it].first) },
                        )
                    }
                }
                FluentDivider()
                SwitchSettingRow(
                    title = "CJK 语义断行保护",
                    subtitle = "避免行首标点与中文短语被生硬拆分",
                    checked = state.enableCjkSemanticLayout,
                    onCheckedChange = actions.onSetEnableCjkSemanticLayout,
                )
            }
        }
    }
}

@Composable
private fun MotionCurveDemoBox(preset: MotionCurvePreset) {
    val colors = FluentTheme.colors
    val profile = preset.profile()
    val progress = remember { Animatable(0f) }
    var replayKey by remember { mutableIntStateOf(0) }

    LaunchedEffect(preset, replayKey) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = profile.drawerEnterDurationMs + 180, easing = profile.enterSpatial),
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(colors.controlFill)
            .border(1.dp, colors.controlStroke, RoundedCornerShape(6.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FluentText("曲线实时演示（${preset.label}）", style = FluentTheme.typography.badge, color = colors.textSecondary)
            FluentStandardButton(
                onClick = { replayKey++ },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 3.dp),
            ) {
                FluentText("重播", style = FluentTheme.typography.badge, color = colors.accent)
            }
        }
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(22.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            val travel = maxWidth - 28.dp
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(colors.textPrimary.copy(alpha = 0.12f)),
            )
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        val px = travel.toPx() * progress.value
                        translationX = px
                        val s = 0.85f + 0.15f * progress.value
                        scaleX = s
                        scaleY = s
                    }
                    .size(width = 28.dp, height = 12.dp)
                    .clip(CircleShape)
                    .background(colors.accent),
            )
        }
    }
}

@Composable
private fun PlaybackStorageSection(
    state: PlayerUiState,
    actions: SettingsActions,
) {
    val colors = FluentTheme.colors
    val usage = state.storageUsage
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        FluentCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { actions.onOpenListeningStats() }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        FluentText("听歌统计", style = FluentTheme.typography.bodyStrong, color = colors.textPrimary)
                        FluentText(
                            text = "本地累计 ${state.listeningStats.totalPlayCount} 次播放 · ${state.listeningStats.totalDurationMs / 60_000L} 分钟（含在线排行）",
                            style = FluentTheme.typography.caption,
                            color = colors.textSecondary,
                        )
                    }
                    FluentIcon(imageVector = FluentIcons.ChevronRight, contentDescription = null, tint = colors.textTertiary, modifier = Modifier.size(16.dp))
                }
                FluentDivider()
                SwitchSettingRow(
                    title = "保存上一次的播放进度",
                    subtitle = "退出或切后台时保存队列、倍速与播放位置，下次启动自动恢复",
                    checked = state.rememberPlaybackProgress,
                    onCheckedChange = actions.onSetRememberPlaybackProgress,
                )
            }
        }

        FluentCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        FluentText("已下载歌曲（离线播放）", style = FluentTheme.typography.bodyStrong, color = colors.textPrimary)
                        FluentText(
                            text = "${usage.downloadsCount} 首 · ${formatFileSize(usage.downloadsBytes)}",
                            style = FluentTheme.typography.caption,
                            color = colors.textSecondary,
                        )
                    }
                    FluentAccentButton(
                        onClick = actions.onOpenDownloads,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        FluentText("管理下载", style = FluentTheme.typography.caption, color = colors.onAccent)
                    }
                }
                FluentDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        FluentText("音频与临时缓存", style = FluentTheme.typography.bodyStrong, color = colors.textPrimary)
                        FluentText(
                            text = "当前占用 ${formatFileSize(usage.audioCacheBytes)}",
                            style = FluentTheme.typography.caption,
                            color = colors.textSecondary,
                        )
                    }
                    FluentStandardButton(
                        onClick = actions.onClearAudioCache,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        FluentText("清理", style = FluentTheme.typography.caption, color = colors.textPrimary)
                    }
                }
                FluentDivider()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val limitOptions = listOf(128 to "128M", 256 to "256M", 512 to "512M", 1024 to "1G", 2048 to "2G", 0 to "不限")
                    val currentLabel = limitOptions.firstOrNull { it.first == state.audioCacheLimitMb }?.second
                        ?: if (state.audioCacheLimitMb <= 0) "不限" else "${state.audioCacheLimitMb}M"
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FluentText("音频缓存大小上限", style = FluentTheme.typography.bodyStrong, color = colors.textPrimary)
                        FluentText(currentLabel, style = FluentTheme.typography.badge, color = colors.accent)
                    }
                    FluentPivotTabs(
                        tabs = limitOptions.map { it.second },
                        selectedIndex = limitOptions.indexOfFirst { it.first == state.audioCacheLimitMb }.coerceAtLeast(2),
                        onSelect = { actions.onSetAudioCacheLimitMb(limitOptions[it].first) },
                    )
                }
                FluentDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        FluentText("封面图片缓存", style = FluentTheme.typography.bodyStrong, color = colors.textPrimary)
                        FluentText(
                            text = "当前占用 ${formatFileSize(usage.imageCacheBytes)}",
                            style = FluentTheme.typography.caption,
                            color = colors.textSecondary,
                        )
                    }
                    FluentStandardButton(
                        onClick = actions.onClearImageCache,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        FluentText("清理", style = FluentTheme.typography.caption, color = colors.textPrimary)
                    }
                }
                FluentDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        FluentText("在线歌词磁盘缓存", style = FluentTheme.typography.bodyStrong, color = colors.textPrimary)
                        FluentText(
                            text = "已缓存 ${state.onlineLyricCacheCount} 首 · ${formatFileSize(usage.lyricCacheBytes)}",
                            style = FluentTheme.typography.caption,
                            color = colors.textSecondary,
                        )
                    }
                    FluentStandardButton(
                        onClick = actions.onClearOnlineLyricCache,
                        enabled = state.onlineLyricCacheCount > 0,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        FluentText(
                            text = "清空缓存",
                            style = FluentTheme.typography.caption,
                            color = if (state.onlineLyricCacheCount > 0) colors.textPrimary else colors.textTertiary,
                        )
                    }
                }
                FluentDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        FluentText("本地最近播放记录", style = FluentTheme.typography.bodyStrong, color = colors.textPrimary)
                        FluentText(
                            text = "共 ${state.localHistory.size} 条本地记录",
                            style = FluentTheme.typography.caption,
                            color = colors.textSecondary,
                        )
                    }
                    FluentStandardButton(
                        onClick = actions.onClearLocalHistory,
                        enabled = state.localHistory.isNotEmpty(),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        FluentText(
                            text = "清空历史",
                            style = FluentTheme.typography.caption,
                            color = if (state.localHistory.isNotEmpty()) colors.danger else colors.textTertiary,
                        )
                    }
                }
                FluentDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        FluentText("本地听歌统计记录", style = FluentTheme.typography.bodyStrong, color = colors.textPrimary)
                        FluentText(
                            text = "累计 ${state.listeningStats.totalPlayCount} 次播放 · ${state.listeningStats.totalDurationMs / 60_000L} 分钟",
                            style = FluentTheme.typography.caption,
                            color = colors.textSecondary,
                        )
                    }
                    FluentStandardButton(
                        onClick = actions.onClearLocalListeningStats,
                        enabled = state.listeningStats.totalPlayCount > 0,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        FluentText(
                            text = "清空统计",
                            style = FluentTheme.typography.caption,
                            color = if (state.listeningStats.totalPlayCount > 0) colors.danger else colors.textTertiary,
                        )
                    }
                }
            }
        }

        FluentCard(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    FluentText("数据迁移备份", style = FluentTheme.typography.bodyStrong, color = colors.textPrimary)
                    FluentText(
                        text = "导出或恢复登录态、本地歌单、收听统计、播放队列及已下载歌曲副本（签名切换重装前推荐导出）",
                        style = FluentTheme.typography.caption,
                        color = colors.textSecondary,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FluentAccentButton(
                        onClick = actions.onExportBackup,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    ) {
                        FluentText("导出备份 zip", style = FluentTheme.typography.caption, color = colors.onAccent, maxLines = 1, softWrap = false)
                    }
                    FluentStandardButton(
                        onClick = actions.onImportBackup,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    ) {
                        FluentText("导入备份 zip", style = FluentTheme.typography.caption, color = colors.textPrimary, maxLines = 1, softWrap = false)
                    }
                }
            }
        }
    }
}

private val PluginSchemaJson = kotlinx.serialization.json.Json {
    ignoreUnknownKeys = true
    isLenient = true
}

private fun pluginAccountSchemaKeys(plugin: ScriptSourceRecord): List<String> {
    if (plugin.settingsSchemaJson.isBlank() || plugin.settingsSchemaJson == "[]") return emptyList()
    return runCatching {
        val arr = PluginSchemaJson.parseToJsonElement(plugin.settingsSchemaJson) as? kotlinx.serialization.json.JsonArray
        arr?.mapNotNull { el ->
            val obj = el as? kotlinx.serialization.json.JsonObject ?: return@mapNotNull null
            (obj["key"] as? kotlinx.serialization.json.JsonPrimitive)?.content
        }.orEmpty()
    }.getOrDefault(emptyList())
}

@Composable
private fun PluginManagementSection(
    state: PlayerUiState,
    actions: SettingsActions,
) {
    val colors = FluentTheme.colors
    var editingPlugin by remember { mutableStateOf<ScriptSourceRecord?>(null) }
    var mygoRepoInput by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        FluentCard(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        FluentText("安装与导入插件", style = FluentTheme.typography.bodyStrong, color = colors.textPrimary)
                        FluentText(
                            text = "兼容 egoist/mygo-music (.zip / GitHub)、LX 自定义音源与 MusicFree CommonJS（QuickJS 隔离进程）",
                            style = FluentTheme.typography.caption,
                            color = colors.textSecondary,
                        )
                    }
                    FluentStandardButton(
                        onClick = actions.onImportScriptSource,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        FluentText("导入 JS/ZIP", style = FluentTheme.typography.caption, color = colors.textPrimary, maxLines = 1, softWrap = false)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FluentTextField(
                        value = mygoRepoInput,
                        onValueChange = { mygoRepoInput = it },
                        placeholder = "owner/repo 或 mygo-music://install-plugin?repo=...",
                        modifier = Modifier.weight(1f),
                    )
                    FluentAccentButton(
                        onClick = {
                            if (mygoRepoInput.isNotBlank()) {
                                actions.onInstallMyGoPluginFromRepo(mygoRepoInput)
                                mygoRepoInput = ""
                            }
                        },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                    ) {
                        FluentText("安装", style = FluentTheme.typography.caption, color = colors.onAccent, maxLines = 1)
                    }
                }
            }
        }

        FluentCard(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FluentText("已安装插件", style = FluentTheme.typography.bodyStrong, color = colors.textPrimary)
                    FluentBadge(
                        text = "${state.scriptSources.count { it.enabled }} / ${state.scriptSources.size} 已启用",
                        containerColor = colors.accentContainer,
                        contentColor = colors.accent,
                    )
                }
                if (state.scriptSources.isEmpty()) {
                    FluentText(
                        text = "尚未导入任何第三方脚本音源；启用后可在「网易云 → 搜索」顶部切换插件直接搜索并播放，失败时按优先级自动回退。",
                        style = FluentTheme.typography.caption,
                        color = colors.textTertiary,
                    )
                } else {
                    state.scriptSources.forEachIndexed { idx, src ->
                        FluentDivider()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                FluentText(
                                    text = "${src.name} · ${src.format.label}",
                                    style = FluentTheme.typography.caption,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                FluentText(
                                    text = "v${src.version} · SHA-256: ${src.sha256.take(12)}… · 域名: ${src.allowedDomains.ifEmpty { listOf("无") }.joinToString(", ")}",
                                    style = FluentTheme.typography.badge,
                                    color = colors.textTertiary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (pluginAccountSchemaKeys(src).isNotEmpty()) {
                                FluentStandardButton(
                                    onClick = { editingPlugin = src },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                ) {
                                    FluentText("设置", style = FluentTheme.typography.badge, color = colors.textPrimary)
                                }
                            }
                            FluentStandardButton(
                                onClick = { actions.onTestScriptSource(src.id) },
                                enabled = src.enabled,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            ) {
                                FluentText("测试", style = FluentTheme.typography.badge, color = if (src.enabled) colors.accent else colors.textTertiary)
                            }
                            if (idx > 0) {
                                FluentStandardButton(
                                    onClick = { actions.onMoveScriptSourceUp(src.id) },
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                                ) {
                                    FluentText("↑", style = FluentTheme.typography.badge, color = colors.textPrimary)
                                }
                            }
                            FluentToggleSwitch(
                                checked = src.enabled,
                                onCheckedChange = { actions.onToggleScriptSource(src.id, it) },
                            )
                            FluentStandardButton(
                                onClick = { actions.onRemoveScriptSource(src.id) },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            ) {
                                FluentText("删", style = FluentTheme.typography.badge, color = colors.danger)
                            }
                        }
                    }
                    FluentText(
                        text = "提示：若插件需要 Cookie、Token 或 API Key，可在「账户管理 → 插件账户管理」或上方「设置」中集中维护。",
                        style = FluentTheme.typography.badge,
                        color = colors.textSecondary,
                    )
                }
            }
        }
    }

    FluentPluginSettingsSheet(
        plugin = editingPlugin,
        onSave = actions.onUpdateScriptSourceSettings,
        onDismiss = { editingPlugin = null },
    )
}

@Composable
private fun AccountManagementSection(
    state: PlayerUiState,
    actions: SettingsActions,
    onOpenPluginsPage: () -> Unit,
) {
    val colors = FluentTheme.colors
    val motionProfile = LocalMotionCurvePreset.current.profile()
    var serverInput by remember(state.ncmServerUrl) { mutableStateOf(state.ncmServerUrl) }
    var useExternal by remember(state.ncmUseExternalServer) { mutableStateOf(state.ncmUseExternalServer) }
    var editingPlugin by remember { mutableStateOf<ScriptSourceRecord?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Card 1: Built-in NetEase account with VIP source directly underneath main account
        FluentCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(colors.accentContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        FluentIcon(FluentIcons.Cloud, null, tint = colors.accent, modifier = Modifier.size(18.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        FluentText(
                            text = state.ncmAccount?.nickname ?: "未登录（游客模式）",
                            style = FluentTheme.typography.bodyStrong,
                            color = colors.textPrimary,
                        )
                        FluentText(
                            text = if (state.ncmAccount != null) "网易云主账号 · 已登录，支持每日推荐与我的歌单"
                            else "登录后可同步歌单并获取更高音质",
                            style = FluentTheme.typography.caption,
                            color = colors.textSecondary,
                        )
                    }
                    if (state.ncmAccount != null) {
                        FluentStandardButton(
                            onClick = actions.onLogoutNcm,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        ) {
                            FluentText("退出", style = FluentTheme.typography.caption, color = colors.danger)
                        }
                    } else {
                        FluentAccentButton(
                            onClick = actions.onOpenNcmLogin,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            FluentText("登录", style = FluentTheme.typography.caption, color = colors.onAccent)
                        }
                    }
                }
                FluentDivider()
                // VIP source account directly underneath main account
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        FluentText(
                            text = state.ncmVipAccount?.let {
                                if (it.isVip) "VIP 音源：${it.nickname} · VIP" else "VIP 音源：${it.nickname}（非 VIP）"
                            } ?: "VIP 音源账号：未绑定",
                            style = FluentTheme.typography.bodyStrong,
                            color = colors.textPrimary,
                        )
                        FluentText(
                            text = if (state.sharedVipMode) {
                                if (state.ncmVipAccount != null) "已启用分流：仅 getSongUrl 使用该账号 Cookie"
                                else "开启共享模式后请绑定带 VIP 的网易云账号"
                            } else "关闭共享模式时使用主账号获取播放链接",
                            style = FluentTheme.typography.caption,
                            color = colors.textSecondary,
                        )
                    }
                    if (state.ncmVipAccount != null) {
                        FluentStandardButton(
                            onClick = actions.onLogoutVipAccount,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        ) {
                            FluentText("解绑", style = FluentTheme.typography.caption, color = colors.danger)
                        }
                    } else {
                        FluentAccentButton(
                            onClick = actions.onOpenVipLogin,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            FluentText("绑定 VIP", style = FluentTheme.typography.caption, color = colors.onAccent)
                        }
                    }
                }
                SwitchSettingRow(
                    title = "共享模式（分离记录与 VIP 播放）",
                    subtitle = "听歌记录与收藏留在主账号或本地，仅音频流取链使用 VIP 账号",
                    checked = state.sharedVipMode,
                    onCheckedChange = actions.onSetSharedVipMode,
                )
                FluentDivider()
                SwitchSettingRow(
                    title = "无痕模式（私人聆听）",
                    subtitle = "网易云走匿名通道、不写缓存与进度、禁止后台预览",
                    checked = state.incognitoMode,
                    onCheckedChange = actions.onSetIncognitoMode,
                )
                FluentDivider()
                SwitchSettingRow(
                    title = "置顶本地收藏替换为账号收藏",
                    subtitle = "登录后将「我的歌单」顶部本地收藏替换为「我喜欢的音乐」，并自动隐藏列表重复项",
                    checked = state.replacePinnedFavoritesWithAccount,
                    onCheckedChange = actions.onSetReplacePinnedFavoritesWithAccount,
                )
                FluentDivider()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FluentText("在线播放音质", style = FluentTheme.typography.bodyStrong, color = colors.textPrimary)
                    val qualities = NcmAudioQuality.entries
                FluentPivotTabs(
                    tabs = qualities.map { q ->
                        when (q) {
                            NcmAudioQuality.STANDARD -> "标准"
                            NcmAudioQuality.HIGHER -> "较高"
                            NcmAudioQuality.EXHIGH -> "极高"
                            NcmAudioQuality.LOSSLESS -> "无损"
                            NcmAudioQuality.HIRES -> "Hi-Res"
                        }
                    },
                    selectedIndex = qualities.indexOf(state.ncmAudioQuality).coerceAtLeast(0),
                    onSelect = { actions.onSetNcmAudioQuality(qualities[it]) },
                )
                }
                FluentDivider()
                SwitchSettingRow(
                    title = "使用自建 ncm-server",
                    subtitle = "关闭时使用内置 ncm-api-rs 协议直连网易云",
                    checked = useExternal,
                    onCheckedChange = {
                        useExternal = it
                        if (!it) actions.onSetNcmServerConfig(false, serverInput, state.ncmTrustLanServer)
                    },
                )
                AnimatedVisibility(
                    visible = useExternal,
                    enter = expandVertically(tween(motionProfile.enterDurationMs, easing = motionProfile.enterSpatial)) +
                        fadeIn(tween(motionProfile.enterDurationMs, easing = motionProfile.enterOpacity)),
                    exit = shrinkVertically(tween(motionProfile.exitDurationMs, easing = motionProfile.exit)) +
                        fadeOut(tween(motionProfile.exitDurationMs, easing = motionProfile.exit)),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            FluentTextField(
                                value = serverInput,
                                onValueChange = { serverInput = it },
                                placeholder = "https://ncm.example.com",
                                leadingIcon = FluentIcons.Info,
                                modifier = Modifier.weight(1f),
                            )
                            FluentAccentButton(
                                onClick = { actions.onSetNcmServerConfig(true, serverInput, state.ncmTrustLanServer) },
                                enabled = serverInput.isNotBlank(),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 9.dp),
                            ) {
                                FluentText("保存", style = FluentTheme.typography.caption, color = colors.onAccent)
                            }
                        }
                        SwitchSettingRow(
                            title = "信任局域网自建服务器",
                            subtitle = "默认拦截内网/本机地址；开启后仍强制使用 HTTPS",
                            checked = state.ncmTrustLanServer,
                            onCheckedChange = actions.onSetNcmTrustLanServer,
                        )
                    }
                }
            }
        }

        // Card 2: Installed plugin accounts / credentials management
        FluentCard(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        FluentText("插件账户管理", style = FluentTheme.typography.bodyStrong, color = colors.textPrimary)
                        FluentText(
                            text = "集中管理已安装插件的 Cookie、Token、API Key 等鉴权信息",
                            style = FluentTheme.typography.caption,
                            color = colors.textSecondary,
                        )
                    }
                    FluentStandardButton(
                        onClick = onOpenPluginsPage,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        FluentText("插件管理", style = FluentTheme.typography.caption, color = colors.textPrimary)
                    }
                }
                if (state.scriptSources.isEmpty()) {
                    FluentText(
                        text = "当前未安装任何音源插件。安装后可在此直接配置各插件的登录态与密钥。",
                        style = FluentTheme.typography.badge,
                        color = colors.textTertiary,
                    )
                } else {
                    state.scriptSources.forEach { src ->
                        val keys = pluginAccountSchemaKeys(src)
                        val filled = keys.count { !src.settingsValues[it].isNullOrBlank() }
                        val statusText = when {
                            keys.isEmpty() -> "免登录 / 无账户字段"
                            filled == 0 -> "未配置（0/${keys.size}）"
                            else -> "已配置 $filled/${keys.size} 项"
                        }
                        FluentDivider()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                FluentText(
                                    text = src.name,
                                    style = FluentTheme.typography.bodyStrong,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                FluentText(
                                    text = "${src.format.label} · $statusText",
                                    style = FluentTheme.typography.badge,
                                    color = if (filled > 0) colors.accent else colors.textSecondary,
                                    maxLines = 1,
                                )
                            }
                            if (keys.isNotEmpty()) {
                                FluentAccentButton(
                                    onClick = { editingPlugin = src },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                ) {
                                    FluentText("配置账户", style = FluentTheme.typography.caption, color = colors.onAccent)
                                }
                            } else {
                                FluentBadge("免登录")
                            }
                        }
                    }
                }
            }
        }
    }

    FluentPluginSettingsSheet(
        plugin = editingPlugin,
        onSave = actions.onUpdateScriptSourceSettings,
        onDismiss = { editingPlugin = null },
    )
}

@Composable
private fun AboutSection(
    state: PlayerUiState,
    actions: SettingsActions,
) {
    val colors = FluentTheme.colors
    val context = LocalContext.current
    val isPreview = LocalInspectionMode.current
    val update = state.appUpdate
    val motionProfile = LocalMotionCurvePreset.current.profile()
    var repoInput by remember(update.githubRepo) { mutableStateOf(update.githubRepo) }
    var mirrorInput by remember(update.customMirrorPrefix) { mutableStateOf(update.customMirrorPrefix) }
    var showOpenSourceInfoBar by remember { mutableStateOf(true) }

    var hasLogs by remember {
        mutableStateOf(
            if (isPreview) false else runCatching { CrashLogStore.hasAnyLogs(context) }.getOrDefault(false),
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (showOpenSourceInfoBar) {
            FluentInfoBar(
                message = "FluentLyric是开源免费的软件（AGPL-3.0-only），仓库地址：https://github.com/${update.githubRepo}。请勿轻信任何付费代装或二次打包版本。",
                onDismiss = { showOpenSourceInfoBar = false },
            )
        }
        FluentAboutPageContent(
            versionName = update.currentVersionName,
            versionCode = update.currentVersionCode,
            onOpenRepo = { ApkUpdateInstaller.openExternalUrl(context, "https://github.com/${update.githubRepo}") },
            onOpenReleases = { ApkUpdateInstaller.openExternalUrl(context, "https://github.com/${update.githubRepo}/releases") },
            onOpenIssues = { ApkUpdateInstaller.openExternalUrl(context, "https://github.com/${update.githubRepo}/issues") },
            onOpenDiagnostics = actions.onOpenErrorLogSheet,
            onOpenSafeMode = { context.startActivity(Intent(context, CrashSafeModeActivity::class.java)) },
            errorLogSection = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        FluentText("报错日志与安全模式", style = FluentTheme.typography.bodyStrong, color = colors.textPrimary)
                        FluentText(
                            text = if (hasLogs) "检测到已保存的报错或崩溃记录，可查看并复制" else "全局崩溃捕获已启用（当前无异常记录）",
                            style = FluentTheme.typography.caption,
                            color = colors.textSecondary,
                        )
                    }
                    FluentBadge(
                        text = if (hasLogs) "有记录" else "正常",
                        containerColor = if (hasLogs) colors.danger.copy(alpha = 0.14f) else colors.accentContainer,
                        contentColor = if (hasLogs) colors.danger else colors.accent,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FluentAccentButton(
                        onClick = actions.onOpenErrorLogSheet,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    ) {
                        FluentText("查看 / 复制日志", style = FluentTheme.typography.caption, color = colors.onAccent, maxLines = 1, softWrap = false)
                    }
                    FluentStandardButton(
                        onClick = {
                            context.startActivity(Intent(context, CrashSafeModeActivity::class.java))
                        },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    ) {
                        FluentText("进入安全模式", style = FluentTheme.typography.caption, color = colors.textPrimary, maxLines = 1, softWrap = false)
                    }
                }
            },
        )
        FluentCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        FluentText(
                            text = "GitHub 软件更新 · v${update.currentVersionName} (${update.currentVersionCode})",
                            style = FluentTheme.typography.bodyStrong,
                            color = colors.textPrimary,
                        )
                        val statusText = when (update.status) {
                            UpdateStatus.CHECKING -> "正在检查 GitHub Releases…"
                            UpdateStatus.UPDATE_AVAILABLE -> "发现新版本 ${update.latestRelease?.tagName.orEmpty()}"
                            UpdateStatus.UP_TO_DATE -> "当前已是最新版本"
                            UpdateStatus.DOWNLOADING -> "正在下载更新 ${(update.downloadProgress * 100f).toInt()}%"
                            UpdateStatus.READY_TO_INSTALL -> "安装包已下载完成，等待安装"
                            UpdateStatus.ERROR -> update.errorMessage ?: "检查更新失败"
                            UpdateStatus.IDLE -> "渠道：${update.updateChannel.label} · 更新源：${update.githubRepo}"
                        }
                        FluentText(
                            text = statusText,
                            style = FluentTheme.typography.caption,
                            color = when (update.status) {
                                UpdateStatus.UPDATE_AVAILABLE, UpdateStatus.READY_TO_INSTALL -> colors.accent
                                UpdateStatus.ERROR -> colors.danger
                                else -> colors.textSecondary
                            },
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    when (update.status) {
                        UpdateStatus.UPDATE_AVAILABLE -> FluentAccentButton(
                            onClick = actions.onOpenUpdateDialog,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            FluentText("查看新版本", style = FluentTheme.typography.caption, color = colors.onAccent)
                        }
                        UpdateStatus.DOWNLOADING -> FluentStandardButton(
                            onClick = actions.onOpenUpdateDialog,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            FluentText("查看进度", style = FluentTheme.typography.caption, color = colors.textPrimary)
                        }
                        UpdateStatus.READY_TO_INSTALL -> FluentAccentButton(
                            onClick = { actions.onInstallDownloadedUpdate(context) },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            FluentText("立即安装", style = FluentTheme.typography.caption, color = colors.onAccent)
                        }
                        else -> FluentAccentButton(
                            onClick = { actions.onCheckForAppUpdate(true) },
                            enabled = update.status != UpdateStatus.CHECKING,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            FluentText(
                                text = if (update.status == UpdateStatus.CHECKING) "检查中…" else "检查更新",
                                style = FluentTheme.typography.caption,
                                color = colors.onAccent,
                            )
                        }
                    }
                }
                FluentDivider()
                SwitchSettingRow(
                    title = "启动时自动检查更新",
                    subtitle = "冷启动后静默检查 GitHub Releases 最新版本",
                    checked = update.autoCheckOnStartup,
                    onCheckedChange = actions.onSetUpdateAutoCheck,
                )
                FluentDivider()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FluentText("更新渠道", style = FluentTheme.typography.bodyStrong, color = colors.textPrimary)
                    val channels = UpdateChannel.entries
                    FluentPivotTabs(
                        tabs = channels.map { it.label },
                        selectedIndex = channels.indexOf(update.updateChannel).coerceAtLeast(0),
                        onSelect = { actions.onSetUpdateChannel(channels[it]) },
                    )
                    FluentText(
                        text = update.updateChannel.description,
                        style = FluentTheme.typography.caption,
                        color = colors.textSecondary,
                    )
                    val installedChannel = UpdateChannel.inferFromVersionName(update.currentVersionName)
                    if (update.updateChannel.stabilityRank > installedChannel.stabilityRank) {
                        FluentText(
                            text = "当前已安装 ${installedChannel.label}（v${update.currentVersionName}），切回${update.updateChannel.label}后将在下一个更高版本号的${update.updateChannel.label}发布时自动衔接更新（无需卸载）",
                            style = FluentTheme.typography.badge,
                            color = colors.accent,
                        )
                    }
                }
                FluentDivider()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FluentText("下载通道", style = FluentTheme.typography.bodyStrong, color = colors.textPrimary)
                    val presets = GitHubMirrorPreset.entries
                    FluentPivotTabs(
                        tabs = presets.map { it.label },
                        selectedIndex = presets.indexOf(update.mirrorPreset).coerceAtLeast(0),
                        onSelect = { actions.onSetUpdateMirrorPreset(presets[it]) },
                    )
                    AnimatedVisibility(
                        visible = update.mirrorPreset == GitHubMirrorPreset.CUSTOM,
                        enter = expandVertically(tween(motionProfile.enterDurationMs, easing = motionProfile.enterSpatial)) +
                            fadeIn(tween(motionProfile.enterDurationMs, easing = motionProfile.enterOpacity)),
                        exit = shrinkVertically(tween(motionProfile.exitDurationMs, easing = motionProfile.exit)) +
                            fadeOut(tween(motionProfile.exitDurationMs, easing = motionProfile.exit)),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            FluentTextField(
                                value = mirrorInput,
                                onValueChange = { mirrorInput = it },
                                placeholder = "https://ghfast.top/",
                                leadingIcon = FluentIcons.Cloud,
                                modifier = Modifier.weight(1f),
                            )
                            FluentStandardButton(
                                onClick = { actions.onSetUpdateCustomMirror(mirrorInput) },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 9.dp),
                            ) {
                                FluentText("保存", style = FluentTheme.typography.caption, color = colors.textPrimary)
                            }
                        }
                    }
                }
                FluentDivider()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FluentText("GitHub 更新仓库", style = FluentTheme.typography.bodyStrong, color = colors.textPrimary)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FluentTextField(
                            value = repoInput,
                            onValueChange = { repoInput = it },
                            placeholder = "StoVanil/FluentLyric",
                            leadingIcon = FluentIcons.Info,
                            modifier = Modifier.weight(1f),
                        )
                        FluentStandardButton(
                            onClick = { actions.onSetUpdateGitHubRepo(repoInput) },
                            enabled = repoInput.isNotBlank(),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 9.dp),
                        ) {
                            FluentText("保存", style = FluentTheme.typography.caption, color = colors.textPrimary)
                        }
                        FluentStandardButton(
                            onClick = actions.onResetUpdateGitHubRepo,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 9.dp),
                        ) {
                            FluentText("重置", style = FluentTheme.typography.caption, color = colors.textSecondary)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FluentStandardButton(
                            onClick = {
                                ApkUpdateInstaller.openExternalUrl(
                                    context,
                                    "https://github.com/${update.githubRepo}/releases",
                                )
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                        ) {
                            FluentText("前往 GitHub Releases", style = FluentTheme.typography.caption, color = colors.textPrimary)
                        }
                        FluentStandardButton(
                            onClick = {
                                ApkUpdateInstaller.openExternalUrl(
                                    context,
                                    "https://github.com/${update.githubRepo}",
                                )
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                        ) {
                            FluentText("打开开源仓库", style = FluentTheme.typography.caption, color = colors.textSecondary)
                        }
                    }
                }
            }
        }

        FluentCard(
            modifier = Modifier.fillMaxWidth(),
            onClick = actions.onOpenAbout,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    FluentText("FluentLyric", style = FluentTheme.typography.bodyStrong, color = colors.textPrimary)
                    FluentText(
                        text = "v${BuildConfig.VERSION_NAME} · 官方 Fluent 图标 + ViPER4Android 调音 + GitHub 自动更新 + 开源版",
                        style = FluentTheme.typography.caption,
                        color = colors.textSecondary,
                    )
                }
                FluentIcon(
                    imageVector = FluentIcons.ChevronRight,
                    contentDescription = null,
                    tint = colors.textSecondary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
private fun LyricTuningSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit,
) {
    val colors = FluentTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            FluentText(label, style = FluentTheme.typography.caption, color = colors.textSecondary)
            FluentText(valueText, style = FluentTheme.typography.badge, color = colors.accent)
        }
        FluentSlider(
            value = value.coerceIn(range.start, range.endInclusive),
            valueRange = range,
            onValueChange = onChange,
            onValueChangeFinished = {},
            modifier = Modifier
                .fillMaxWidth()
                .height(24.dp),
        )
    }
}

@Composable
private fun SwitchSettingRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colors = FluentTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            FluentText(title, style = FluentTheme.typography.bodyStrong, color = colors.textPrimary)
            FluentText(subtitle, style = FluentTheme.typography.caption, color = colors.textSecondary)
        }
        FluentWinUiToggleSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}


@Composable
private fun PlayerBackgroundSettingsBlock(
    config: PlayerBackgroundConfig,
    onUpdate: (PlayerBackgroundConfig) -> Unit,
    onResetMode: (PlayerBackgroundMode) -> Unit,
) {
    val colors = FluentTheme.colors
    val modes = PlayerBackgroundMode.entries
    Column(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FluentText("播放背景引擎", style = FluentTheme.typography.bodyStrong, color = colors.textPrimary)
                    FluentBadge(config.mode.label)
                }
                FluentStandardButton(
                    onClick = { onResetMode(config.mode) },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    FluentText("恢复默认", style = FluentTheme.typography.badge, color = colors.textPrimary)
                }
            }
            FluentPivotTabs(
                tabs = modes.map { it.label },
                selectedIndex = modes.indexOf(config.mode).coerceAtLeast(0),
                onSelect = { onUpdate(config.copy(mode = modes[it])) },
            )
            FluentText(
                text = config.mode.description,
                style = FluentTheme.typography.badge,
                color = colors.textSecondary,
            )
        }

        // Directly display the active background engine's parameters underneath
        when (config.mode) {
            PlayerBackgroundMode.HYPER_FLUID -> {
                FluentDivider()
                SwitchSettingRow(
                    title = "动态流体动画",
                    subtitle = "关闭后静止呈现极光帧以节省电量",
                    checked = config.fluidDynamic,
                    onCheckedChange = { onUpdate(config.copy(fluidDynamic = it)) },
                )
                FluentDivider()
                SwitchSettingRow(
                    title = "跟随封面主题色",
                    subtitle = "关闭时使用 OS3 原版深色极光配色",
                    checked = config.fluidFollowCover,
                    onCheckedChange = { onUpdate(config.copy(fluidFollowCover = it)) },
                )
                BgSliderRow("流动速度", "${"%.2f".format(config.fluidSpeed)}x", config.fluidSpeed, 0.25f..2.5f) {
                    onUpdate(config.copy(fluidSpeed = it))
                }
                BgSliderRow("色彩饱和度", "${(config.fluidSaturation * 100).toInt()}%", config.fluidSaturation, 0.5f..1.6f) {
                    onUpdate(config.copy(fluidSaturation = it))
                }
                BgSliderRow("暗角压暗", "${(config.fluidDarken * 100).toInt()}%", config.fluidDarken, 0.05f..0.72f) {
                    onUpdate(config.copy(fluidDarken = it))
                }
            }
            PlayerBackgroundMode.COVER_BLUR -> {
                BgSliderRow("模糊半径", "${config.blurRadiusDp.toInt()} dp", config.blurRadiusDp, 8f..100f) {
                    onUpdate(config.copy(blurRadiusDp = it))
                }
                BgSliderRow("背景压暗", "${(config.blurDarken * 100).toInt()}%", config.blurDarken, 0.08f..0.82f) {
                    onUpdate(config.copy(blurDarken = it))
                }
                BgSliderRow("色彩饱和度", "${(config.blurSaturation * 100).toInt()}%", config.blurSaturation, 0.4f..1.8f) {
                    onUpdate(config.copy(blurSaturation = it))
                }
                FluentDivider()
                SwitchSettingRow(
                    title = "缓慢呼吸缩放",
                    subtitle = "播放时背景封面柔和缩放（1.06×–1.15×）",
                    checked = config.blurBreathing,
                    onCheckedChange = { onUpdate(config.copy(blurBreathing = it)) },
                )
            }
            PlayerBackgroundMode.APPLE_MESH -> {
                BgSliderRow("轨道流速", "${"%.2f".format(config.appleFlowSpeed)}x", config.appleFlowSpeed, 0.2f..2.5f) {
                    onUpdate(config.copy(appleFlowSpeed = it))
                }
                BgSliderRow("网格细分", "${config.appleMeshSubdivision}", config.appleMeshSubdivision.toFloat(), 2f..12f) {
                    onUpdate(config.copy(appleMeshSubdivision = it.toInt().coerceIn(2, 12)))
                }
                BgSliderRow("渲染倍率", "${(config.appleRenderScale * 100).toInt()}%", config.appleRenderScale, 0.25f..1.0f) {
                    onUpdate(config.copy(appleRenderScale = it))
                }
                BgSliderRow("低频律动响应", "${(config.appleLowFreqBeat * 100).toInt()}%", config.appleLowFreqBeat, 0f..1.0f) {
                    onUpdate(config.copy(appleLowFreqBeat = it))
                }
                BgSliderRow("饱和度增强", "${(config.appleSaturation * 100).toInt()}%", config.appleSaturation, 0.5f..1.8f) {
                    onUpdate(config.copy(appleSaturation = it))
                }
                BgSliderRow("暗角压暗", "${(config.appleDarken * 100).toInt()}%", config.appleDarken, 0.05f..0.72f) {
                    onUpdate(config.copy(appleDarken = it))
                }
            }
        }
    }
}

@Composable
private fun BgSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit,
) {
    val colors = FluentTheme.colors
    Column(modifier = Modifier.fillMaxWidth()) {
        FluentDivider(color = colors.divider)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                FluentText(label, style = FluentTheme.typography.bodyStrong.copy(fontSize = 13.sp), color = colors.textPrimary)
                FluentText(valueText, style = FluentTheme.typography.badge, color = colors.accent)
            }
            FluentSlider(
                value = value.coerceIn(range.start, range.endInclusive),
                onValueChange = onChange,
                onValueChangeFinished = onChange,
                valueRange = range,
            )
        }
    }
}
