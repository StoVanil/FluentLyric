package io.github.zennmn.fluentplayer.ui.preview

import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.zennmn.fluentplayer.core.ncm.NcmAlbum
import io.github.zennmn.fluentplayer.core.ncm.NcmAlbumDetail
import io.github.zennmn.fluentplayer.core.ncm.NcmArtist
import io.github.zennmn.fluentplayer.core.ncm.NcmArtistDetail
import io.github.zennmn.fluentplayer.core.ncm.NcmPlaylist
import io.github.zennmn.fluentplayer.core.ncm.NcmSong
import io.github.zennmn.fluentplayer.core.ncm.NcmUserDetail
import io.github.zennmn.fluentplayer.ui.components.AnimatedPlayPauseIcon
import io.github.zennmn.fluentplayer.ui.components.BlurPipeline
import io.github.zennmn.fluentplayer.ui.components.CardRevealOrigin
import io.github.zennmn.fluentplayer.ui.components.DrawerNavEntry
import io.github.zennmn.fluentplayer.ui.components.DrawerSubItem
import io.github.zennmn.fluentplayer.ui.components.FluentAboutPageContent
import io.github.zennmn.fluentplayer.ui.components.FluentAccentButton
import io.github.zennmn.fluentplayer.ui.components.FluentBadge
import io.github.zennmn.fluentplayer.ui.components.FluentCard
import io.github.zennmn.fluentplayer.ui.components.FluentCollapsingHeroHeader
import io.github.zennmn.fluentplayer.ui.components.FluentDivider
import io.github.zennmn.fluentplayer.ui.components.FluentDrawerPaneContent
import io.github.zennmn.fluentplayer.ui.components.FluentIcon
import io.github.zennmn.fluentplayer.ui.components.FluentInfoBar
import io.github.zennmn.fluentplayer.ui.components.FluentMicaBackground
import io.github.zennmn.fluentplayer.ui.components.FluentPadFloatingDrawerPanel
import io.github.zennmn.fluentplayer.ui.components.FluentPivotTabs
import io.github.zennmn.fluentplayer.ui.components.FluentSectionHeader
import io.github.zennmn.fluentplayer.ui.components.FluentSettingsCard
import io.github.zennmn.fluentplayer.ui.components.FluentStandardButton
import io.github.zennmn.fluentplayer.ui.components.FluentSubtleIconButton
import io.github.zennmn.fluentplayer.ui.components.FluentText
import io.github.zennmn.fluentplayer.ui.components.FluentTextField
import io.github.zennmn.fluentplayer.ui.components.FluentWinUiToggleSwitch
import io.github.zennmn.fluentplayer.ui.components.HeroBannerMode
import io.github.zennmn.fluentplayer.ui.components.LiveHeroLyric
import io.github.zennmn.fluentplayer.ui.components.LocalBlurPipeline
import io.github.zennmn.fluentplayer.ui.components.PlayerControlsStyle
import io.github.zennmn.fluentplayer.ui.components.PlayerLayoutStyle
import io.github.zennmn.fluentplayer.ui.components.computeImmersiveWhitePalette
import io.github.zennmn.fluentplayer.ui.screens.AlbumDetailScreen
import io.github.zennmn.fluentplayer.ui.screens.AlbumDetailStyle
import io.github.zennmn.fluentplayer.ui.screens.ArtistDetailScreen
import io.github.zennmn.fluentplayer.ui.screens.MinimalWhiteDotSlider
import io.github.zennmn.fluentplayer.ui.screens.SettingsCategory
import io.github.zennmn.fluentplayer.ui.screens.UserDetailScreen
import io.github.zennmn.fluentplayer.ui.theme.FluentIcons
import io.github.zennmn.fluentplayer.ui.theme.FluentLayoutClass
import io.github.zennmn.fluentplayer.ui.theme.FluentTheme
import io.github.zennmn.fluentplayer.ui.theme.LocalFluentWindowInfo
import io.github.zennmn.fluentplayer.ui.theme.resolveFluentWindowInfo

private fun createOceanPreviewBitmap(): Bitmap {
    val bmp = Bitmap.createBitmap(480, 480, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val bgPaint = Paint().apply {
        shader = LinearGradient(
            0f, 0f, 0f, 480f,
            intArrayOf(0xFF1D4E6E.toInt(), 0xFF0C2E45.toInt(), 0xFF041422.toInt()),
            floatArrayOf(0f, 0.58f, 1f),
            Shader.TileMode.CLAMP,
        )
    }
    canvas.drawRect(0f, 0f, 480f, 480f, bgPaint)
    val ripplePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x3082B9D9
        strokeWidth = 3f
    }
    for (i in 0..12) {
        val y = 40f + i * 32f
        canvas.drawLine(0f, y, 480f, y + (if (i % 2 == 0) 6f else -6f), ripplePaint)
    }
    val boardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFF2F6FA.toInt() }
    canvas.drawRect(240f, 250f, 480f, 266f, boardPaint)
    return bmp
}

@Composable
private fun AllStatesShell(
    dark: Boolean = false,
    content: @Composable (FluentLayoutClass) -> Unit,
) {
    FluentTheme(
        colorSchemeModeIndex = if (dark) 2 else 1,
        accentPresetIndex = 0,
        useArtworkColor = false,
        micaTintEnabled = true,
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val info = resolveFluentWindowInfo(maxWidth.value, maxHeight.value)
            CompositionLocalProvider(
                LocalBlurPipeline provides BlurPipeline.OFF,
                LocalFluentWindowInfo provides info,
            ) {
                FluentMicaBackground {
                    content(info.layoutClass)
                }
            }
        }
    }
}

@Composable
private fun PreviewMiniPlayerOverlay(
    title: String = "SOS",
    subtitle: String = "SZA · 网易云 YRC 逐字",
    isBuffering: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val colors = FluentTheme.colors
    val shape = RoundedCornerShape(FluentTheme.shapes.cardRadius)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (colors.isDark) Color(0xEC24272D) else Color(0xF5FFFFFF))
            .border(1.dp, colors.cardStroke, shape),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.5.dp)
                .background(colors.textPrimary.copy(alpha = 0.08f)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.38f)
                    .height(2.5.dp)
                    .background(colors.accent),
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(FluentTheme.shapes.controlRadius))
                    .background(Brush.linearGradient(listOf(Color(0xFF1D4E6E), Color(0xFF0A2233)))),
                contentAlignment = Alignment.Center,
            ) {
                FluentIcon(FluentIcons.Album, null, tint = Color.White, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                FluentText(title, style = FluentTheme.typography.bodyStrong, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                FluentText(subtitle, style = FluentTheme.typography.caption, color = colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            FluentSubtleIconButton(onClick = {}, imageVector = FluentIcons.Queue, contentDescription = "队列", tint = colors.textSecondary, size = 34.dp, iconSize = 17.dp)
            Spacer(Modifier.width(2.dp))
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(FluentTheme.shapes.controlRadius))
                    .background(colors.accent),
                contentAlignment = Alignment.Center,
            ) {
                AnimatedPlayPauseIcon(
                    isPlaying = true,
                    isLoading = isBuffering,
                    contentDescription = "播放/加载",
                    tint = colors.onAccent,
                    iconSize = 17.dp,
                )
            }
        }
    }
}

