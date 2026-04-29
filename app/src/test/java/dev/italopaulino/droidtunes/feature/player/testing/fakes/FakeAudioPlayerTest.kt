package dev.italopaulino.droidtunes.feature.player.testing.fakes

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isTrue
import dev.italopaulino.droidtunes.core.domain.model.Song
import org.junit.Test

class FakeAudioPlayerTest {
    private val song = Song(
        trackId = 1L,
        trackName = "Song",
        artistName = "Artist",
        collectionName = "Album",
        collectionId = 1L,
        artworkUrlSmall = "url",
        artworkUrlLarge = "url600",
        previewUrl = "preview",
        trackTimeMillis = 5000L,
        trackNumber = 1,
    )

    @Test
    fun `prepare with same playlist and index is idempotent`() {
        val player = FakeAudioPlayer()
        player.prepare(listOf(song), 0)

        player.prepare(listOf(song), 0)

        assertThat(player.preparedPlaylist).isEqualTo(listOf(song))
        assertThat(player.preparedStartIndex).isEqualTo(0)
        assertThat(player.state.value.isPlaying).isTrue()
    }

    @Test
    fun `prepare with different playlist replaces previous`() {
        val player = FakeAudioPlayer()
        val otherSong = song.copy(trackId = 2L)
        player.prepare(listOf(song), 0)

        player.prepare(listOf(otherSong), 0)

        assertThat(player.preparedPlaylist).isEqualTo(listOf(otherSong))
    }

    @Test
    fun `prepare with different start index replaces previous`() {
        val player = FakeAudioPlayer()
        player.prepare(listOf(song), 0)

        player.prepare(listOf(song), 1)

        assertThat(player.preparedStartIndex).isEqualTo(1)
    }
}
