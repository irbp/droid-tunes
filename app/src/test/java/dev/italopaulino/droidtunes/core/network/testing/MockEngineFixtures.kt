package dev.italopaulino.droidtunes.core.network.testing

import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.respondError
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf

fun mockEngineRespondingJson(
    json: String,
    status: HttpStatusCode = HttpStatusCode.OK,
): MockEngine =
    MockEngine {
        respond(
            content = json,
            status = status,
            headers = headersOf(HttpHeaders.ContentType, "application/json"),
        )
    }

fun mockEngineRespondingError(status: HttpStatusCode): MockEngine =
    MockEngine {
        respondError(status)
    }

fun mockEngineThrowing(exception: Exception): MockEngine =
    MockEngine {
        throw exception
    }