@Composable
private fun PreviewUndoBanner(
    message: String = "已从列表移除「Kill Bill」",
    modifier: Modifier = Modifier,
) {
    val colors = FluentTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(FluentTheme.shapes.controlRadius))
            .background(if (colors.isDark) Color(0xEE2C2C2C) else Color(0xF5FFFFFF))
            .border(1.dp, colors.cardStroke, RoundedCornerShape(FluentTheme.shapes.controlRadius))
            .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FluentIcon(FluentIcons.Info, null, tint = colors.accent, modifier = Modifier.size(16.dp))
        FluentText(message, style = FluentTheme.typography.body, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        FluentAccentButton(onClick = {}, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 5.dp)) {
            FluentText("撤销", style = FluentTheme.typography.badge, color = colors.onAccent)
        }
        FluentSubtleIconButton(onClick = {}, imageVector = FluentIcons.Close, contentDescription = "关闭", tint = colors.textSecondary, size = 28.dp, iconSize = 14.dp)
    }
}

@Composable
private fun PreviewSidebarRail(selectedIndex: Int, expanded: Boolean) {
    val colors = FluentTheme.colors
    if (!expanded) {
        Column(
            modifier = Modifier
                .width(64.dp)
                .fillMaxHeight()
                .background(colors.flyoutSurface)
                .padding(vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FluentIcon(FluentIcons.Navigation, "菜单", tint = colors.textPrimary, modifier = Modifier.size(18.dp))
            Spacer(Modifier.height(4.dp))
            listOf(FluentIcons.Library to "曲库", FluentIcons.MusicNote to "网易云", FluentIcons.Settings to "设置").forEachIndexed { idx, (icon, label) ->
                val sel = idx == selectedIndex
                Column(
                    modifier = Modifier
                        .size(width = 50.dp, height = 46.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (sel) colors.accentContainer else Color.Transparent),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    FluentIcon(icon, label, tint = if (sel) colors.accent else colors.textSecondary, modifier = Modifier.size(18.dp))
                    FluentText(label.take(3), style = FluentTheme.typography.badge.copy(fontSize = 10.sp), color = if (sel) colors.accent else colors.textSecondary)
                }
            }
        }
        return
    }
    FluentDrawerPaneContent(
        appName = "FluentLyric",
        versionText = "v2.0.6",
        primaryEntries = listOf(
            DrawerNavEntry("lib", "曲库", FluentIcons.Library, selectedIndex == 0, listOf(DrawerSubItem("all", "全部曲目", selectedIndex == 0) {}), selectedIndex == 0) {},
            DrawerNavEntry("ncm", "网易云", FluentIcons.MusicNote, selectedIndex == 1, listOf(DrawerSubItem("pl", "我的歌单", selectedIndex == 1) {}), selectedIndex == 1) {},
            DrawerNavEntry("set", "设置", FluentIcons.Settings, selectedIndex == 2, SettingsCategory.entries.map { DrawerSubItem(it.id, it.title, selectedIndex == 2 && it == SettingsCategory.PLAYER_UI) {} }, selectedIndex == 2) {},
        ),
        quickEntries = listOf(DrawerNavEntry("q", "播放队列", FluentIcons.Queue, false) {}),
        aboutEntry = DrawerNavEntry("ab", "关于 FluentLyric", FluentIcons.Info, false) {},
        onClose = {},
        modifier = Modifier.width(214.dp).fillMaxHeight(),
    )
}

/**
 * 1. Library with local cover thumbnails + 4s floating Undo banner above MiniPlayer.
 */
@Preview(name = "A1 · 曲库+封面+撤销条-手机竖屏", widthDp = 393, heightDp = 852, showBackground = true)
@Preview(name = "A2 · 曲库+封面+撤销条-手机横屏", widthDp = 852, heightDp = 393, showBackground = true)
@Preview(name = "A3 · 曲库+封面+撤销条-平板竖屏", widthDp = 800, heightDp = 1280, showBackground = true)
@Preview(name = "A4 · 曲库+封面+撤销条-平板横屏", widthDp = 1280, heightDp = 800, showBackground = true)
@Composable
fun PreviewA_LibraryWithArtworkAndUndo() {
    val coverBmp = remember { createOceanPreviewBitmap() }
    AllStatesShell(dark = false) { layoutClass ->
        val colors = FluentTheme.colors
        val isTablet = layoutClass == FluentLayoutClass.TABLET_LANDSCAPE || layoutClass == FluentLayoutClass.TABLET_PORTRAIT
        val isPhoneLand = layoutClass == FluentLayoutClass.PHONE_LANDSCAPE
        val cols = when (layoutClass) {
            FluentLayoutClass.TABLET_LANDSCAPE -> 3
            FluentLayoutClass.COMPACT_PORTRAIT -> 1
            else -> 2
        }
        val tracks = listOf(
            Triple("SOS", "SZA · FLAC 48kHz", true),
            Triple("Kill Bill", "SZA · Hi-Res 96kHz", false),
            Triple("Snooze", "SZA · FLAC 44.1kHz", false),
            Triple("Blind", "SZA · MP3 320k", false),
            Triple("余白を抱えてる", "thom · YRC 逐字", false),
            Triple("夜航星", "不才 · FLAC 48kHz", false),
        )
        Box(modifier = Modifier.fillMaxSize()) {
            Row(modifier = Modifier.fillMaxSize()) {
                if (isTablet || isPhoneLand) {
                    PreviewSidebarRail(selectedIndex = 0, expanded = layoutClass == FluentLayoutClass.TABLET_LANDSCAPE)
                    Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(colors.divider))
                }
                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    FluentCollapsingHeroHeader(
                        title = "曲库",
                        parentTitle = "曲库",
                        childTitle = "全部曲目",
                        parentIcon = FluentIcons.Library,
                        versionText = "v2.0.6",
                        heroEnabled = false,
                        bannerMode = HeroBannerMode.DEFAULT_RIBBON,
                        bannerBitmap = null,
                        collapseProgress = 1f,
                        onNavigationClick = {},
                        titleBadges = { FluentBadge("128 首") },
                        bottomBarContent = {
                            FluentTextField(value = "", onValueChange = {}, placeholder = "搜索本地曲目、歌手或专辑...", modifier = Modifier.fillMaxWidth())
                        },
                    )
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(cols),
                        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 146.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        itemsIndexed(tracks) { _, (t, sub, active) ->
                            FluentCard(
                                borderColor = if (active) colors.accent.copy(alpha = 0.55f) else colors.cardStroke,
                                contentPadding = PaddingValues(10.dp),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Image(
                                        bitmap = coverBmp.asImageBitmap(),
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.size(46.dp).clip(RoundedCornerShape(6.dp)),
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        FluentText(t, style = FluentTheme.typography.bodyStrong, color = if (active) colors.accent else colors.textPrimary, maxLines = 1)
                                        FluentText(sub, style = FluentTheme.typography.caption, color = colors.textSecondary, maxLines = 1)
                                    }
                                    FluentIcon(FluentIcons.MoreHorizontal, null, tint = colors.textSecondary, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
            PreviewUndoBanner(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 14.dp, vertical = 82.dp),
            )
            PreviewMiniPlayerOverlay(
                isBuffering = false,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            )
        }
    }
}

/**
 * 2. Redesigned Figure 1 Album Detail (full-bleed hero cover + frosted pill + Play capsule + visible MiniPlayer!).
 */
@Preview(name = "B1 · 专辑详情图一-手机竖屏", widthDp = 393, heightDp = 852, showBackground = true)
@Preview(name = "B2 · 专辑详情图一-手机横屏", widthDp = 852, heightDp = 393, showBackground = true)
@Preview(name = "B3 · 专辑详情图一-平板竖屏", widthDp = 800, heightDp = 1280, showBackground = true)
@Preview(name = "B4 · 专辑详情图一-平板横屏", widthDp = 1280, heightDp = 800, showBackground = true)
@Composable
fun PreviewB_AlbumFigure1WithMiniPlayer() {
    val coverBmp = remember { createOceanPreviewBitmap() }
    val songs = remember {
        listOf(
            NcmSong(1L, "SOS", "SZA", "SOS", "", 118000L),
            NcmSong(2L, "Kill Bill", "SZA", "SOS", "", 154000L),
            NcmSong(3L, "Seek & Destroy", "SZA", "SOS", "", 203000L),
            NcmSong(4L, "Low", "SZA", "SOS", "", 181000L),
            NcmSong(5L, "Love Language", "SZA", "SOS", "", 184000L),
            NcmSong(6L, "Blind", "SZA", "SOS", "", 151000L),
        )
    }
    val detail = remember {
        NcmAlbumDetail(
            album = NcmAlbum(10L, "SOS", "SZA", 101L, "", 1670544000000L, 23, "R&B/Soul", "Top Dawg Entertainment / RCA Records"),
            songs = songs,
            isSubscribed = true,
            artistAlbums = emptyList(),
        )
    }
    AllStatesShell(dark = true) {
        Box(modifier = Modifier.fillMaxSize()) {
            AlbumDetailScreen(
                detail = detail,
                favoriteIds = setOf(1L, 2L),
                cardRevealOrigin = CardRevealOrigin.TOP_DOWN,
                colorSchemeModeIndex = 2,
                previewBitmap = coverBmp,
                bottomInsetPadding = PaddingValues(bottom = 92.dp),
                onBack = {},
                onToggleSubscribe = {},
                onOpenArtist = {},
                onOpenAlbum = {},
                onPlaySongs = { _, _ -> },
                onPlayNext = {},
                onToggleFavorite = {},
                onOpenComments = {},
                onOpenWiki = {},
                onRequestDownload = {},
            )
            PreviewMiniPlayerOverlay(
                title = "Kill Bill",
                subtitle = "SZA · Hi-Res",
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            )
        }
    }
}

/**
 * 3. Artist & User Detail pages with MiniPlayer visible at the bottom.
 */
@Preview(name = "C1 · 歌手详情+底栏-手机竖屏", widthDp = 393, heightDp = 852, showBackground = true)
@Preview(name = "C2 · 歌手详情+底栏-平板横屏", widthDp = 1280, heightDp = 800, showBackground = true)
@Composable
fun PreviewC_ArtistWithMiniPlayer() {
    val coverBmp = remember { createOceanPreviewBitmap() }
    val detail = remember {
        NcmArtistDetail(
            artist = NcmArtist(101L, "SZA", "", "R&B / Soul", 3, 58, "Grammy-winning singer-songwriter."),
            hotSongs = listOf(
                NcmSong(1L, "SOS", "SZA", "SOS", "", 118000L),
                NcmSong(2L, "Kill Bill", "SZA", "SOS", "", 154000L),
                NcmSong(3L, "Snooze", "SZA", "SOS", "", 201000L),
            ),
            albums = listOf(NcmAlbum(10L, "SOS", "SZA", 101L, "", 1670544000000L, 23)),
            isFollowed = true,
        )
    }
    AllStatesShell(dark = true) {
        Box(modifier = Modifier.fillMaxSize()) {
            ArtistDetailScreen(
                detail = detail,
                favoriteIds = setOf(1L),
                cardRevealOrigin = CardRevealOrigin.TOP_DOWN,
                colorSchemeModeIndex = 2,
                previewBitmap = coverBmp,
                bottomInsetPadding = PaddingValues(bottom = 92.dp),
                onBack = {},
                onToggleFollow = {},
                onPlaySongs = { _, _ -> },
                onPlayNext = {},
                onToggleFavorite = {},
                onOpenAlbum = {},
                onOpenComments = {},
                onOpenWiki = {},
                onRequestDownload = {},
            )
            PreviewMiniPlayerOverlay(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            )
        }
    }
}

@Preview(name = "C3 · 用户详情+底栏-手机竖屏", widthDp = 393, heightDp = 852, showBackground = true)
@Composable
fun PreviewC3_UserWithMiniPlayer() {
    val coverBmp = remember { createOceanPreviewBitmap() }
    val detail = remember {
        NcmUserDetail(
            uid = 10001L,
            nickname = "StoVanil",
            signature = "FluentLyric 作者 · 喜欢逐字歌词与 Hi-Res 音频",
            level = 9,
            listenSongs = 12840,
            followeds = 428,
            follows = 64,
            isFollowed = false,
            playlists = listOf(NcmPlaylist(1L, "我喜欢的音乐", "", 312, 12000, "StoVanil", 10001L)),
            topSongs = listOf(NcmSong(1L, "SOS", "SZA", "SOS", "", 118000L)),
        )
    }
    AllStatesShell(dark = false) {
        Box(modifier = Modifier.fillMaxSize()) {
            UserDetailScreen(
                detail = detail,
                favoriteIds = setOf(1L),
                cardRevealOrigin = CardRevealOrigin.TOP_DOWN,
                colorSchemeModeIndex = 1,
                previewBitmap = coverBmp,
                bottomInsetPadding = PaddingValues(bottom = 92.dp),
                onBack = {},
                onToggleFollow = {},
                onOpenPlaylist = {},
                onPlaySongs = { _, _ -> },
                onPlayNext = {},
                onToggleFavorite = {},
                onOpenComments = {},
                onOpenWiki = {},
                onRequestDownload = {},
            )
            PreviewMiniPlayerOverlay(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            )
        }
    }
}

/**
 * 4. NetEase My Playlists state: cloud recent plays + replaced pinned favorites + playlist search + scroll-to-top.
 */
@Preview(name = "D1 · 我的歌单-置顶替换+搜索-手机竖屏", widthDp = 393, heightDp = 852, showBackground = true)
@Preview(name = "D2 · 我的歌单-置顶替换+搜索-平板横屏", widthDp = 1280, heightDp = 800, showBackground = true)
@Composable
fun PreviewD_NeteaseMyPlaylistsReplaced() {
    AllStatesShell(dark = false) { layoutClass ->
        val colors = FluentTheme.colors
        val isWide = layoutClass == FluentLayoutClass.TABLET_LANDSCAPE
        Box(modifier = Modifier.fillMaxSize()) {
            Row(modifier = Modifier.fillMaxSize()) {
                if (isWide) {
                    PreviewSidebarRail(selectedIndex = 1, expanded = true)
                    Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(colors.divider))
                }
                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    FluentCollapsingHeroHeader(
                        title = "网易云",
                        parentTitle = "网易云",
                        childTitle = "我的歌单",
                        parentIcon = FluentIcons.MusicNote,
                        versionText = "v2.0.6",
                        heroEnabled = false,
                        bannerMode = HeroBannerMode.DEFAULT_RIBBON,
                        bannerBitmap = null,
                        collapseProgress = 1f,
                        onNavigationClick = {},
                        bottomBarContent = {
                            FluentPivotTabs(tabs = listOf("推荐", "搜索", "我的歌单"), selectedIndex = 2, onSelect = {}, modifier = Modifier.widthIn(max = 420.dp))
                        },
                    )
                    Column(
                        modifier = Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            FluentCard(modifier = Modifier.weight(1f), borderColor = Color(0xFFFF6B81).copy(alpha = 0.45f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Box(modifier = Modifier.size(38.dp).clip(RoundedCornerShape(6.dp)).background(Color(0xFFFF6B81).copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
                                        FluentIcon(FluentIcons.HeartFilled, null, tint = Color(0xFFFF6B81), modifier = Modifier.size(18.dp))
                                    }
                                    Column {
                                        FluentText("我喜欢的音乐", style = FluentTheme.typography.bodyStrong, color = colors.textPrimary, maxLines = 1)
                                        FluentText("312 首 · 账号同步", style = FluentTheme.typography.badge, color = colors.textSecondary)
                                    }
                                }
                            }
                            FluentCard(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Box(modifier = Modifier.size(38.dp).clip(RoundedCornerShape(6.dp)).background(colors.accentContainer), contentAlignment = Alignment.Center) {
                                        FluentIcon(FluentIcons.History, null, tint = colors.accent, modifier = Modifier.size(18.dp))
                                    }
                                    Column {
                                        FluentText("最近播放", style = FluentTheme.typography.bodyStrong, color = colors.textPrimary, maxLines = 1)
                                        FluentText("100 首 · 云端记录", style = FluentTheme.typography.badge, color = colors.textSecondary)
                                    }
                                }
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FluentTextField(value = "SZA", onValueChange = {}, placeholder = "搜索歌单内歌曲...", modifier = Modifier.weight(1f))
                            FluentStandardButton(onClick = {}, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 7.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    FluentIcon(FluentIcons.ChevronUp, null, tint = colors.textPrimary, modifier = Modifier.size(14.dp))
                                    FluentText("顶部", style = FluentTheme.typography.caption, color = colors.textPrimary)
                                }
                            }
                        }
                        FluentText("已过滤重复的「我喜欢的音乐」歌单项", style = FluentTheme.typography.badge, color = colors.textSecondary)
                        listOf("深夜氛围精选" to "64 首", "通勤 Lo-Fi 电台" to "118 首", "逐字歌词收藏夹" to "42 首").forEach { (name, count) ->
                            FluentCard(contentPadding = PaddingValues(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Box(modifier = Modifier.size(40.dp).clip(RoundedCornerShape(6.dp)).background(colors.accentContainer), contentAlignment = Alignment.Center) {
                                        FluentIcon(FluentIcons.Queue, null, tint = colors.accent, modifier = Modifier.size(18.dp))
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        FluentText(name, style = FluentTheme.typography.bodyStrong, color = colors.textPrimary)
                                        FluentText("$count · 歌单", style = FluentTheme.typography.caption, color = colors.textSecondary)
                                    }
                                    FluentIcon(FluentIcons.ChevronRight, null, tint = colors.textSecondary, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
            PreviewMiniPlayerOverlay(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            )
        }
    }
}

/**
 * 5. NowPlaying 3 Layouts × 3 Control Styles + Buffering Spinner.
 */
@Composable
private fun NowPlayingComboPreviewCard(
    layoutStyle: PlayerLayoutStyle,
    controlsStyle: PlayerControlsStyle,
    isBuffering: Boolean,
) {
    val whitePalette = computeImmersiveWhitePalette(0.24f)
    val coverBmp = remember { createOceanPreviewBitmap() }
    val bgBrush = Brush.verticalGradient(listOf(Color(0xFF173D57), Color(0xFF0B1F2E), Color(0xFF07111A)))
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgBrush)
            .padding(horizontal = 20.dp, vertical = 16.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                FluentIcon(FluentIcons.ChevronDown, "收起", tint = Color.White, modifier = Modifier.size(20.dp))
                FluentBadge(
                    text = "${layoutStyle.label} × ${controlsStyle.label}",
                    containerColor = Color.White.copy(alpha = 0.14f),
                    contentColor = Color.White,
                )
                FluentIcon(FluentIcons.MoreHorizontal, "更多", tint = Color.White, modifier = Modifier.size(20.dp))
            }

            // Body varies by PlayerLayoutStyle
            when (layoutStyle) {
                PlayerLayoutStyle.CLASSIC_FLUENT -> Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    Image(
                        bitmap = coverBmp.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(250.dp).clip(RoundedCornerShape(14.dp)),
                    )
                    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        FluentText("SOS", style = FluentTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = Color.White)
                        FluentText("SZA — SOS", style = FluentTheme.typography.subtitle, color = Color.White.copy(alpha = 0.78f))
                    }
                }
                PlayerLayoutStyle.LYRICS_INTEGRATED -> Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    FluentText("If I wasn't so scared", style = FluentTheme.typography.title.copy(fontSize = 20.sp), color = Color.White.copy(alpha = 0.42f))
                    FluentText("Cryin' like a bitch", style = FluentTheme.typography.titleLarge.copy(fontSize = 28.sp, fontWeight = FontWeight.Bold), color = Color.White)
                    FluentText("Give me all of your love", style = FluentTheme.typography.title.copy(fontSize = 20.sp), color = Color.White.copy(alpha = 0.42f))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Image(bitmap = coverBmp.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.size(46.dp).clip(RoundedCornerShape(8.dp)))
                        Column {
                            FluentText("SOS", style = FluentTheme.typography.titleLarge.copy(fontSize = 16.sp), color = Color.White)
                            FluentText("SZA", style = FluentTheme.typography.subtitle.copy(fontSize = 12.sp), color = Color.White.copy(alpha = 0.78f))
                        }
                    }
                }
                PlayerLayoutStyle.MINIMAL_COVER -> Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Image(
                        bitmap = coverBmp.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(290.dp).clip(RoundedCornerShape(16.dp)),
                    )
                    Column(modifier = Modifier.fillMaxWidth()) {
                        FluentText("SOS", style = FluentTheme.typography.titleLarge, color = Color.White)
                        FluentText("SZA", style = FluentTheme.typography.subtitle, color = Color.White.copy(alpha = 0.78f))
                    }
                }
            }

            // Bottom transport varies by PlayerControlsStyle
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                when (controlsStyle) {
                    PlayerControlsStyle.MINIMAL_WHITE_DOT -> {
                        MinimalWhiteDotSlider(
                            value = 46f,
                            valueRange = 0f..118f,
                            tintSeed = Color(0xFF4CA9FF),
                            palette = whitePalette,
                            onValueChange = {},
                            onValueChangeFinished = {},
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            FluentText("00:46", style = FluentTheme.typography.badge, color = Color.White.copy(alpha = 0.72f))
                            FluentText("Hi-Res 音质", style = FluentTheme.typography.badge, color = Color.White.copy(alpha = 0.72f))
                            FluentText("01:58", style = FluentTheme.typography.badge, color = Color.White.copy(alpha = 0.72f))
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            FluentIcon(FluentIcons.Shuffle, null, tint = Color.White, modifier = Modifier.size(21.dp))
                            FluentIcon(FluentIcons.SkipPrevious, null, tint = Color.White, modifier = Modifier.size(28.dp))
                            AnimatedPlayPauseIcon(isPlaying = true, isLoading = isBuffering, contentDescription = "播放/暂停", tint = Color.White, iconSize = 36.dp)
                            FluentIcon(FluentIcons.SkipNext, null, tint = Color.White, modifier = Modifier.size(28.dp))
                            FluentIcon(FluentIcons.Queue, null, tint = Color.White.copy(alpha = 0.78f), modifier = Modifier.size(21.dp))
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            listOf(FluentIcons.Equalizer, FluentIcons.Timer, FluentIcons.Info, FluentIcons.MoreHorizontal).forEach {
                                FluentIcon(it, null, tint = Color.White.copy(alpha = 0.72f), modifier = Modifier.size(19.dp))
                            }
                        }
                    }
                    PlayerControlsStyle.MACOS_IMMERSIVE -> {
                        Box(modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.22f))) {
                            Box(modifier = Modifier.fillMaxWidth(0.45f).fillMaxHeight().clip(CircleShape).background(Color.White.copy(alpha = 0.90f)))
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                            FluentIcon(FluentIcons.RepeatAll, null, tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.size(20.dp))
                            FluentIcon(FluentIcons.SkipPrevious, null, tint = Color.White, modifier = Modifier.size(30.dp))
                            AnimatedPlayPauseIcon(isPlaying = true, isLoading = isBuffering, contentDescription = "播放/暂停", tint = Color.White, iconSize = 34.dp)
                            FluentIcon(FluentIcons.SkipNext, null, tint = Color.White, modifier = Modifier.size(30.dp))
                            FluentText("1.0x", style = FluentTheme.typography.badge, color = Color.White)
                        }
                        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                            listOf("队列", "选词", "百科", "调音").forEach { label ->
                                FluentText(label, style = FluentTheme.typography.caption, color = Color.White.copy(alpha = 0.84f))
                            }
                        }
                    }
                    PlayerControlsStyle.FLUENT -> {
                        Box(modifier = Modifier.fillMaxWidth().height(4.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.22f))) {
                            Box(modifier = Modifier.fillMaxWidth(0.45f).fillMaxHeight().clip(CircleShape).background(Color(0xFF60CDFF)))
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                            FluentIcon(FluentIcons.Shuffle, null, tint = Color(0xFF60CDFF), modifier = Modifier.size(20.dp))
                            Box(modifier = Modifier.size(44.dp).clip(RoundedCornerShape(8.dp)).background(Color.White.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
                                FluentIcon(FluentIcons.SkipPrevious, null, tint = Color.White, modifier = Modifier.size(22.dp))
                            }
                            Box(modifier = Modifier.size(58.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFF60CDFF)), contentAlignment = Alignment.Center) {
                                AnimatedPlayPauseIcon(isPlaying = true, isLoading = isBuffering, contentDescription = "播放/暂停", tint = Color(0xFF0A1926), iconSize = 26.dp)
                            }
                            Box(modifier = Modifier.size(44.dp).clip(RoundedCornerShape(8.dp)).background(Color.White.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
                                FluentIcon(FluentIcons.SkipNext, null, tint = Color.White, modifier = Modifier.size(22.dp))
                            }
                            FluentText("1.0x", style = FluentTheme.typography.badge, color = Color.White)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("队列", "定时", "百科", "更多").forEach { label ->
                                Box(
                                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(6.dp)).background(Color.White.copy(alpha = 0.10f)).padding(vertical = 7.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    FluentText(label, style = FluentTheme.typography.badge, color = Color.White.copy(alpha = 0.9f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Preview(name = "E1 · 经典排版×Fluent控件(缓冲转圈)", widthDp = 393, heightDp = 852, showBackground = true)
@Composable
fun PreviewE1_ClassicFluentBuffering() {
    AllStatesShell(dark = true) { NowPlayingComboPreviewCard(PlayerLayoutStyle.CLASSIC_FLUENT, PlayerControlsStyle.FLUENT, isBuffering = true) }
}

@Preview(name = "E2 · 歌词集成×极简透明白点", widthDp = 393, heightDp = 852, showBackground = true)
@Composable
fun PreviewE2_LyricsIntegratedWhiteDot() {
    AllStatesShell(dark = true) { NowPlayingComboPreviewCard(PlayerLayoutStyle.LYRICS_INTEGRATED, PlayerControlsStyle.MINIMAL_WHITE_DOT, isBuffering = false) }
}

@Preview(name = "E3 · 极简封面×Apple沉浸白色", widthDp = 393, heightDp = 852, showBackground = true)
@Composable
fun PreviewE3_MinimalCoverApple() {
    AllStatesShell(dark = true) { NowPlayingComboPreviewCard(PlayerLayoutStyle.MINIMAL_COVER, PlayerControlsStyle.MACOS_IMMERSIVE, isBuffering = false) }
}

@Preview(name = "E4 · 歌词集成×极简透明白点(平板横屏)", widthDp = 1280, heightDp = 800, showBackground = true)
@Composable
fun PreviewE4_IntegratedTabletLandscape() {
    AllStatesShell(dark = true) { NowPlayingComboPreviewCard(PlayerLayoutStyle.LYRICS_INTEGRATED, PlayerControlsStyle.MINIMAL_WHITE_DOT, isBuffering = false) }
}

/**
 * 6. Reorganized 7 Settings categories across all 4 form factors (two-column Master-Detail on wide screens).
 */
@Composable
private fun PreviewSettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
) {
    val colors = FluentTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            FluentText(title, style = FluentTheme.typography.bodyStrong, color = colors.textPrimary)
            FluentText(subtitle, style = FluentTheme.typography.caption, color = colors.textSecondary)
        }
        FluentWinUiToggleSwitch(checked = checked, onCheckedChange = {})
    }
}

@Composable
private fun PreviewSettingsPlayerUiBody() {
    val colors = FluentTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        FluentCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxWidth()) {
                PreviewSettingsSwitchRow(
                    title = "开启歌词集成排版（样式二）",
                    subtitle = "开启后直接采用极简歌词集成排版；点击歌词区可在样式二/三间切换",
                    checked = true,
                )
                FluentDivider()
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FluentText("播放页排版样式", style = FluentTheme.typography.bodyStrong, color = colors.textPrimary)
                    FluentPivotTabs(
                        tabs = PlayerLayoutStyle.entries.map { it.label },
                        selectedIndex = 1,
                        onSelect = {},
                    )
                }
                FluentDivider()
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FluentText("播放控件样式（全排版通用）", style = FluentTheme.typography.bodyStrong, color = colors.textPrimary)
                    FluentPivotTabs(
                        tabs = PlayerControlsStyle.entries.map { it.label },
                        selectedIndex = 2,
                        onSelect = {},
                    )
                    FluentText(
                        text = "默认 Fluent / Apple 沉浸白透 / 极简透明白点可与任意排版自由组合",
                        style = FluentTheme.typography.badge,
                        color = colors.textSecondary,
                    )
                }
                FluentDivider()
                PreviewSettingsSwitchRow(
                    title = "隐藏播放页「专辑/歌词」标签栏",
                    subtitle = "仅作用于经典双页模式",
                    checked = false,
                )
                FluentDivider()
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        FluentText("自定义播放页按钮", style = FluentTheme.typography.bodyStrong, color = colors.textPrimary)
                        FluentText("全排版与控件样式通用 · 右上角 2 个 · 底部 4 个", style = FluentTheme.typography.caption, color = colors.textSecondary)
                    }
                    FluentIcon(FluentIcons.ChevronRight, null, tint = colors.textSecondary, modifier = Modifier.size(16.dp))
                }
                FluentDivider()
                PreviewSettingsSwitchRow(
                    title = "保存上一次的播放进度",
                    subtitle = "退出或切后台时保存队列、倍速与播放位置，下次启动自动恢复",
                    checked = true,
                )
            }
        }
        FluentCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    FluentText("播放背景引擎", style = FluentTheme.typography.bodyStrong, color = colors.textPrimary)
                    FluentBadge("澎湃流体")
                }
                FluentPivotTabs(tabs = listOf("澎湃流体", "封面模糊", "Apple 动态"), selectedIndex = 0, onSelect = {})
            }
        }
    }
}

