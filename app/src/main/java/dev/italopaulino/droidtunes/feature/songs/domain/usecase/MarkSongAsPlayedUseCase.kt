package dev.italopaulino.droidtunes.feature.songs.domain.usecase

import dev.italopaulino.droidtunes.core.domain.DataError
import dev.italopaulino.droidtunes.core.domain.EmptyResult
import dev.italopaulino.droidtunes.feature.songs.domain.repository.SongRepository

class MarkSongAsPlayedUseCase(
    private val songRepository: SongRepository,
) {
    suspend operator fun invoke(trackId: Long): EmptyResult<DataError> =
        songRepository.markSongAsPlayed(trackId)
}
