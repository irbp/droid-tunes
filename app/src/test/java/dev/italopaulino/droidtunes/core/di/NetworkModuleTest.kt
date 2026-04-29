package dev.italopaulino.droidtunes.core.di

import assertk.assertThat
import assertk.assertions.isInstanceOf
import assertk.assertions.isSameInstanceAs
import dev.italopaulino.droidtunes.core.network.NetworkClient
import dev.italopaulino.droidtunes.core.network.ktor.KtorNetworkClient
import io.ktor.client.HttpClient
import org.junit.Rule
import org.junit.Test
import org.koin.test.KoinTest
import org.koin.test.KoinTestRule
import org.koin.test.inject

class NetworkModuleTest : KoinTest {
    @get:Rule
    val koinTestRule = KoinTestRule.create {
        modules(networkModule)
    }

    private val httpClient: HttpClient by inject()
    private val networkClient: NetworkClient by inject()

    @Test
    fun `network module provides http client`() {
        // Then
        assertThat(httpClient).isInstanceOf(HttpClient::class)
    }

    @Test
    fun `network module provides network client as ktor implementation`() {
        // Then
        assertThat(networkClient).isInstanceOf(KtorNetworkClient::class)
    }

    @Test
    fun `network client is singleton`() {
        // Given
        val first: NetworkClient by inject()
        val second: NetworkClient by inject()

        // Then
        assertThat(first).isSameInstanceAs(second)
    }

    @Test
    fun `http client is singleton`() {
        // Given
        val first: HttpClient by inject()
        val second: HttpClient by inject()

        // Then
        assertThat(first).isSameInstanceAs(second)
    }
}
