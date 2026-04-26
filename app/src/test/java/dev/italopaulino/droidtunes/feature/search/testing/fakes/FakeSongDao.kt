package dev.italopaulino.droidtunes.feature.search.testing.fakes

import dev.italopaulino.droidtunes.feature.search.data.entity.SongEntity
import dev.italopaulino.droidtunes.feature.search.data.local.SongDao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

private const val RECENTLY_PLAYED_LIMIT = 20

class FakeSongDao : SongDao {
    private val songs = MutableStateFlow<List<SongEntity>>(emptyList())

    override fun getSongsByQuery(query: String): Flow<List<SongEntity>> = songs.map { list -> list.filter { it.searchQuery == query } }

    override fun getSongsByCollectionId(collectionId: Long): Flow<List<SongEntity>> =
        songs.map { list ->
            list.filter {
                it.collectionId ==
                    collectionId
            }
        }

    override fun getRecentlyPlayed(): Flow<List<SongEntity>> = songs.map { it.take(RECENTLY_PLAYED_LIMIT) }

    override suspend fun insertAll(newSongs: List<SongEntity>) {
        val updated = songs.value.toMutableList()
        newSongs.forEach { new ->
            updated.removeAll { it.trackId == new.trackId }
            updated.add(new)
        }
        songs.value = updated
    }

    override suspend fun deleteByQuery(query: String) {
        songs.value = songs.value.filter { it.searchQuery != query }
    }

    fun clear() {
        songs.value = emptyList()
    }
}
