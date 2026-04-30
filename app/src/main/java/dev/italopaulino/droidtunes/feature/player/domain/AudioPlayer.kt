package dev.italopaulino.droidtunes.feature.player.domain

import dev.italopaulino.droidtunes.feature.songs.domain.model.Song
import kotlinx.coroutines.flow.Flow

interface AudioPlayer {
    val state: Flow<AudioPlayerState>

    fun prepare(
        playlist: List<Song>,
        startIndex: Int = 0,
    )

    fun play()

    fun pause()

    fun seekTo(positionMs: Long)

    fun skipToNext()

    fun skipToPrevious()

    fun toggleRepeatMode()

    fun release()
}
