package dev.italopaulino.droidtunes.di

import dev.italopaulino.droidtunes.core.cache.cacheModule
import dev.italopaulino.droidtunes.core.di.networkModule
import dev.italopaulino.droidtunes.core.navigation.DeepLinkHandler
import dev.italopaulino.droidtunes.database.databaseModule
import dev.italopaulino.droidtunes.feature.album.data.di.albumModule
import dev.italopaulino.droidtunes.feature.album.presentation.albumPresentationModule
import dev.italopaulino.droidtunes.feature.player.data.di.playerModule
import dev.italopaulino.droidtunes.feature.player.presentation.playerPresentationModule
import dev.italopaulino.droidtunes.feature.search.data.di.searchModule
import dev.italopaulino.droidtunes.feature.search.presentation.searchPresentationModule
import org.koin.dsl.module

val coreModule = module {
    single { DeepLinkHandler() }
}

val appModule = listOf(
    coreModule,
    cacheModule,
    networkModule,
    databaseModule,
    searchModule,
    searchPresentationModule,
    albumModule,
    albumPresentationModule,
    playerModule,
    playerPresentationModule,
)
