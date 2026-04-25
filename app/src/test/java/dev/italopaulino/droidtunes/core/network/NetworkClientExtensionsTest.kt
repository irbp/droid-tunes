package dev.italopaulino.droidtunes.core.network

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isInstanceOf
import assertk.assertions.isNotNull
import dev.italopaulino.droidtunes.core.domain.Result
import dev.italopaulino.droidtunes.core.network.ktor.HttpClientFactory
import dev.italopaulino.droidtunes.core.network.ktor.KtorNetworkClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.Serializable
import org.junit.Test

class NetworkClientExtensionsTest {
    @Serializable
    data class TestDto(
        val id: Int,
    )

    @Test
    fun `get delegates to execute with GET method`() =
        runTest {
            var capturedMethod: HttpMethod? = null
            val engine = MockEngine { request ->
                capturedMethod = request.method
                respond(
                    "{\"id\":1}",
                    HttpStatusCode.OK,
                    headersOf(HttpHeaders.ContentType, "application/json"),
                )
            }
            val client = KtorNetworkClient(HttpClientFactory.create(engine))

            val result = client.get<TestDto>(route = "/test")

            assertThat(result).isInstanceOf(Result.Success::class)
            assertThat(capturedMethod).isEqualTo(HttpMethod.Get)
        }

    @Test
    fun `post delegates to execute with POST method`() =
        runTest {
            var capturedMethod: HttpMethod? = null
            val engine = MockEngine { request ->
                capturedMethod = request.method
                respond(
                    "{\"id\":1}",
                    HttpStatusCode.OK,
                    headersOf(HttpHeaders.ContentType, "application/json"),
                )
            }
            val client = KtorNetworkClient(HttpClientFactory.create(engine))

            val result = client.post<TestDto>(route = "/test", body = mapOf("key" to "value"))

            assertThat(result).isInstanceOf(Result.Success::class)
            assertThat(capturedMethod).isEqualTo(HttpMethod.Post)
        }

    @Test
    fun `put delegates to execute with PUT method`() =
        runTest {
            var capturedMethod: HttpMethod? = null
            val engine = MockEngine { request ->
                capturedMethod = request.method
                respond(
                    "{\"id\":1}",
                    HttpStatusCode.OK,
                    headersOf(HttpHeaders.ContentType, "application/json"),
                )
            }
            val client = KtorNetworkClient(HttpClientFactory.create(engine))

            val result = client.put<TestDto>(route = "/test", body = mapOf("key" to "value"))

            assertThat(result).isInstanceOf(Result.Success::class)
            assertThat(capturedMethod).isEqualTo(HttpMethod.Put)
        }

    @Test
    fun `delete delegates to execute with DELETE method`() =
        runTest {
            var capturedMethod: HttpMethod? = null
            val engine = MockEngine { request ->
                capturedMethod = request.method
                respond(
                    "{\"id\":1}",
                    HttpStatusCode.OK,
                    headersOf(HttpHeaders.ContentType, "application/json"),
                )
            }
            val client = KtorNetworkClient(HttpClientFactory.create(engine))

            val result = client.delete<TestDto>(route = "/test")

            assertThat(result).isInstanceOf(Result.Success::class)
            assertThat(capturedMethod).isEqualTo(HttpMethod.Delete)
        }

    @Test
    fun `patch delegates to execute with PATCH method`() =
        runTest {
            var capturedMethod: HttpMethod? = null
            val engine = MockEngine { request ->
                capturedMethod = request.method
                respond(
                    "{\"id\":1}",
                    HttpStatusCode.OK,
                    headersOf(HttpHeaders.ContentType, "application/json"),
                )
            }
            val client = KtorNetworkClient(HttpClientFactory.create(engine))

            val result = client.patch<TestDto>(route = "/test", body = mapOf("key" to "value"))

            assertThat(result).isInstanceOf(Result.Success::class)
            assertThat(capturedMethod).isEqualTo(HttpMethod.Patch)
        }

    @Test
    fun `get extension passes query params`() =
        runTest {
            var requestUrl: String? = null
            val engine = MockEngine { request ->
                requestUrl = request.url.encodedQuery
                respond(
                    "{\"id\":1}",
                    HttpStatusCode.OK,
                    headersOf(HttpHeaders.ContentType, "application/json"),
                )
            }
            val client = KtorNetworkClient(HttpClientFactory.create(engine))

            client.get<TestDto>(
                route = "/test",
                queryParameters = mapOf("page" to 2, "size" to 20),
            )

            assertThat(requestUrl).isNotNull()
            assertThat(requestUrl!!.contains("page=2")).isEqualTo(true)
            assertThat(requestUrl.contains("size=20")).isEqualTo(true)
        }

    @Test
    fun `post extension passes body`() =
        runTest {
            var capturedBody: String? = null
            val engine = MockEngine { request ->
                capturedBody = (request.body as? TextContent)?.text
                respond(
                    "{\"id\":1}",
                    HttpStatusCode.OK,
                    headersOf(HttpHeaders.ContentType, "application/json"),
                )
            }
            val client = KtorNetworkClient(HttpClientFactory.create(engine))

            client.post<TestDto>(
                route = "/test",
                body = TestDto(42),
            )

            assertThat(capturedBody).isNotNull()
            assertThat(capturedBody!!.contains("42")).isEqualTo(true)
        }

    @Test
    fun `post extension passes query params`() =
        runTest {
            var requestUrl: String? = null
            val engine = MockEngine { request ->
                requestUrl = request.url.encodedQuery
                respond(
                    "{\"id\":1}",
                    HttpStatusCode.OK,
                    headersOf(HttpHeaders.ContentType, "application/json"),
                )
            }
            val client = KtorNetworkClient(HttpClientFactory.create(engine))

            client.post<TestDto>(
                route = "/test",
                queryParameters = mapOf("override" to true),
                body = TestDto(42),
            )

            assertThat(requestUrl).isNotNull()
            assertThat(requestUrl!!.contains("override=true")).isEqualTo(true)
        }

    @Test
    fun `get extension passes headers`() =
        runTest {
            var capturedHeaders: io.ktor.http.Headers? = null
            val engine = MockEngine { request ->
                capturedHeaders = request.headers
                respond(
                    "{\"id\":1}",
                    HttpStatusCode.OK,
                    headersOf(HttpHeaders.ContentType, "application/json"),
                )
            }
            val client = KtorNetworkClient(HttpClientFactory.create(engine))

            client.get<TestDto>(
                route = "/test",
                headers = mapOf("Authorization" to "Bearer token123"),
            )

            assertThat(capturedHeaders).isNotNull()
            assertThat(capturedHeaders!!["Authorization"]).isEqualTo("Bearer token123")
        }
}
