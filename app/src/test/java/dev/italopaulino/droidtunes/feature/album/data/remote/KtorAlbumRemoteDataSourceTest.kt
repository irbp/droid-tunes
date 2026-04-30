package dev.italopaulino.droidtunes.feature.album.data.remote

import assertk.assertThat
import assertk.assertions.hasSize
import assertk.assertions.isEqualTo
import assertk.assertions.isTrue
import dev.italopaulino.droidtunes.core.domain.DataError
import dev.italopaulino.droidtunes.core.domain.Result
import dev.italopaulino.droidtunes.core.network.testing.ALBUM_WITH_SONGS_RESPONSE
import dev.italopaulino.droidtunes.core.network.testing.createMockNetworkClient
import dev.italopaulino.droidtunes.core.network.testing.mockEngineRespondingError
import dev.italopaulino.droidtunes.core.network.testing.mockEngineRespondingJson
import dev.italopaulino.droidtunes.core.network.testing.mockEngineThrowing
import io.ktor.client.engine.mock.MockEngine
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import org.junit.Test

class KtorAlbumRemoteDataSourceTest {
    private fun createDataSource(mockEngine: MockEngine): KtorAlbumRemoteDataSource =
        KtorAlbumRemoteDataSource(createMockNetworkClient(mockEngine))

    @Test
    fun `fetch album with songs parses response correctly`() =
        runTest {
            // Given
            val dataSource = createDataSource(
                mockEngineRespondingJson(ALBUM_WITH_SONGS_RESPONSE),
            )

            // When
            val result = dataSource.fetchAlbumWithSongs(123)

            // Then
            assertThat(result is Result.Success).isTrue()
            val data = (result as Result.Success).data
            assertThat(data.first.collectionId).isEqualTo(123)
            assertThat(data.first.collectionName).isEqualTo("Test Album")
            assertThat(data.second).hasSize(2)
            assertThat(data.second.first().trackId).isEqualTo(10)
            assertThat(data.second.first().trackNumber).isEqualTo(1)
        }

    @Test
    fun `maps 500 to server error`() =
        runTest {
            // Given
            val dataSource =
                createDataSource(mockEngineRespondingError(HttpStatusCode.InternalServerError))

            // When
            val result = dataSource.fetchAlbumWithSongs(1)

            // Then
            assertThat(result).isEqualTo(Result.Error(DataError.Network.SERVER_ERROR))
        }

    @Test
    fun `maps connection error to no internet`() =
        runTest {
            // Given
            val dataSource =
                createDataSource(mockEngineThrowing(java.io.IOException("No internet")))

            // When
            val result = dataSource.fetchAlbumWithSongs(1)

            // Then
            assertThat(result).isEqualTo(Result.Error(DataError.Network.NO_INTERNET))
        }
}
