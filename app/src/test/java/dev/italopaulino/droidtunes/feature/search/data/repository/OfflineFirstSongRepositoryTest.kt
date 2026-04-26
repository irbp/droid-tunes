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
import dev.italopaulino.droidtunes.feature.search.data.entity.SongEntity
import dev.italopaulino.droidtunes.feature.search.data.local.SongLocalDataSource
import dev.italopaulino.droidtunes.feature.search.data.remote.SongRemoteDataSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Test

class FakeSongRemoteDataSource : SongRemoteDataSource {
    var result: Result<PaginatedData<SongDto>, DataError.Network> =
        Result.Success(PaginatedData(emptyList(), 0))
    var callCount = 0

    override suspend fun searchSongs(
        query: String,
        limit: Int,
    ): Result<PaginatedData<SongDto>, DataError.Network> {
        callCount++
        return result
    }
}

class FakeSongLocalDataSource : SongLocalDataSource {
    private val songs = MutableStateFlow<List<SongEntity>>(emptyList())
    var saveCallCount = 0

    override fun getSongs(query: String): Flow<List<SongEntity>> =
        songs.map {
            it.filter { song -> song.searchQuery.equals(query, ignoreCase = true) }
        }

    override fun getRecentlyPlayed(): Flow<List<SongEntity>> = MutableStateFlow(songs.value.take(20))

    override suspend fun saveSongs(
        query: String,
        songs: List<SongEntity>,
    ): Result<Unit, DataError.Local> {
        saveCallCount++
        val updated = this.songs.value.filter { it.searchQuery != query } + songs
        this.songs.value = updated
        return Result.Success(Unit)
    }

    override suspend fun clearQuery(query: String): Result<Unit, DataError.Local> {
        songs.value = songs.value.filter { it.searchQuery != query }
        return Result.Success(Unit)
    }

    fun setSongs(entities: List<SongEntity>) {
        songs.value = entities
    }
}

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
                        SongDto(
                            trackId = 1,
                            trackName = "Remote Song",
                            artistName = "Artist",
                            collectionName = "Album",
                            artworkUrlSmall = "url",
                            previewUrl = "preview",
                            trackTimeMillis = 100,
                        ),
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
            local.setSongs(
                listOf(
                    SongEntity(
                        trackId = 2,
                        trackName = "Cached Song",
                        artistName = "Artist",
                        collectionName = "Album",
                        artworkUrlSmall = "url",
                        artworkUrlLarge = "url600",
                        previewUrl = "preview",
                        trackTimeMillis = 100,
                        searchQuery = "query",
                    ),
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
                    SongEntity(
                        trackId = 3,
                        trackName = "Recent",
                        artistName = "Artist",
                        collectionName = "Album",
                        artworkUrlSmall = "url",
                        artworkUrlLarge = "url600",
                        previewUrl = "preview",
                        trackTimeMillis = 100,
                        searchQuery = "query",
                    ),
                ),
            )

            val recent = repository.getRecentlyPlayed().first()

            assertThat(recent).hasSize(1)
            assertThat(recent.first().trackName).isEqualTo("Recent")
        }

    @Test
    fun `remote success with empty list clears previous cache`() =
        runTest {
            local.setSongs(
                listOf(
                    SongEntity(
                        trackId = 1,
                        trackName = "Old",
                        artistName = "Artist",
                        collectionName = "Album",
                        artworkUrlSmall = "url",
                        artworkUrlLarge = "url600",
                        previewUrl = "preview",
                        trackTimeMillis = 100,
                        searchQuery = "query",
                    ),
                ),
            )
            remote.result = Result.Success(PaginatedData(emptyList(), 0))

            val result = repository.searchSongs("query", 20)

            assertThat(result is Result.Success).isTrue()
            val data = (result as Result.Success).data
            assertThat(data.items).isEmpty()
            assertThat(local.saveCallCount).isEqualTo(1)
        }

    @Test
    fun `fallback uses case insensitive query matching`() =
        runTest {
            remote.result = Result.Error(DataError.Network.NO_INTERNET)
            local.setSongs(
                listOf(
                    SongEntity(
                        trackId = 2,
                        trackName = "Cached",
                        artistName = "Artist",
                        collectionName = "Album",
                        artworkUrlSmall = "url",
                        artworkUrlLarge = "url600",
                        previewUrl = "preview",
                        trackTimeMillis = 100,
                        searchQuery = "adele",
                    ),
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
}
