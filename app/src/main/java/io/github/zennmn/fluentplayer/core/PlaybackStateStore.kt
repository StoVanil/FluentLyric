package io.github.zennmn.fluentplayer.core

import android.content.Context
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.floatOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import java.io.File

data class SavedTrackEntry(
    val id: String,
    val uriString: String,
    val isDemo: Boolean = false,
    val ncmSongId: Long? = null,
    val ncmArtistId: Long? = null,
    val ncmAlbumId: Long? = null,
    val artworkUrl: String? = null,
    val fileName: String = "",
    val containerFormat: String = "",
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val durationMs: Long = 0L,
    val sampleRateHz: Int = 0,
    val bitrateBps: Long = 0L,
) {
    fun toTrackItem(): TrackItem = TrackItem(
        id = id,
        uriString = uriString,
        isDemo = isDemo,
        ncmSongId = ncmSongId,
        ncmArtistId = ncmArtistId ?: 0L,
        ncmAlbumId = ncmAlbumId ?: 0L,
        artworkUrl = artworkUrl,
        metadata = AudioMetadata(
            fileName = fileName,
            containerFormat = containerFormat,
            title = title,
            artist = artist,
            album = album,
            durationMs = durationMs,
            sampleRateHz = sampleRateHz,
            bitrateBps = bitrateBps,
        ),
    )

    companion object {
        fun from(track: TrackItem): SavedTrackEntry = SavedTrackEntry(
            id = track.id,
            uriString = track.uriString,
            isDemo = track.isDemo,
            ncmSongId = track.ncmSongId,
            ncmArtistId = track.ncmArtistId,
            ncmAlbumId = track.ncmAlbumId,
            artworkUrl = track.artworkUrl,
            fileName = track.metadata.fileName,
            containerFormat = track.metadata.containerFormat,
            title = track.metadata.title,
            artist = track.metadata.artist,
            album = track.metadata.album,
            durationMs = track.metadata.durationMs,
            sampleRateHz = track.metadata.sampleRateHz,
            bitrateBps = track.metadata.bitrateBps,
        )
    }
}

data class SavedPlaybackSnapshot(
    val tracks: List<SavedTrackEntry> = emptyList(),
    val currentIndex: Int = -1,
    val repeatModeName: String = RepeatMode.LIST.name,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val playbackSpeed: Float = 1.0f,
    val savedAtMs: Long = 0L,
) {
    fun toQueueState(): PlaybackQueueState {
        val items = tracks.map { it.toTrackItem() }
        val safeIdx = if (items.isEmpty()) -1 else currentIndex.coerceIn(0, items.lastIndex)
        val mode = RepeatMode.entries.firstOrNull { it.name == repeatModeName } ?: RepeatMode.LIST
        return PlaybackQueueState(items = items, currentIndex = safeIdx, repeatMode = mode)
    }
}

/**
 * Pure helper keeping at most [maxTracks] items centered around `queue.currentIndex`
 * so large playlists never bloat `last_playback_state.json`.
 */
fun trimQueueForPersistence(
    queue: PlaybackQueueState,
    maxTracks: Int = 2000,
): Pair<List<TrackItem>, Int> {
    val items = queue.items
    if (items.isEmpty()) return emptyList<TrackItem>() to -1
    val safeMax = maxTracks.coerceAtLeast(1)
    val safeIndex = queue.currentIndex.coerceIn(0, items.lastIndex)
    if (items.size <= safeMax) return items to safeIndex

    val half = safeMax / 2
    var start = (safeIndex - half).coerceAtLeast(0)
    var end = start + safeMax
    if (end > items.size) {
        end = items.size
        start = (end - safeMax).coerceAtLeast(0)
    }
    return items.subList(start, end) to (safeIndex - start)
}

internal fun computeQueueSignatureFromIds(ids: List<String>): String {
    if (ids.isEmpty()) return "0:0"
    var h = 1125899906842597L
    for (id in ids) {
        h = h * 31L + id.hashCode().toLong()
    }
    val mid = ids[ids.size / 2]
    return "${ids.size}:${ids.first().hashCode()}:${mid.hashCode()}:${ids.last().hashCode()}:$h"
}

internal fun computeQueueSignature(tracks: List<TrackItem>): String {
    if (tracks.isEmpty()) return "0:0"
    var h = 1125899906842597L
    for (track in tracks) {
        h = h * 31L + track.id.hashCode().toLong()
    }
    val mid = tracks[tracks.size / 2].id
    return "${tracks.size}:${tracks.first().id.hashCode()}:${mid.hashCode()}:${tracks.last().id.hashCode()}:$h"
}

class PlaybackStateStore(context: Context) {
    private val file = File(context.filesDir, "last_playback_state.json")
    private val progressFile = File(context.filesDir, "last_playback_progress.json")
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    @Volatile
    private var lastSavedQueueSignature: String? = null

