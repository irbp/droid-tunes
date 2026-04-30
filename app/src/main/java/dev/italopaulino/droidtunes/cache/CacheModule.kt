package dev.italopaulino.droidtunes.cache

import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val cacheModule = module {
    single { MediaCache.getInstance(androidContext()) }
}
