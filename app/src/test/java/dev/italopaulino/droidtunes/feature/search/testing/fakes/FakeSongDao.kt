package dev.italopaulino.droidtunes.feature.search.testing.fakes

import dev.italopaulino.droidtunes.feature.search.data.entity.SongEntity
import dev.italopaulino.droidtunes.feature.search.data.entity.SongQueryEntity
import dev.italopaulino.droidtunes.feature.search.data.local.SongDao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

private const val RECENTLY_PLAYED_LIMIT = 20

class FakeSongDao(
    private val queries: MutableStateFlow<List<SongQueryEntity>> = MutableStateFlow(emptyList()),
) : SongDao {
    private val songs = MutableStateFlow<List<SongEntity>>(emptyList())

    override fun getSongsByQuery(query: String): Flow<List<SongEntity>> =
        combine(songs, queries) { songList, queryList ->
            val matchingTrackIds = queryList
                .filter { it.query.equals(query, ignoreCase = true) }
                .sortedByDescending { it.timestamp }
                .map { it.trackId }
            val songMap = songList.associateBy { it.trackId }
            matchingTrackIds.mapNotNull { songMap[it] }
        }

    override fun getSongsByCollectionId(collectionId: Long): Flow<List<SongEntity>> =
        songs.map { list ->
            list.filter {
                it.collectionId ==
                    collectionId
            }
        }

    override fun getRecentlyPlayed(): Flow<List<SongEntity>> =
        songs.map { list ->
            list
                .filter { it.lastPlayedAt != null }
                .sortedByDescending { it.lastPlayedAt }
                .take(RECENTLY_PLAYED_LIMIT)
        }

    override suspend fun insertAll(songs: List<SongEntity>) {
        val updated = this@FakeSongDao.songs.value.toMutableList()
        songs.forEach { new ->
            updated.removeAll { it.trackId == new.trackId }
            updated.add(new)
        }
        this@FakeSongDao.songs.value = updated
    }

    override suspend fun getSongsByTrackIds(trackIds: List<Long>): List<SongEntity> =
        songs.value.filter {
            it.trackId in
                trackIds
        }

    override fun getSongByTrackId(trackId: Long): Flow<SongEntity?> =
        songs.map { list ->
            list.find {
                it.trackId ==
                    trackId
            }
        }

    override suspend fun updateLastPlayed(
        trackId: Long,
        timestamp: Long,
    ) {
        val updated = songs.value.map { song ->
            if (song.trackId == trackId) song.copy(lastPlayedAt = timestamp) else song
        }
        songs.value = updated
    }

    fun setQueries(queryList: List<SongQueryEntity>) {
        queries.value = queryList
    }

    fun clear() {
        songs.value = emptyList()
        queries.value = emptyList()
    }
}
