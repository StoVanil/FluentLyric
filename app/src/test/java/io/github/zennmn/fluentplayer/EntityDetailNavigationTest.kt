package io.github.zennmn.fluentplayer

import io.github.zennmn.fluentplayer.core.ncm.NcmAlbum
import io.github.zennmn.fluentplayer.core.ncm.NcmAlbumDetail
import io.github.zennmn.fluentplayer.core.ncm.NcmArtist
import io.github.zennmn.fluentplayer.core.ncm.NcmArtistDetail
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EntityDetailNavigationTest {

    private fun artist(id: Long) = NcmArtistDetail(
        artist = NcmArtist(id = id, name = "Artist $id", avatarUrl = ""),
        hotSongs = emptyList(),
        albums = emptyList(),
    )

    private fun album(id: Long) = NcmAlbumDetail(
        album = NcmAlbum(id = id, name = "Album $id", artistName = "Artist", coverUrl = ""),
        songs = emptyList(),
    )

    @Test
    fun artistToAlbumPushesBackStackAndPopsBackWithoutReturningHome() {
        val nav = EntityDetailNavigator()
        assertEquals(0, nav.depth(hasActive = false))

        // Open artist 10 from home
        val s0 = PlayerUiState()
        nav.pushCurrent(s0, nextKey = "artist_10")
        assertEquals(1, nav.depth(hasActive = true))
        val s1 = s0.copy(ncmSelectedArtist = artist(10), entityDetailDepth = 1)

        // Open album 200 directly from artist 10 (no intermediate null state!)
        nav.pushCurrent(s1, nextKey = "album_200")
        assertEquals(2, nav.depth(hasActive = true))

        // Pop from album 200 restores artist 10 cleanly
        val popped1 = nav.pop()
        assertTrue(popped1 is EntityDetailEntry.Artist)
        assertEquals(10L, (popped1 as EntityDetailEntry.Artist).detail.artist.id)
        assertEquals(1, nav.depth(hasActive = true))

        // Pop from artist 10 returns home (null)
        val popped2 = nav.pop()
        assertNull(popped2)
        assertEquals(0, nav.depth(hasActive = false))
    }

    @Test
    fun openingSameEntityDoesNotDuplicateBackStackAndClearResetsDepth() {
        val nav = EntityDetailNavigator()
        val s1 = PlayerUiState(ncmSelectedArtist = artist(10), entityDetailDepth = 1)
        nav.pushCurrent(s1, nextKey = "artist_10")
        assertEquals(1, nav.depth(hasActive = true))

        nav.pushCurrent(s1, nextKey = "album_200")
        assertEquals(2, nav.depth(hasActive = true))

        val s2 = PlayerUiState(ncmSelectedAlbum = album(200), entityDetailDepth = 2)
        nav.pushCurrent(s2, nextKey = "album_200")
        assertEquals(2, nav.depth(hasActive = true))

        nav.clear()
        assertEquals(0, nav.depth(hasActive = false))
        assertNull(nav.pop())
    }
}