@Composable
private fun PreviewSettingsAudioDspBody() {
    val colors = FluentTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        FluentCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        FluentText("音频输出管线", style = FluentTheme.typography.bodyStrong, color = colors.textPrimary)
                        FluentBadge("AAudio")
                    }
                    FluentPivotTabs(tabs = listOf("AudioTrack", "OpenSL ES", "AAudio"), selectedIndex = 2, onSelect = {})
                    FluentText("AAudio · 独占模式已激活 (48 kHz)", style = FluentTheme.typography.badge, color = colors.textSecondary)
                }
                FluentDivider()
                PreviewSettingsSwitchRow(
                    title = "AAudio 独占模式",
                    subtitle = "请求硬件直通低延迟独占音频流（设备不支持时自动回退共享模式）",
                    checked = true,
                )
                FluentDivider()
                PreviewSettingsSwitchRow(
                    title = "无缝播放（Gapless）",
                    subtitle = "在原生音频管线复用环形缓冲消除切歌静音间隙",
                    checked = false,
                )
                FluentDivider()
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        FluentText("交叉淡化时长", style = FluentTheme.typography.bodyStrong, color = colors.textPrimary)
                        FluentText("2s 等功率", style = FluentTheme.typography.badge, color = colors.accent)
                    }
                    FluentPivotTabs(tabs = listOf("关", "1s", "2s", "3s", "5s", "8s"), selectedIndex = 2, onSelect = {})
                }
            }
        }
        FluentSettingsCard(
            title = "ViPER4Android 调音",
            description = "独立页面 · 10 段均衡器、脉冲反馈、动态低音与空间混响",
            leadingIcon = FluentIcons.Equalizer,
            trailing = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FluentBadge("已开启")
                    FluentIcon(FluentIcons.ChevronRight, null, tint = colors.textSecondary, modifier = Modifier.size(16.dp))
                }
            },
        )
    }
}

