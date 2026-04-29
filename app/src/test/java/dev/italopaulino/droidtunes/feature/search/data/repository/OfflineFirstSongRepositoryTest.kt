package dev.italopaulino.droidtunes.feature.search.data.repository

import assertk.assertThat
import assertk.assertions.hasSize
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isTrue
import dev.italopaulino.droidtunes.core.domain.DataError
import dev.italopaulino.droidtunes.core.domain.Result
import dev.italopaulino.droidtunes.core.domain.pagination.PaginatedData
import dev.italopaulino.droidtunes.feature.search.data.dto.SongDto
import dev.italopaulino.droidtunes.feature.search.testing.fakes.FakeSongLocalDataSource
import dev.italopaulino.droidtunes.feature.search.testing.fakes.FakeSongRemoteDataSource
import dev.italopaulino.droidtunes.feature.search.testing.fixtures.aSongDto
import dev.italopaulino.droidtunes.feature.search.testing.fixtures.aSongEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test

class OfflineFirstSongRepositoryTest {
    private lateinit var remote: FakeSongRemoteDataSource
    private lateinit var local: FakeSongLocalDataSource
    private lateinit var repository: OfflineFirstSongRepository

    @Before
    fun setUp() {
        remote = FakeSongRemoteDataSource()
        local = FakeSongLocalDataSource()
        repository = OfflineFirstSongRepository(remote, local)
    }

    @Test
    fun `remote success saves to local and returns paginated data`() =
        runTest {
            // Given
            remote.result = Result.Success(
                PaginatedData(
                    items = listOf(
                        aSongDto(trackName = "Remote Song", collectionId = 0L, trackNumber = 0),
                    ),
                    totalAvailable = 1,
                ),
            )

            // When
            val result = repository.searchSongs("query", 20)

            // Then
            assertThat(result is Result.Success).isTrue()
            val data = (result as Result.Success).data
            assertThat(data.items.first().trackName).isEqualTo("Remote Song")
            assertThat(data.totalAvailable).isEqualTo(1)
            assertThat(local.saveCallCount).isEqualTo(1)
        }

    @Test
    fun `remote error falls back to local cache`() =
        runTest {
            // Given
            remote.result = Result.Error(DataError.Network.SERVER_ERROR)
            local.saveSongs(
                "query",
                listOf(
                    aSongEntity(trackId = 2, trackName = "Cached Song"),
                ),
            )

            // When
            val result = repository.searchSongs("query", 20)

            // Then
            assertThat(result is Result.Success).isTrue()
            val data = (result as Result.Success).data
            assertThat(data.items.first().trackName).isEqualTo("Cached Song")
            assertThat(data.totalAvailable).isEqualTo(1)
        }

    @Test
    fun `remote error with empty cache returns error`() =
        runTest {
            // Given
            remote.result = Result.Error(DataError.Network.NO_INTERNET)

            // When
            val result = repository.searchSongs("query", 20)

            // Then
            assertThat(result).isEqualTo(Result.Error(DataError.Network.NO_INTERNET))
        }

    @Test
    fun `get recently played emits local songs`() =
        runTest {
            // Given
            local.setSongs(
                listOf(
                    aSongEntity(trackId = 3, trackName = "Recent", lastPlayedAt = 1000L),
                ),
            )

            // When
            val recent = repository.getRecentlyPlayed().first()

            // Then
            assertThat(recent).hasSize(1)
            assertThat(recent.first().trackName).isEqualTo("Recent")
        }

    @Test
    fun `remote success with empty list clears previous cache`() =
        runTest {
            // Given
            local.saveSongs(
                "query",
                listOf(
                    aSongEntity(trackId = 1, trackName = "Old"),
                ),
            )
            remote.result = Result.Success(PaginatedData(emptyList<SongDto>(), 0))

            // When
            val result = repository.searchSongs("query", 20)

            // Then
            assertThat(result is Result.Success).isTrue()
            val data = (result as Result.Success).data
            assertThat(data.items).isEmpty()
            assertThat(local.saveCallCount).isEqualTo(2)
        }

    @Test
    fun `fallback uses case insensitive query matching`() =
        runTest {
            // Given
            remote.result = Result.Error(DataError.Network.NO_INTERNET)
            local.saveSongs(
                "adele",
                listOf(
                    aSongEntity(trackId = 2, trackName = "Cached"),
                ),
            )

            // When
            val result = repository.searchSongs("Adele", 20)

            // Then
            assertThat(result is Result.Success).isTrue()
            val data = (result as Result.Success).data
            assertThat(data.items.first().trackName).isEqualTo("Cached")
        }

    @Test
    fun `getRecentlyPlayed returns empty list when no songs`() =
        runTest {
            // When
            val recent = repository.getRecentlyPlayed().first()

            // Then
            assertThat(recent).isEmpty()
        }

    @Test
    fun `markSongAsPlayed delegates to local data source`() =
        runTest {
            // When
            val result = repository.markSongAsPlayed(1L)

            // Then
            assertThat(result is Result.Success).isTrue()
        }
}
