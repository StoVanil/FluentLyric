package io.github.zennmn.fluentplayer.core.ncm

import android.content.Context
import android.util.LruCache
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import java.io.File

data class NcmFeedCacheSnapshot(
    val personalizedPlaylists: List<NcmPlaylist> = emptyList(),
    val toplists: List<NcmPlaylist> = emptyList(),
    val recommendedSongs: List<NcmSong> = emptyList(),
    val dailySongs: List<NcmSong> = emptyList(),
    val savedAtMs: Long = 0L,
)

/**
 * Persistent JSON + LRU cache for NetEase recommend feed, user playlists,
 * and playlist track lists so screens paint instantly while refreshing in background.
 */
object NcmListCacheStore {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private val playlistMemCache = LruCache<Long, List<NcmSong>>(30)
    private val lock = Any()

    private fun cacheDir(context: Context): File =
        File(context.filesDir, "ncm_list_cache").apply { mkdirs() }

    private fun playlistDir(context: Context): File =
        File(cacheDir(context), "playlists").apply { mkdirs() }

    fun saveFeed(
        context: Context,
        personalizedPlaylists: List<NcmPlaylist>,
        toplists: List<NcmPlaylist>,
        recommendedSongs: List<NcmSong>,
        dailySongs: List<NcmSong>,
        nowMs: Long = System.currentTimeMillis(),
    ) = synchronized(lock) {
        runCatching {
            val file = File(cacheDir(context), "feed.json")
            val payload = encodeFeedSnapshot(
                NcmFeedCacheSnapshot(
                    personalizedPlaylists = personalizedPlaylists,
                    toplists = toplists,
                    recommendedSongs = recommendedSongs,
                    dailySongs = dailySongs,
                    savedAtMs = nowMs,
                ),
            )
            atomicWrite(file, payload)
        }
    }

    fun loadFeed(context: Context): NcmFeedCacheSnapshot? = synchronized(lock) {
        val file = File(cacheDir(context), "feed.json")
        if (!file.exists()) return null
        runCatching { decodeFeedSnapshot(file.readText(Charsets.UTF_8)) }.getOrNull()
    }

    fun saveUserPlaylists(context: Context, uid: Long, playlists: List<NcmPlaylist>) = synchronized(lock) {
        if (uid <= 0L) return@synchronized
        runCatching {
            val file = File(cacheDir(context), "user_playlists_$uid.json")
            atomicWrite(file, encodePlaylistsArray(playlists).toString())
        }
    }

    fun loadUserPlaylists(context: Context, uid: Long): List<NcmPlaylist> = synchronized(lock) {
        if (uid <= 0L) return emptyList()
        val file = File(cacheDir(context), "user_playlists_$uid.json")
        if (!file.exists()) return emptyList()
        runCatching { decodePlaylistsArray(json.parseToJsonElement(file.readText(Charsets.UTF_8)).jsonArray) }
            .getOrDefault(emptyList())
    }

    fun savePlaylistTracks(context: Context, playlistId: Long, songs: List<NcmSong>) = synchronized(lock) {
        if (songs.isEmpty()) return@synchronized
        playlistMemCache.put(playlistId, songs)
        runCatching {
            val file = File(playlistDir(context), "pl_$playlistId.json")
            atomicWrite(file, encodeSongsArray(songs).toString())
        }
    }

    fun loadPlaylistTracks(context: Context, playlistId: Long): List<NcmSong> = synchronized(lock) {
        playlistMemCache.get(playlistId)?.let { return it }
        val file = File(playlistDir(context), "pl_$playlistId.json")
        if (!file.exists()) return emptyList()
        val parsed = runCatching {
            decodeSongsArray(json.parseToJsonElement(file.readText(Charsets.UTF_8)).jsonArray)
        }.getOrDefault(emptyList())
        if (parsed.isNotEmpty()) playlistMemCache.put(playlistId, parsed)
        parsed
    }