@Composable
private fun PreviewSettingsNeteaseBody() {
    val colors = FluentTheme.colors
    FluentCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier.size(38.dp).clip(CircleShape).background(colors.accentContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    FluentIcon(FluentIcons.Cloud, null, tint = colors.accent, modifier = Modifier.size(18.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    FluentText("StoVanil", style = FluentTheme.typography.bodyStrong, color = colors.textPrimary)
                    FluentText("已登录 · 支持每日推荐与我的歌单", style = FluentTheme.typography.caption, color = colors.textSecondary)
                }
                FluentStandardButton(onClick = {}, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)) {
                    FluentText("退出", style = FluentTheme.typography.caption, color = colors.danger)
                }
            }
            FluentDivider()
            PreviewSettingsSwitchRow(
                title = "无痕模式（私人聆听）",
                subtitle = "网易云走匿名通道、不写缓存与进度、禁止后台预览",
                checked = false,
            )
            FluentDivider()
            PreviewSettingsSwitchRow(
                title = "置顶本地收藏替换为账号收藏",
                subtitle = "登录后将「我的歌单」顶部本地收藏替换为「我喜欢的音乐」，并自动隐藏列表重复项",
                checked = true,
            )
            FluentDivider()
            PreviewSettingsSwitchRow(
                title = "共享模式（分离记录与 VIP 播放）",
                subtitle = "听歌记录与收藏留在主账号或本地，仅音频流取链使用 VIP 账号",
                checked = true,
            )
            FluentDivider()
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    FluentText("VIP 音源：DemoVIP · VIP", style = FluentTheme.typography.bodyStrong, color = colors.textPrimary)
                    FluentText("已启用分流：仅 getSongUrl 使用该账号 Cookie", style = FluentTheme.typography.caption, color = colors.textSecondary)
                }
                FluentBadge("已绑定")
            }
        }
    }
}

