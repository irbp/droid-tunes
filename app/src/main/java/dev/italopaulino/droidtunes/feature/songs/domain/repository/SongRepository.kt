package dev.italopaulino.droidtunes.feature.songs.domain.repository

import dev.italopaulino.droidtunes.core.domain.DataError
import dev.italopaulino.droidtunes.core.domain.EmptyResult
import dev.italopaulino.droidtunes.core.domain.Result
import dev.italopaulino.droidtunes.core.domain.pagination.PaginatedData
import dev.italopaulino.droidtunes.feature.songs.domain.model.Song
import kotlinx.coroutines.flow.Flow

interface SongRepository {
    suspend fun searchSongs(
        query: String,
        limit: Int,
    ): Result<PaginatedData<Song>, DataError>

    fun getRecentlyPlayed(): Flow<List<Song>>

    fun getSongByTrackId(trackId: Long): Flow<Song?>

    suspend fun markSongAsPlayed(trackId: Long): EmptyResult<DataError>
}
