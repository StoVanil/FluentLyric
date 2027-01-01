package io.github.zennmn.fluentplayer.core.source

import io.github.zennmn.fluentplayer.core.ListeningStatsAggregator
import io.github.zennmn.fluentplayer.core.PlayerActionButton
import io.github.zennmn.fluentplayer.core.PlayerCustomActions
import io.github.zennmn.fluentplayer.core.TrackItem
import io.github.zennmn.fluentplayer.core.ncm.NcmFeedCacheSnapshot
import io.github.zennmn.fluentplayer.core.ncm.NcmListCacheStore
import io.github.zennmn.fluentplayer.core.ncm.NcmPlaylist
import io.github.zennmn.fluentplayer.core.ncm.NcmSong
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class MyGoPluginSupportTest {

    @Test
    fun parseManifest_readsFieldsAndFiltersPrivateDomains() {
        val manifestJson = """
            {
              "id": "ytmusic",
              "name": "YouTube Music",
              "version": "1.2.3",
              "main": "./dist/index.js",
              "playback": "stream",
              "permissions": {
                "network": ["*.music.youtube.com", "127.0.0.1", "api.example.org"]
              },
              "requestHeaders": {
                "Referer": "https://music.youtube.com/"
              }
            }
        """.trimIndent()

        val manifest = MyGoPluginParser.parseManifest(manifestJson).getOrThrow()
        assertEquals("ytmusic", manifest.id)
        assertEquals("YouTube Music", manifest.name)
        assertEquals("1.2.3", manifest.version)
        assertEquals("dist/index.js", manifest.main)
        assertEquals(listOf("music.youtube.com", "api.example.org"), manifest.networkDomains)
        assertEquals("https://music.youtube.com/", manifest.requestHeaders["Referer"])
    }

    @Test
    fun normalizeRepoInput_supportsSlugUrlAndDeepLink() {
        assertEquals(
            "egoist" to "mygo-music-youtube-music",
            MyGoPluginParser.normalizeRepoInput("egoist/mygo-music-youtube-music"),
        )
        assertEquals(
            "egoist" to "mygo-music-youtube-music",
            MyGoPluginParser.normalizeRepoInput("https://github.com/egoist/mygo-music-youtube-music.git"),
        )
        assertEquals(
            "egoist" to "mygo-music-youtube-music",
            MyGoPluginParser.normalizeRepoInput("mygo-music://install-plugin?repo=egoist%2Fmygo-music-youtube-music"),
        )
        assertNull(MyGoPluginParser.normalizeRepoInput("not-a-repo"))
    }

    @Test
    fun transformEsmToSandboxCjs_convertsExportsCleanly() {
        val esm = """
            export async function search(q) { return []; }
            export function getStreamUrl(id) { return "https://cdn.example.com/a.mp3"; }
            export default { search, getStreamUrl };
        """.trimIndent()
        val cjs = MyGoPluginParser.transformEsmToSandboxCjs(esm)
        assertTrue(cjs.contains("exports.search = async function search("))
        assertTrue(cjs.contains("exports.getStreamUrl = function getStreamUrl("))
        assertTrue(cjs.contains("module.exports = { search, getStreamUrl };"))
    }

    @Test
    fun parseZipPackage_loadsPluginJsonAndEntryScript() {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zos ->
            zos.putNextEntry(ZipEntry("plugin-demo/plugin.json"))
            zos.write("""{"id":"demo","name":"Demo Plugin","version":"0.4.0","main":"index.js","permissions":{"network":["cdn.example.com"]}}""".toByteArray())
            zos.closeEntry()
            zos.putNextEntry(ZipEntry("plugin-demo/index.js"))
            zos.write("""export async function getStreamUrl(id) { return "https://cdn.example.com/" + id + ".mp3"; }""".toByteArray())
            zos.closeEntry()
        }
        val record = MyGoPluginParser.parseZipPackage(out.toByteArray()).getOrThrow()
        assertEquals("mygo_demo", record.id)
        assertEquals("Demo Plugin", record.name)
        assertEquals("0.4.0", record.version)
        assertEquals(ScriptSourceFormat.MYGO_PLUGIN, record.format)
        assertTrue(record.allowedDomains.contains("cdn.example.com"))
        assertTrue(ScriptSourceSecurity.verifyScriptIntegrity(record))
    }

    @Test
    fun listeningStats_tracksAndPersistsFirstPlayedAtMs() {
        val agg = ListeningStatsAggregator()
        val track = TrackItem(
            id = "ncm_42",
            uriString = "https://example.com/42.mp3",
            ncmSongId = 42L,
        )
        agg.recordTrackPlayStart(track, nowMs = 1_700_000_000_000L)
        agg.recordTrackPlayStart(track, nowMs = 1_700_000_600_000L)
        val raw = agg.toJsonString()

        val restored = ListeningStatsAggregator()
        restored.loadFromJsonString(raw)
        val stat = restored.getTrackStat(42L)
        assertNotNull(stat)
        assertEquals(2, stat?.playCount)
        assertEquals(1_700_000_000_000L, stat?.firstPlayedAtMs)
        assertEquals(1_700_000_600_000L, stat?.lastPlayedAtMs)
    }

    @Test
    fun ncmListCache_roundTripsFeedSnapshot() {
        val snap = NcmFeedCacheSnapshot(
            personalizedPlaylists = listOf(NcmPlaylist(1L, "雷达歌单", "https://img/1.jpg", 30, 9999L, "网易云")),
            toplists = listOf(NcmPlaylist(3778678L, "热歌榜", "https://img/2.jpg", 200, 123456L, "官方")),
            recommendedSongs = listOf(NcmSong(10L, "SOS", "SZA", "SOS", "https://img/3.jpg", 118000L)),
            dailySongs = listOf(NcmSong(11L, "Kill Bill", "SZA", "SOS", "https://img/4.jpg", 154000L)),
            savedAtMs = 1_700_000_000_000L,
        )
        val decoded = NcmListCacheStore.decodeFeedSnapshot(NcmListCacheStore.encodeFeedSnapshot(snap))
        assertEquals(snap.personalizedPlaylists.size, decoded.personalizedPlaylists.size)
        assertEquals("热歌榜", decoded.toplists.first().name)
        assertEquals("SOS", decoded.recommendedSongs.first().name)
        assertEquals(11L, decoded.dailySongs.first().id)
    }

    @Test
    fun playerCustomActions_exposesSelectableTransportSides() {
        assertEquals(PlayerActionButton.REPEAT_MODE, PlayerCustomActions.DefaultTransportLeft)
        assertEquals(PlayerActionButton.SPEED, PlayerCustomActions.DefaultTransportRight)
        assertTrue(PlayerCustomActions.SelectableTransportSidePool.contains(PlayerActionButton.FAVORITE))
        assertTrue(PlayerCustomActions.SelectableTransportSidePool.contains(PlayerActionButton.QUEUE))
    }
}