    internal fun encodeFeedSnapshot(snap: NcmFeedCacheSnapshot): String = buildJsonObject {
        put("savedAtMs", snap.savedAtMs)
        put("personalized", encodePlaylistsArray(snap.personalizedPlaylists))
        put("toplists", encodePlaylistsArray(snap.toplists))
        put("recommendedSongs", encodeSongsArray(snap.recommendedSongs))
        put("dailySongs", encodeSongsArray(snap.dailySongs))
    }.toString()

    internal fun decodeFeedSnapshot(raw: String): NcmFeedCacheSnapshot {
        val o = json.parseToJsonElement(raw).jsonObject
        return NcmFeedCacheSnapshot(
            personalizedPlaylists = (o["personalized"] as? JsonArray)?.let { decodePlaylistsArray(it) }.orEmpty(),
            toplists = (o["toplists"] as? JsonArray)?.let { decodePlaylistsArray(it) }.orEmpty(),
            recommendedSongs = (o["recommendedSongs"] as? JsonArray)?.let { decodeSongsArray(it) }.orEmpty(),
            dailySongs = (o["dailySongs"] as? JsonArray)?.let { decodeSongsArray(it) }.orEmpty(),
            savedAtMs = o.longVal("savedAtMs"),
        )
    }

    internal fun encodeSongsArray(songs: List<NcmSong>): JsonArray = buildJsonArray {
        songs.forEach { s ->
            add(
                buildJsonObject {
                    put("id", s.id)
                    put("name", s.name)
                    put("artists", s.artists)
                    put("album", s.album)
                    put("artworkUrl", s.artworkUrl)
                    put("durationMs", s.durationMs)
                    put("artistId", s.artistId)
                    put("albumId", s.albumId)
                    put("fee", s.fee)
                },
            )
        }
    }

    internal fun decodeSongsArray(arr: JsonArray): List<NcmSong> = arr.mapNotNull { el ->
        val o = el as? JsonObject ?: return@mapNotNull null
        val id = o.longVal("id")
        if (id == 0L) return@mapNotNull null
        NcmSong(
            id = id,
            name = o.str("name"),
            artists = o.str("artists"),
            album = o.str("album"),
            artworkUrl = o.str("artworkUrl"),
            durationMs = o.longVal("durationMs"),
            artistId = o.longVal("artistId"),
            albumId = o.longVal("albumId"),
            fee = o.intVal("fee"),
        )
    }

    private fun encodePlaylistsArray(playlists: List<NcmPlaylist>): JsonArray = buildJsonArray {
        playlists.forEach { p ->
            add(
                buildJsonObject {
                    put("id", p.id)
                    put("name", p.name)
                    put("coverUrl", p.coverUrl)
                    put("trackCount", p.trackCount)
                    put("playCount", p.playCount)
                    put("creatorName", p.creatorName)
                    put("creatorUid", p.creatorUid)
                    put("isDailyRecommend", p.isDailyRecommend)
                },
            )
        }
    }

    private fun decodePlaylistsArray(arr: JsonArray): List<NcmPlaylist> = arr.mapNotNull { el ->
        val o = el as? JsonObject ?: return@mapNotNull null
        NcmPlaylist(
            id = o.longVal("id"),
            name = o.str("name"),
            coverUrl = o.str("coverUrl"),
            trackCount = o.intVal("trackCount"),
            playCount = o.longVal("playCount"),
            creatorName = o.str("creatorName"),
            creatorUid = o.longVal("creatorUid"),
            isDailyRecommend = (o["isDailyRecommend"] as? JsonPrimitive)?.booleanOrNull ?: false,
        )
    }

    private fun atomicWrite(target: File, text: String) {
        val tmp = File(target.parentFile, "${target.name}.tmp")
        tmp.writeText(text, Charsets.UTF_8)
        if (!tmp.renameTo(target)) {
            target.writeText(text, Charsets.UTF_8)
            runCatching { tmp.delete() }
        }
    }

    private fun JsonObject.str(key: String): String =
        (this[key] as? JsonPrimitive)?.contentOrNull.orEmpty()

    private fun JsonObject.intVal(key: String): Int =
        (this[key] as? JsonPrimitive)?.intOrNull ?: 0

    private fun JsonObject.longVal(key: String): Long =
        (this[key] as? JsonPrimitive)?.longOrNull ?: 0L
}
