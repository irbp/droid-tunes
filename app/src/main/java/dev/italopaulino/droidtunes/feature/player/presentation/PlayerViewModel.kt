package dev.italopaulino.droidtunes.feature.player.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.italopaulino.droidtunes.feature.player.domain.AudioPlayer
import dev.italopaulino.droidtunes.feature.player.domain.usecase.GetPlayerPlaylistUseCase
import dev.italopaulino.droidtunes.feature.songs.domain.model.Song
import dev.italopaulino.droidtunes.feature.songs.domain.usecase.MarkSongAsPlayedUseCase
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class PlayerViewModel(
    private val audioPlayer: AudioPlayer,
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

    init {
        viewModelScope.launch {
            markSongAsPlayedUseCase(trackId)
        }

        viewModelScope.launch {
            var hasPrepared = false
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
                    } else {
                        val songIndex = findSongIndex(albumWithSongs.songs, trackId)
                        _state.update {
                            it.copy(
                                albumWithSongs = albumWithSongs,
                                isLoading = false,
                                isEmptyState = false,
                            )
                        }
                        if (!hasPrepared) {
                            audioPlayer.prepare(albumWithSongs.songs, songIndex)
                            hasPrepared = true
                        }
                    }
                }
        }

        viewModelScope.launch {
            audioPlayer.state.collect { playerState ->
                val currentAlbum = _state.value.albumWithSongs
                val previousIndex = _state.value.currentSongIndex
                val newIndex = playerState.currentSongIndex

                if (currentAlbum != null && previousIndex != newIndex) {
                    currentAlbum.songs.getOrNull(newIndex)?.let { song ->
                        markSongAsPlayedUseCase(song.trackId)
                    }
                }

                _state.update {
                    it.copy(
                        isPlaying = playerState.isPlaying,
                        currentPositionMs = playerState.currentPositionMs,
                        durationMs = playerState.durationMs,
                        currentSongIndex = playerState.currentSongIndex,
                        isRepeatEnabled = playerState.isRepeatEnabled,
                        hasPrevious = playerState.hasPrevious,
                        hasNext = playerState.hasNext,
                        error = playerState.errorMessage?.let { message ->
                            dev.italopaulino.droidtunes.core.presentation.UiText
                                .DynamicString(message)
                        },
                    )
                }
            }
        }
    }

    fun onAction(action: PlayerAction) {
        when (action) {
            PlayerAction.OnPlayPauseClick -> togglePlayPause()
            PlayerAction.OnNextClick -> audioPlayer.skipToNext()
            PlayerAction.OnPreviousClick -> audioPlayer.skipToPrevious()
            is PlayerAction.OnSeek -> audioPlayer.seekTo(action.positionMs)
            PlayerAction.OnRepeatToggle -> audioPlayer.toggleRepeatMode()
            PlayerAction.OnMoreOptionsClick -> {
                _state.update { it.copy(isMoreOptionsVisible = true) }
            }
            PlayerAction.OnDismissBottomSheet -> {
                _state.update { it.copy(isMoreOptionsVisible = false) }
            }
        }
    }

    private fun togglePlayPause() {
        if (_state.value.isPlaying) {
            audioPlayer.pause()
        } else {
            audioPlayer.play()
        }
    }

    private fun findSongIndex(
        songs: List<Song>,
        targetTrackId: Long,
    ): Int {
        val index = songs.indexOfFirst { it.trackId == targetTrackId }
        return if (index >= 0) index else 0
    }
}
