package dev.italopaulino.droidtunes.di

import dev.italopaulino.droidtunes.core.di.networkModule
import dev.italopaulino.droidtunes.database.databaseModule
import dev.italopaulino.droidtunes.feature.search.data.di.searchModule

val appModule = listOf(
    networkModule,
    databaseModule,
    searchModule,
)
