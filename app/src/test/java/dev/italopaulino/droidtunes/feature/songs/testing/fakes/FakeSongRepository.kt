package dev.italopaulino.droidtunes.feature.songs.testing.fakes

import dev.italopaulino.droidtunes.core.domain.DataError
import dev.italopaulino.droidtunes.core.domain.EmptyResult
import dev.italopaulino.droidtunes.core.domain.Result
import dev.italopaulino.droidtunes.core.domain.pagination.PaginatedData
import dev.italopaulino.droidtunes.feature.songs.domain.model.Song
import dev.italopaulino.droidtunes.feature.songs.domain.repository.SongRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow

class FakeSongRepository : SongRepository {
    var searchResult: Result<PaginatedData<Song>, DataError> =
        Result.Success(PaginatedData(emptyList(), 0))
    var recentlyPlayedFlow = MutableStateFlow<List<Song>>(emptyList())
    var searchCallCount = 0
    var lastQuery: String? = null
    var lastLimit: Int? = null
    var markedTrackIds = mutableListOf<Long>()

    override suspend fun searchSongs(
        query: String,
        limit: Int,
    ): Result<PaginatedData<Song>, DataError> {
        searchCallCount++
        lastQuery = query
        lastLimit = limit
        return when (val r = searchResult) {
            is Result.Success -> {
                val data = r.data
                val truncated = data.items.take(limit)
                Result.Success(PaginatedData(truncated, truncated.size))
            }

            else -> r
        }
    }

    override fun getRecentlyPlayed(): Flow<List<Song>> = recentlyPlayedFlow

    private val songByTrackIdFlow = MutableSharedFlow<Song?>(replay = 0, extraBufferCapacity = 1)

    fun emitSongByTrackId(song: Song?) {
        songByTrackIdFlow.tryEmit(song)
    }

    override fun getSongByTrackId(trackId: Long): Flow<Song?> = songByTrackIdFlow

    override suspend fun markSongAsPlayed(trackId: Long): EmptyResult<DataError> {
        markedTrackIds.add(trackId)
        return Result.Success(Unit)
    }
}
