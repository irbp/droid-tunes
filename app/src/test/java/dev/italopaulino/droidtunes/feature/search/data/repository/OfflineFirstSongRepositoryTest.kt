package dev.italopaulino.droidtunes.feature.search.data.repository

import assertk.assertThat
import assertk.assertions.hasSize
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isTrue
import dev.italopaulino.droidtunes.core.domain.DataError
import dev.italopaulino.droidtunes.core.domain.Result
import dev.italopaulino.droidtunes.core.domain.pagination.PaginatedData
import dev.italopaulino.droidtunes.feature.search.testing.fakes.FakeSongLocalDataSource
import dev.italopaulino.droidtunes.feature.search.testing.fakes.FakeSongRemoteDataSource
import dev.italopaulino.droidtunes.feature.search.testing.fixtures.aSongDto
import dev.italopaulino.droidtunes.feature.search.testing.fixtures.aSongEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Test

class OfflineFirstSongRepositoryTest {
    private val remote = FakeSongRemoteDataSource()
    private val local = FakeSongLocalDataSource()
    private val repository = OfflineFirstSongRepository(remote, local)

    @Test
    fun `remote success saves to local and returns paginated data`() =
        runTest {
            remote.result = Result.Success(
                PaginatedData(
                    items = listOf(
                        aSongDto(trackName = "Remote Song", collectionId = 0L, trackNumber = 0),
                    ),
                    totalAvailable = 1,
                ),
            )

            val result = repository.searchSongs("query", 20)

            assertThat(result is Result.Success).isTrue()
            val data = (result as Result.Success).data
            assertThat(data.items.first().trackName).isEqualTo("Remote Song")
            assertThat(data.totalAvailable).isEqualTo(1)
            assertThat(local.saveCallCount).isEqualTo(1)
        }

    @Test
    fun `remote error falls back to local cache`() =
        runTest {
            remote.result = Result.Error(DataError.Network.SERVER_ERROR)
            local.saveSongs(
                "query",
                listOf(
                    aSongEntity(trackId = 2, trackName = "Cached Song"),
                ),
            )

            val result = repository.searchSongs("query", 20)

            assertThat(result is Result.Success).isTrue()
            val data = (result as Result.Success).data
            assertThat(data.items.first().trackName).isEqualTo("Cached Song")
            assertThat(data.totalAvailable).isEqualTo(1)
        }

    @Test
    fun `remote error with empty cache returns error`() =
        runTest {
            remote.result = Result.Error(DataError.Network.NO_INTERNET)

            val result = repository.searchSongs("query", 20)

            assertThat(result).isEqualTo(Result.Error(DataError.Network.NO_INTERNET))
        }

    @Test
    fun `get recently played emits local songs`() =
        runTest {
            local.setSongs(
                listOf(
                    aSongEntity(trackId = 3, trackName = "Recent", lastPlayedAt = 1000L),
                ),
            )

            val recent = repository.getRecentlyPlayed().first()

            assertThat(recent).hasSize(1)
            assertThat(recent.first().trackName).isEqualTo("Recent")
        }

    @Test
    fun `remote success with empty list clears previous cache`() =
        runTest {
            local.saveSongs(
                "query",
                listOf(
                    aSongEntity(trackId = 1, trackName = "Old"),
                ),
            )
            remote.result = Result.Success(PaginatedData(emptyList(), 0))

            val result = repository.searchSongs("query", 20)

            assertThat(result is Result.Success).isTrue()
            val data = (result as Result.Success).data
            assertThat(data.items).isEmpty()
            assertThat(local.saveCallCount).isEqualTo(2)
        }

    @Test
    fun `fallback uses case insensitive query matching`() =
        runTest {
            remote.result = Result.Error(DataError.Network.NO_INTERNET)
            local.saveSongs(
                "adele",
                listOf(
                    aSongEntity(trackId = 2, trackName = "Cached"),
                ),
            )

            val result = repository.searchSongs("Adele", 20)

            assertThat(result is Result.Success).isTrue()
            val data = (result as Result.Success).data
            assertThat(data.items.first().trackName).isEqualTo("Cached")
        }

    @Test
    fun `getRecentlyPlayed returns empty list when no songs`() =
        runTest {
            val recent = repository.getRecentlyPlayed().first()

            assertThat(recent).isEmpty()
        }

    @Test
    fun `markSongAsPlayed delegates to local data source`() =
        runTest {
            val result = repository.markSongAsPlayed(1L)

            assertThat(result is Result.Success).isTrue()
        }
}
