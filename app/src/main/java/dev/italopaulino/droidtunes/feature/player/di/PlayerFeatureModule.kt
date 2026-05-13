package dev.italopaulino.droidtunes.feature.player.di

import androidx.media3.common.util.UnstableApi
import dev.italopaulino.droidtunes.feature.player.data.Media3AudioPlayer
import dev.italopaulino.droidtunes.feature.player.domain.AudioPlayer
import dev.italopaulino.droidtunes.feature.player.domain.usecase.GetPlayerPlaylistUseCase
import dev.italopaulino.droidtunes.feature.player.presentation.PlayerViewModel
import dev.italopaulino.droidtunes.feature.songs.domain.usecase.MarkSongAsPlayedUseCase
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import org.koin.dsl.onClose

@UnstableApi
val playerFeatureModule = module {
    single<AudioPlayer> { Media3AudioPlayer(androidContext()) }.onClose {
        it?.release()
    }
    factoryOf(::GetPlayerPlaylistUseCase)
    factoryOf(::MarkSongAsPlayedUseCase)
    viewModelOf(::PlayerViewModel)
}
