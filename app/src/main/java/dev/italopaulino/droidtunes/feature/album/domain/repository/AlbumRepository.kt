package dev.italopaulino.droidtunes.feature.album.domain.repository

import dev.italopaulino.droidtunes.core.domain.DataError
import dev.italopaulino.droidtunes.core.domain.EmptyResult
import dev.italopaulino.droidtunes.feature.album.domain.model.AlbumWithSongs
import kotlinx.coroutines.flow.Flow

interface AlbumRepository {
    fun getAlbumWithSongs(collectionId: Long): Flow<AlbumWithSongs?>

    suspend fun refreshAlbum(collectionId: Long): EmptyResult<DataError>
}
