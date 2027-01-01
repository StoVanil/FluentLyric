package io.github.zennmn.fluentplayer.core

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

@Serializable
data class ArchivedTrackRecord(
    val id: String,
    val title: String,
    val artist: String,
    val album: String = "",
    val uriString: String,
    val durationMs: Long = 0L,
    val ncmSongId: Long? = null,
    val coverUrl: String? = null,
    val sourceLabel: String = "播放列表",
    val archivedAtMs: Long = 0L,
    val playlistId: Long? = null,
)

@Serializable
data class ArchivedPlaylistRecord(
    val playlistId: Long,
    val name: String,
    val coverUrl: String = "",
    val trackCount: Int = 0,
    val isLocal: Boolean = false,
    val archivedAtMs: Long = 0L,
)

@Serializable
data class ArchiveSnapshot(
    val tracks: List<ArchivedTrackRecord> = emptyList(),
    val playlists: List<ArchivedPlaylistRecord> = emptyList(),
)

object ArchiveStore {
    private const val FILE_NAME = "fluent_archive_v1.json"
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun tracksForPlaylist(tracks: List<ArchivedTrackRecord>, playlistId: Long): List<ArchivedTrackRecord> =
        tracks.filter { it.playlistId == playlistId }

    fun archivedNcmIdsForPlaylist(tracks: List<ArchivedTrackRecord>, playlistId: Long): Set<Long> =
        tracks.asSequence()
            .filter { it.playlistId == playlistId }
            .mapNotNull { it.ncmSongId }
            .toSet()

    @Synchronized
    fun load(context: Context): ArchiveSnapshot {
        val file = File(context.filesDir, FILE_NAME)
        if (!file.exists()) return ArchiveSnapshot()
        return runCatching {
            json.decodeFromString<ArchiveSnapshot>(file.readText(Charsets.UTF_8))
        }.getOrDefault(ArchiveSnapshot())
    }

    @Synchronized
    fun save(context: Context, snapshot: ArchiveSnapshot) {
        val file = File(context.filesDir, FILE_NAME)
        runCatching {
            file.writeText(json.encodeToString(snapshot), Charsets.UTF_8)
        }
    }
}
