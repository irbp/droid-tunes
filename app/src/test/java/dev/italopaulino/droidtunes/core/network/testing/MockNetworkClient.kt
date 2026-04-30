package dev.italopaulino.droidtunes.core.network.testing

import dev.italopaulino.droidtunes.core.network.ktor.HttpClientFactory
import dev.italopaulino.droidtunes.core.network.ktor.KtorNetworkClient
import io.ktor.client.engine.mock.MockEngine

fun createMockNetworkClient(engine: MockEngine): KtorNetworkClient =
    KtorNetworkClient(HttpClientFactory.create(engine))
