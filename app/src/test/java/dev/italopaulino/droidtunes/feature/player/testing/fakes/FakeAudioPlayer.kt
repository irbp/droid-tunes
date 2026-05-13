package dev.italopaulino.droidtunes.feature.player.testing.fakes

import dev.italopaulino.droidtunes.feature.player.domain.AudioPlayer
import dev.italopaulino.droidtunes.feature.player.domain.AudioPlayerState
import dev.italopaulino.droidtunes.feature.songs.domain.model.Song
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class FakeAudioPlayer : AudioPlayer {
    private val _state = MutableStateFlow(AudioPlayerState())
    override val state: StateFlow<AudioPlayerState> = _state.asStateFlow()

    var preparedPlaylist: List<Song>? = null
        private set
    var preparedStartIndex: Int? = null
        private set

    var wasReleased = false
        private set

    fun emitState(newState: AudioPlayerState) {
        _state.value = newState
    }

    fun updateState(block: AudioPlayerState.() -> AudioPlayerState) {
        _state.update(block)
    }

    override fun prepare(
        playlist: List<Song>,
        startIndex: Int,
        forceRestart: Boolean,
    ) {
        if (preparedPlaylist == playlist && preparedStartIndex == startIndex) {
            if (forceRestart) {
                _state.update { it.copy(currentPositionMs = 0L) }
            }
            if (!_state.value.isPlaying) {
                _state.update { it.copy(isPlaying = true) }
            }
            return
        }
        preparedPlaylist = playlist
        preparedStartIndex = startIndex
        _state.value = AudioPlayerState(currentSongIndex = startIndex)
    }

    override fun play() {
        _state.update { it.copy(isPlaying = true) }
    }

    override fun pause() {
        _state.update { it.copy(isPlaying = false) }
    }

    override fun seekTo(positionMs: Long) {
        _state.update { it.copy(currentPositionMs = positionMs) }
    }

    override fun skipToNext() {
        _state.update { it.copy(currentSongIndex = it.currentSongIndex + 1) }
    }

    override fun skipToPrevious() {
        if (_state.value.currentPositionMs >= RESET_TO_START_THRESHOLD_MS) {
            _state.update { it.copy(currentPositionMs = 0L) }
        } else {
            _state.update {
                it.copy(
                    currentSongIndex = it.currentSongIndex - 1,
                    currentPositionMs = 0L,
                )
            }
        }
    }

    override fun toggleRepeatMode() {
        _state.update { it.copy(isRepeatEnabled = !it.isRepeatEnabled) }
    }

    override fun release() {
        wasReleased = true
    }

    companion object {
        private const val RESET_TO_START_THRESHOLD_MS = 3000L
    }
}
