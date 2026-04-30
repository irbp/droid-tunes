package dev.italopaulino.droidtunes.feature.search.data.remote

import assertk.assertThat
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isTrue
import dev.italopaulino.droidtunes.core.domain.DataError
import dev.italopaulino.droidtunes.core.domain.Result
import dev.italopaulino.droidtunes.core.network.testing.SEARCH_SONGS_RESPONSE
import dev.italopaulino.droidtunes.core.network.testing.createMockNetworkClient
import dev.italopaulino.droidtunes.core.network.testing.mockEngineRespondingError
import dev.italopaulino.droidtunes.core.network.testing.mockEngineRespondingJson
import dev.italopaulino.droidtunes.core.network.testing.mockEngineThrowing
import io.ktor.client.engine.mock.MockEngine
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import org.junit.Test

class KtorSongRemoteDataSourceTest {
    private fun createDataSource(mockEngine: MockEngine): KtorSongRemoteDataSource =
        KtorSongRemoteDataSource(createMockNetworkClient(mockEngine))

    @Test
    fun `search songs parses response correctly`() =
        runTest {
            // Given
            val dataSource = createDataSource(mockEngineRespondingJson(SEARCH_SONGS_RESPONSE))

            // When
            val result = dataSource.searchSongs("adele", 20)

            // Then
            assertThat(result is Result.Success).isTrue()
            val data = (result as Result.Success).data
            assertThat(data.totalAvailable).isEqualTo(1)
            assertThat(data.items.first().trackId).isEqualTo(123)
            assertThat(data.items.first().trackName).isEqualTo("Hello")
            assertThat(
                data.items.first().artworkUrlSmall,
            ).isEqualTo("https://artwork.com/100x100bb.jpg")
        }

    @Test
    fun `maps 500 to server error`() =
        runTest {
            // Given
            val dataSource =
                createDataSource(mockEngineRespondingError(HttpStatusCode.InternalServerError))

            // When
            val result = dataSource.searchSongs("query", 20)

            // Then
            assertThat(result).isEqualTo(Result.Error(DataError.Network.SERVER_ERROR))
        }

    @Test
    fun `maps 404 to not found error`() =
        runTest {
            // Given
            val dataSource = createDataSource(mockEngineRespondingError(HttpStatusCode.NotFound))

            // When
            val result = dataSource.searchSongs("query", 20)

            // Then
            assertThat(result).isEqualTo(Result.Error(DataError.Network.NOT_FOUND))
        }

    @Test
    fun `maps connection error to no internet`() =
        runTest {
            // Given
            val dataSource =
                createDataSource(mockEngineThrowing(java.io.IOException("No internet")))

            // When
            val result = dataSource.searchSongs("query", 20)

            // Then
            assertThat(result).isEqualTo(Result.Error(DataError.Network.NO_INTERNET))
        }

    @Test
    fun `maps invalid json to serialization error`() =
        runTest {
            // Given
            val dataSource = createDataSource(mockEngineRespondingJson("invalid json"))

            // When
            val result = dataSource.searchSongs("query", 20)

            // Then
            assertThat(result).isEqualTo(Result.Error(DataError.Network.SERIALIZATION))
        }

    @Test
    fun `handles empty results from api`() =
        runTest {
            // Given
            val dataSource = createDataSource(
                mockEngineRespondingJson(
                    """
                {
                    "resultCount": 0,
                    "results": []
                }
                    """.trimIndent(),
                ),
            )

            // When
            val result = dataSource.searchSongs("unknown", 20)

            // Then
            assertThat(result is Result.Success).isTrue()
            val data = (result as Result.Success).data
            assertThat(data.totalAvailable).isEqualTo(0)
            assertThat(data.items).isEmpty()
        }
}
