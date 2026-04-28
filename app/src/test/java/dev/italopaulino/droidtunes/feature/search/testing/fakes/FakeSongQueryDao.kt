package dev.italopaulino.droidtunes.feature.search.testing.fakes

import dev.italopaulino.droidtunes.feature.search.data.entity.SongQueryEntity
import dev.italopaulino.droidtunes.feature.search.data.local.SongQueryDao
import kotlinx.coroutines.flow.MutableStateFlow

class FakeSongQueryDao(
    private val queries: MutableStateFlow<List<SongQueryEntity>> = MutableStateFlow(emptyList()),
) : SongQueryDao {
    override suspend fun insertAll(queries: List<SongQueryEntity>) {
        val updated = this.queries.value.toMutableList()
        queries.forEach { new ->
            updated.removeAll { it.trackId == new.trackId && it.query == new.query }
            updated.add(new)
        }
        this.queries.value = updated
    }

    override suspend fun deleteByQuery(query: String) {
        queries.value = queries.value.filter { it.query != query }
    }

    fun clear() {
        queries.value = emptyList()
    }
}
