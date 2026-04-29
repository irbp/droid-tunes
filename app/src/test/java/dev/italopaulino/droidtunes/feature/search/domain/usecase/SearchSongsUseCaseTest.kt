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
import dev.italopaulino.droidtunes.core.testing.fixtures.aPaginatedSongsResult
import dev.italopaulino.droidtunes.core.testing.fixtures.anEmptyPaginatedResult
import dev.italopaulino.droidtunes.core.testing.fixtures.songs
import dev.italopaulino.droidtunes.feature.search.domain.SearchError
import dev.italopaulino.droidtunes.feature.search.testing.fakes.FakeSongRepository
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test

class SearchSongsUseCaseTest {
    private lateinit var repository: FakeSongRepository
    private lateinit var useCase: SearchSongsUseCase

    @Before
    fun setUp() {
        repository = FakeSongRepository()
        useCase = SearchSongsUseCase(repository)
    }

    @Test
    fun `returns paginated result on valid query`() =
        runTest {
            // Given
            repository.searchResult = aPaginatedSongsResult(count = 50, total = 50)

            // When
            val result = useCase("query", offset = 0, limit = 20)

            // Then
            assertThat(result is Result.Success).isTrue()
            val data = (result as Result.Success).data
            assertThat(data.items).hasSize(20)
            assertThat(data.hasMorePages).isTrue()
        }

    @Test
    fun `returns empty query error`() =
        runTest {
            // When
            val result = useCase("", offset = 0, limit = 20)

            // Then
            assertThat(result).isEqualTo(Result.Error(SearchError.EMPTY_QUERY))
        }

    @Test
    fun `returns invalid pagination error when offset is negative`() =
        runTest {
            // When
            val result = useCase("query", offset = -1, limit = 20)

            // Then
            assertThat(result).isEqualTo(Result.Error(SearchError.INVALID_PAGINATION))
        }

    @Test
    fun `returns invalid pagination error when limit is zero`() =
        runTest {
            // When
            val result = useCase("query", offset = 0, limit = 0)

            // Then
            assertThat(result).isEqualTo(Result.Error(SearchError.INVALID_PAGINATION))
        }

    @Test
    fun `trims query before searching`() =
        runTest {
            // Given
            repository.searchResult = anEmptyPaginatedResult()

            // When
            useCase("  query  ", offset = 0, limit = 20)

            // Then
            assertThat(repository.lastQuery).isEqualTo("query")
        }

    @Test
    fun `calculates api limit correctly`() =
        runTest {
            // Given
            repository.searchResult = Result.Success(PaginatedData(songs(60), 60))

            // When
            useCase("query", offset = 40, limit = 20)

            // Then
            assertThat(repository.lastLimit).isEqualTo(60)
        }

    @Test
    fun `returns correct page slice`() =
        runTest {
            // Given
            repository.searchResult = aPaginatedSongsResult(count = 60, total = 60)

            // When
            val result = useCase("query", offset = 20, limit = 20)

            // Then
            assertThat(result is Result.Success).isTrue()
            val data = (result as Result.Success).data
            assertThat(data.items).hasSize(20)
            assertThat(data.items.first().trackId).isEqualTo(21)
            assertThat(data.hasMorePages).isTrue()
        }

    @Test
    fun `last page has no more pages`() =
        runTest {
            // Given
            repository.searchResult = aPaginatedSongsResult(count = 50, total = 50)

            // When
            val result = useCase("query", offset = 40, limit = 20)

            // Then
            assertThat(result is Result.Success).isTrue()
            val data = (result as Result.Success).data
            assertThat(data.items).hasSize(10)
            assertThat(data.hasMorePages).isFalse()
        }

    @Test
    fun `empty page when offset exceeds total`() =
        runTest {
            // Given
            repository.searchResult = aPaginatedSongsResult(count = 30, total = 30)

            // When
            val result = useCase("query", offset = 40, limit = 20)

            // Then
            assertThat(result is Result.Success).isTrue()
            val data = (result as Result.Success).data
            assertThat(data.items).isEmpty()
            assertThat(data.hasMorePages).isFalse()
        }

    @Test
    fun `propagates repository error directly`() =
        runTest {
            // Given
            repository.searchResult = Result.Error(DataError.Network.SERVER_ERROR)

            // When
            val result = useCase("query", offset = 0, limit = 20)

            // Then
            assertThat(result).isEqualTo(Result.Error(DataError.Network.SERVER_ERROR))
        }

    @Test
    fun `returns invalid pagination error when limit is negative`() =
        runTest {
            // When
            val result = useCase("query", offset = 0, limit = -1)

            // Then
            assertThat(result).isEqualTo(Result.Error(SearchError.INVALID_PAGINATION))
        }

    @Test
    fun `returns empty query error when query is blank spaces`() =
        runTest {
            // When
            val result = useCase("   ", offset = 0, limit = 20)

            // Then
            assertThat(result).isEqualTo(Result.Error(SearchError.EMPTY_QUERY))
        }

    @Test
    fun `returns success with empty items when repository returns empty list`() =
        runTest {
            // Given
            repository.searchResult = anEmptyPaginatedResult()

            // When
            val result = useCase("query", offset = 0, limit = 20)

            // Then
            assertThat(result is Result.Success).isTrue()
            val data = (result as Result.Success).data
            assertThat(data.items).isEmpty()
            assertThat(data.hasMorePages).isFalse()
        }

    @Test
    fun `uses max api limit when offset is zero and limit equals max`() =
        runTest {
            // Given
            repository.searchResult = Result.Success(PaginatedData(songs(200), 200))

            // When
            val result = useCase("query", offset = 0, limit = 200)

            // Then
            assertThat(result is Result.Success).isTrue()
            val data = (result as Result.Success).data
            assertThat(data.items).hasSize(200)
            assertThat(data.hasMorePages).isFalse()
        }

    @Test
    fun `hasMorePages false when API returns fewer items than apiLimit`() =
        runTest {
            // Given
            repository.searchResult = aPaginatedSongsResult(count = 15, total = 15)

            // When
            val result = useCase("query", offset = 0, limit = 20)

            // Then
            assertThat(result is Result.Success).isTrue()
            val data = (result as Result.Success).data
            assertThat(data.items).hasSize(15)
            assertThat(data.hasMorePages).isFalse()
        }
}
