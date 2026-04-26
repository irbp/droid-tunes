package dev.italopaulino.droidtunes.feature.album.testing.fakes

import dev.italopaulino.droidtunes.feature.album.data.entity.AlbumEntity
import dev.italopaulino.droidtunes.feature.album.data.local.AlbumDao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class FakeAlbumDao : AlbumDao {
    private val albums = MutableStateFlow<List<AlbumEntity>>(emptyList())

    override fun getAlbumByCollectionId(collectionId: Long): Flow<AlbumEntity?> =
        albums.map { list -> list.find { it.collectionId == collectionId } }

    override suspend fun insertAlbum(album: AlbumEntity) {
        val updated = albums.value.filter { it.collectionId != album.collectionId } + album
        albums.value = updated
    }

    override suspend fun deleteAlbumByCollectionId(collectionId: Long) {
        albums.value = albums.value.filter { it.collectionId != collectionId }
    }

    fun clear() {
        albums.value = emptyList()
    }
}
