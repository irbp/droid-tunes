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
import dev.italopaulino.droidtunes.core.testing.fixtures.aSong
import dev.italopaulino.droidtunes.feature.album.testing.fakes.FakeAlbumLocalDataSource
import dev.italopaulino.droidtunes.feature.album.testing.fakes.FakeAlbumRemoteDataSource
import dev.italopaulino.droidtunes.feature.album.testing.fixtures.anAlbum
import dev.italopaulino.droidtunes.feature.album.testing.fixtures.anAlbumDto
import dev.italopaulino.droidtunes.feature.album.testing.fixtures.anAlbumWithSongs
import dev.italopaulino.droidtunes.feature.search.testing.fixtures.aSongDto
import kotlinx.coroutines.test.runTest
import org.junit.Test

class OfflineFirstAlbumRepositoryTest {
    private val remote = FakeAlbumRemoteDataSource()
    private val local = FakeAlbumLocalDataSource()
    private val repository = OfflineFirstAlbumRepository(local, remote)

    @Test
    fun `getAlbumWithSongs emits cached data then refreshes from remote`() =
        runTest {
            val cached = anAlbumWithSongs(
                album = anAlbum(collectionName = "Cached Album"),
            )
            local.setAlbumWithSongs(cached)

            remote.result = Result.Success(
                anAlbumDto(
                    collectionId = 1L,
                    collectionName = "Remote Album",
                ) to listOf(
                    aSongDto(
                        trackId = 10L,
                        trackName = "Remote Song",
                        collectionName = "Remote Album",
                        collectionId = 1L,
                        previewUrl = "preview",
                        trackTimeMillis = 100L,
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
    fun `getAlbumWithSongs emits remote data when no cache`() =
        runTest {
            local.setAlbumWithSongs(null)

            remote.result = Result.Success(
                anAlbumDto(collectionName = "Remote Album") to emptyList(),
            )

            repository.getAlbumWithSongs(1).test {
                val first = awaitItem()
                assertThat(first).isNotNull()
                assertThat(first!!.album.collectionName).isEqualTo("Remote Album")

                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `getAlbumWithSongs emits null when no cache and remote fails`() =
        runTest {
            local.setAlbumWithSongs(null)
            remote.result = Result.Error(DataError.Network.SERVER_ERROR)

            repository.getAlbumWithSongs(1).test {
                val first = awaitItem()
                assertThat(first).isNull()
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `getAlbumWithSongs keeps cache when remote fails`() =
        runTest {
            val cached = anAlbumWithSongs(
                album = anAlbum(collectionName = "Cached Album"),
                songs = listOf(
                    aSong(
                        trackId = 10L,
                        trackName = "Cached Song",
                        collectionName = "Cached Album",
                        collectionId = 1L,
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
                anAlbumDto(collectionName = "Album") to emptyList(),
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
                anAlbumDto(
                    collectionId = 1L,
                    collectionName = "Refreshed Album",
                    artworkUrlSmall = "https://artwork.com/100x100bb.jpg",
                ) to listOf(
                    aSongDto(
                        trackId = 20L,
                        trackName = "Refreshed Song",
                        collectionName = "Refreshed Album",
                        collectionId = 1L,
                        artworkUrlSmall = "https://artwork.com/100x100bb.jpg",
                        previewUrl = "preview",
                        trackTimeMillis = 200L,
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
            val cached = anAlbumWithSongs(
                album = anAlbum(
                    collectionName = "Old Album",
                    releaseDate = "2023-01-01",
                ),
                songs = listOf(
                    aSong(
                        trackId = 5L,
                        trackName = "Old Song",
                        collectionName = "Old Album",
                        collectionId = 1L,
                    ),
                ),
            )
            local.setAlbumWithSongs(cached)

            remote.result = Result.Success(
                anAlbumDto(
                    collectionId = 1L,
                    collectionName = "New Album",
                    trackCount = 2,
                    primaryGenreName = "Rock",
                ) to listOf(
                    aSongDto(
                        trackId = 30L,
                        trackName = "New Song",
                        collectionName = "New Album",
                        collectionId = 1L,
                        previewUrl = "preview",
                        trackTimeMillis = 300L,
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
            val cached = anAlbumWithSongs(
                album = anAlbum(trackCount = 2),
                songs = listOf(
                    aSong(
                        trackId = 1L,
                        trackName = "Song 1",
                        collectionId = 1L,
                        trackTimeMillis = 100L,
                        trackNumber = 1,
                    ),
                    aSong(
                        trackId = 2L,
                        trackName = "Song 2",
                        collectionId = 1L,
                        trackTimeMillis = 200L,
                        trackNumber = 2,
                    ),
                ),
            )
            local.setAlbumWithSongs(cached)

            remote.result = Result.Success(
                anAlbumDto(trackCount = 0) to emptyList(),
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
                anAlbumDto(collectionName = "Album") to emptyList(),
            )

            repository.getAlbumWithSongs(1).test {
                awaitItem()
                cancelAndIgnoreRemainingEvents()
            }

            repository.refreshAlbum(1)

            assertThat(remote.callCount).isEqualTo(2)
        }
}
