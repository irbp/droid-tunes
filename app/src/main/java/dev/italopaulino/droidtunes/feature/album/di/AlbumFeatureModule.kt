package dev.italopaulino.droidtunes.feature.album.di

import dev.italopaulino.droidtunes.database.AppDatabase
import dev.italopaulino.droidtunes.feature.album.data.local.AlbumDao
import dev.italopaulino.droidtunes.feature.album.data.local.AlbumLocalDataSource
import dev.italopaulino.droidtunes.feature.album.data.local.RoomAlbumLocalDataSource
import dev.italopaulino.droidtunes.feature.album.data.remote.AlbumRemoteDataSource
import dev.italopaulino.droidtunes.feature.album.data.remote.KtorAlbumRemoteDataSource
import dev.italopaulino.droidtunes.feature.album.data.repository.OfflineFirstAlbumRepository
import dev.italopaulino.droidtunes.feature.album.domain.repository.AlbumRepository
import dev.italopaulino.droidtunes.feature.album.domain.usecase.GetAlbumWithSongsUseCase
import dev.italopaulino.droidtunes.feature.album.domain.usecase.RefreshAlbumUseCase
import dev.italopaulino.droidtunes.feature.album.presentation.AlbumViewModel
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.bind
import org.koin.dsl.module

val albumFeatureModule = module {
    single<AlbumDao> { get<AppDatabase>().albumDao() }
    singleOf(::KtorAlbumRemoteDataSource) bind AlbumRemoteDataSource::class
    singleOf(::RoomAlbumLocalDataSource) bind AlbumLocalDataSource::class
    singleOf(::OfflineFirstAlbumRepository) bind AlbumRepository::class
    factoryOf(::GetAlbumWithSongsUseCase)
    factoryOf(::RefreshAlbumUseCase)
    viewModelOf(::AlbumViewModel)
}
