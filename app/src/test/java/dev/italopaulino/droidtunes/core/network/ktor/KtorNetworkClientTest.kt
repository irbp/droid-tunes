package dev.italopaulino.droidtunes.core.network.ktor

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isInstanceOf
import assertk.assertions.isNotNull
import assertk.assertions.isTrue
import dev.italopaulino.droidtunes.core.domain.DataError
import dev.italopaulino.droidtunes.core.domain.Result
import dev.italopaulino.droidtunes.core.network.HttpMethod
import dev.italopaulino.droidtunes.core.network.testing.mockEngineThrowing
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.JsonConvertException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import org.junit.Test
import kotlin.reflect.typeOf

class KtorNetworkClientTest {
    @Serializable
    data class TestDto(
        val id: Int,
        val name: String,
    )

    private fun createClientWithMock(
        status: HttpStatusCode = HttpStatusCode.OK,
        responseBody: String = "{\"id\":1,\"name\":\"Test\"}",
    ): KtorNetworkClient {
        val engine = MockEngine {
            respond(
                content = responseBody,
                status = status,
                headers = headersOf(HttpHeaders.ContentType, "application/json"),
            )
        }
        return KtorNetworkClient(HttpClientFactory.create(engine))
    }

    @Test
    fun `execute get returns success`() =
        runTest {
            // Given
            val client = createClientWithMock()

            // When
            val result = client.execute<TestDto>(
                method = HttpMethod.GET,
                route = "/test",
                type = typeOf<TestDto>(),
            )

            // Then
            assertThat(result).isInstanceOf(Result.Success::class)
            assertThat((result as Result.Success).data).isEqualTo(TestDto(1, "Test"))
        }

    @Test
    fun `execute post returns success`() =
        runTest {
            // Given
            val client = createClientWithMock()

            // When
            val result = client.execute<TestDto>(
                method = HttpMethod.POST,
                route = "/test",
                body = mapOf("key" to "value"),
                type = typeOf<TestDto>(),
            )

            // Then
            assertThat(result).isInstanceOf(Result.Success::class)
        }

    @Test
    fun `execute put returns success`() =
        runTest {
            // Given
            val client = createClientWithMock()

            // When
            val result = client.execute<TestDto>(
                method = HttpMethod.PUT,
                route = "/test",
                body = mapOf("key" to "value"),
                type = typeOf<TestDto>(),
            )

            // Then
            assertThat(result).isInstanceOf(Result.Success::class)
        }

    @Test
    fun `execute delete returns success`() =
        runTest {
            // Given
            val client = createClientWithMock()

            // When
            val result = client.execute<TestDto>(
                method = HttpMethod.DELETE,
                route = "/test",
                type = typeOf<TestDto>(),
            )

            // Then
            assertThat(result).isInstanceOf(Result.Success::class)
        }

    @Test
    fun `execute patch returns success`() =
        runTest {
            // Given
            val client = createClientWithMock()

            // When
            val result = client.execute<TestDto>(
                method = HttpMethod.PATCH,
                route = "/test",
                body = mapOf("key" to "value"),
                type = typeOf<TestDto>(),
            )

            // Then
            assertThat(result).isInstanceOf(Result.Success::class)
        }

    @Test
    fun `execute with custom headers sends headers`() =
        runTest {
            // Given
            var capturedHeaders: io.ktor.http.Headers? = null
            val engine = MockEngine { request ->
                capturedHeaders = request.headers
                respond(
                    "{\"id\":1,\"name\":\"Test\"}",
                    HttpStatusCode.OK,
                    headersOf(HttpHeaders.ContentType, "application/json"),
                )
            }
            val client = KtorNetworkClient(HttpClientFactory.create(engine))

            // When
            client.execute<TestDto>(
                method = HttpMethod.GET,
                route = "/test",
                headers = mapOf("X-Custom-Header" to "custom-value"),
                type = typeOf<TestDto>(),
            )

            // Then
            assertThat(capturedHeaders).isNotNull()
            assertThat(capturedHeaders!!["X-Custom-Header"]).isEqualTo("custom-value")
        }

