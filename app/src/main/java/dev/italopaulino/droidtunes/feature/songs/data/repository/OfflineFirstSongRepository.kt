package dev.italopaulino.droidtunes.feature.songs.data.repository

import dev.italopaulino.droidtunes.core.domain.DataError
import dev.italopaulino.droidtunes.core.domain.EmptyResult
import dev.italopaulino.droidtunes.core.domain.Result
import dev.italopaulino.droidtunes.core.domain.map
import dev.italopaulino.droidtunes.core.domain.onSuccess
import dev.italopaulino.droidtunes.core.domain.pagination.PaginatedData
import dev.italopaulino.droidtunes.feature.songs.data.local.SongLocalDataSource
import dev.italopaulino.droidtunes.feature.songs.data.mapper.toEntity
import dev.italopaulino.droidtunes.feature.songs.data.mapper.toSong
import dev.italopaulino.droidtunes.feature.songs.data.remote.SongRemoteDataSource
import dev.italopaulino.droidtunes.feature.songs.domain.model.Song
import dev.italopaulino.droidtunes.feature.songs.domain.repository.SongRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map

class OfflineFirstSongRepository(
    private val remoteDataSource: SongRemoteDataSource,
    private val localDataSource: SongLocalDataSource,
) : SongRepository {
    override suspend fun searchSongs(
        query: String,
        limit: Int,
    ): Result<PaginatedData<Song>, DataError> {
        val remoteResult = remoteDataSource.searchSongs(query, limit)

        remoteResult
            .onSuccess { data ->
                localDataSource.saveSongs(
                    query = query,
                    songs = data.items.map { it.toSong().toEntity() },
                )
            }

        val mapped = remoteResult.map { data ->
            PaginatedData(
                items = data.items.map { it.toSong() },
                totalAvailable = data.totalAvailable,
            )
        }
        return fallbackToLocal(mapped, query)
    }

    override fun getRecentlyPlayed(): Flow<List<Song>> =
        localDataSource.getRecentlyPlayed().map { entities ->
            entities.map { it.toSong() }
        }

    override fun getSongByTrackId(trackId: Long): Flow<Song?> =
        localDataSource.getSongByTrackId(trackId).map {
            it?.toSong()
        }

    override suspend fun markSongAsPlayed(trackId: Long): EmptyResult<DataError> =
        localDataSource.markAsPlayed(trackId)

    private suspend fun fallbackToLocal(
        result: Result<PaginatedData<Song>, DataError>,
        query: String,
    ): Result<PaginatedData<Song>, DataError> {
        if (result !is Result.Error) return result
        val cached = localDataSource.getSongs(query).firstOrNull()
        return if (!cached.isNullOrEmpty()) {
            Result.Success(
                PaginatedData(
                    items = cached.map { it.toSong() },
                    totalAvailable = cached.size,
                ),
            )
        } else {
            result
        }
    }
}
