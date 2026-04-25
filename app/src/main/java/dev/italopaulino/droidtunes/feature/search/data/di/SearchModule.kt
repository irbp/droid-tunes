package dev.italopaulino.droidtunes.feature.search.data.di

import dev.italopaulino.droidtunes.feature.search.data.local.RoomSongLocalDataSource
import dev.italopaulino.droidtunes.feature.search.data.local.SongLocalDataSource
import dev.italopaulino.droidtunes.feature.search.data.remote.KtorSongRemoteDataSource
import dev.italopaulino.droidtunes.feature.search.data.remote.SongRemoteDataSource
import dev.italopaulino.droidtunes.feature.search.data.repository.OfflineFirstSongRepository
import dev.italopaulino.droidtunes.feature.search.domain.repository.SongRepository
import dev.italopaulino.droidtunes.feature.search.domain.usecase.SearchSongsUseCase
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module

val searchModule = module {
    singleOf(::KtorSongRemoteDataSource) bind SongRemoteDataSource::class
    singleOf(::RoomSongLocalDataSource) bind SongLocalDataSource::class
    singleOf(::OfflineFirstSongRepository) bind SongRepository::class
    singleOf(::SearchSongsUseCase)
}
