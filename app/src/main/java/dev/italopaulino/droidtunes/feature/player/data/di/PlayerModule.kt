package dev.italopaulino.droidtunes.feature.player.data.di

import androidx.media3.common.util.UnstableApi
import dev.italopaulino.droidtunes.feature.player.data.Media3AudioPlayer
import dev.italopaulino.droidtunes.feature.player.domain.AudioPlayer
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

@UnstableApi
val playerModule = module {
    single<AudioPlayer> { Media3AudioPlayer(androidContext()) }
}
