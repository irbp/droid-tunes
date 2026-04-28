package dev.italopaulino.droidtunes.feature.search.data.local

import dev.italopaulino.droidtunes.core.domain.DataError
import dev.italopaulino.droidtunes.core.domain.EmptyResult
import dev.italopaulino.droidtunes.feature.search.data.entity.SongEntity
import kotlinx.coroutines.flow.Flow

interface SongLocalDataSource {
    fun getSongs(query: String): Flow<List<SongEntity>>

    fun getRecentlyPlayed(): Flow<List<SongEntity>>

    fun getSongByTrackId(trackId: Long): Flow<SongEntity?>

    suspend fun saveSongs(
        query: String?,
        songs: List<SongEntity>,
    ): EmptyResult<DataError.Local>

    suspend fun markAsPlayed(trackId: Long): EmptyResult<DataError.Local>

    suspend fun clearQuery(query: String): EmptyResult<DataError.Local>
}
