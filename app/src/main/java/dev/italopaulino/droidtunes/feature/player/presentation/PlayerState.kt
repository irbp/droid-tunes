package dev.italopaulino.droidtunes.feature.player.presentation

import dev.italopaulino.droidtunes.core.domain.model.AlbumWithSongs
import dev.italopaulino.droidtunes.core.domain.model.Song
import dev.italopaulino.droidtunes.core.presentation.UiText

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
) {
    val currentSong: Song?
        get() = albumWithSongs?.songs?.getOrNull(currentSongIndex)

    val hasPrevious: Boolean
        get() = currentSongIndex > 0

    val hasNext: Boolean
        get() = albumWithSongs != null && currentSongIndex < albumWithSongs.songs.size - 1
}
