package dev.italopaulino.droidtunes.feature.album.testing.fakes

import dev.italopaulino.droidtunes.core.domain.DataError
import dev.italopaulino.droidtunes.core.domain.EmptyResult
import dev.italopaulino.droidtunes.core.domain.Result
import dev.italopaulino.droidtunes.feature.album.domain.model.AlbumWithSongs
import dev.italopaulino.droidtunes.feature.album.domain.repository.AlbumRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow

class FakeAlbumRepository : AlbumRepository {
    private val albumFlow = MutableSharedFlow<AlbumWithSongs?>(
        replay = 0,
        extraBufferCapacity = 1,
    )
    var refreshResult: EmptyResult<DataError> = Result.Success(Unit)
    var refreshCallCount = 0
    var refreshDelayMs = 0L

    fun emitAlbum(album: AlbumWithSongs?): Boolean = albumFlow.tryEmit(album)

    override fun getAlbumWithSongs(collectionId: Long): Flow<AlbumWithSongs?> = albumFlow

    override suspend fun refreshAlbum(collectionId: Long): EmptyResult<DataError> {
        refreshCallCount++
        if (refreshDelayMs > 0) {
            delay(refreshDelayMs)
        }
        return refreshResult
    }
}
