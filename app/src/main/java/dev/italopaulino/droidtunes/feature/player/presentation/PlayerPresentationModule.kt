package dev.italopaulino.droidtunes.feature.player.presentation

import dev.italopaulino.droidtunes.core.domain.usecase.GetAlbumWithSongsUseCase
import dev.italopaulino.droidtunes.feature.search.domain.usecase.MarkSongAsPlayedUseCase
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val playerPresentationModule = module {
    factoryOf(::GetAlbumWithSongsUseCase)
    factoryOf(::MarkSongAsPlayedUseCase)
    viewModelOf(::PlayerViewModel)
}
