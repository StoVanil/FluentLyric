package io.github.zennmn.fluentplayer.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PreloadManagerTest {
    private fun track(i: Int) = TrackItem(
        id = "t-$i",
        uriString = "ncm://$i",
        ncmSongId = i.toLong(),
        metadata = AudioMetadata(title = "Song $i", artist = "Artist $i"),
    )

    @Test
    fun preloadModePolicies_matchConservativeBalancedAggressive() {
        val c = PreloadMode.CONSERVATIVE.policy()
        assertEquals(0, c.prevCount)
        assertEquals(1, c.nextCount)
        assertEquals(0, c.audioPrebufferCount)
        assertTrue(c.audioWifiOnly)

        val b = PreloadMode.BALANCED.policy()
        assertEquals(1, b.prevCount)
        assertEquals(2, b.nextCount)
        assertEquals(1, b.audioPrebufferCount)
        assertTrue(b.audioWifiOnly)

        val a = PreloadMode.AGGRESSIVE.policy()
        assertEquals(2, a.prevCount)
        assertEquals(2, a.nextCount)
        assertEquals(2, a.audioPrebufferCount)
        assertFalse(a.audioWifiOnly)

        assertEquals(PreloadMode.BALANCED, PreloadMode.fromId(null))
        assertEquals(PreloadMode.BALANCED, PreloadMode.fromId("unknown"))
        assertEquals(PreloadMode.CONSERVATIVE, PreloadMode.fromId("conservative"))
        assertEquals(PreloadMode.AGGRESSIVE, PreloadMode.fromId("aggressive"))
    }

    @Test
    fun selectPreloadTargets_respectsListWrapAroundAndDeduplicates() {
        val items = (0 until 5).map { track(it) }
        val q = PlaybackQueueState(items = items, currentIndex = 0, repeatMode = RepeatMode.LIST)
        val targets = selectPreloadTargets(q, prevCount = 1, nextCount = 2)
        assertEquals(listOf("t-1", "t-2", "t-4"), targets.map { it.id })

        val tiny = PlaybackQueueState(items = (0 until 2).map { track(it) }, currentIndex = 0, repeatMode = RepeatMode.LIST)
        assertEquals(listOf("t-1"), selectPreloadTargets(tiny, prevCount = 2, nextCount = 2).map { it.id })
    }

    @Test
    fun selectPreloadTargets_returnsEmptyForRepeatOneAndSingleItem() {
        val items = (0 until 4).map { track(it) }
        assertTrue(selectPreloadTargets(PlaybackQueueState(items = items, currentIndex = 1, repeatMode = RepeatMode.ONE), 2, 2).isEmpty())
        assertTrue(selectPreloadTargets(PlaybackQueueState(items = listOf(track(0)), currentIndex = 0, repeatMode = RepeatMode.LIST), 2, 2).isEmpty())
    }

    @Test
    fun selectPreloadTargets_honorsShuffleOrder() {
        val items = (0 until 5).map { track(it) }
        val q = PlaybackQueueState(
            items = items,
            currentIndex = 3,
            repeatMode = RepeatMode.SHUFFLE,
            shuffleOrder = listOf(2, 0, 3, 4, 1),
            shufflePos = 2,
        )
        val targets = selectPreloadTargets(q, prevCount = 1, nextCount = 2)
        assertEquals(listOf("t-4", "t-1", "t-0"), targets.map { it.id })
    }
}
