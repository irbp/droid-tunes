package dev.italopaulino.droidtunes.feature.album.data.repository

import app.cash.turbine.test
import assertk.assertThat
import assertk.assertions.hasSize
import assertk.assertions.isEqualTo
import assertk.assertions.isNotNull
import assertk.assertions.isNull
import assertk.assertions.isTrue
import dev.italopaulino.droidtunes.core.domain.DataError
import dev.italopaulino.droidtunes.core.domain.Result
import dev.italopaulino.droidtunes.core.domain.model.Song
import dev.italopaulino.droidtunes.feature.album.data.dto.AlbumDto
import dev.italopaulino.droidtunes.feature.album.domain.model.Album
import dev.italopaulino.droidtunes.feature.album.domain.model.AlbumWithSongs
import dev.italopaulino.droidtunes.feature.album.testing.fakes.FakeAlbumLocalDataSource
import dev.italopaulino.droidtunes.feature.album.testing.fakes.FakeAlbumRemoteDataSource
import dev.italopaulino.droidtunes.feature.search.data.dto.SongDto
import kotlinx.coroutines.test.runTest
import org.junit.Test

class OfflineFirstAlbumRepositoryTest {
    private val remote = FakeAlbumRemoteDataSource()
    private val local = FakeAlbumLocalDataSource()
    private val repository = OfflineFirstAlbumRepository(local, remote)

    @Test
    fun `getAlbumWithSongs emits cached data then refreshes from remote`() =
        runTest {
            val cached = AlbumWithSongs(
                album = Album(
                    collectionId = 1,
                    collectionName = "Cached Album",
                    artistName = "Artist",
                    artworkUrlSmall = "url",
                    artworkUrlLarge = "url600",
                    trackCount = 1,
                    releaseDate = "2024-01-01",
                    primaryGenreName = "Pop",
                ),
                songs = emptyList(),
            )
            local.setAlbumWithSongs(cached)

            remote.result = Result.Success(
                AlbumDto(
                    collectionId = 1,
                    collectionName = "Remote Album",
                    artistName = "Artist",
                    artworkUrlSmall = "https://artwork.com/100x100bb.jpg",
                    trackCount = 1,
                    releaseDate = "2024-01-01",
                    primaryGenreName = "Pop",
                ) to listOf(
                    SongDto(
                        trackId = 10,
                        trackName = "Remote Song",
                        artistName = "Artist",
                        collectionName = "Remote Album",
                        collectionId = 1,
                        artworkUrlSmall = "https://artwork.com/100x100bb.jpg",
                        previewUrl = "preview",
                        trackTimeMillis = 100,
                        trackNumber = 1,
                    ),
                ),
            )

            repository.getAlbumWithSongs(1).test {
                val first = awaitItem()
                assertThat(first).isNotNull()
                assertThat(first!!.album.collectionName).isEqualTo("Cached Album")

                val second = awaitItem()
                assertThat(second).isNotNull()
                assertThat(second!!.album.collectionName).isEqualTo("Remote Album")
                assertThat(second.songs).hasSize(1)
                assertThat(second.songs.first().trackName).isEqualTo("Remote Song")

                cancelAndIgnoreRemainingEvents()
            }

            assertThat(remote.callCount).isEqualTo(1)
            assertThat(local.saveCallCount).isEqualTo(1)
        }

