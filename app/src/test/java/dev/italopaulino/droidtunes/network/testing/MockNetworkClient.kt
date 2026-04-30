package dev.italopaulino.droidtunes.network.testing

import dev.italopaulino.droidtunes.network.ktor.HttpClientFactory
import dev.italopaulino.droidtunes.network.ktor.KtorNetworkClient
import io.ktor.client.engine.mock.MockEngine

fun createMockNetworkClient(engine: MockEngine): KtorNetworkClient =
    KtorNetworkClient(HttpClientFactory.create(engine))
