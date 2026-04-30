package dev.italopaulino.droidtunes.feature.songs.di

import dev.italopaulino.droidtunes.database.AppDatabase
import dev.italopaulino.droidtunes.feature.songs.data.local.RoomSongLocalDataSource
import dev.italopaulino.droidtunes.feature.songs.data.local.SongDao
import dev.italopaulino.droidtunes.feature.songs.data.local.SongLocalDataSource
import dev.italopaulino.droidtunes.feature.songs.data.local.SongQueryDao
import dev.italopaulino.droidtunes.feature.songs.data.remote.KtorSongRemoteDataSource
import dev.italopaulino.droidtunes.feature.songs.data.remote.SongRemoteDataSource
import dev.italopaulino.droidtunes.feature.songs.data.repository.OfflineFirstSongRepository
import dev.italopaulino.droidtunes.feature.songs.domain.repository.SongRepository
import dev.italopaulino.droidtunes.feature.songs.domain.usecase.GetRecentlyPlayedUseCase
import dev.italopaulino.droidtunes.feature.songs.domain.usecase.SearchSongsUseCase
import dev.italopaulino.droidtunes.feature.songs.presentation.SongsViewModel
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.bind
import org.koin.dsl.module

val songsFeatureModule = module {
    single<SongDao> { get<AppDatabase>().songDao() }
    single<SongQueryDao> { get<AppDatabase>().songQueryDao() }
    singleOf(::KtorSongRemoteDataSource) bind SongRemoteDataSource::class
    singleOf(::RoomSongLocalDataSource) bind SongLocalDataSource::class
    singleOf(::OfflineFirstSongRepository) bind SongRepository::class
    factoryOf(::SearchSongsUseCase)
    factoryOf(::GetRecentlyPlayedUseCase)
    viewModelOf(::SongsViewModel)
}
