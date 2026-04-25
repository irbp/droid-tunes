package dev.italopaulino.droidtunes.core.network

import dev.italopaulino.droidtunes.core.domain.DataError
import dev.italopaulino.droidtunes.core.domain.Result
import kotlin.reflect.KType

interface NetworkClient {
    @Suppress("LongParameterList")
    suspend fun <T> execute(
        method: HttpMethod,
        route: String,
        queryParameters: Map<String, Any?> = emptyMap(),
        body: Any? = null,
        headers: Map<String, String> = emptyMap(),
        type: KType,
    ): Result<T, DataError.Network>
}
