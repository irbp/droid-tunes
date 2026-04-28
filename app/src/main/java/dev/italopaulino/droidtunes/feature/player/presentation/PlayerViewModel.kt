package dev.italopaulino.droidtunes.feature.player.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.italopaulino.droidtunes.core.domain.model.Song
import dev.italopaulino.droidtunes.feature.player.domain.usecase.GetPlayerPlaylistUseCase
import dev.italopaulino.droidtunes.feature.search.domain.usecase.MarkSongAsPlayedUseCase
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TIMER_INTERVAL_MS = 1000L

class PlayerViewModel(
    private val getPlayerPlaylistUseCase: GetPlayerPlaylistUseCase,
    private val markSongAsPlayedUseCase: MarkSongAsPlayedUseCase,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {
    private val collectionId = checkNotNull(savedStateHandle.get<Long>("collectionId"))
    private val trackId = checkNotNull(savedStateHandle.get<Long>("trackId"))

    private val _state = MutableStateFlow(PlayerState())
    val state: StateFlow<PlayerState> = _state.asStateFlow()

    private val _events = Channel<PlayerEvent>()
    val events = _events.receiveAsFlow()

    private var timerJob: Job? = null

    init {
        viewModelScope.launch {
            markSongAsPlayedUseCase(trackId)
        }
        viewModelScope.launch {
            getPlayerPlaylistUseCase(collectionId, trackId)
                .collect { albumWithSongs ->
                    if (albumWithSongs == null || albumWithSongs.songs.isEmpty()) {
                        _state.update {
                            it.copy(
                                albumWithSongs = albumWithSongs,
                                isLoading = false,
                                isEmptyState = true,
                            )
                        }
                        stopTimer()
                    } else {
                        val currentTrackId = if (_state.value.isLoading) {
                            trackId
                        } else {
                            _state.value.currentSong?.trackId ?: trackId
                        }
                        val songIndex = findSongIndex(albumWithSongs.songs, currentTrackId)
                        _state.update {
                            it.copy(
                                albumWithSongs = albumWithSongs,
                                currentSongIndex = songIndex,
                                isLoading = false,
                                isEmptyState = false,
                                isPlaying = true,
                                currentPositionMs = 0L,
                            )
                        }
                        startTimer()
                    }
                }
        }
    }

    fun onAction(action: PlayerAction) {
        when (action) {
            PlayerAction.OnPlayPauseClick -> togglePlayPause()
            PlayerAction.OnNextClick -> goToNext()
            PlayerAction.OnPreviousClick -> goToPrevious()
            is PlayerAction.OnSeek -> seekTo(action.positionMs)
            PlayerAction.OnRepeatToggle -> toggleRepeat()
        }
    }

    private fun markCurrentSongAsPlayed() {
        val currentSong = _state.value.currentSong ?: return
        viewModelScope.launch {
            markSongAsPlayedUseCase(currentSong.trackId)
        }
    }

    private fun findSongIndex(
        songs: List<Song>,
        targetTrackId: Long,
    ): Int {
        val index = songs.indexOfFirst { it.trackId == targetTrackId }
        return if (index >= 0) index else 0
    }

    private fun togglePlayPause() {
        _state.update { it.copy(isPlaying = !it.isPlaying) }
        if (_state.value.isPlaying) {
            startTimer()
        } else {
            stopTimer()
        }
    }

    private fun goToNext() {
        val currentState = _state.value
        if (!currentState.hasNext) return
        _state.update {
            it.copy(
                currentSongIndex = it.currentSongIndex + 1,
                currentPositionMs = 0L,
            )
        }
        markCurrentSongAsPlayed()
        if (!currentState.isPlaying) {
            stopTimer()
        } else {
            startTimer()
        }
    }

    private fun goToPrevious() {
        val currentState = _state.value
        if (!currentState.hasPrevious) return
        _state.update {
            it.copy(
                currentSongIndex = it.currentSongIndex - 1,
                currentPositionMs = 0L,
            )
        }
        markCurrentSongAsPlayed()
        if (!currentState.isPlaying) {
            stopTimer()
        } else {
            startTimer()
        }
    }

    private fun seekTo(positionMs: Long) {
        val song = _state.value.currentSong ?: return
        val coerced = positionMs.coerceIn(0L, song.trackTimeMillis)
        _state.update { it.copy(currentPositionMs = coerced) }
    }

    private fun toggleRepeat() {
        _state.update { it.copy(isRepeatEnabled = !it.isRepeatEnabled) }
    }

    private fun startTimer() {
        stopTimer()
        timerJob = viewModelScope.launch {
            var running = true
            while (running) {
                delay(TIMER_INTERVAL_MS)
                val currentState = _state.value
                val song = currentState.currentSong
                if (!currentState.isPlaying || song == null) {
                    running = false
                } else {
                    val newPosition = currentState.currentPositionMs + TIMER_INTERVAL_MS
                    if (newPosition >= song.trackTimeMillis) {
                        handleTrackEnd()
                    } else {
                        _state.update { it.copy(currentPositionMs = newPosition) }
                    }
                }
            }
            stopTimer()
        }
    }

    private fun handleTrackEnd() {
        val currentState = _state.value
        when {
            currentState.isRepeatEnabled -> {
                _state.update { it.copy(currentPositionMs = 0L) }
            }
            currentState.hasNext -> {
                _state.update {
                    it.copy(
                        currentSongIndex = it.currentSongIndex + 1,
                        currentPositionMs = 0L,
                    )
                }
                markCurrentSongAsPlayed()
            }
            else -> {
                _state.update {
                    it.copy(
                        currentSongIndex = 0,
                        currentPositionMs = 0L,
                        isPlaying = false,
                    )
                }
                stopTimer()
            }
        }
    }

    private fun stopTimer() {
        timerJob?.cancel()
        timerJob = null
    }

    override fun onCleared() {
        super.onCleared()
        stopTimer()
    }
}
