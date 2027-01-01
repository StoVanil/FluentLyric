package io.github.zennmn.fluentplayer.ui.components

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import io.github.zennmn.fluentplayer.core.ncm.SongRecognitionResult
import io.github.zennmn.fluentplayer.core.ActiveDownloadTask
import io.github.zennmn.fluentplayer.core.DownloadStatus
import io.github.zennmn.fluentplayer.core.DownloadedSongRecord
import io.github.zennmn.fluentplayer.core.ListeningStatsSnapshot
import io.github.zennmn.fluentplayer.core.TrackListenStat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import io.github.zennmn.fluentplayer.core.ncm.NcmAudioQuality
import io.github.zennmn.fluentplayer.core.ncm.NcmComment
import io.github.zennmn.fluentplayer.core.ncm.NcmCommentsPage
import io.github.zennmn.fluentplayer.core.ncm.NcmSong
import io.github.zennmn.fluentplayer.core.ncm.NcmSongWiki
import io.github.zennmn.fluentplayer.core.ncm.NcmUserPlayRecordItem
import io.github.zennmn.fluentplayer.formatFileSize
import io.github.zennmn.fluentplayer.formatTime
import io.github.zennmn.fluentplayer.ui.screens.NcmArtworkThumbnail
import io.github.zennmn.fluentplayer.ui.theme.FluentIcons
import io.github.zennmn.fluentplayer.ui.theme.FluentTheme

