package dev.italopaulino.droidtunes.feature.album.data.local

import dev.italopaulino.droidtunes.core.domain.DataError
import dev.italopaulino.droidtunes.core.domain.EmptyResult
import dev.italopaulino.droidtunes.feature.album.data.entity.AlbumEntity
import dev.italopaulino.droidtunes.feature.album.domain.model.AlbumWithSongs
import dev.italopaulino.droidtunes.feature.search.data.entity.SongEntity
import kotlinx.coroutines.flow.Flow

interface AlbumLocalDataSource {
    fun getAlbumWithSongs(collectionId: Long): Flow<AlbumWithSongs?>

    suspend fun saveAlbumWithSongs(
        album: AlbumEntity,
        songs: List<SongEntity>,
    ): EmptyResult<DataError.Local>
}
