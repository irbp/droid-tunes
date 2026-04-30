package dev.italopaulino.droidtunes.feature.player.presentation

import dev.italopaulino.droidtunes.core.presentation.UiText
import dev.italopaulino.droidtunes.feature.album.domain.model.AlbumWithSongs
import dev.italopaulino.droidtunes.feature.songs.domain.model.Song

data class PlayerState(
    val albumWithSongs: AlbumWithSongs? = null,
    val currentSongIndex: Int = 0,
    val isPlaying: Boolean = false,
    val currentPositionMs: Long = 0L,
    val durationMs: Long = 0L,
    val isRepeatEnabled: Boolean = false,
    val isLoading: Boolean = true,
    val isEmptyState: Boolean = false,
    val isMoreOptionsVisible: Boolean = false,
    val error: UiText? = null,
    val hasPrevious: Boolean = false,
    val hasNext: Boolean = false,
) {
    val currentSong: Song?
        get() = albumWithSongs?.songs?.getOrNull(currentSongIndex)
}
