package dev.italopaulino.droidtunes.core.network

import dev.italopaulino.droidtunes.core.domain.DataError
import dev.italopaulino.droidtunes.core.domain.Result
import kotlin.reflect.typeOf

suspend inline fun <reified T> NetworkClient.get(
    route: String,
    queryParameters: Map<String, Any?> = emptyMap(),
    headers: Map<String, String> = emptyMap()
): Result<T, DataError.Network> {
    return execute(
        method = HttpMethod.GET,
        route = route,
        queryParameters = queryParameters,
        headers = headers,
        type = typeOf<T>()
    )
}

suspend inline fun <reified T> NetworkClient.post(
    route: String,
    queryParameters: Map<String, Any?> = emptyMap(),
    body: Any? = null,
    headers: Map<String, String> = emptyMap()
): Result<T, DataError.Network> {
    return execute(
        method = HttpMethod.POST,
        route = route,
        queryParameters = queryParameters,
        body = body,
        headers = headers,
        type = typeOf<T>()
    )
}

suspend inline fun <reified T> NetworkClient.put(
    route: String,
    queryParameters: Map<String, Any?> = emptyMap(),
    body: Any? = null,
    headers: Map<String, String> = emptyMap()
): Result<T, DataError.Network> {
    return execute(
        method = HttpMethod.PUT,
        route = route,
        queryParameters = queryParameters,
        body = body,
        headers = headers,
        type = typeOf<T>()
    )
}

suspend inline fun <reified T> NetworkClient.patch(
    route: String,
    queryParameters: Map<String, Any?> = emptyMap(),
    body: Any? = null,
    headers: Map<String, String> = emptyMap()
): Result<T, DataError.Network> {
    return execute(
        method = HttpMethod.PATCH,
        route = route,
        queryParameters = queryParameters,
        body = body,
        headers = headers,
        type = typeOf<T>()
    )
}

suspend inline fun <reified T> NetworkClient.put(
    route: String,
    body: Any? = null,
    headers: Map<String, String> = emptyMap()
): Result<T, DataError.Network> {
    return execute(
        method = HttpMethod.PUT,
        route = route,
        body = body,
        headers = headers,
        type = typeOf<T>()
    )
}

suspend inline fun <reified T> NetworkClient.delete(
    route: String,
    queryParameters: Map<String, Any?> = emptyMap(),
    headers: Map<String, String> = emptyMap()
): Result<T, DataError.Network> {
    return execute(
        method = HttpMethod.DELETE,
        route = route,
        queryParameters = queryParameters,
        headers = headers,
        type = typeOf<T>()
    )
}

suspend inline fun <reified T> NetworkClient.patch(
    route: String,
    body: Any? = null,
    headers: Map<String, String> = emptyMap()
): Result<T, DataError.Network> {
    return execute(
        method = HttpMethod.PATCH,
        route = route,
        body = body,
        headers = headers,
        type = typeOf<T>()
    )
}
