package dev.italopaulino.droidtunes.feature.search.data.remote

import assertk.assertThat
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isTrue
import dev.italopaulino.droidtunes.core.domain.DataError
import dev.italopaulino.droidtunes.core.domain.Result
import dev.italopaulino.droidtunes.core.network.ktor.KtorNetworkClient
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.respondError
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Test

class KtorSongRemoteDataSourceTest {
    private fun createDataSource(mockEngine: MockEngine): KtorSongRemoteDataSource {
        val client = HttpClient(mockEngine) {
            install(ContentNegotiation) {
                json(Json { ignoreUnknownKeys = true })
            }
        }
        return KtorSongRemoteDataSource(KtorNetworkClient(client))
    }

    @Test
    fun `search songs parses response correctly`() =
        runTest {
            val json = """
            {
                "resultCount": 1,
                "results": [
                    {
                        "trackId": 123,
                        "trackName": "Hello",
                        "artistName": "Adele",
                        "collectionName": "25",
                        "artworkUrl100": "https://artwork.com/100x100bb.jpg",
                        "previewUrl": "https://preview.com/hello.mp3",
                        "trackTimeMillis": 200000
                    }
                ]
            }
            """.trimIndent()

            val mockEngine = MockEngine {
                respond(
                    content = json,
                    status = HttpStatusCode.OK,
                    headers = headersOf("Content-Type", "application/json"),
                )
            }

            val dataSource = createDataSource(mockEngine)

            val result = dataSource.searchSongs("adele", 20)

            assertThat(result is Result.Success).isTrue()
            val data = (result as Result.Success).data
            assertThat(data.totalAvailable).isEqualTo(1)
            assertThat(data.items.first().trackId).isEqualTo(123)
            assertThat(data.items.first().trackName).isEqualTo("Hello")
            assertThat(data.items.first().artworkUrlSmall).isEqualTo("https://artwork.com/100x100bb.jpg")
        }

    @Test
    fun `maps 500 to server error`() =
        runTest {
            val mockEngine = MockEngine {
                respondError(HttpStatusCode.InternalServerError)
            }

            val dataSource = createDataSource(mockEngine)

            val result = dataSource.searchSongs("query", 20)

            assertThat(result).isEqualTo(Result.Error(DataError.Network.SERVER_ERROR))
        }

    @Test
    fun `maps 404 to not found error`() =
        runTest {
            val mockEngine = MockEngine {
                respondError(HttpStatusCode.NotFound)
            }

            val dataSource = createDataSource(mockEngine)

            val result = dataSource.searchSongs("query", 20)

            assertThat(result).isEqualTo(Result.Error(DataError.Network.NOT_FOUND))
        }

    @Test
    fun `maps connection error to no internet`() =
        runTest {
            val mockEngine = MockEngine {
                throw java.io.IOException("No internet")
            }

            val dataSource = createDataSource(mockEngine)

            val result = dataSource.searchSongs("query", 20)

            assertThat(result).isEqualTo(Result.Error(DataError.Network.NO_INTERNET))
        }

    @Test
    fun `maps invalid json to serialization error`() =
        runTest {
            val mockEngine = MockEngine {
                respond(
                    content = "invalid json",
                    status = HttpStatusCode.OK,
                    headers = headersOf("Content-Type", "application/json"),
                )
            }

            val dataSource = createDataSource(mockEngine)

            val result = dataSource.searchSongs("query", 20)

            assertThat(result).isEqualTo(Result.Error(DataError.Network.SERIALIZATION))
        }

    @Test
    fun `handles empty results from api`() =
        runTest {
            val json = """
            {
                "resultCount": 0,
                "results": []
            }
            """.trimIndent()

            val mockEngine = MockEngine {
                respond(
                    content = json,
                    status = HttpStatusCode.OK,
                    headers = headersOf("Content-Type", "application/json"),
                )
            }

            val dataSource = createDataSource(mockEngine)

            val result = dataSource.searchSongs("unknown", 20)

            assertThat(result is Result.Success).isTrue()
            val data = (result as Result.Success).data
            assertThat(data.totalAvailable).isEqualTo(0)
            assertThat(data.items).isEmpty()
        }
}