    @Test
    fun `execute get appends query params to url`() =
        runTest {
            // Given
            var requestUrl: String? = null
            val engine = MockEngine { request ->
                requestUrl = request.url.encodedQuery
                respond(
                    "{\"id\":1,\"name\":\"Test\"}",
                    HttpStatusCode.OK,
                    headersOf(HttpHeaders.ContentType, "application/json"),
                )
            }
            val client = KtorNetworkClient(HttpClientFactory.create(engine))

            // When
            client.execute<TestDto>(
                method = HttpMethod.GET,
                route = "/test",
                queryParameters = mapOf("term" to "hello", "offset" to 20, "limit" to 10),
                type = typeOf<TestDto>(),
            )

            // Then
            assertThat(requestUrl).isNotNull()
            assertThat(requestUrl!!.contains("term=hello")).isTrue()
            assertThat(requestUrl.contains("offset=20")).isTrue()
            assertThat(requestUrl.contains("limit=10")).isTrue()
        }

    @Test
    fun `execute delete appends query params to url`() =
        runTest {
            // Given
            var requestUrl: String? = null
            val engine = MockEngine { request ->
                requestUrl = request.url.encodedQuery
                respond(
                    "{\"id\":1,\"name\":\"Test\"}",
                    HttpStatusCode.OK,
                    headersOf(HttpHeaders.ContentType, "application/json"),
                )
            }
            val client = KtorNetworkClient(HttpClientFactory.create(engine))

            // When
            client.execute<TestDto>(
                method = HttpMethod.DELETE,
                route = "/test",
                queryParameters = mapOf("id" to 42),
                type = typeOf<TestDto>(),
            )

            // Then
            assertThat(requestUrl).isNotNull()
            assertThat(requestUrl!!.contains("id=42")).isTrue()
        }

    @Test
    fun `execute post serializes body`() =
        runTest {
            // Given
            var capturedBody: String? = null
            val engine = MockEngine { request ->
                capturedBody = (request.body as? io.ktor.http.content.TextContent)?.text
                respond(
                    "{\"id\":1,\"name\":\"Test\"}",
                    HttpStatusCode.OK,
                    headersOf(HttpHeaders.ContentType, "application/json"),
                )
            }
            val client = KtorNetworkClient(HttpClientFactory.create(engine))

            // When
            client.execute<TestDto>(
                method = HttpMethod.POST,
                route = "/test",
                body = TestDto(99, "BodyTest"),
                type = typeOf<TestDto>(),
            )

            // Then
            assertThat(capturedBody).isNotNull()
            assertThat(capturedBody!!.contains("99")).isTrue()
            assertThat(capturedBody!!.contains("BodyTest")).isTrue()
        }

    @Test
    fun `execute put serializes body`() =
        runTest {
            // Given
            var capturedBody: String? = null
            val engine = MockEngine { request ->
                capturedBody = (request.body as? io.ktor.http.content.TextContent)?.text
                respond(
                    "{\"id\":1,\"name\":\"Test\"}",
                    HttpStatusCode.OK,
                    headersOf(HttpHeaders.ContentType, "application/json"),
                )
            }
            val client = KtorNetworkClient(HttpClientFactory.create(engine))

            // When
            client.execute<TestDto>(
                method = HttpMethod.PUT,
                route = "/test",
                body = TestDto(88, "PutTest"),
                type = typeOf<TestDto>(),
            )

            // Then
            assertThat(capturedBody).isNotNull()
            assertThat(capturedBody!!.contains("88")).isTrue()
            assertThat(capturedBody!!.contains("PutTest")).isTrue()
        }

    @Test
    fun `execute patch serializes body`() =
        runTest {
            // Given
            var capturedBody: String? = null
            val engine = MockEngine { request ->
                capturedBody = (request.body as? io.ktor.http.content.TextContent)?.text
                respond(
                    "{\"id\":1,\"name\":\"Test\"}",
                    HttpStatusCode.OK,
                    headersOf(HttpHeaders.ContentType, "application/json"),
                )
            }
            val client = KtorNetworkClient(HttpClientFactory.create(engine))

            // When
            client.execute<TestDto>(
                method = HttpMethod.PATCH,
                route = "/test",
                body = TestDto(77, "PatchTest"),
                type = typeOf<TestDto>(),
            )

            // Then
            assertThat(capturedBody).isNotNull()
            assertThat(capturedBody!!.contains("77")).isTrue()
            assertThat(capturedBody!!.contains("PatchTest")).isTrue()
        }

    @Test
    fun `execute constructs route with base url`() =
        runTest {
            // Given
            var requestUrl: String? = null
            val engine = MockEngine { request ->
                requestUrl = request.url.toString()
                respond(
                    "{\"id\":1,\"name\":\"Test\"}",
                    HttpStatusCode.OK,
                    headersOf(HttpHeaders.ContentType, "application/json"),
                )
            }
            val client = KtorNetworkClient(HttpClientFactory.create(engine))

            // When
            client.execute<TestDto>(
                method = HttpMethod.GET,
                route = "/search",
                type = typeOf<TestDto>(),
            )

            // Then
            assertThat(requestUrl).isEqualTo("https://itunes.apple.com/search")
        }

