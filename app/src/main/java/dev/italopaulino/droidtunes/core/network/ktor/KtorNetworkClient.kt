package dev.italopaulino.droidtunes.core.network.ktor

import dev.italopaulino.droidtunes.core.domain.DataError
import dev.italopaulino.droidtunes.core.domain.Result
import dev.italopaulino.droidtunes.core.network.HttpMethod
import dev.italopaulino.droidtunes.core.network.NetworkClient
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.headers
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.serialization.JsonConvertException
import io.ktor.util.reflect.TypeInfo
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerializationException
import java.io.IOException
import kotlin.reflect.KClass
import kotlin.reflect.KType

class KtorNetworkClient(
    private val httpClient: HttpClient
) : NetworkClient {

    @Suppress("UNCHECKED_CAST")
    override suspend fun <T> execute(
        method: HttpMethod,
        route: String,
        queryParameters: Map<String, Any?>,
        body: Any?,
        headers: Map<String, String>,
        type: KType
    ): Result<T, DataError.Network> {
        val typeInfo = createTypeInfo(type)

        return when (val callResult = safeCall {
            performRequest(method, route, queryParameters, body, headers)
        }) {
            is Result.Error -> Result.Error(callResult.error)
            is Result.Success -> responseToResult(callResult.data, typeInfo)
        }
    }

    private suspend fun safeCall(
        execute: suspend () -> HttpResponse
    ): Result<HttpResponse, DataError.Network> {
        return try {
            Result.Success(execute())
        } catch (e: IOException) {
            e.printStackTrace()
            Result.Error(DataError.Network.NO_INTERNET)
        } catch (e: JsonConvertException) {
            e.printStackTrace()
            Result.Error(DataError.Network.SERIALIZATION)
        } catch (e: SerializationException) {
            e.printStackTrace()
            Result.Error(DataError.Network.SERIALIZATION)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            e.printStackTrace()
            Result.Error(DataError.Network.UNKNOWN)
        }
    }

    @Suppress("UNCHECKED_CAST")
    private suspend fun <T> responseToResult(
        response: HttpResponse,
        typeInfo: TypeInfo
    ): Result<T, DataError.Network> {
        return when (response.status.value) {
            in 200..299 -> {
                try {
                    Result.Success(response.call.body(typeInfo) as T)
                } catch (e: Exception) {
                    e.printStackTrace()
                    Result.Error(DataError.Network.SERIALIZATION)
                }
            }

            400 -> Result.Error(DataError.Network.BAD_REQUEST)
            401 -> Result.Error(DataError.Network.UNAUTHORIZED)
            403 -> Result.Error(DataError.Network.FORBIDDEN)
            404 -> Result.Error(DataError.Network.NOT_FOUND)
            408 -> Result.Error(DataError.Network.REQUEST_TIMEOUT)
            409 -> Result.Error(DataError.Network.CONFLICT)
            413 -> Result.Error(DataError.Network.PAYLOAD_TOO_LARGE)
            429 -> Result.Error(DataError.Network.TOO_MANY_REQUESTS)
            in 500..599 -> Result.Error(DataError.Network.SERVER_ERROR)
            else -> Result.Error(DataError.Network.UNKNOWN)
        }
    }

    private suspend fun performRequest(
        method: HttpMethod,
        route: String,
        queryParameters: Map<String, Any?>,
        body: Any?,
        headers: Map<String, String>
    ): HttpResponse {
        return when (method) {
            HttpMethod.GET -> httpClient.get(constructRoute(route)) {
                appendHeaders(headers)
                queryParameters.forEach { (key, value) ->
                    if (value != null) {
                        url.parameters.append(key, value.toString())
                    }
                }
            }

            HttpMethod.POST -> httpClient.post(constructRoute(route)) {
                appendHeaders(headers)
                body?.let { setBody(it) }
            }

            HttpMethod.PUT -> httpClient.put(constructRoute(route)) {
                appendHeaders(headers)
                body?.let { setBody(it) }
            }

            HttpMethod.DELETE -> httpClient.delete(constructRoute(route)) {
                appendHeaders(headers)
                queryParameters.forEach { (key, value) ->
                    if (value != null) {
                        url.parameters.append(key, value.toString())
                    }
                }
            }

            HttpMethod.PATCH -> httpClient.patch(constructRoute(route)) {
                appendHeaders(headers)
                body?.let { setBody(it) }
            }
        }
    }

    private fun HttpRequestBuilder.appendHeaders(headers: Map<String, String>) {
        headers {
            headers.forEach { (key, value) ->
                append(key, value)
            }
        }
    }

    private fun createTypeInfo(type: KType): TypeInfo {
        val kClass = type.classifier as? KClass<*>
            ?: throw IllegalArgumentException("Type classifier must be a KClass")
        return TypeInfo(kClass, type)
    }
}