@Composable
fun FluentSongCommentsSheet(
    song: NcmSong?,
    page: NcmCommentsPage?,
    loading: Boolean,
    error: String?,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit,
    onOpenUser: (Long) -> Unit = {},
    onDismiss: () -> Unit,
) {
    val colors = FluentTheme.colors
    var tab by remember(song?.id) { mutableIntStateOf(0) }

    FluentBottomSheet(
        visible = song != null,
        onDismiss = onDismiss,
        title = "歌曲评论",
        subtitle = song?.let { "${it.name} · 共 ${page?.total ?: 0} 条" },
    ) {
        if (error != null && page == null) {
            FluentCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FluentText(error, style = FluentTheme.typography.caption, color = colors.danger)
                    FluentAccentButton(onClick = onRetry) {
                        FluentText("重试", style = FluentTheme.typography.caption, color = colors.onAccent)
                    }
                }
            }
            return@FluentBottomSheet
        }

        FluentPivotTabs(
            tabs = listOf(
                "热评 (${page?.hotComments?.size ?: 0})",
                "最新 (${page?.comments?.size ?: 0})",
            ),
            selectedIndex = tab,
            onSelect = { tab = it },
        )
        Spacer(Modifier.height(8.dp))

        val list = if (tab == 0) page?.hotComments.orEmpty() else page?.comments.orEmpty()
        if (loading && list.isEmpty()) {
            FluentCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(18.dp)) {
                FluentText("正在加载网易云评论…", style = FluentTheme.typography.caption, color = colors.textSecondary)
            }
        } else if (list.isEmpty()) {
            FluentCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(18.dp)) {
                FluentText("暂无评论内容", style = FluentTheme.typography.caption, color = colors.textSecondary)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(list, key = { "${tab}_${it.id}" }) { comment ->
                    CommentRowCard(comment = comment, onOpenUser = onOpenUser)
                }
                if (tab == 1 && page?.hasMore == true) {
                    item(key = "comments_more") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            FluentStandardButton(
                                onClick = onLoadMore,
                                enabled = !loading,
                            ) {
                                FluentText(
                                    text = if (loading) "加载中…" else "加载更多评论",
                                    style = FluentTheme.typography.caption,
                                    color = colors.textPrimary,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CommentRowCard(
    comment: NcmComment,
    onOpenUser: (Long) -> Unit = {},
) {
    val colors = FluentTheme.colors
    FluentCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(12.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (comment.userId > 0L) Modifier.clickable { onOpenUser(comment.userId) }
                        else Modifier,
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                NcmArtworkThumbnail(
                    url = comment.userAvatar,
                    size = 30.dp,
                    cornerRadius = 15.dp,
                    lowRes = true,
                )
                Column(modifier = Modifier.weight(1f)) {
                    FluentText(
                        text = comment.userName,
                        style = FluentTheme.typography.bodyStrong,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (comment.timeStr.isNotBlank()) {
                        FluentText(
                            text = comment.timeStr,
                            style = FluentTheme.typography.badge,
                            color = colors.textTertiary,
                        )
                    }
                }
                if (comment.likedCount > 0L) {
                    FluentBadge(
                        text = "♥ ${comment.likedCount}",
                        containerColor = colors.accentContainer,
                        contentColor = colors.accent,
                    )
                }
            }
            FluentText(
                text = comment.content,
                style = FluentTheme.typography.body,
                color = colors.textPrimary,
            )
            if (comment.repliedContent.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(4.dp))
                        .background(colors.controlFill)
                        .border(1.dp, colors.controlStroke, RoundedCornerShape(4.dp))
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                ) {
                    FluentText(
                        text = "@${comment.repliedUser}：${comment.repliedContent}",
                        style = FluentTheme.typography.caption,
                        color = colors.textSecondary,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FluentSongWikiSheet(
    song: NcmSong?,
    wiki: NcmSongWiki?,
    loading: Boolean,
    error: String?,
    onOpenArtist: ((Long) -> Unit)?,
    onOpenAlbum: ((Long) -> Unit)?,
    onDismiss: () -> Unit,
    personalStat: TrackListenStat? = null,
) {
    val colors = FluentTheme.colors
    val firstListenText = remember(personalStat?.firstPlayedAtMs) {
        val ts = personalStat?.firstPlayedAtMs ?: 0L
        if (ts > 0L) SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(ts))
        else "尚未记录"
    }
    FluentBottomSheet(
        visible = song != null,
        onDismiss = onDismiss,
        title = "歌曲百科",
        subtitle = song?.let { "${it.name} — ${it.artists}" },
    ) {
        // Personal listening stats card (shown immediately even while wiki loads or fails)
        FluentCard(
            modifier = Modifier.fillMaxWidth(),
            backgroundColor = colors.cardSecondary,
            contentPadding = PaddingValues(14.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FluentText("我的听歌记录", style = FluentTheme.typography.bodyStrong, color = colors.textPrimary)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        FluentText("个人累计播放", style = FluentTheme.typography.badge, color = colors.textSecondary)
                        val count = personalStat?.playCount ?: 0
                        val mins = (personalStat?.totalDurationMs ?: 0L) / 60_000L
                        FluentText(
                            text = if (mins > 0L) "$count 次 · $mins 分钟" else "$count 次",
                            style = FluentTheme.typography.title.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.accent,
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        FluentText("第一次听", style = FluentTheme.typography.badge, color = colors.textSecondary)
                        FluentText(
                            text = firstListenText,
                            style = FluentTheme.typography.bodyStrong,
                            color = colors.textPrimary,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        if (loading && wiki == null) {
            FluentCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(18.dp)) {
                FluentText("正在加载歌曲百科…", style = FluentTheme.typography.caption, color = colors.textSecondary)
            }
            return@FluentBottomSheet
        }
        if (error != null && wiki == null) {
            FluentCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
                FluentText(error, style = FluentTheme.typography.caption, color = colors.danger)
            }
            return@FluentBottomSheet
        }
        val info = wiki ?: return@FluentBottomSheet

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 420.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val pills = (info.genres + info.languages + info.tags +
                listOfNotNull(
                    info.bpm.takeIf { it.isNotBlank() }?.let { "BPM $it" },
                    info.publishTime.takeIf { it.isNotBlank() },
                )).distinct()
            if (pills.isNotEmpty()) {
                item(key = "wiki_pills") {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        pills.forEach { label ->
                            FluentBadge(
                                text = label,
                                containerColor = colors.accentContainer,
                                contentColor = colors.accent,
                            )
                        }
                    }
                }
            }
            if ((song != null && song.artistId > 0L && onOpenArtist != null) ||
                (song != null && song.albumId > 0L && onOpenAlbum != null)
            ) {
                item(key = "wiki_nav") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (song.artistId > 0L && onOpenArtist != null) {
                            FluentStandardButton(onClick = { onDismiss(); onOpenArtist(song.artistId) }) {
                                FluentText("查看歌手主页", style = FluentTheme.typography.caption, color = colors.textPrimary)
                            }
                        }
                        if (song.albumId > 0L && onOpenAlbum != null) {
                            FluentStandardButton(onClick = { onDismiss(); onOpenAlbum(song.albumId) }) {
                                FluentText("查看专辑详情", style = FluentTheme.typography.caption, color = colors.textPrimary)
                            }
                        }
                    }
                }
            }
            items(info.blocks, key = { it.title }) { block ->
                FluentCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(12.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        FluentText(block.title, style = FluentTheme.typography.bodyStrong, color = colors.textPrimary)
                        FluentText(block.content, style = FluentTheme.typography.caption, color = colors.textSecondary)
                    }
                }
            }
        }
    }
}

@Composable
fun FluentListeningStatsSheet(
    visible: Boolean,
    localStats: ListeningStatsSnapshot,
    ncmWeek: List<NcmUserPlayRecordItem>,
    ncmAll: List<NcmUserPlayRecordItem>,
    loadingNcm: Boolean,
    hasNcmAccount: Boolean,
    onPlayNcmSong: (NcmSong) -> Unit,
    onClearLocal: () -> Unit = {},
    onDismiss: () -> Unit,
) {
    val colors = FluentTheme.colors
    var pageTab by remember { mutableIntStateOf(0) } // 0 = 本地, 1 = 在线
    var onlinePeriodTab by remember { mutableIntStateOf(0) } // 0 = 本周排行, 1 = 历史排行

    FluentBottomSheet(
        visible = visible,
        onDismiss = onDismiss,
        title = "听歌统计",
        subtitle = if (pageTab == 0) {
            "本地累计 ${formatDurationHours(localStats.totalDurationMs)} · ${localStats.totalPlayCount} 次播放"
        } else {
            if (hasNcmAccount) "网易云在线听歌排行" else "登录后可查看在线听歌排行"
        },
    ) {
        FluentPivotTabs(
            tabs = listOf("本地", "在线"),
            selectedIndex = pageTab,
            onSelect = { pageTab = it },
        )
        Spacer(Modifier.height(8.dp))

        when (pageTab) {
            0 -> LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (localStats.dailyStats.isNotEmpty()) {
                    item(key = "stats_daily") {
                        val maxMs = localStats.dailyStats.maxOf { it.durationMs }.coerceAtLeast(1L)
                        FluentCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(12.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                FluentText("近 7 天收听趋势", style = FluentTheme.typography.bodyStrong, color = colors.textPrimary)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(78.dp),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    verticalAlignment = Alignment.Bottom,
                                ) {
                                    localStats.dailyStats.forEach { day ->
                                        val hRatio = (day.durationMs.toFloat() / maxMs.toFloat()).coerceIn(0.08f, 1f)
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Bottom,
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .width(18.dp)
                                                    .height((50f * hRatio).dp)
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(colors.accent),
                                            )
                                            Spacer(Modifier.height(4.dp))
                                            FluentText(
                                                text = day.dateKey.takeLast(5),
                                                style = FluentTheme.typography.badge,
                                                color = colors.textTertiary,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                if (localStats.topArtists.isNotEmpty()) {
                    item(key = "stats_artists_header") {
                        FluentText("常听歌手", style = FluentTheme.typography.bodyStrong, color = colors.textPrimary)
                    }
                    itemsIndexed(localStats.topArtists.take(5), key = { _, a -> "stat_art_${a.artist}" }) { idx, a ->
                        FluentCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                FluentBadge(
                                    text = "#${idx + 1}",
                                    containerColor = colors.accentContainer,
                                    contentColor = colors.accent,
                                )
                                FluentText(
                                    text = a.artist,
                                    style = FluentTheme.typography.bodyStrong,
                                    color = colors.textPrimary,
                                    modifier = Modifier.weight(1f),
                                )
                                FluentText(
                                    text = "${a.playCount} 次 · ${formatDurationHours(a.totalDurationMs)}",
                                    style = FluentTheme.typography.caption,
                                    color = colors.textSecondary,
                                )
                            }
                        }
                    }
                }
                if (localStats.topTracks.isNotEmpty()) {
                    item(key = "stats_tracks_header") {
                        FluentText("单曲收听榜", style = FluentTheme.typography.bodyStrong, color = colors.textPrimary)
                    }
                    itemsIndexed(localStats.topTracks.take(15), key = { _, t -> "stat_trk_${t.key}" }) { idx, t ->
                        FluentCard(
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(10.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                FluentText("${idx + 1}", style = FluentTheme.typography.badge, color = colors.accent)
                                Column(modifier = Modifier.weight(1f)) {
                                    FluentText(t.title, style = FluentTheme.typography.bodyStrong, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    FluentText(t.artist, style = FluentTheme.typography.caption, color = colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                FluentText(
                                    text = "${t.playCount}次 · ${formatDurationHours(t.totalDurationMs)}",
                                    style = FluentTheme.typography.badge,
                                    color = colors.textTertiary,
                                )
                            }
                        }
                    }
                }
                if (localStats.topTracks.isEmpty()) {
                    item(key = "stats_empty") {
                        FluentCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
                            FluentText("暂无本地收听数据，播放歌曲后会自动累计；清空操作已移至「设置 → 存储与备份」。", style = FluentTheme.typography.caption, color = colors.textSecondary)
                        }
                    }
                }
            }
            else -> {
                if (!hasNcmAccount) {
                    FluentCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
                        FluentText("登录网易云账号后即可查看本周与历史在线听歌排行。", style = FluentTheme.typography.caption, color = colors.textSecondary)
                    }
                } else {
                    FluentPivotTabs(
                        tabs = listOf("本周排行", "历史排行"),
                        selectedIndex = onlinePeriodTab,
                        onSelect = { onlinePeriodTab = it },
                    )
                    Spacer(Modifier.height(8.dp))
                    val records = if (onlinePeriodTab == 0) ncmWeek else ncmAll
                    if (loadingNcm && records.isEmpty()) {
                        FluentCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
                            FluentText("正在获取网易云听歌排行…", style = FluentTheme.typography.caption, color = colors.textSecondary)
                        }
                    } else if (records.isEmpty()) {
                        FluentCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
                            FluentText("暂无网易云排行数据（可能受账号隐私设置影响）。", style = FluentTheme.typography.caption, color = colors.textSecondary)
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 380.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            itemsIndexed(records, key = { _, r -> "ncm_rec_${onlinePeriodTab}_${r.song.id}" }) { idx, rec ->
                                FluentCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    onClick = { onPlayNcmSong(rec.song) },
                                    contentPadding = PaddingValues(10.dp),
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        FluentText("${idx + 1}", style = FluentTheme.typography.badge, color = colors.accent)
                                        NcmArtworkThumbnail(url = rec.song.artworkUrl, size = 40.dp, cornerRadius = 5.dp, lowRes = true)
                                        Column(modifier = Modifier.weight(1f)) {
                                            FluentText(rec.song.name, style = FluentTheme.typography.bodyStrong, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            FluentText(rec.song.artists, style = FluentTheme.typography.caption, color = colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        FluentBadge(
                                            text = if (rec.playCount > 0) "${rec.playCount} 次" else "评分 ${rec.score}",
                                            containerColor = colors.accentContainer,
                                            contentColor = colors.accent,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FluentSleepTimerSheet(
    visible: Boolean,
    remainingMs: Long,
    stopAfterCurrent: Boolean,
    onStartMinutes: (Int) -> Unit,
    onToggleStopAfterCurrent: (Boolean) -> Unit,
    onCancelTimer: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = FluentTheme.colors
    var customMinutes by remember { mutableStateOf("25") }
    val active = remainingMs > 0L || stopAfterCurrent

    FluentBottomSheet(
        visible = visible,
        onDismiss = onDismiss,
        title = "定时关闭",
        subtitle = when {
            remainingMs > 0L -> "将在 ${formatTime(remainingMs)} 后停止播放"
            stopAfterCurrent -> "将在当前曲目播放完成后停止"
            else -> "未开启定时关闭"
        },
        headerAction = {
            if (active) {
                FluentStandardButton(
                    onClick = onCancelTimer,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                ) {
                    FluentText("取消定时", style = FluentTheme.typography.caption, color = colors.danger)
                }
            }
        },
    ) {
        FluentCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                FluentText("快捷时长", style = FluentTheme.typography.bodyStrong, color = colors.textPrimary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(15, 30, 45, 60, 90, 120).forEach { min ->
                        FluentStandardButton(
                            onClick = { onStartMinutes(min) },
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        ) {
                            FluentText("$min 分钟", style = FluentTheme.typography.caption, color = colors.textPrimary)
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FluentTextField(
                        value = customMinutes,
                        onValueChange = { s -> customMinutes = s.filter { it.isDigit() }.take(3) },
                        placeholder = "自定义分钟 (1-240)",
                        leadingIcon = FluentIcons.Timer,
                        modifier = Modifier.weight(1f),
                    )
                    FluentAccentButton(
                        onClick = {
                            val m = customMinutes.toIntOrNull()
                            if (m != null && m in 1..240) onStartMinutes(m)
                        },
                    ) {
                        FluentText("设定", style = FluentTheme.typography.caption, color = colors.onAccent)
                    }
                }
                FluentDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggleStopAfterCurrent(!stopAfterCurrent) }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        FluentText("播完当前曲目后停止", style = FluentTheme.typography.bodyStrong, color = colors.textPrimary)
                        FluentText("不打断正在听的这首歌", style = FluentTheme.typography.caption, color = colors.textSecondary)
                    }
                    FluentToggleSwitch(checked = stopAfterCurrent, onCheckedChange = onToggleStopAfterCurrent)
                }
            }
        }
    }
}

@Composable
fun FluentDownloadQualityDialog(
    song: NcmSong?,
    defaultQuality: NcmAudioQuality,
    onSelectQuality: (NcmSong, NcmAudioQuality) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = FluentTheme.colors
    FluentDialog(
        visible = song != null,
        onDismiss = onDismiss,
        title = "选择下载音质",
        content = {
            if (song != null) {
                FluentText(
                    text = "${song.name} — ${song.artists}",
                    style = FluentTheme.typography.bodyStrong,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(6.dp))
                NcmAudioQuality.entries.forEach { q ->
                    FluentCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            onSelectQuality(song, q)
                            onDismiss()
                        },
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            FluentText(
                                text = q.label,
                                style = FluentTheme.typography.bodyStrong,
                                color = if (q == defaultQuality) colors.accent else colors.textPrimary,
                            )
                            if (q == defaultQuality) {
                                FluentBadge(text = "默认", containerColor = colors.accentContainer, contentColor = colors.accent)
                            }
                        }
                    }
                }
            }
        },
        actions = {
            FluentStandardButton(onClick = onDismiss) {
                FluentText("取消", style = FluentTheme.typography.caption, color = colors.textPrimary)
            }
        },
    )
}

@Composable
fun FluentDownloadManageSheet(
    visible: Boolean,
    activeDownloads: List<ActiveDownloadTask>,
    completedSongs: List<DownloadedSongRecord>,
    onCancelTask: (Long) -> Unit,
    onPlayCompleted: (DownloadedSongRecord) -> Unit,
    onDeleteCompleted: (Long) -> Unit,
    onClearAll: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = FluentTheme.colors
    val totalBytes = completedSongs.sumOf { it.fileSizeBytes }

    FluentBottomSheet(
        visible = visible,
        onDismiss = onDismiss,
        title = "下载管理",
        subtitle = "已下载 ${completedSongs.size} 首 · 共 ${formatFileSize(totalBytes)}",
        headerAction = {
            if (completedSongs.isNotEmpty()) {
                FluentStandardButton(
                    onClick = onClearAll,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                ) {
                    FluentText("清空", style = FluentTheme.typography.caption, color = colors.danger)
                }
            }
        },
    ) {
        if (activeDownloads.isEmpty() && completedSongs.isEmpty()) {
            FluentCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(18.dp)) {
                FluentText("暂无下载任务，可在歌曲更多操作中选择按音质下载。", style = FluentTheme.typography.caption, color = colors.textSecondary)
            }
            return@FluentBottomSheet
        }
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 420.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (activeDownloads.isNotEmpty()) {
                item(key = "dl_active_header") {
                    FluentText("进行中 (${activeDownloads.size})", style = FluentTheme.typography.bodyStrong, color = colors.textPrimary)
                }
                items(activeDownloads, key = { "dl_act_${it.song.id}" }) { task ->
                    FluentCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(12.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Column(modifier = Modifier.weight(1f)) {
                                    FluentText(task.song.name, style = FluentTheme.typography.bodyStrong, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    val statusText = when (task.status) {
                                        DownloadStatus.QUEUED -> "等待获取链接…"
                                        DownloadStatus.DOWNLOADING -> "${task.quality.label} · ${(task.progress * 100f).toInt()}%"
                                        DownloadStatus.FAILED -> task.errorMessage ?: "下载失败"
                                        DownloadStatus.COMPLETED -> "已完成"
                                    }
                                    FluentText(
                                        text = statusText,
                                        style = FluentTheme.typography.caption,
                                        color = if (task.status == DownloadStatus.FAILED) colors.danger else colors.textSecondary,
                                    )
                                }
                                FluentSubtleIconButton(
                                    onClick = { onCancelTask(task.song.id) },
                                    imageVector = FluentIcons.Close,
                                    contentDescription = "取消",
                                    tint = colors.textTertiary,
                                    size = 30.dp,
                                    iconSize = 14.dp,
                                )
                            }
                            if (task.status == DownloadStatus.DOWNLOADING) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(colors.textPrimary.copy(alpha = 0.12f)),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(task.progress.coerceIn(0.02f, 1f))
                                            .height(4.dp)
                                            .background(colors.accent),
                                    )
                                }
                            }
                        }
                    }
                }
            }
            if (completedSongs.isNotEmpty()) {
                item(key = "dl_done_header") {
                    FluentText("已完成 (${completedSongs.size})", style = FluentTheme.typography.bodyStrong, color = colors.textPrimary)
                }
                items(completedSongs, key = { "dl_done_${it.songId}" }) { rec ->
                    FluentCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { onPlayCompleted(rec) },
                        contentPadding = PaddingValues(10.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            NcmArtworkThumbnail(url = rec.artworkUrl, size = 40.dp, cornerRadius = 5.dp, lowRes = true)
                            Column(modifier = Modifier.weight(1f)) {
                                FluentText(rec.name, style = FluentTheme.typography.bodyStrong, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                FluentText(
                                    text = "${rec.artists} · ${rec.qualityLabel} · ${formatFileSize(rec.fileSizeBytes)}",
                                    style = FluentTheme.typography.caption,
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            FluentSubtleIconButton(
                                onClick = { onDeleteCompleted(rec.songId) },
                                imageVector = FluentIcons.Delete,
                                contentDescription = "删除",
                                tint = colors.danger,
                                size = 30.dp,
                                iconSize = 15.dp,
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun formatDurationHours(ms: Long): String {
    val totalMin = (ms / 60_000L).coerceAtLeast(0L)
    return if (totalMin >= 60L) {
        "${totalMin / 60L}小时${totalMin % 60L}分"
    } else {
        "$totalMin 分钟"
    }
}

@Composable
fun FluentSongRecognitionSheet(
    visible: Boolean,
    isRecognizing: Boolean,
    amplitude: Float,
    statusText: String,
    result: SongRecognitionResult?,
    matches: List<NcmSong>,
    onStartMic: () -> Unit,
    onCancel: () -> Unit,
    onSearchLyricSnippet: (String) -> Unit,
    onPlaySong: (NcmSong) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = FluentTheme.colors
    val context = LocalContext.current
    var modeTab by remember(visible) { mutableIntStateOf(0) } // 0 = 听歌识曲, 1 = 歌词片段
    var snippetText by remember(visible) { mutableStateOf("") }
    val pulseScale by animateFloatAsState(
        targetValue = if (isRecognizing) 1f + amplitude.coerceIn(0f, 1f) * 0.35f else 1f,
        animationSpec = tween(140),
        label = "recogPulse",
    )

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) onStartMic()
    }

    FluentBottomSheet(
        visible = visible,
        onDismiss = {
            if (isRecognizing) onCancel()
            onDismiss()
        },
        title = "听歌识曲",
        icon = FluentIcons.SongRecognize,
    ) {
        FluentPivotTabs(
            tabs = listOf("麦克风识曲", "歌词片段"),
            selectedIndex = modeTab,
            onSelect = { modeTab = it },
        )
        Spacer(Modifier.height(10.dp))

        if (modeTab == 0) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(104.dp)
                        .graphicsLayer {
                            scaleX = pulseScale
                            scaleY = pulseScale
                        }
                        .clip(CircleShape)
                        .background(colors.accentContainer)
                        .border(1.5.dp, colors.accent.copy(alpha = if (isRecognizing) 0.9f else 0.4f), CircleShape)
                        .clickable {
                            if (isRecognizing) {
                                onCancel()
                            } else {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO,
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) onStartMic()
                                else permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    FluentIcon(
                        imageVector = FluentIcons.SongRecognize,
                        contentDescription = if (isRecognizing) "停止识曲" else "开始听歌识曲",
                        tint = colors.accent,
                        modifier = Modifier.size(38.dp),
                    )
                }
                FluentText(
                    text = statusText.ifBlank { if (isRecognizing) "正在聆听…" else "点击图标开始识别周围正在播放的音乐" },
                    style = FluentTheme.typography.caption,
                    color = colors.textSecondary,
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FluentTextField(
                    value = snippetText,
                    onValueChange = { snippetText = it },
                    placeholder = "输入记得的歌词片段…",
                    onSearch = { onSearchLyricSnippet(snippetText) },
                    modifier = Modifier.weight(1f),
                )
                FluentAccentButton(
                    onClick = { onSearchLyricSnippet(snippetText) },
                    enabled = snippetText.isNotBlank() && !isRecognizing,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    FluentText("匹配", style = FluentTheme.typography.caption, color = colors.onAccent)
                }
            }
            if (statusText.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                FluentText(statusText, style = FluentTheme.typography.badge, color = colors.textSecondary)
            }
        }

        if (result != null) {
            Spacer(Modifier.height(10.dp))
            FluentCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(12.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    NcmArtworkThumbnail(url = result.coverUrl, size = 48.dp, cornerRadius = 8.dp)
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        FluentBadge("识别结果", containerColor = colors.accentContainer, contentColor = colors.accent)
                        FluentText(result.title, style = FluentTheme.typography.bodyStrong, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        FluentText(result.artist, style = FluentTheme.typography.caption, color = colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        if (matches.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            FluentText("网易云可播放结果", style = FluentTheme.typography.bodyStrong, color = colors.textPrimary)
            Spacer(Modifier.height(6.dp))
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 260.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(matches, key = { "recog_song_${it.id}" }) { song ->
                    FluentCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            onPlaySong(song)
                            onDismiss()
                        },
                        contentPadding = PaddingValues(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            NcmArtworkThumbnail(url = song.artworkUrl, size = 40.dp, cornerRadius = 6.dp, lowRes = true)
                            Column(modifier = Modifier.weight(1f)) {
                                FluentText(song.name, style = FluentTheme.typography.bodyStrong, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                FluentText(song.artists, style = FluentTheme.typography.caption, color = colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            FluentIcon(FluentIcons.Play, contentDescription = "播放", tint = colors.accent, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }
}
