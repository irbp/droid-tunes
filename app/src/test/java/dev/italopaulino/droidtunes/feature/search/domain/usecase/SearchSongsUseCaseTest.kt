package dev.italopaulino.droidtunes.feature.search.domain.usecase

import assertk.assertThat
import assertk.assertions.hasSize
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isTrue
import dev.italopaulino.droidtunes.core.domain.DataError
import dev.italopaulino.droidtunes.core.domain.Result
import dev.italopaulino.droidtunes.core.domain.model.Song
import dev.italopaulino.droidtunes.core.domain.pagination.PaginatedData
import dev.italopaulino.droidtunes.feature.search.domain.SearchError
import dev.italopaulino.droidtunes.feature.search.testing.fakes.FakeSongRepository
import kotlinx.coroutines.test.runTest
import org.junit.Test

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
                collectionId = 0L,
                artworkUrlSmall = "url",
                artworkUrlLarge = "url600",
                previewUrl = "preview",
                trackTimeMillis = 100,
                trackNumber = it,
            )
        }

    @Test
    fun `returns paginated result on valid query`() =
        runTest {
            repository.searchResult = Result.Success(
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
            repository.searchResult = Result.Success(PaginatedData(emptyList(), 0))

            useCase("  query  ", offset = 0, limit = 20)

            assertThat(repository.lastQuery).isEqualTo("query")
        }

    @Test
    fun `calculates api limit correctly`() =
        runTest {
            repository.searchResult = Result.Success(PaginatedData(createSongs(60), 60))

            useCase("query", offset = 40, limit = 20)

            assertThat(repository.lastLimit).isEqualTo(60)
        }

    @Test
    fun `returns correct page slice`() =
        runTest {
            repository.searchResult = Result.Success(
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
            repository.searchResult = Result.Success(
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
            repository.searchResult = Result.Success(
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
            repository.searchResult = Result.Error(DataError.Network.SERVER_ERROR)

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
            repository.searchResult = Result.Success(PaginatedData(emptyList(), 0))

            val result = useCase("query", offset = 0, limit = 20)

            assertThat(result is Result.Success).isTrue()
            val data = (result as Result.Success).data
            assertThat(data.items).isEmpty()
            assertThat(data.hasMorePages).isFalse()
        }

    @Test
    fun `uses max api limit when offset is zero and limit equals max`() =
        runTest {
            repository.searchResult = Result.Success(PaginatedData(createSongs(200), 200))

            val result = useCase("query", offset = 0, limit = 200)

            assertThat(result is Result.Success).isTrue()
            val data = (result as Result.Success).data
            assertThat(data.items).hasSize(200)
            assertThat(data.hasMorePages).isFalse()
        }

    @Test
    fun `hasMorePages false when API returns fewer items than apiLimit`() =
        runTest {
            repository.searchResult = Result.Success(
                PaginatedData(
                    items = createSongs(15),
                    totalAvailable = 15,
                ),
            )

            val result = useCase("query", offset = 0, limit = 20)

            assertThat(result is Result.Success).isTrue()
            val data = (result as Result.Success).data
            assertThat(data.items).hasSize(15)
            assertThat(data.hasMorePages).isFalse()
        }
}
