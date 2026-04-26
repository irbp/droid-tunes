package dev.italopaulino.droidtunes.feature.album.data.di

import dev.italopaulino.droidtunes.feature.album.data.local.AlbumLocalDataSource
import dev.italopaulino.droidtunes.feature.album.data.local.RoomAlbumLocalDataSource
import dev.italopaulino.droidtunes.feature.album.data.remote.AlbumRemoteDataSource
import dev.italopaulino.droidtunes.feature.album.data.remote.KtorAlbumRemoteDataSource
import dev.italopaulino.droidtunes.feature.album.data.repository.OfflineFirstAlbumRepository
import dev.italopaulino.droidtunes.feature.album.domain.repository.AlbumRepository
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module

val albumModule = module {
    singleOf(::KtorAlbumRemoteDataSource) bind AlbumRemoteDataSource::class
    singleOf(::RoomAlbumLocalDataSource) bind AlbumLocalDataSource::class
    singleOf(::OfflineFirstAlbumRepository) bind AlbumRepository::class
}