    private fun writeAtomically(target: File, content: String) {
        val tmp = File(target.parentFile, "${target.name}.tmp")
        tmp.writeText(content)
        if (!tmp.renameTo(target)) {
            target.writeText(content)
            runCatching { tmp.delete() }
        }
    }

    @Synchronized
    fun save(
        queue: PlaybackQueueState,
        positionMs: Long,
        durationMs: Long,
        playbackSpeed: Float,
    ) {
        if (queue.items.isEmpty() || queue.currentTrack == null) {
            clear()
            return
        }
        val (trimmed, newIndex) = trimQueueForPersistence(queue, maxTracks = 2000)
        val queueSig = computeQueueSignature(trimmed)
        val safePos = positionMs.coerceAtLeast(0L)
        val safeDur = durationMs.coerceAtLeast(0L)
        val safeSpeed = playbackSpeed.coerceIn(0.5f, 2.5f)
        val savedAt = System.currentTimeMillis()
        runCatching {
            if (queueSig == lastSavedQueueSignature && file.exists()) {
                val delta = buildJsonObject {
                    put("queueSignature", queueSig)
                    put("currentIndex", newIndex)
                    put("repeatModeName", queue.repeatMode.name)
                    put("positionMs", safePos)
                    put("durationMs", safeDur)
                    put("playbackSpeed", safeSpeed)
                    put("savedAtMs", savedAt)
                }.toString()
                writeAtomically(progressFile, delta)
                return@runCatching
            }
            val encoded = buildJsonObject {
                put("currentIndex", newIndex)
                put("repeatModeName", queue.repeatMode.name)
                put("positionMs", safePos)
                put("durationMs", safeDur)
                put("playbackSpeed", safeSpeed)
                put("savedAtMs", savedAt)
                put(
                    "tracks",
                    buildJsonArray {
                        for (track in trimmed) {
                            val e = SavedTrackEntry.from(track)
                            add(
                                buildJsonObject {
                                    put("id", e.id)
                                    put("uriString", e.uriString)
                                    put("isDemo", e.isDemo)
                                    e.ncmSongId?.let { put("ncmSongId", it) }
                                    e.ncmArtistId?.let { put("ncmArtistId", it) }
                                    e.ncmAlbumId?.let { put("ncmAlbumId", it) }
                                    e.artworkUrl?.let { put("artworkUrl", it) }
                                    put("fileName", e.fileName)
                                    put("containerFormat", e.containerFormat)
                                    put("title", e.title)
                                    put("artist", e.artist)
                                    put("album", e.album)
                                    put("durationMs", e.durationMs)
                                    put("sampleRateHz", e.sampleRateHz)
                                    put("bitrateBps", e.bitrateBps)
                                },
                            )
                        }
                    },
                )
            }.toString()
            writeAtomically(file, encoded)
            lastSavedQueueSignature = queueSig
            if (progressFile.exists()) runCatching { progressFile.delete() }
        }
    }

