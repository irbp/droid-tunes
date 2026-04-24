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
import org.koin.test.check.checkKoinModules
import org.koin.test.inject
import org.koin.test.KoinTestRule

class NetworkModuleTest : KoinTest {

    @get:Rule
    val koinTestRule = KoinTestRule.create {
        modules(networkModule)
    }

    private val httpClient: HttpClient by inject()
    private val networkClient: NetworkClient by inject()

    @Test
    fun `network module provides http client`() {
        assertThat(httpClient).isInstanceOf(HttpClient::class)
    }

    @Test
    fun `network module provides network client as ktor implementation`() {
        assertThat(networkClient).isInstanceOf(KtorNetworkClient::class)
    }

    @Test
    fun `network client is singleton`() {
        val first: NetworkClient by inject()
        val second: NetworkClient by inject()

        assertThat(first).isSameInstanceAs(second)
    }

    @Test
    fun `http client is singleton`() {
        val first: HttpClient by inject()
        val second: HttpClient by inject()

        assertThat(first).isSameInstanceAs(second)
    }

}
