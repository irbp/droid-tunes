package dev.italopaulino.droidtunes.feature.album.data.remote

import assertk.assertThat
import assertk.assertions.hasSize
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

class KtorAlbumRemoteDataSourceTest {
    private fun createDataSource(mockEngine: MockEngine): KtorAlbumRemoteDataSource {
        val client = HttpClient(mockEngine) {
            install(ContentNegotiation) {
                json(Json { ignoreUnknownKeys = true })
            }
        }
        return KtorAlbumRemoteDataSource(KtorNetworkClient(client))
    }

    @Test
    fun `fetch album with songs parses response correctly`() =
        runTest {
            val json = """
            {
                "resultCount": 3,
                "results": [
                    {
                        "wrapperType": "collection",
                        "collectionType": "Album",
                        "collectionId": 123,
                        "collectionName": "Test Album",
                        "artistName": "Test Artist",
                        "artworkUrl100": "https://artwork.com/100x100bb.jpg",
                        "trackCount": 2,
                        "releaseDate": "2024-01-01T07:00:00Z",
                        "primaryGenreName": "Pop"
                    },
                    {
                        "wrapperType": "track",
                        "kind": "song",
                        "trackId": 10,
                        "trackName": "Song 1",
                        "artistName": "Test Artist",
                        "collectionName": "Test Album",
                        "collectionId": 123,
                        "artworkUrl100": "https://artwork.com/100x100bb.jpg",
                        "previewUrl": "https://preview.com/1.mp3",
                        "trackTimeMillis": 200000,
                        "trackNumber": 1
                    },
                    {
                        "wrapperType": "track",
                        "kind": "song",
                        "trackId": 11,
                        "trackName": "Song 2",
                        "artistName": "Test Artist",
                        "collectionName": "Test Album",
                        "collectionId": 123,
                        "artworkUrl100": "https://artwork.com/100x100bb.jpg",
                        "previewUrl": "https://preview.com/2.mp3",
                        "trackTimeMillis": 250000,
                        "trackNumber": 2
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

            val result = dataSource.fetchAlbumWithSongs(123)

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
            val mockEngine = MockEngine {
                respondError(HttpStatusCode.InternalServerError)
            }

            val dataSource = createDataSource(mockEngine)

            val result = dataSource.fetchAlbumWithSongs(1)

            assertThat(result).isEqualTo(Result.Error(DataError.Network.SERVER_ERROR))
        }

    @Test
    fun `maps connection error to no internet`() =
        runTest {
            val mockEngine = MockEngine {
                throw java.io.IOException("No internet")
            }

            val dataSource = createDataSource(mockEngine)

            val result = dataSource.fetchAlbumWithSongs(1)

            assertThat(result).isEqualTo(Result.Error(DataError.Network.NO_INTERNET))
        }
}