    @Test
    fun `execute with null query params ignores them`() =
        runTest {
            // Given
            var requestUrl: String? = null
            val engine = MockEngine { request ->
                requestUrl = request.url.toString()
                respond(
                    "{\"id\":1,\"name\":\"Test\"}",
                    HttpStatusCode.OK,
                    headersOf(HttpHeaders.ContentType, "application/json"),
                )
            }
            val client = KtorNetworkClient(HttpClientFactory.create(engine))

            // When
            client.execute<TestDto>(
                method = HttpMethod.GET,
                route = "/test",
                queryParameters = mapOf("present" to "value", "absent" to null),
                type = typeOf<TestDto>(),
            )

            // Then
            assertThat(requestUrl).isNotNull()
            assertThat(requestUrl!!.contains("present=value")).isTrue()
            assertThat(requestUrl.contains("absent")).isEqualTo(false)
        }

    @Test
    fun `execute io exception returns no internet`() =
        runTest {
            // Given
            val client = KtorNetworkClient(
                HttpClientFactory.create(
                    mockEngineThrowing(kotlinx.io.IOException("No connection")),
                ),
            )

            // When
            val result = client.execute<TestDto>(
                method = HttpMethod.GET,
                route = "/test",
                type = typeOf<TestDto>(),
            )

            // Then
            assertThat(result).isEqualTo(Result.Error(DataError.Network.NO_INTERNET))
        }

    @Test
    fun `execute json convert exception returns serialization`() =
        runTest {
            // Given
            val client = KtorNetworkClient(
                HttpClientFactory.create(
                    mockEngineThrowing(JsonConvertException("Bad JSON", RuntimeException())),
                ),
            )

            // When
            val result = client.execute<TestDto>(
                method = HttpMethod.GET,
                route = "/test",
                type = typeOf<TestDto>(),
            )

            // Then
            assertThat(result).isEqualTo(Result.Error(DataError.Network.SERIALIZATION))
        }

    @Test
    fun `execute serialization exception returns serialization`() =
        runTest {
            // Given
            val client = KtorNetworkClient(
                HttpClientFactory.create(mockEngineThrowing(SerializationException("Bad JSON"))),
            )

            // When
            val result = client.execute<TestDto>(
                method = HttpMethod.GET,
                route = "/test",
                type = typeOf<TestDto>(),
            )

            // Then
            assertThat(result).isEqualTo(Result.Error(DataError.Network.SERIALIZATION))
        }

    @Test
    fun `execute generic exception returns unknown`() =
        runTest {
            // Given
            val client = KtorNetworkClient(
                HttpClientFactory.create(mockEngineThrowing(IllegalStateException("Unexpected"))),
            )

            // When
            val result = client.execute<TestDto>(
                method = HttpMethod.GET,
                route = "/test",
                type = typeOf<TestDto>(),
            )

            // Then
            assertThat(result).isEqualTo(Result.Error(DataError.Network.UNKNOWN))
        }

    @Test(expected = CancellationException::class)
    fun `execute cancellation exception is rethrown`() =
        runTest {
            // Given
            val client = KtorNetworkClient(
                HttpClientFactory.create(mockEngineThrowing(CancellationException("Cancelled"))),
            )

            // When
            client.execute<TestDto>(
                method = HttpMethod.GET,
                route = "/test",
                type = typeOf<TestDto>(),
            )
        }

    @Test
    fun `execute 400 returns bad request`() =
        runTest {
            // Given
            val client = createClientWithMock(status = HttpStatusCode.BadRequest)

            // When
            val result = client.execute<TestDto>(
                method = HttpMethod.GET,
                route = "/test",
                type = typeOf<TestDto>(),
            )

            // Then
            assertThat(result).isEqualTo(Result.Error(DataError.Network.BAD_REQUEST))
        }

    @Test
    fun `execute 401 returns unauthorized`() =
        runTest {
            // Given
            val client = createClientWithMock(status = HttpStatusCode.Unauthorized)

            // When
            val result = client.execute<TestDto>(
                method = HttpMethod.GET,
                route = "/test",
                type = typeOf<TestDto>(),
            )

            // Then
            assertThat(result).isEqualTo(Result.Error(DataError.Network.UNAUTHORIZED))
        }

