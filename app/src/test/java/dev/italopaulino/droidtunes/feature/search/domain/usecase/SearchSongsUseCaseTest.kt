package dev.italopaulino.droidtunes.feature.search.domain.usecase

import assertk.assertThat
import assertk.assertions.hasSize
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isTrue
import dev.italopaulino.droidtunes.core.domain.DataError
import dev.italopaulino.droidtunes.core.domain.Result
import dev.italopaulino.droidtunes.core.domain.pagination.PaginatedData
import dev.italopaulino.droidtunes.feature.search.domain.SearchError
import dev.italopaulino.droidtunes.feature.search.domain.model.Song
import dev.italopaulino.droidtunes.feature.search.domain.repository.SongRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.runTest
import org.junit.Test

class FakeSongRepository : SongRepository {
    var result: Result<PaginatedData<Song>, DataError> =
        Result.Success(PaginatedData(emptyList(), 0))
    var lastQuery: String? = null
    var lastLimit: Int? = null

    override suspend fun searchSongs(
        query: String,
        limit: Int,
    ): Result<PaginatedData<Song>, DataError> {
        lastQuery = query
        lastLimit = limit
        return result
    }

    override fun getRecentlyPlayed(): Flow<List<Song>> = emptyFlow()
}

class SearchSongsUseCaseTest {
    private val repository = FakeSongRepository()
    private val useCase = SearchSongsUseCase(repository)

    private fun createSongs(count: Int): List<Song> =
        (1..count).map {
            Song(
                trackId = it.toLong(),
                trackName = "Song $it",
                artistName = "Artist",
                collectionName = "Album",
                artworkUrlSmall = "url",
                artworkUrlLarge = "url600",
                previewUrl = "preview",
                trackTimeMillis = 100,
            )
        }

    @Test
    fun `returns paginated result on valid query`() =
        runTest {
            repository.result = Result.Success(
                PaginatedData(
                    items = createSongs(50),
                    totalAvailable = 50,
                ),
            )

            val result = useCase("query", offset = 0, limit = 20)

            assertThat(result is Result.Success).isTrue()
            val data = (result as Result.Success).data
            assertThat(data.items).hasSize(20)
            assertThat(data.hasMorePages).isTrue()
        }

    @Test
    fun `returns empty query error`() =
        runTest {
            val result = useCase("", offset = 0, limit = 20)

            assertThat(result).isEqualTo(Result.Error(SearchError.EMPTY_QUERY))
        }

    @Test
    fun `returns invalid pagination error when offset is negative`() =
        runTest {
            val result = useCase("query", offset = -1, limit = 20)

            assertThat(result).isEqualTo(Result.Error(SearchError.INVALID_PAGINATION))
        }

    @Test
    fun `returns invalid pagination error when limit is zero`() =
        runTest {
            val result = useCase("query", offset = 0, limit = 0)

            assertThat(result).isEqualTo(Result.Error(SearchError.INVALID_PAGINATION))
        }

    @Test
    fun `trims query before searching`() =
        runTest {
            repository.result = Result.Success(PaginatedData(emptyList(), 0))

            useCase("  query  ", offset = 0, limit = 20)

            assertThat(repository.lastQuery).isEqualTo("query")
        }

    @Test
    fun `calculates api limit correctly`() =
        runTest {
            repository.result = Result.Success(PaginatedData(createSongs(60), 60))

            useCase("query", offset = 40, limit = 20)

            assertThat(repository.lastLimit).isEqualTo(60)
        }

    @Test
    fun `returns correct page slice`() =
        runTest {
            repository.result = Result.Success(
                PaginatedData(
                    items = createSongs(60),
                    totalAvailable = 60,
                ),
            )

            val result = useCase("query", offset = 20, limit = 20)

            assertThat(result is Result.Success).isTrue()
            val data = (result as Result.Success).data
            assertThat(data.items).hasSize(20)
            assertThat(data.items.first().trackId).isEqualTo(21)
            assertThat(data.hasMorePages).isTrue()
        }

    @Test
    fun `last page has no more pages`() =
        runTest {
            repository.result = Result.Success(
                PaginatedData(
                    items = createSongs(50),
                    totalAvailable = 50,
                ),
            )

            val result = useCase("query", offset = 40, limit = 20)

            assertThat(result is Result.Success).isTrue()
            val data = (result as Result.Success).data
            assertThat(data.items).hasSize(10)
            assertThat(data.hasMorePages).isFalse()
        }

    @Test
    fun `empty page when offset exceeds total`() =
        runTest {
            repository.result = Result.Success(
                PaginatedData(
                    items = createSongs(30),
                    totalAvailable = 30,
                ),
            )

            val result = useCase("query", offset = 40, limit = 20)

            assertThat(result is Result.Success).isTrue()
            val data = (result as Result.Success).data
            assertThat(data.items).isEmpty()
            assertThat(data.hasMorePages).isFalse()
        }

    @Test
    fun `propagates repository error directly`() =
        runTest {
            repository.result = Result.Error(DataError.Network.SERVER_ERROR)

            val result = useCase("query", offset = 0, limit = 20)

            assertThat(result).isEqualTo(Result.Error(DataError.Network.SERVER_ERROR))
        }

    @Test
    fun `returns invalid pagination error when limit is negative`() =
        runTest {
            val result = useCase("query", offset = 0, limit = -1)

            assertThat(result).isEqualTo(Result.Error(SearchError.INVALID_PAGINATION))
        }

    @Test
    fun `returns empty query error when query is blank spaces`() =
        runTest {
            val result = useCase("   ", offset = 0, limit = 20)

            assertThat(result).isEqualTo(Result.Error(SearchError.EMPTY_QUERY))
        }

    @Test
    fun `returns success with empty items when repository returns empty list`() =
        runTest {
            repository.result = Result.Success(PaginatedData(emptyList(), 0))

            val result = useCase("query", offset = 0, limit = 20)

            assertThat(result is Result.Success).isTrue()
            val data = (result as Result.Success).data
            assertThat(data.items).isEmpty()
            assertThat(data.hasMorePages).isFalse()
        }

    @Test
    fun `uses max api limit when offset is zero and limit equals max`() =
        runTest {
            repository.result = Result.Success(PaginatedData(createSongs(200), 200))

            val result = useCase("query", offset = 0, limit = 200)

            assertThat(result is Result.Success).isTrue()
            val data = (result as Result.Success).data
            assertThat(data.items).hasSize(200)
            assertThat(data.hasMorePages).isFalse()
        }
}
