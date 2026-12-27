package io.github.zennmn.fluentplayer.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.flow.StateFlow

/**
 * High-frequency playback clock state isolated from the monolithic [PlayerUiState]
 * so 120ms ticker updates only recompose narrow progress-bar and timestamp leaves.
 */
@Immutable
data class PlaybackProgress(
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
)

val LocalPlaybackProgressFlow = staticCompositionLocalOf<StateFlow<PlaybackProgress>?> { null }

@Composable
fun rememberPlaybackProgress(
    fallbackPositionMs: Long,
    fallbackDurationMs: Long,
): PlaybackProgress {
    val flow = LocalPlaybackProgressFlow.current
    return if (flow != null) {
        flow.collectAsState().value
    } else {
        PlaybackProgress(fallbackPositionMs, fallbackDurationMs)
    }
}