    @Test
    fun `execute 403 returns forbidden`() =
        runTest {
            // Given
            val client = createClientWithMock(status = HttpStatusCode.Forbidden)

            // When
            val result = client.execute<TestDto>(
                method = HttpMethod.GET,
                route = "/test",
                type = typeOf<TestDto>(),
            )

            // Then
            assertThat(result).isEqualTo(Result.Error(DataError.Network.FORBIDDEN))
        }

    @Test
    fun `execute 404 returns not found`() =
        runTest {
            // Given
            val client = createClientWithMock(status = HttpStatusCode.NotFound)

            // When
            val result = client.execute<TestDto>(
                method = HttpMethod.GET,
                route = "/test",
                type = typeOf<TestDto>(),
            )

            // Then
            assertThat(result).isEqualTo(Result.Error(DataError.Network.NOT_FOUND))
        }

    @Test
    fun `execute 408 returns request timeout`() =
        runTest {
            // Given
            val client = createClientWithMock(status = HttpStatusCode.RequestTimeout)

            // When
            val result = client.execute<TestDto>(
                method = HttpMethod.GET,
                route = "/test",
                type = typeOf<TestDto>(),
            )

            // Then
            assertThat(result).isEqualTo(Result.Error(DataError.Network.REQUEST_TIMEOUT))
        }

    @Test
    fun `execute 409 returns conflict`() =
        runTest {
            // Given
            val client = createClientWithMock(status = HttpStatusCode.Conflict)

            // When
            val result = client.execute<TestDto>(
                method = HttpMethod.GET,
                route = "/test",
                type = typeOf<TestDto>(),
            )

            // Then
            assertThat(result).isEqualTo(Result.Error(DataError.Network.CONFLICT))
        }

    @Test
    fun `execute 413 returns payload too large`() =
        runTest {
            // Given
            val client = createClientWithMock(status = HttpStatusCode.PayloadTooLarge)

            // When
            val result = client.execute<TestDto>(
                method = HttpMethod.GET,
                route = "/test",
                type = typeOf<TestDto>(),
            )

            // Then
            assertThat(result).isEqualTo(Result.Error(DataError.Network.PAYLOAD_TOO_LARGE))
        }

    @Test
    fun `execute 429 returns too many requests`() =
        runTest {
            // Given
            val client = createClientWithMock(status = HttpStatusCode.TooManyRequests)

            // When
            val result = client.execute<TestDto>(
                method = HttpMethod.GET,
                route = "/test",
                type = typeOf<TestDto>(),
            )

            // Then
            assertThat(result).isEqualTo(Result.Error(DataError.Network.TOO_MANY_REQUESTS))
        }

    @Test
    fun `execute 500 returns server error`() =
        runTest {
            // Given
            val client = createClientWithMock(status = HttpStatusCode.InternalServerError)

            // When
            val result = client.execute<TestDto>(
                method = HttpMethod.GET,
                route = "/test",
                type = typeOf<TestDto>(),
            )

            // Then
            assertThat(result).isEqualTo(Result.Error(DataError.Network.SERVER_ERROR))
        }

    @Test
    fun `execute 503 returns server error`() =
        runTest {
            // Given
            val client = createClientWithMock(status = HttpStatusCode.ServiceUnavailable)

            // When
            val result = client.execute<TestDto>(
                method = HttpMethod.GET,
                route = "/test",
                type = typeOf<TestDto>(),
            )

            // Then
            assertThat(result).isEqualTo(Result.Error(DataError.Network.SERVER_ERROR))
        }

    @Test
    fun `execute 418 returns unknown`() =
        runTest {
            // Given
            val client = createClientWithMock(status = HttpStatusCode(418, "I'm a teapot"))

            // When
            val result = client.execute<TestDto>(
                method = HttpMethod.GET,
                route = "/test",
                type = typeOf<TestDto>(),
            )

            // Then
            assertThat(result).isEqualTo(Result.Error(DataError.Network.UNKNOWN))
        }

    @Test
    fun `execute 200 with invalid json returns serialization`() =
        runTest {
            // Given
            val client = createClientWithMock(responseBody = "{\"invalid\"}")

            // When
            val result = client.execute<TestDto>(
                method = HttpMethod.GET,
                route = "/test",
                type = typeOf<TestDto>(),
            )

            // Then
            assertThat(result).isEqualTo(Result.Error(DataError.Network.SERIALIZATION))
        }
}
