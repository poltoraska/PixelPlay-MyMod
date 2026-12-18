package com.theveloper.pixelplay.presentation.components

import com.theveloper.pixelplay.data.model.Song
import org.junit.Assert.*
import org.junit.Test

class PlaylistCollageSongsTest {
    private fun song(id: String, artwork: String?) = Song.emptySong().copy(id = id, albumArtUriString = artwork)

    @Test fun `tracks from the same album occupy only one cover slot`() {
        val songs = listOf(song("1", "album-a"), song("2", "album-a"), song("3", "album-b"))
        assertEquals(listOf("1", "3"), playlistCollageSongs(songs).map { it.id })
    }

    @Test fun `missing artwork does not displace a usable album cover`() {
        val songs = listOf(song("1", null), song("2", ""), song("3", " "), song("4", "album"))
        assertEquals(listOf("4"), playlistCollageSongs(songs).map { it.id })
    }

    @Test fun `selection is bounded and retains playlist order`() {
        val songs = (1..100).map { song("$it", "album-$it") }
        assertEquals(listOf("1", "2", "3", "4"), playlistCollageSongs(songs).map { it.id })
        assertEquals(100, songs.size)
    }

    @Test fun `empty playlists can use the icon fallback`() {
        assertTrue(playlistCollageSongs(emptyList()).isEmpty())
    }
}
