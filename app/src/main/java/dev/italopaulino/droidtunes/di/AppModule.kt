package dev.italopaulino.droidtunes.di

import dev.italopaulino.droidtunes.core.cache.cacheModule
import dev.italopaulino.droidtunes.core.di.networkModule
import dev.italopaulino.droidtunes.database.databaseModule
import dev.italopaulino.droidtunes.feature.album.data.di.albumModule
import dev.italopaulino.droidtunes.feature.album.presentation.albumPresentationModule
import dev.italopaulino.droidtunes.feature.player.data.di.playerModule
import dev.italopaulino.droidtunes.feature.player.presentation.playerPresentationModule
import dev.italopaulino.droidtunes.feature.songs.data.di.songsModule
import dev.italopaulino.droidtunes.feature.songs.presentation.songsPresentationModule

val appModule = listOf(
    cacheModule,
    networkModule,
    databaseModule,
    songsModule,
    songsPresentationModule,
    albumModule,
    albumPresentationModule,
    playerModule,
    playerPresentationModule,
)
