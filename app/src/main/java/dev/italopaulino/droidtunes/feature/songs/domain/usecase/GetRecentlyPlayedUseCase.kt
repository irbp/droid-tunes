package dev.italopaulino.droidtunes.feature.songs.domain.usecase

import dev.italopaulino.droidtunes.feature.songs.domain.model.Song
import dev.italopaulino.droidtunes.feature.songs.domain.repository.SongRepository
import kotlinx.coroutines.flow.Flow

class GetRecentlyPlayedUseCase(
    private val repository: SongRepository,
) {
    operator fun invoke(): Flow<List<Song>> = repository.getRecentlyPlayed()
}
