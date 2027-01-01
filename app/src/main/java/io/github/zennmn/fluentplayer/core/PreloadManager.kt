package io.github.zennmn.fluentplayer.core

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import io.github.zennmn.fluentplayer.core.ncm.NcmAudioQuality
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

enum class PreloadMode(
    val id: String,
    val label: String,
    val description: String,
) {
    CONSERVATIVE(
        id = "conservative",
        label = "保守",
        description = "仅预加载后 1 首的封面、在线歌词与播放地址，不提前缓冲音频数据",
    ),
    BALANCED(
        id = "balanced",
        label = "均衡",
        description = "预加载上 1 首 + 后 2 首封面、歌词与地址，仅在 Wi-Fi 下预缓冲下一首音频",
    ),
    AGGRESSIVE(
        id = "aggressive",
        label = "激进",
        description = "不限网络预加载前后 2 首封面、歌词与地址，并提前预缓冲后 2 首音频",
    );

    companion object {
        fun fromId(id: String?): PreloadMode =
            entries.firstOrNull { it.id == id } ?: BALANCED
    }
}

data class PreloadPolicy(
    val prevCount: Int,
    val nextCount: Int,
    val audioPrebufferCount: Int,
    val audioWifiOnly: Boolean,
    val maxCacheBytes: Long,
)

fun PreloadMode.policy(): PreloadPolicy = when (this) {
    PreloadMode.CONSERVATIVE -> PreloadPolicy(
        prevCount = 0,
        nextCount = 1,
        audioPrebufferCount = 0,
        audioWifiOnly = true,
        maxCacheBytes = 0L,
    )
    PreloadMode.BALANCED -> PreloadPolicy(
        prevCount = 1,
        nextCount = 2,
        audioPrebufferCount = 1,
        audioWifiOnly = true,
        maxCacheBytes = 48L * 1024L * 1024L,
    )
    PreloadMode.AGGRESSIVE -> PreloadPolicy(
        prevCount = 2,
        nextCount = 2,
        audioPrebufferCount = 2,
        audioWifiOnly = false,
        maxCacheBytes = 128L * 1024L * 1024L,
    )
}

/**
 * Pure deterministic selection of adjacent tracks to preload, honoring LIST / SHUFFLE / ONE.
 * Returns upcoming tracks first (priority order), then previous tracks, deduplicated and
 * excluding the currently playing track.
 */
fun selectPreloadTargets(
    queue: PlaybackQueueState,
    prevCount: Int,
    nextCount: Int,
): List<TrackItem> {
    val items = queue.items
    if (items.size <= 1 || queue.repeatMode == RepeatMode.ONE) return emptyList()
    val currentIdx = queue.currentIndex
    if (currentIdx !in items.indices) return emptyList()

    val currentId = items[currentIdx].id
    val seen = LinkedHashSet<String>()
    seen.add(currentId)
    val result = ArrayList<TrackItem>()

    val useShuffleOrder = queue.repeatMode == RepeatMode.SHUFFLE &&
        queue.shuffleOrder.size == items.size &&
        queue.shufflePos in queue.shuffleOrder.indices

    fun resolveIndexAtOffset(offset: Int): Int = if (useShuffleOrder) {
        queue.shuffleOrder[(queue.shufflePos + offset).mod(queue.shuffleOrder.size)]
    } else {
        (currentIdx + offset).mod(items.size)
    }

    for (step in 1..nextCount.coerceAtLeast(0)) {
        val idx = resolveIndexAtOffset(step)
        val tr = items.getOrNull(idx) ?: continue
        if (seen.add(tr.id)) result.add(tr)
    }
    for (step in 1..prevCount.coerceAtLeast(0)) {
        val idx = resolveIndexAtOffset(-step)
        val tr = items.getOrNull(idx) ?: continue
        if (seen.add(tr.id)) result.add(tr)
    }
    return result
}

object PreloadManager {
    private const val DIR_NAME = "audio_prebuffer"
    private const val MAX_SINGLE_TRACK_BYTES = 24L * 1024L * 1024L

