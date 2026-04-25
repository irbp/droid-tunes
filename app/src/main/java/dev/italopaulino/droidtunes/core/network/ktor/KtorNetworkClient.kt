@file:Suppress("MagicNumber")

package dev.italopaulino.droidtunes.core.network.ktor

import android.util.Log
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

private const val TAG = "KtorNetworkClient"

class KtorNetworkClient(
    private val httpClient: HttpClient,
) : NetworkClient {
    @Suppress("UNCHECKED_CAST")
    override suspend fun <T> execute(
        method: HttpMethod,
        route: String,
        queryParameters: Map<String, Any?>,
        body: Any?,
        headers: Map<String, String>,
        type: KType,
    ): Result<T, DataError.Network> =
        when (val typeInfoResult = createTypeInfo(type)) {
            is Result.Error -> Result.Error(typeInfoResult.error)
            is Result.Success -> {
                when (
                    val callResult = safeCall {
                        performRequest(method, route, queryParameters, body, headers)
                    }
                ) {
                    is Result.Error -> Result.Error(callResult.error)
                    is Result.Success -> responseToResult(callResult.data, typeInfoResult.data)
                }
            }
        }

    @Suppress("TooGenericExceptionCaught")
    private suspend fun safeCall(execute: suspend () -> HttpResponse): Result<HttpResponse, DataError.Network> =
        try {
            Result.Success(execute())
        } catch (e: IOException) {
            Log.e(TAG, "Network error", e)
            Result.Error(DataError.Network.NO_INTERNET)
        } catch (e: JsonConvertException) {
            Log.e(TAG, "Serialization error", e)
            Result.Error(DataError.Network.SERIALIZATION)
        } catch (e: SerializationException) {
            Log.e(TAG, "Serialization error", e)
            Result.Error(DataError.Network.SERIALIZATION)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Unknown network error", e)
            Result.Error(DataError.Network.UNKNOWN)
        }

    @Suppress("UNCHECKED_CAST")
    private suspend fun <T> responseToResult(
        response: HttpResponse,
        typeInfo: TypeInfo,
    ): Result<T, DataError.Network> {
        val status = response.status.value
        return when {
            status in 200..299 -> parseSuccessBody(response, typeInfo)
            else -> Result.Error(status.toNetworkError())
        }
    }

    @Suppress("CyclomaticComplexMethod")
    private fun Int.toNetworkError(): DataError.Network =
        when (this) {
            400 -> DataError.Network.BAD_REQUEST
            401 -> DataError.Network.UNAUTHORIZED
            403 -> DataError.Network.FORBIDDEN
            404 -> DataError.Network.NOT_FOUND
            408 -> DataError.Network.REQUEST_TIMEOUT
            409 -> DataError.Network.CONFLICT
            413 -> DataError.Network.PAYLOAD_TOO_LARGE
            429 -> DataError.Network.TOO_MANY_REQUESTS
            in 500..599 -> DataError.Network.SERVER_ERROR
            else -> DataError.Network.UNKNOWN
        }

    @Suppress("UNCHECKED_CAST", "TooGenericExceptionCaught")
    private suspend fun <T> parseSuccessBody(
        response: HttpResponse,
        typeInfo: TypeInfo,
    ): Result<T, DataError.Network> =
        try {
            Result.Success(response.call.body(typeInfo) as T)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Body deserialization error", e)
            Result.Error(DataError.Network.SERIALIZATION)
        }

    @Suppress("LongParameterList")
    private suspend fun performRequest(
        method: HttpMethod,
        route: String,
        queryParameters: Map<String, Any?>,
        body: Any?,
        customHeaders: Map<String, String>,
    ): HttpResponse =
        when (method) {
            HttpMethod.GET -> httpClient.get(constructRoute(route)) {
                configureRequest(customHeaders, queryParameters)
            }

            HttpMethod.POST -> httpClient.post(constructRoute(route)) {
                configureRequest(customHeaders, queryParameters, body)
            }

            HttpMethod.PUT -> httpClient.put(constructRoute(route)) {
                configureRequest(customHeaders, queryParameters, body)
            }

            HttpMethod.DELETE -> httpClient.delete(constructRoute(route)) {
                configureRequest(customHeaders, queryParameters)
            }

            HttpMethod.PATCH -> httpClient.patch(constructRoute(route)) {
                configureRequest(customHeaders, queryParameters, body)
            }
        }

    private fun HttpRequestBuilder.configureRequest(
        customHeaders: Map<String, String>,
        queryParameters: Map<String, Any?>,
        body: Any? = null,
    ) {
        appendHeaders(customHeaders)
        queryParameters.forEach { (key, value) ->
            if (value != null) {
                url.parameters.append(key, value.toString())
            }
        }
        body?.let { setBody(it) }
    }

    private fun HttpRequestBuilder.appendHeaders(customHeaders: Map<String, String>) {
        headers {
            customHeaders.forEach { (key, value) ->
                append(key, value)
            }
        }
    }

    private fun createTypeInfo(type: KType): Result<TypeInfo, DataError.Network> {
        val kClass = type.classifier as? KClass<*>
        return if (kClass == null) {
            Log.e(TAG, "Invalid type classifier: ${type.classifier}")
            Result.Error(DataError.Network.SERIALIZATION)
        } else {
            Result.Success(TypeInfo(kClass, type))
        }
    }
}
