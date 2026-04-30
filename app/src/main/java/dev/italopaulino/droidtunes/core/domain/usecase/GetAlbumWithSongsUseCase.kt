package dev.italopaulino.droidtunes.core.domain.usecase

import dev.italopaulino.droidtunes.core.domain.model.AlbumWithSongs
import dev.italopaulino.droidtunes.core.domain.repository.AlbumRepository
import kotlinx.coroutines.flow.Flow

class GetAlbumWithSongsUseCase(
    private val albumRepository: AlbumRepository,
) {
    operator fun invoke(collectionId: Long): Flow<AlbumWithSongs?> =
        albumRepository.getAlbumWithSongs(collectionId)
}
