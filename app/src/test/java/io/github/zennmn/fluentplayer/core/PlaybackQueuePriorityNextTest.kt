package io.github.zennmn.fluentplayer.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackQueuePriorityNextTest {

    private fun track(i: Int) = TrackItem(
        id = "t$i",
        uriString = "content://track/$i",
        metadata = AudioMetadata(title = "Track $i", artist = "Artist $i", durationMs = 180_000L),
    )

    @Test
    fun shuffleMode_priorityNextPlaysInExactQueuedOrderBeforeShuffle() {
        val items = (0..5).map { track(it) }
        var queue = PlaybackQueueState(
            items = items,
            currentIndex = 0,
            repeatMode = RepeatMode.SHUFFLE,
            shuffleOrder = listOf(0, 4, 2, 5, 1, 3),
            shufflePos = 0,
        )

        // Swipe track 3 then track 1 as "play next"
        queue = queue.moveTrackToNext("t3")
        queue = queue.moveTrackToNext("t1")

        // Peek and advance must strictly follow priorityNextIds: t3 -> t1
        val peek1 = queue.peekNextIndex(autoAdvance = false)
        assertEquals("t3", queue.items[peek1].id)
        queue = queue.advanceToNext(autoAdvance = false)
        assertEquals("t3", queue.currentTrack?.id)

        val peek2 = queue.peekNextIndex(autoAdvance = false)
        assertEquals("t1", queue.items[peek2].id)
        queue = queue.advanceToNext(autoAdvance = false)
        assertEquals("t1", queue.currentTrack?.id)

        // Priority queue is now drained and shuffle resumes cleanly
        assertTrue(queue.priorityNextIds.isEmpty())
    }

    @Test
    fun insertNext_externalTrackTakesPriorityInShuffleMode() {
        val items = (0..3).map { track(it) }
        var queue = PlaybackQueueState(
            items = items,
            currentIndex = 0,
            repeatMode = RepeatMode.SHUFFLE,
            shuffleOrder = listOf(0, 2, 3, 1),
            shufflePos = 0,
        )

        val ext = track(99)
        queue = queue.insertNext(ext)
        assertEquals("t99", queue.items[queue.peekNextIndex(autoAdvance = false)].id)
        queue = queue.advanceToNext(autoAdvance = true)
        assertEquals("t99", queue.currentTrack?.id)
        assertFalse(queue.priorityNextIds.contains("t99"))
    }
}
