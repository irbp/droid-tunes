package dev.italopaulino.droidtunes.network.di

import dev.italopaulino.droidtunes.network.NetworkClient
import dev.italopaulino.droidtunes.network.ktor.HttpClientFactory
import dev.italopaulino.droidtunes.network.ktor.KtorNetworkClient
import io.ktor.client.engine.okhttp.OkHttp
import org.koin.dsl.module

val networkModule = module {
    single { HttpClientFactory.create(OkHttp.create()) }
    single<NetworkClient> { KtorNetworkClient(get()) }
}
