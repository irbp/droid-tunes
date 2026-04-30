package dev.italopaulino.droidtunes.di

import dev.italopaulino.droidtunes.core.cache.cacheModule
import dev.italopaulino.droidtunes.core.di.networkModule
import dev.italopaulino.droidtunes.database.databaseModule
import dev.italopaulino.droidtunes.feature.album.di.albumFeatureModule
import dev.italopaulino.droidtunes.feature.player.di.playerFeatureModule
import dev.italopaulino.droidtunes.feature.songs.di.songsFeatureModule

val appModule = listOf(
    cacheModule,
    networkModule,
    databaseModule,
    songsFeatureModule,
    albumFeatureModule,
    playerFeatureModule,
)