    @Test
    fun `getAlbumWithSongs emits null when no cache and fetches remote`() =
        runTest {
            local.setAlbumWithSongs(null)

            remote.result = Result.Success(
                AlbumDto(
                    collectionId = 1,
                    collectionName = "Remote Album",
                    artistName = "Artist",
                    artworkUrlSmall = "url",
                    trackCount = 1,
                    releaseDate = "2024-01-01",
                    primaryGenreName = "Pop",
                ) to emptyList(),
            )

            repository.getAlbumWithSongs(1).test {
                val first = awaitItem()
                assertThat(first).isNull()

                val second = awaitItem()
                assertThat(second).isNotNull()
                assertThat(second!!.album.collectionName).isEqualTo("Remote Album")

                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `getAlbumWithSongs keeps cache when remote fails`() =
        runTest {
            val cached = AlbumWithSongs(
                album = Album(
                    collectionId = 1,
                    collectionName = "Cached Album",
                    artistName = "Artist",
                    artworkUrlSmall = "url",
                    artworkUrlLarge = "url600",
                    trackCount = 1,
                    releaseDate = "2024-01-01",
                    primaryGenreName = "Pop",
                ),
                songs = listOf(
                    Song(
                        trackId = 10,
                        trackName = "Cached Song",
                        artistName = "Artist",
                        collectionName = "Cached Album",
                        collectionId = 1,
                        artworkUrlSmall = "url",
                        artworkUrlLarge = "url600",
                        previewUrl = "preview",
                        trackTimeMillis = 100,
                        trackNumber = 1,
                    ),
                ),
            )
            local.setAlbumWithSongs(cached)
            remote.result = Result.Error(DataError.Network.SERVER_ERROR)

            repository.getAlbumWithSongs(1).test {
                val first = awaitItem()
                assertThat(first).isNotNull()
                assertThat(first!!.album.collectionName).isEqualTo("Cached Album")
                assertThat(first.songs).hasSize(1)

                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `getAlbumWithSongs fetches remote on every new collection`() =
        runTest {
            remote.result = Result.Success(
                AlbumDto(
                    collectionId = 1,
                    collectionName = "Album",
                    artistName = "Artist",
                    artworkUrlSmall = "url",
                    trackCount = 1,
                    releaseDate = "2024-01-01",
                    primaryGenreName = "Pop",
                ) to emptyList(),
            )

            repository.getAlbumWithSongs(1).test {
                awaitItem()
                cancelAndIgnoreRemainingEvents()
            }

            repository.getAlbumWithSongs(1).test {
                awaitItem()
                cancelAndIgnoreRemainingEvents()
            }

            assertThat(remote.callCount).isEqualTo(2)
        }

    @Test
    fun `refreshAlbum success saves to local`() =
        runTest {
            remote.result = Result.Success(
                AlbumDto(
                    collectionId = 1,
                    collectionName = "Refreshed Album",
                    artistName = "Artist",
                    artworkUrlSmall = "https://artwork.com/100x100bb.jpg",
                    trackCount = 1,
                    releaseDate = "2024-01-01",
                    primaryGenreName = "Pop",
                ) to listOf(
                    SongDto(
                        trackId = 20,
                        trackName = "Refreshed Song",
                        artistName = "Artist",
                        collectionName = "Refreshed Album",
                        collectionId = 1,
                        artworkUrlSmall = "https://artwork.com/100x100bb.jpg",
                        previewUrl = "preview",
                        trackTimeMillis = 200,
                        trackNumber = 1,
                    ),
                ),
            )

            val result = repository.refreshAlbum(1)

            assertThat(result is Result.Success).isTrue()
            assertThat(remote.callCount).isEqualTo(1)
            assertThat(local.saveCallCount).isEqualTo(1)
        }

    @Test
    fun `refreshAlbum error returns error without modifying local`() =
        runTest {
            remote.result = Result.Error(DataError.Network.NO_INTERNET)

            val result = repository.refreshAlbum(1)

            assertThat(result).isEqualTo(Result.Error(DataError.Network.NO_INTERNET))
            assertThat(remote.callCount).isEqualTo(1)
            assertThat(local.saveCallCount).isEqualTo(0)
        }

    @Test
    fun `refreshAlbum overwrites existing cache`() =
        runTest {
            val cached = AlbumWithSongs(
                album = Album(
                    collectionId = 1,
                    collectionName = "Old Album",
                    artistName = "Artist",
                    artworkUrlSmall = "url",
                    artworkUrlLarge = "url600",
                    trackCount = 1,
                    releaseDate = "2023-01-01",
                    primaryGenreName = "Pop",
                ),
                songs = listOf(
                    Song(
                        trackId = 5,
                        trackName = "Old Song",
                        artistName = "Artist",
                        collectionName = "Old Album",
                        collectionId = 1,
                        artworkUrlSmall = "url",
                        artworkUrlLarge = "url600",
                        previewUrl = "preview",
                        trackTimeMillis = 100,
                        trackNumber = 1,
                    ),
                ),
            )
            local.setAlbumWithSongs(cached)

            remote.result = Result.Success(
                AlbumDto(
                    collectionId = 1,
                    collectionName = "New Album",
                    artistName = "Artist",
                    artworkUrlSmall = "https://artwork.com/100x100bb.jpg",
                    trackCount = 2,
                    releaseDate = "2024-01-01",
                    primaryGenreName = "Rock",
                ) to listOf(
                    SongDto(
                        trackId = 30,
                        trackName = "New Song",
                        artistName = "Artist",
                        collectionName = "New Album",
                        collectionId = 1,
                        artworkUrlSmall = "https://artwork.com/100x100bb.jpg",
                        previewUrl = "preview",
                        trackTimeMillis = 300,
                        trackNumber = 1,
                    ),
                ),
            )

            val result = repository.refreshAlbum(1)

            assertThat(result is Result.Success).isTrue()
            assertThat(local.saveCallCount).isEqualTo(1)

            local.getAlbumWithSongs(1).test {
                val item = awaitItem()
                assertThat(item).isNotNull()
                assertThat(item!!.album.collectionName).isEqualTo("New Album")
                assertThat(item.album.trackCount).isEqualTo(2)
                assertThat(item.songs).hasSize(1)
                assertThat(item.songs.first().trackName).isEqualTo("New Song")
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `refreshAlbum with empty songs list clears previous songs`() =
        runTest {
            val cached = AlbumWithSongs(
                album = Album(
                    collectionId = 1,
                    collectionName = "Album",
                    artistName = "Artist",
                    artworkUrlSmall = "url",
                    artworkUrlLarge = "url600",
                    trackCount = 2,
                    releaseDate = "2024-01-01",
                    primaryGenreName = "Pop",
                ),
                songs = listOf(
                    Song(
                        trackId = 1,
                        trackName = "Song 1",
                        artistName = "Artist",
                        collectionName = "Album",
                        collectionId = 1,
                        artworkUrlSmall = "url",
                        artworkUrlLarge = "url600",
                        previewUrl = "preview",
                        trackTimeMillis = 100,
                        trackNumber = 1,
                    ),
                    Song(
                        trackId = 2,
                        trackName = "Song 2",
                        artistName = "Artist",
                        collectionName = "Album",
                        collectionId = 1,
                        artworkUrlSmall = "url",
                        artworkUrlLarge = "url600",
                        previewUrl = "preview",
                        trackTimeMillis = 200,
                        trackNumber = 2,
                    ),
                ),
            )
            local.setAlbumWithSongs(cached)

            remote.result = Result.Success(
                AlbumDto(
                    collectionId = 1,
                    collectionName = "Album",
                    artistName = "Artist",
                    artworkUrlSmall = "url",
                    trackCount = 0,
                    releaseDate = "2024-01-01",
                    primaryGenreName = "Pop",
                ) to emptyList(),
            )

            repository.refreshAlbum(1)

            local.getAlbumWithSongs(1).test {
                val item = awaitItem()
                assertThat(item).isNotNull()
                assertThat(item!!.songs).hasSize(0)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `getAlbumWithSongs and refreshAlbum use independent remote calls`() =
        runTest {
            remote.result = Result.Success(
                AlbumDto(
                    collectionId = 1,
                    collectionName = "Album",
                    artistName = "Artist",
                    artworkUrlSmall = "url",
                    trackCount = 1,
                    releaseDate = "2024-01-01",
                    primaryGenreName = "Pop",
                ) to emptyList(),
            )

            repository.getAlbumWithSongs(1).test {
                awaitItem()
                cancelAndIgnoreRemainingEvents()
            }

            repository.refreshAlbum(1)

            assertThat(remote.callCount).isEqualTo(2)
        }
}