    @Synchronized
    fun load(): SavedPlaybackSnapshot? {
        if (!file.exists()) return null
        return runCatching {
            val root = json.parseToJsonElement(file.readText()).jsonObject
            val tracksArr = root["tracks"]?.jsonArray ?: return null
            val tracks = tracksArr.mapNotNull { el ->
                val obj = el.jsonObject
                val id = obj["id"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                val uri = obj["uriString"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                SavedTrackEntry(
                    id = id,
                    uriString = uri,
                    isDemo = obj["isDemo"]?.jsonPrimitive?.booleanOrNull ?: false,
                    ncmSongId = obj["ncmSongId"]?.jsonPrimitive?.longOrNull,
                    ncmArtistId = obj["ncmArtistId"]?.jsonPrimitive?.longOrNull,
                    ncmAlbumId = obj["ncmAlbumId"]?.jsonPrimitive?.longOrNull,
                    artworkUrl = obj["artworkUrl"]?.jsonPrimitive?.contentOrNull,
                    fileName = obj["fileName"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                    containerFormat = obj["containerFormat"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                    title = obj["title"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                    artist = obj["artist"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                    album = obj["album"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                    durationMs = obj["durationMs"]?.jsonPrimitive?.longOrNull ?: 0L,
                    sampleRateHz = obj["sampleRateHz"]?.jsonPrimitive?.intOrNull ?: 0,
                    bitrateBps = obj["bitrateBps"]?.jsonPrimitive?.longOrNull ?: 0L,
                )
            }
            var currentIndex = root["currentIndex"]?.jsonPrimitive?.intOrNull ?: -1
            if (tracks.isEmpty() || currentIndex !in tracks.indices) return null
            var repeatModeName = root["repeatModeName"]?.jsonPrimitive?.contentOrNull ?: RepeatMode.LIST.name
            var positionMs = root["positionMs"]?.jsonPrimitive?.longOrNull ?: 0L
            var durationMs = root["durationMs"]?.jsonPrimitive?.longOrNull ?: 0L
            var playbackSpeed = root["playbackSpeed"]?.jsonPrimitive?.floatOrNull ?: 1.0f
            var savedAtMs = root["savedAtMs"]?.jsonPrimitive?.longOrNull ?: 0L

            val baseSig = computeQueueSignatureFromIds(tracks.map { it.id })
            lastSavedQueueSignature = baseSig

            if (progressFile.exists()) {
                runCatching {
                    val pObj = json.parseToJsonElement(progressFile.readText()).jsonObject
                    val pSig = pObj["queueSignature"]?.jsonPrimitive?.contentOrNull
                    val pSavedAt = pObj["savedAtMs"]?.jsonPrimitive?.longOrNull ?: 0L
                    val pIdx = pObj["currentIndex"]?.jsonPrimitive?.intOrNull ?: -1
                    if (pSig == baseSig && pSavedAt >= savedAtMs && pIdx in tracks.indices) {
                        currentIndex = pIdx
                        repeatModeName = pObj["repeatModeName"]?.jsonPrimitive?.contentOrNull ?: repeatModeName
                        positionMs = pObj["positionMs"]?.jsonPrimitive?.longOrNull ?: positionMs
                        durationMs = pObj["durationMs"]?.jsonPrimitive?.longOrNull ?: durationMs
                        playbackSpeed = pObj["playbackSpeed"]?.jsonPrimitive?.floatOrNull ?: playbackSpeed
                        savedAtMs = pSavedAt
                    }
                }
            }

            SavedPlaybackSnapshot(
                tracks = tracks,
                currentIndex = currentIndex,
                repeatModeName = repeatModeName,
                positionMs = positionMs,
                durationMs = durationMs,
                playbackSpeed = playbackSpeed,
                savedAtMs = savedAtMs,
            )
        }.getOrNull()
    }

    @Synchronized
    fun clear() {
        lastSavedQueueSignature = null
        runCatching {
            if (file.exists()) file.delete()
            if (progressFile.exists()) progressFile.delete()
        }
    }
}

/**
 * Pure JSON codec helpers for persisting imported/scanned local audio library items.
 */
object LocalLibraryCodec {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    fun encode(tracks: List<TrackItem>): String {
        val nonDemo = tracks.filter { !it.isDemo && it.ncmSongId == null }
        val arr = buildJsonArray {
            for (track in nonDemo) {
                val e = SavedTrackEntry.from(track)
                add(
                    buildJsonObject {
                        put("id", e.id)
                        put("uriString", e.uriString)
                        put("isDemo", false)
                        e.artworkUrl?.let { put("artworkUrl", it) }
                        put("fileName", e.fileName)
                        put("containerFormat", e.containerFormat)
                        put("title", e.title)
                        put("artist", e.artist)
                        put("album", e.album)
                        put("durationMs", e.durationMs)
                        put("sampleRateHz", e.sampleRateHz)
                        put("bitrateBps", e.bitrateBps)
                    },
                )
            }
        }
        return arr.toString()
    }

    fun decode(rawJson: String): List<TrackItem> {
        if (rawJson.isBlank()) return emptyList()
        return runCatching {
            val arr = json.parseToJsonElement(rawJson).jsonArray
            arr.mapNotNull { el ->
                val obj = el.jsonObject
                val id = obj["id"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                val uri = obj["uriString"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                val isDemo = obj["isDemo"]?.jsonPrimitive?.booleanOrNull ?: false
                if (isDemo || uri.isBlank()) return@mapNotNull null
                SavedTrackEntry(
                    id = id,
                    uriString = uri,
                    isDemo = false,
                    artworkUrl = obj["artworkUrl"]?.jsonPrimitive?.contentOrNull,
                    fileName = obj["fileName"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                    containerFormat = obj["containerFormat"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                    title = obj["title"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                    artist = obj["artist"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                    album = obj["album"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                    durationMs = obj["durationMs"]?.jsonPrimitive?.longOrNull ?: 0L,
                    sampleRateHz = obj["sampleRateHz"]?.jsonPrimitive?.intOrNull ?: 0,
                    bitrateBps = obj["bitrateBps"]?.jsonPrimitive?.longOrNull ?: 0L,
                ).toTrackItem()
            }
        }.getOrDefault(emptyList())
    }
}

/**
 * Persists the user's imported & scanned local audio library inside `filesDir/local_library.json`
 * so tracks remain available across app restarts.
 */
class LocalLibraryStore(context: Context) {
    private val file = File(context.filesDir, "local_library.json")

    @Synchronized
    fun save(tracks: List<TrackItem>) {
        runCatching {
            val encoded = LocalLibraryCodec.encode(tracks)
            val tmp = File(file.parentFile, "${file.name}.tmp")
            tmp.writeText(encoded)
            if (!tmp.renameTo(file)) {
                file.writeText(encoded)
                tmp.delete()
            }
        }
    }

    @Synchronized
    fun load(): List<TrackItem> {
        if (!file.exists()) return emptyList()
        return runCatching { LocalLibraryCodec.decode(file.readText()) }.getOrDefault(emptyList())
    }
}
