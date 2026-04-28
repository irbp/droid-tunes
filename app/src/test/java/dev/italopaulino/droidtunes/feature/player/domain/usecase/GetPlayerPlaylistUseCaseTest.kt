package dev.italopaulino.droidtunes.feature.player.domain.usecase

import app.cash.turbine.test
import assertk.assertThat
import assertk.assertions.hasSize
import assertk.assertions.isEqualTo
import assertk.assertions.isNotNull
import assertk.assertions.isNull
import dev.italopaulino.droidtunes.core.domain.model.Song
import dev.italopaulino.droidtunes.core.testing.fakes.FakeAlbumRepository
import dev.italopaulino.droidtunes.core.testing.fixtures.anAlbum
import dev.italopaulino.droidtunes.core.testing.fixtures.anAlbumWithSongs
import dev.italopaulino.droidtunes.feature.search.testing.fakes.FakeSongRepository
import kotlinx.coroutines.test.runTest
import org.junit.Test

class GetPlayerPlaylistUseCaseTest {
    private val fakeAlbumRepository = FakeAlbumRepository()
    private val fakeSongRepository = FakeSongRepository()
    private val useCase = GetPlayerPlaylistUseCase(fakeAlbumRepository, fakeSongRepository)

    @Test
    fun `returns album when repository finds it`() =
        runTest {
            val album = anAlbumWithSongs(
                album = anAlbum(collectionId = 10L),
                songs = listOf(
                    Song(
                        trackId = 1L,
                        trackName = "Song",
                        artistName = "Artist",
                        collectionName = "Album",
                        collectionId = 10L,
                        artworkUrlSmall = "url",
                        artworkUrlLarge = "url600",
                        previewUrl = "preview",
                        trackTimeMillis = 100L,
                        trackNumber = 1,
                    ),
                ),
            )

            useCase(collectionId = 10L, trackId = 1L).test {
                fakeAlbumRepository.emitAlbum(album)

                val result = awaitItem()
                assertThat(result).isNotNull()
                assertThat(result!!.album.collectionId).isEqualTo(10L)
                assertThat(result.songs).hasSize(1)
            }
        }

    @Test
    fun `builds virtual album when album is not found but song exists`() =
        runTest {
            val song = Song(
                trackId = 5L,
                trackName = "Standalone",
                artistName = "Solo Artist",
                collectionName = "",
                collectionId = 0L,
                artworkUrlSmall = "small",
                artworkUrlLarge = "large",
                previewUrl = "preview",
                trackTimeMillis = 200L,
                trackNumber = 1,
            )

            useCase(collectionId = 123L, trackId = 5L).test {
                fakeAlbumRepository.emitAlbum(null)
                fakeSongRepository.emitSongByTrackId(song)

                val result = awaitItem()
                assertThat(result).isNotNull()
                assertThat(result!!.album.collectionId).isEqualTo(0L)
                assertThat(result.album.collectionName).isEqualTo("")
                assertThat(result.album.artistName).isEqualTo("Solo Artist")
                assertThat(result.album.artworkUrlLarge).isEqualTo("large")
                assertThat(result.songs).hasSize(1)
                assertThat(result.songs.first().trackId).isEqualTo(5L)
            }
        }

    @Test
    fun `returns null when album not found and song not found`() =
        runTest {
            useCase(collectionId = 123L, trackId = 99L).test {
                fakeAlbumRepository.emitAlbum(null)
                fakeSongRepository.emitSongByTrackId(null)

                val result = awaitItem()
                assertThat(result).isNull()
            }
        }
}
