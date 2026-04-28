package dev.italopaulino.droidtunes.feature.search.testing.fakes

import dev.italopaulino.droidtunes.core.domain.DataError
import dev.italopaulino.droidtunes.core.domain.EmptyResult
import dev.italopaulino.droidtunes.core.domain.Result
import dev.italopaulino.droidtunes.feature.search.data.entity.SongEntity
import dev.italopaulino.droidtunes.feature.search.data.local.SongLocalDataSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

private const val RECENTLY_PLAYED_LIMIT = 20

class FakeSongLocalDataSource : SongLocalDataSource {
    private val songs = MutableStateFlow<List<SongEntity>>(emptyList())
    var saveCallCount = 0

    override fun getSongs(query: String): Flow<List<SongEntity>> =
        songs.map {
            it.filter { song -> song.searchQuery.equals(query, ignoreCase = true) }
        }

    override fun getRecentlyPlayed(): Flow<List<SongEntity>> = MutableStateFlow(songs.value.take(RECENTLY_PLAYED_LIMIT))

    override suspend fun saveSongs(
        query: String?,
        songs: List<SongEntity>,
    ): Result<Unit, DataError.Local> {
        saveCallCount++
        val existingLastPlayed = this.songs.value.associate { it.trackId to it.lastPlayedAt }
        val merged = songs.map { song ->
            song.copy(lastPlayedAt = existingLastPlayed[song.trackId] ?: song.lastPlayedAt)
        }
        val updated = this.songs.value.filter { query == null || it.searchQuery != query } + merged
        this.songs.value = updated
        return Result.Success(Unit)
    }

    override suspend fun markAsPlayed(trackId: Long): EmptyResult<DataError.Local> {
        val updated = songs.value.map { song ->
            if (song.trackId == trackId) song.copy(lastPlayedAt = System.currentTimeMillis()) else song
        }
        songs.value = updated
        return Result.Success(Unit)
    }

    override suspend fun clearQuery(query: String): Result<Unit, DataError.Local> {
        songs.value = songs.value.filter { it.searchQuery != query }
        return Result.Success(Unit)
    }

    fun setSongs(entities: List<SongEntity>) {
        songs.value = entities
    }
}