    private fun prebufferDir(context: Context): File =
        File(context.cacheDir, DIR_NAME).apply { if (!exists()) mkdirs() }

    private fun fileNameFor(songId: Long, quality: NcmAudioQuality): String =
        "ncm_${songId}_${quality.name.lowercase()}.bin"

    fun getPrebufferedFile(context: Context, songId: Long, quality: NcmAudioQuality): File? {
        val f = File(File(context.cacheDir, DIR_NAME), fileNameFor(songId, quality))
        return if (f.exists() && f.length() > 8_192L) {
            runCatching { f.setLastModified(System.currentTimeMillis()) }
            f
        } else {
            null
        }
    }

    fun isOnUnmeteredWifi(context: Context): Boolean = runCatching {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return@runCatching false
        val network = cm.activeNetwork ?: return@runCatching false
        val caps = cm.getNetworkCapabilities(network) ?: return@runCatching false
        caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
    }.getOrDefault(false)

    suspend fun prebufferAudioFile(
        context: Context,
        songId: Long,
        quality: NcmAudioQuality,
        audioUrl: String,
        maxTotalCacheBytes: Long,
    ): File? = withContext(Dispatchers.IO) {
        if (audioUrl.isBlank()) return@withContext null
        getPrebufferedFile(context, songId, quality)?.let { return@withContext it }

        val dir = prebufferDir(context)
        val target = File(dir, fileNameFor(songId, quality))
        val tmp = File(dir, "${target.name}.tmp")
        var conn: HttpURLConnection? = null
        try {
            conn = (URL(audioUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8_000
                readTimeout = 15_000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "Mozilla/5.0")
            }
            if (conn.responseCode !in 200..299) return@withContext null
            val contentLength = conn.contentLengthLong
            if (contentLength > MAX_SINGLE_TRACK_BYTES) return@withContext null

            var totalWritten = 0L
            conn.inputStream.use { input ->
                FileOutputStream(tmp).use { out ->
                    val buf = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buf)
                        if (read <= 0) break
                        totalWritten += read
                        if (totalWritten > MAX_SINGLE_TRACK_BYTES) {
                            tmp.delete()
                            return@withContext null
                        }
                        out.write(buf, 0, read)
                    }
                    out.flush()
                }
            }
            if (totalWritten < 8_192L) {
                tmp.delete()
                return@withContext null
            }
            if (contentLength > 0L && totalWritten < contentLength) {
                tmp.delete()
                return@withContext null
            }
            if (target.exists()) target.delete()
            if (!tmp.renameTo(target)) {
                tmp.copyTo(target, overwrite = true)
                tmp.delete()
            }
            if (maxTotalCacheBytes > 0L) {
                pruneIfNeeded(dir, maxTotalCacheBytes)
            }
            target
        } catch (_: Exception) {
            runCatching { tmp.delete() }
            null
        } finally {
            conn?.disconnect()
        }
    }

    fun prebufferCacheBytes(context: Context): Long {
        val dir = File(context.cacheDir, DIR_NAME)
        if (!dir.exists()) return 0L
        var total = 0L
        dir.listFiles()?.forEach { if (it.isFile) total += it.length() }
        return total
    }

    fun clearPrebufferCache(context: Context) {
        runCatching { File(context.cacheDir, DIR_NAME).deleteRecursively() }
    }

    /**
     * Prunes prebuffered audio files to stay within [maxBytes] (no-op when <= 0L meaning unlimited).
     */
    fun pruneCacheToLimit(context: Context, maxBytes: Long) {
        if (maxBytes <= 0L) return
        val dir = File(context.cacheDir, DIR_NAME)
        if (!dir.exists()) return
        pruneIfNeeded(dir, maxBytes)
    }

    private fun pruneIfNeeded(dir: File, maxBytes: Long) {
        val files = dir.listFiles()?.filter { it.isFile && !it.name.endsWith(".tmp") } ?: return
        var total = files.sumOf { it.length() }
        if (total <= maxBytes) return
        val sorted = files.sortedBy { it.lastModified() }
        for (f in sorted) {
            if (total <= maxBytes) break
            val len = f.length()
            if (f.delete()) total -= len
        }
    }
}
