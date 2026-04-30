package dev.italopaulino.droidtunes.feature.album.domain.usecase

import dev.italopaulino.droidtunes.core.domain.DataError
import dev.italopaulino.droidtunes.core.domain.EmptyResult
import dev.italopaulino.droidtunes.feature.album.domain.repository.AlbumRepository

class RefreshAlbumUseCase(
    private val repository: AlbumRepository,
) {
    suspend operator fun invoke(collectionId: Long): EmptyResult<DataError> =
        repository.refreshAlbum(collectionId)
}
