package io.github.zennmn.fluentplayer.core

import org.junit.Assert.assertEquals
import org.junit.Test

class PlaybackStateStoreTest {
    private fun track(i: Int) = TrackItem(
        id = "t-$i",
        uriString = "ncm://$i",
        ncmSongId = i.toLong(),
        metadata = AudioMetadata(title = "Song $i", artist = "Artist"),
    )

    @Test
    fun trimQueueForPersistence_preservesSmallQueue() {
        val items = (0 until 25).map { track(it) }
        val q = PlaybackQueueState(items = items, currentIndex = 12)
        val (trimmed, newIdx) = trimQueueForPersistence(q, maxTracks = 200)
        assertEquals(25, trimmed.size)
        assertEquals(12, newIdx)
        assertEquals("t-12", trimmed[newIdx].id)
    }

    @Test
    fun trimQueueForPersistence_centersAroundActiveTrackForLargeQueue() {
        val items = (0 until 500).map { track(it) }
        val q = PlaybackQueueState(items = items, currentIndex = 310)
        val (trimmed, newIdx) = trimQueueForPersistence(q, maxTracks = 200)
        assertEquals(200, trimmed.size)
        assertEquals("t-310", trimmed[newIdx].id)

        val endQ = PlaybackQueueState(items = items, currentIndex = 495)
        val (endTrimmed, endIdx) = trimQueueForPersistence(endQ, maxTracks = 200)
        assertEquals(200, endTrimmed.size)
        assertEquals("t-495", endTrimmed[endIdx].id)
    }

    @Test
    fun trimQueueForPersistence_preservesThousandTrackPlaylistByDefault() {
        val items = (0 until 1200).map { track(it) }
        val q = PlaybackQueueState(items = items, currentIndex = 845)
        val (trimmed, newIdx) = trimQueueForPersistence(q)
        assertEquals(1200, trimmed.size)
        assertEquals(845, newIdx)
        assertEquals("t-845", trimmed[newIdx].id)
    }

    @Test
    fun localLibraryCodec_roundTripsAndFiltersDemoAndNcmTracks() {
        val local1 = TrackItem(
            id = "loc-1",
            uriString = "content://media/external/audio/media/42",
            metadata = AudioMetadata(
                fileName = "Lilypads.flac",
                containerFormat = "FLAC",
                title = "Lilypads",
                artist = "aethoro",
                album = "sketchbook.",
                durationMs = 209_000L,
                sampleRateHz = 44_100,
                bitrateBps = 960_000L,
            ),
        )
        val demo = TrackItem(id = "demo", uriString = "asset:///demo_song.wav", isDemo = true)
        val ncm = track(101)
        val encoded = LocalLibraryCodec.encode(listOf(local1, demo, ncm))
        val decoded = LocalLibraryCodec.decode(encoded)
        assertEquals(1, decoded.size)
        assertEquals("loc-1", decoded[0].id)
        assertEquals("content://media/external/audio/media/42", decoded[0].uriString)
        assertEquals("Lilypads", decoded[0].metadata.title)
        assertEquals("aethoro", decoded[0].metadata.artist)
        assertEquals("sketchbook.", decoded[0].metadata.album)
        assertEquals(44_100, decoded[0].metadata.sampleRateHz)
        assertEquals(209_000L, decoded[0].metadata.durationMs)
    }

    @Test
    fun queueSignature_isStableAcrossReadsAndSensitiveToOrderOrContent() {
        val listA = (0 until 50).map { track(it) }
        val sigA1 = computeQueueSignature(listA)
        val sigA2 = computeQueueSignatureFromIds(listA.map { it.id })
        assertEquals(sigA1, sigA2)

        val reordered = listA.toMutableList().apply {
            val tmp = this[1]
            this[1] = this[2]
            this[2] = tmp
        }
        val sigReordered = computeQueueSignature(reordered)
        org.junit.Assert.assertNotEquals(sigA1, sigReordered)

        val shorter = listA.dropLast(1)
        org.junit.Assert.assertNotEquals(sigA1, computeQueueSignature(shorter))
    }
}
