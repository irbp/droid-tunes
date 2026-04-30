package dev.italopaulino.droidtunes.feature.songs.presentation

import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val songsPresentationModule = module {
    viewModelOf(::SongsViewModel)
}
