package dev.italopaulino.droidtunes.feature.songs.data.di

import dev.italopaulino.droidtunes.feature.songs.data.local.RoomSongLocalDataSource
import dev.italopaulino.droidtunes.feature.songs.data.local.SongLocalDataSource
import dev.italopaulino.droidtunes.feature.songs.data.remote.KtorSongRemoteDataSource
import dev.italopaulino.droidtunes.feature.songs.data.remote.SongRemoteDataSource
import dev.italopaulino.droidtunes.feature.songs.data.repository.OfflineFirstSongRepository
import dev.italopaulino.droidtunes.feature.songs.domain.repository.SongRepository
import dev.italopaulino.droidtunes.feature.songs.domain.usecase.SearchSongsUseCase
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module

val songsModule = module {
    singleOf(::KtorSongRemoteDataSource) bind SongRemoteDataSource::class
    singleOf(::RoomSongLocalDataSource) bind SongLocalDataSource::class
    singleOf(::OfflineFirstSongRepository) bind SongRepository::class
    singleOf(::SearchSongsUseCase)
}
