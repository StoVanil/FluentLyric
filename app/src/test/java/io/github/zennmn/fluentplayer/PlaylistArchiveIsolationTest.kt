package io.github.zennmn.fluentplayer

import io.github.zennmn.fluentplayer.core.ArchiveSnapshot
import io.github.zennmn.fluentplayer.core.ArchiveStore
import io.github.zennmn.fluentplayer.core.ArchivedTrackRecord
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaylistArchiveIsolationTest {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Test
    fun playlistArchiveBucketsAreStrictlyIsolatedPerPlaylistId() {
        val sharedSongId = 123456L
        val recordA = ArchivedTrackRecord(
            id = "ncm:$sharedSongId",
            title = "Shared Song",
            artist = "Artist A",
            uriString = "ncm://$sharedSongId",
            ncmSongId = sharedSongId,
            sourceLabel = "Playlist A",
            playlistId = 101L,
            archivedAtMs = 1_000L,
        )
        val recordB = ArchivedTrackRecord(
            id = "ncm:789012",
            title = "Other Song",
            artist = "Artist B",
            uriString = "ncm://789012",
            ncmSongId = 789012L,
            sourceLabel = "Playlist B",
            playlistId = 202L,
            archivedAtMs = 2_000L,
        )
        val legacyRecord = ArchivedTrackRecord(
            id = "local:1",
            title = "Legacy Song",
            artist = "Legacy Artist",
            uriString = "content://legacy/1",
            playlistId = null,
            archivedAtMs = 500L,
        )

        val all = listOf(recordA, recordB, legacyRecord)

        val playlistA = ArchiveStore.tracksForPlaylist(all, 101L)
        val playlistB = ArchiveStore.tracksForPlaylist(all, 202L)
        val playlistC = ArchiveStore.tracksForPlaylist(all, 303L)

        assertEquals(listOf(recordA), playlistA)
        assertEquals(listOf(recordB), playlistB)
        assertTrue(playlistC.isEmpty())

        assertEquals(setOf(sharedSongId), ArchiveStore.archivedNcmIdsForPlaylist(all, 101L))
        assertEquals(setOf(789012L), ArchiveStore.archivedNcmIdsForPlaylist(all, 202L))
        assertTrue(ArchiveStore.archivedNcmIdsForPlaylist(all, 303L).isEmpty())

        // Clearing playlist A must leave playlist B and legacy record untouched
        val afterClearA = all.filterNot { it.playlistId == 101L }
        assertTrue(ArchiveStore.tracksForPlaylist(afterClearA, 101L).isEmpty())
        assertEquals(listOf(recordB), ArchiveStore.tracksForPlaylist(afterClearA, 202L))
        assertEquals(1, afterClearA.count { it.playlistId == null })
    }

    @Test
    fun legacyArchivedTrackJsonWithoutPlaylistIdDeserializesSafely() {
        val legacyJson = """
            {
              "tracks": [
                {
                  "id": "ncm:42",
                  "title": "Old Track",
                  "artist": "Old Artist",
                  "uriString": "ncm://42",
                  "ncmSongId": 42,
                  "sourceLabel": "播放队列",
                  "archivedAtMs": 12345
                }
              ],
              "playlists": []
            }
        """.trimIndent()

        val decoded = json.decodeFromString<ArchiveSnapshot>(legacyJson)
        assertEquals(1, decoded.tracks.size)
        assertNull(decoded.tracks[0].playlistId)
        assertEquals(42L, decoded.tracks[0].ncmSongId)
    }
}
