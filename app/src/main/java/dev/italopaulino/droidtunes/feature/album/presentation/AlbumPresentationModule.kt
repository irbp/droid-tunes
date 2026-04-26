package dev.italopaulino.droidtunes.feature.album.presentation

import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val albumPresentationModule = module {
    viewModelOf(::AlbumViewModel)
}
