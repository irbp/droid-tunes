package dev.italopaulino.droidtunes.feature.album.data.repository

import dev.italopaulino.droidtunes.core.domain.DataError
import dev.italopaulino.droidtunes.core.domain.EmptyResult
import dev.italopaulino.droidtunes.core.domain.Result
import dev.italopaulino.droidtunes.core.domain.asEmptyResult
import dev.italopaulino.droidtunes.core.domain.onSuccess
import dev.italopaulino.droidtunes.feature.album.data.local.AlbumLocalDataSource
import dev.italopaulino.droidtunes.feature.album.data.mapper.toAlbum
import dev.italopaulino.droidtunes.feature.album.data.mapper.toEntity
import dev.italopaulino.droidtunes.feature.album.data.remote.AlbumRemoteDataSource
import dev.italopaulino.droidtunes.feature.album.domain.model.AlbumWithSongs
import dev.italopaulino.droidtunes.feature.album.domain.repository.AlbumRepository
import dev.italopaulino.droidtunes.feature.songs.data.mapper.toEntity
import dev.italopaulino.droidtunes.feature.songs.data.mapper.toSong
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow

class OfflineFirstAlbumRepository(
    private val localDataSource: AlbumLocalDataSource,
    private val remoteDataSource: AlbumRemoteDataSource,
) : AlbumRepository {
    override fun getAlbumWithSongs(collectionId: Long): Flow<AlbumWithSongs?> =
        flow {
            val cached = localDataSource.getAlbumWithSongs(collectionId).first()
            if (cached != null) {
                emit(cached)
            }
            refreshAlbumFromRemote(collectionId)
            emitAll(localDataSource.getAlbumWithSongs(collectionId))
        }

    override suspend fun refreshAlbum(collectionId: Long): EmptyResult<DataError> =
        refreshAlbumFromRemote(collectionId)

    private suspend fun refreshAlbumFromRemote(collectionId: Long): EmptyResult<DataError> {
        if (collectionId <= 0L) {
            return Result.Success(Unit)
        }
        return remoteDataSource
            .fetchAlbumWithSongs(collectionId)
            .onSuccess { (albumDto, songDtos) ->
                val album = albumDto.toAlbum()
                val songs = songDtos.map {
                    it.toSong().toEntity()
                }
                localDataSource.saveAlbumWithSongs(album.toEntity(), songs)
            }.asEmptyResult()
    }
}
