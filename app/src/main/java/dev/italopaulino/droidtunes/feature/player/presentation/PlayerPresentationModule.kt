package dev.italopaulino.droidtunes.feature.player.presentation

import dev.italopaulino.droidtunes.feature.player.domain.usecase.GetPlayerPlaylistUseCase
import dev.italopaulino.droidtunes.feature.search.domain.usecase.MarkSongAsPlayedUseCase
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val playerPresentationModule = module {
    factoryOf(::GetPlayerPlaylistUseCase)
    factoryOf(::MarkSongAsPlayedUseCase)
    viewModelOf(::PlayerViewModel)
}
