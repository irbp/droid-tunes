package dev.italopaulino.droidtunes.feature.player.presentation

import dev.italopaulino.droidtunes.core.domain.usecase.GetAlbumWithSongsUseCase
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val playerPresentationModule = module {
    factoryOf(::GetAlbumWithSongsUseCase)
    viewModelOf(::PlayerViewModel)
}
