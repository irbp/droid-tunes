package dev.italopaulino.droidtunes.feature.album.domain.usecase

import dev.italopaulino.droidtunes.feature.album.domain.model.AlbumWithSongs
import dev.italopaulino.droidtunes.feature.album.domain.repository.AlbumRepository
import kotlinx.coroutines.flow.Flow

class GetAlbumWithSongsUseCase(
    private val albumRepository: AlbumRepository,
) {
    operator fun invoke(collectionId: Long): Flow<AlbumWithSongs?> =
        albumRepository.getAlbumWithSongs(collectionId)
}
