package dev.italopaulino.droidtunes.feature.player.domain

data class AudioPlayerState(
    val isPlaying: Boolean = false,
    val currentPositionMs: Long = 0L,
    val durationMs: Long = 0L,
    val currentSongIndex: Int = 0,
    val isLoading: Boolean = false,
    val hasNext: Boolean = false,
    val hasPrevious: Boolean = false,
    val isRepeatEnabled: Boolean = false,
    val errorMessage: String? = null,
)
