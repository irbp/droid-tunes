package dev.italopaulino.droidtunes.core.di

import dev.italopaulino.droidtunes.core.network.NetworkClient
import dev.italopaulino.droidtunes.core.network.ktor.HttpClientFactory
import dev.italopaulino.droidtunes.core.network.ktor.KtorNetworkClient
import io.ktor.client.engine.okhttp.OkHttp
import org.koin.dsl.module

val networkModule = module {
    single { HttpClientFactory.create(OkHttp.create()) }
    single<NetworkClient> { KtorNetworkClient(get()) }
}
