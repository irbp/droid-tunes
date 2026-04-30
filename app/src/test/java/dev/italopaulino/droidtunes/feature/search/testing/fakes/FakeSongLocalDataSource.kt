package dev.italopaulino.droidtunes.feature.search.testing.fakes

import dev.italopaulino.droidtunes.core.domain.DataError
import dev.italopaulino.droidtunes.core.domain.EmptyResult
import dev.italopaulino.droidtunes.core.domain.Result
import dev.italopaulino.droidtunes.feature.search.data.entity.SongEntity
import dev.italopaulino.droidtunes.feature.search.data.entity.SongQueryEntity
import dev.italopaulino.droidtunes.feature.search.data.local.SongLocalDataSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

private const val RECENTLY_PLAYED_LIMIT = 20

class FakeSongLocalDataSource : SongLocalDataSource {
    private val songs = MutableStateFlow<List<SongEntity>>(emptyList())
    private val queries = MutableStateFlow<List<SongQueryEntity>>(emptyList())
    var saveCallCount = 0

    override fun getSongs(query: String): Flow<List<SongEntity>> =
        queries.map { queryList ->
            val matchingTrackIds = queryList
                .filter { it.query.equals(query, ignoreCase = true) }
                .sortedByDescending { it.timestamp }
                .map { it.trackId }
            val songMap = songs.value.associateBy { it.trackId }
            matchingTrackIds.mapNotNull { songMap[it] }
        }

    override fun getRecentlyPlayed(): Flow<List<SongEntity>> =
        MutableStateFlow(
            songs.value
                .filter { it.lastPlayedAt != null }
                .sortedByDescending { it.lastPlayedAt }
                .take(RECENTLY_PLAYED_LIMIT),
        )

    override fun getSongByTrackId(trackId: Long): Flow<SongEntity?> =
        songs.map { list ->
            list.find {
                it.trackId ==
                    trackId
            }
        }

    override suspend fun saveSongs(
        query: String?,
        songs: List<SongEntity>,
    ): Result<Unit, DataError.Local> {
        saveCallCount++
        val existingLastPlayed = this.songs.value.associate { it.trackId to it.lastPlayedAt }
        val merged = songs.map { song ->
            song.copy(lastPlayedAt = existingLastPlayed[song.trackId] ?: song.lastPlayedAt)
        }
        val updatedSongs = this.songs.value.filter { song ->
            merged.none { it.trackId == song.trackId }
        } + merged
        this.songs.value = updatedSongs

        query?.let {
            this.queries.value = this.queries.value.filter { q -> q.query != it } +
                songs.map { song -> SongQueryEntity(trackId = song.trackId, query = it) }
        }

        return Result.Success(Unit)
    }

    override suspend fun markAsPlayed(trackId: Long): EmptyResult<DataError.Local> {
        val updated = songs.value.map { song ->
            if (song.trackId ==
                trackId
            ) {
                song.copy(lastPlayedAt = System.currentTimeMillis())
            } else {
                song
            }
        }
        songs.value = updated
        return Result.Success(Unit)
    }

    override suspend fun clearQuery(query: String): Result<Unit, DataError.Local> {
        queries.value = queries.value.filter { it.query != query }
        return Result.Success(Unit)
    }

    fun setSongs(entities: List<SongEntity>) {
        songs.value = entities
    }
}
