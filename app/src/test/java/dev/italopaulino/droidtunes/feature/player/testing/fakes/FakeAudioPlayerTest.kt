package dev.italopaulino.droidtunes.feature.player.testing.fakes

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isTrue
import dev.italopaulino.droidtunes.core.testing.fixtures.aSong
import org.junit.Test

class FakeAudioPlayerTest {
    private val song = aSong()

    @Test
    fun `prepare with same playlist and index is idempotent`() {
        // Given
        val player = FakeAudioPlayer()
        player.prepare(listOf(song), 0)

        // When
        player.prepare(listOf(song), 0)

        // Then
        assertThat(player.preparedPlaylist).isEqualTo(listOf(song))
        assertThat(player.preparedStartIndex).isEqualTo(0)
        assertThat(player.state.value.isPlaying).isTrue()
    }

    @Test
    fun `prepare with different playlist replaces previous`() {
        // Given
        val player = FakeAudioPlayer()
        val otherSong = song.copy(trackId = 2L)
        player.prepare(listOf(song), 0)

        // When
        player.prepare(listOf(otherSong), 0)

        // Then
        assertThat(player.preparedPlaylist).isEqualTo(listOf(otherSong))
    }

    @Test
    fun `prepare with different start index replaces previous`() {
        // Given
        val player = FakeAudioPlayer()
        player.prepare(listOf(song), 0)

        // When
        player.prepare(listOf(song), 1)

        // Then
        assertThat(player.preparedStartIndex).isEqualTo(1)
    }
}