@Composable
private fun PreviewSettingsScaffold(
    selectedCategory: SettingsCategory?,
    dark: Boolean = false,
    detailContent: (@Composable () -> Unit)? = null,
) {
    AllStatesShell(dark = dark) { layoutClass ->
        val colors = FluentTheme.colors
        val windowInfo = LocalFluentWindowInfo.current
        val isWide = windowInfo.twoColumnSettings
        val isTablet = layoutClass == FluentLayoutClass.TABLET_LANDSCAPE || layoutClass == FluentLayoutClass.TABLET_PORTRAIT
        val isPhoneLand = layoutClass == FluentLayoutClass.PHONE_LANDSCAPE
        val icons = listOf(
            FluentIcons.ColorPalette,
            FluentIcons.Album,
            FluentIcons.Lyrics,
            FluentIcons.Speaker,
            FluentIcons.Equalizer,
            FluentIcons.Cloud,
            FluentIcons.Storage,
            FluentIcons.Info,
        )
        Row(modifier = Modifier.fillMaxSize()) {
            if (isTablet || isPhoneLand) {
                PreviewSidebarRail(selectedIndex = 2, expanded = layoutClass == FluentLayoutClass.TABLET_LANDSCAPE)
                Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(colors.divider))
            }
            Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                FluentCollapsingHeroHeader(
                    title = selectedCategory?.title ?: "设置",
                    parentTitle = "设置",
                    childTitle = selectedCategory?.title,
                    parentIcon = FluentIcons.Settings,
                    onParentBreadcrumbClick = if (selectedCategory != null) ({}) else null,
                    versionText = "v2.0.6",
                    heroEnabled = false,
                    bannerMode = HeroBannerMode.DEFAULT_RIBBON,
                    bannerBitmap = null,
                    collapseProgress = 1f,
                    onNavigationClick = if (isTablet || isPhoneLand) null else ({}),
                )
                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth().weight(1f).padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Column(
                            modifier = Modifier.width(if (layoutClass == FluentLayoutClass.TABLET_LANDSCAPE) 268.dp else 224.dp).fillMaxHeight().verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            SettingsCategory.entries.forEachIndexed { idx, cat ->
                                val selected = cat == (selectedCategory ?: SettingsCategory.PLAYER_UI)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (selected) colors.accentContainer else colors.cardFill)
                                        .border(1.dp, if (selected) colors.accent.copy(alpha = 0.45f) else colors.cardStroke, RoundedCornerShape(6.dp))
                                        .padding(horizontal = 12.dp, vertical = if (isPhoneLand) 7.dp else 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    FluentIcon(icons.getOrElse(idx) { FluentIcons.Settings }, null, tint = if (selected) colors.accent else colors.textSecondary, modifier = Modifier.size(17.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        FluentText(cat.title, style = FluentTheme.typography.bodyStrong, color = if (selected) colors.accent else colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        if (!isPhoneLand) {
                                            FluentText(cat.subtitle, style = FluentTheme.typography.badge, color = colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }
                        }
                        Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(colors.divider))
                        Column(
                            modifier = Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            (detailContent ?: { PreviewSettingsPlayerUiBody() }).invoke()
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (detailContent != null && selectedCategory != null) {
                            detailContent()
                        } else {
                            FluentSectionHeader(title = "7 大分类导航", icon = FluentIcons.Settings)
                            SettingsCategory.entries.forEachIndexed { idx, cat ->
                                FluentSettingsCard(
                                    title = cat.title,
                                    description = cat.subtitle,
                                    leadingIcon = icons.getOrElse(idx) { FluentIcons.Settings },
                                    trailing = {
                                        FluentIcon(FluentIcons.ChevronRight, null, tint = colors.textSecondary, modifier = Modifier.size(16.dp))
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Preview(name = "F1 · 设置7大分类-手机竖屏", widthDp = 393, heightDp = 852, showBackground = true)
@Preview(name = "F2 · 设置7大分类-手机横屏双栏", widthDp = 852, heightDp = 393, showBackground = true)
@Preview(name = "F3 · 设置7大分类-平板竖屏双栏", widthDp = 800, heightDp = 1280, showBackground = true)
@Preview(name = "F4 · 设置7大分类-平板横屏双栏", widthDp = 1280, heightDp = 800, showBackground = true)
@Composable
fun PreviewF_Settings7Categories() {
    PreviewSettingsScaffold(selectedCategory = null)
}

@Preview(name = "F5 · 设置-播放页与交互-浅色", widthDp = 393, heightDp = 852, showBackground = true)
@Preview(name = "F5b · 设置-播放页与交互-深色", widthDp = 393, heightDp = 852, showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
fun PreviewF5_SettingsPlayerUi() {
    val isDark = (LocalConfiguration.current.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
    PreviewSettingsScaffold(selectedCategory = SettingsCategory.PLAYER_UI, dark = isDark) {
        PreviewSettingsPlayerUiBody()
    }
}

@Preview(name = "F6 · 设置-音频与调音-手机竖屏", widthDp = 393, heightDp = 852, showBackground = true)
@Preview(name = "F6b · 设置-音频与调音-平板横屏", widthDp = 1280, heightDp = 800, showBackground = true)
@Composable
fun PreviewF6_SettingsAudioDsp() {
    PreviewSettingsScaffold(selectedCategory = SettingsCategory.AUDIO_DSP) {
        PreviewSettingsAudioDspBody()
    }
}

@Preview(name = "F7 · 设置-网易云与账户-手机竖屏", widthDp = 393, heightDp = 852, showBackground = true)
@Preview(name = "F7b · 设置-网易云与账户-平板竖屏", widthDp = 800, heightDp = 1280, showBackground = true)
@Composable
fun PreviewF7_SettingsNetease() {
    PreviewSettingsScaffold(selectedCategory = SettingsCategory.NETEASE) {
        PreviewSettingsNeteaseBody()
    }
}

@Preview(name = "F8 · 设置-外观与歌词-平板横屏", widthDp = 1280, heightDp = 800, showBackground = true)
@Composable
fun PreviewF8_SettingsAppearanceAndLyrics() {
    PreviewSettingsScaffold(selectedCategory = SettingsCategory.APPEARANCE) {
        val colors = FluentTheme.colors
        FluentSectionHeader(title = "外观与主题", icon = FluentIcons.ColorPalette)
        FluentCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxWidth()) {
                PreviewSettingsSwitchRow("封面自适应主题色", "自动提取当前封面主色作为强调色", true)
                FluentDivider()
                PreviewSettingsSwitchRow("Mica 与亚克力模糊", "启用官方 RenderEffect / Haze 背景材质", true)
                FluentDivider()
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FluentText("动画曲线预设", style = FluentTheme.typography.bodyStrong, color = colors.textPrimary)
                    FluentPivotTabs(tabs = listOf("Fluent 2", "轻快弹簧", "柔和疾速", "MeiloX"), selectedIndex = 3, onSelect = {})
                }
            }
        }
        FluentSectionHeader(title = "歌词设置", icon = FluentIcons.Lyrics)
        FluentCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxWidth()) {
                PreviewSettingsSwitchRow("显示翻译歌词", "在原文下方同步呈现译文", true)
                FluentDivider()
                PreviewSettingsSwitchRow("歌词混色与距离模糊", "非当前句按距离柔和虚化并融合主题色", true)
            }
        }
    }
}

@Preview(name = "F8b · 设置-存储与关于-手机竖屏", widthDp = 393, heightDp = 852, showBackground = true)
@Composable
fun PreviewF8b_SettingsStorageAndAbout() {
    PreviewSettingsScaffold(selectedCategory = SettingsCategory.ABOUT) {
        FluentSectionHeader(title = "存储与备份", icon = FluentIcons.Storage)
        FluentSettingsCard(
            title = "预加载档位 · 均衡",
            description = "提前预热封面、歌词与下一首取链",
            leadingIcon = FluentIcons.Flash,
            trailing = { FluentBadge("均衡") },
        )
        FluentSectionHeader(title = "关于与更新", icon = FluentIcons.Info)
        FluentInfoBar("FluentLyric 是开源免费的软件（AGPL-3.0-only），仓库地址：https://github.com/StoVanil/FluentLyric。", onDismiss = {})
        FluentAboutPageContent("2.0.6", 26, {}, {}, {}, {}, {})
    }
}

/**
 * 7. Bottom Queue Sheet with solid drag-handle backing, 28dp bottom fade gradient, inline search & scroll-to-top.
 */
@Preview(name = "B5 · 专辑详情-悬浮卡片样式-手机竖屏", widthDp = 393, heightDp = 852, showBackground = true)
@Composable
fun PreviewB5_AlbumCardHeroStyle() {
    val coverBmp = remember { createOceanPreviewBitmap() }
    val detail = remember {
        NcmAlbumDetail(
            album = NcmAlbum(10L, "SOS", "SZA", 101L, "", 1670544000000L, 23, "R&B/Soul", "Top Dawg Entertainment"),
            songs = listOf(
                NcmSong(1L, "SOS", "SZA", "SOS", "", 118000L),
                NcmSong(2L, "Kill Bill", "SZA", "SOS", "", 154000L),
                NcmSong(3L, "Snooze", "SZA", "SOS", "", 201000L),
                NcmSong(4L, "Blind", "SZA", "SOS", "", 151000L),
            ),
            isSubscribed = true,
            artistAlbums = emptyList(),
        )
    }
    AllStatesShell(dark = true) {
        Box(modifier = Modifier.fillMaxSize()) {
            AlbumDetailScreen(
                detail = detail,
                favoriteIds = setOf(1L),
                cardRevealOrigin = CardRevealOrigin.TOP_DOWN,
                colorSchemeModeIndex = 2,
                previewBitmap = coverBmp,
                albumStyle = AlbumDetailStyle.CARD_HERO,
                bottomInsetPadding = PaddingValues(bottom = 92.dp),
                onBack = {},
                onToggleSubscribe = {},
                onOpenArtist = {},
                onOpenAlbum = {},
                onPlaySongs = { _, _ -> },
                onPlayNext = {},
                onToggleFavorite = {},
                onOpenComments = {},
                onOpenWiki = {},
                onRequestDownload = {},
            )
            PreviewMiniPlayerOverlay(
                title = "SOS",
                subtitle = "SZA · 悬浮卡片样式",
                modifier = Modifier.align(Alignment.BottomCenter).padding(horizontal = 12.dp, vertical = 10.dp),
            )
        }
    }
}

@Preview(name = "D3 · 网易云六卡首行+实时歌词头图", widthDp = 393, heightDp = 852, showBackground = true)
@Composable
fun PreviewD3_NeteaseSixCardsAndLiveLyric() {
    AllStatesShell(dark = false) {
        val colors = FluentTheme.colors
        Column(modifier = Modifier.fillMaxSize()) {
            FluentCollapsingHeroHeader(
                title = "推荐",
                parentTitle = "网易云",
                childTitle = "推荐",
                parentIcon = FluentIcons.MusicNote,
                onParentBreadcrumbClick = {},
                versionText = "v2.0.6",
                heroEnabled = true,
                bannerMode = HeroBannerMode.DEFAULT_RIBBON,
                bannerBitmap = null,
                collapseProgress = 0f,
                liveLyric = LiveHeroLyric(
                    prev = "夜航星照亮归途",
                    current = "此刻旋律只为你停留",
                    next = "于无声处听见回响",
                    progress = 0.62f,
                ),
                onNavigationClick = {},
            )
            Column(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                FluentText("晚上好", style = FluentTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = colors.textPrimary)
                val cards = listOf(
                    "每日推荐" to Color(0xFF3E618C),
                    "热歌榜" to Color(0xFFB54A3D),
                    "心动模式" to Color(0xFF834A6C),
                    "雷达歌单" to Color(0xFF4A5B8C),
                    "漫游" to Color(0xFF2D6A62),
                    "相似歌曲" to Color(0xFF6B4C8C),
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    cards.forEach { (title, tint) ->
                        Box(
                            modifier = Modifier
                                .size(width = 112.dp, height = 148.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Brush.verticalGradient(listOf(tint, tint.copy(alpha = 0.55f)))),
                        ) {
                            Column(
                                modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth().background(Color.White.copy(alpha = 0.94f)).padding(8.dp),
                            ) {
                                FluentText(title, style = FluentTheme.typography.bodyStrong.copy(fontSize = 12.5.sp), color = Color(0xFF1A1A1A), maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Preview(name = "G1 · 队列抽屉(底渐变+搜索+顶部)-手机竖屏", widthDp = 393, heightDp = 852, showBackground = true)
@Preview(name = "G2 · 队列抽屉(底渐变+搜索+顶部)-平板横屏", widthDp = 1280, heightDp = 800, showBackground = true)
@Composable
fun PreviewG_QueueSheetEnhanced() {
    AllStatesShell(dark = false) { layoutClass ->
        val colors = FluentTheme.colors
        val isWide = layoutClass == FluentLayoutClass.TABLET_LANDSCAPE
        Box(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.fillMaxSize().background(if (isWide) Color(0xFF173D57) else colors.micaBase))
            FluentPadFloatingDrawerPanel(
                title = "播放队列（12）",
                icon = FluentIcons.Queue,
                tabs = listOf("当前队列"),
                selectedTabIndex = 0,
                onSelectTab = {},
                onDismiss = {},
                showTopDragHandle = true,
                headerTrailing = {
                    FluentStandardButton(onClick = {}, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)) {
                        FluentText("顶部", style = FluentTheme.typography.badge, color = colors.textPrimary)
                    }
                },
                modifier = (if (isWide) Modifier.fillMaxWidth(0.68f).widthIn(max = 760.dp) else Modifier.fillMaxWidth())
                    .align(Alignment.BottomCenter)
                    .height(if (isWide) 460.dp else 540.dp),
            ) {
                FluentTextField(value = "", onValueChange = {}, placeholder = "搜索队列中的歌曲或歌手...", modifier = Modifier.fillMaxWidth())
                listOf("SOS" to "SZA", "Kill Bill" to "SZA", "Snooze" to "SZA", "Blind" to "SZA", "Low" to "SZA").forEachIndexed { idx, (t, a) ->
                    FluentCard(borderColor = if (idx == 0) colors.accent.copy(alpha = 0.5f) else colors.cardStroke, contentPadding = PaddingValues(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(modifier = Modifier.size(38.dp).clip(RoundedCornerShape(6.dp)).background(colors.accentContainer), contentAlignment = Alignment.Center) {
                                FluentIcon(FluentIcons.MusicNote, null, tint = colors.accent, modifier = Modifier.size(16.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                FluentText(t, style = FluentTheme.typography.bodyStrong, color = if (idx == 0) colors.accent else colors.textPrimary)
                                FluentText(a, style = FluentTheme.typography.caption, color = colors.textSecondary)
                            }
                            if (idx == 0) FluentBadge("正在播放")
                        }
                    }
                }
            }
        }
    }
}
