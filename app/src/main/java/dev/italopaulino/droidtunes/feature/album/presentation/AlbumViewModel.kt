package dev.italopaulino.droidtunes.feature.album.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import dev.italopaulino.droidtunes.core.domain.onFailure
import dev.italopaulino.droidtunes.core.domain.onSuccess
import dev.italopaulino.droidtunes.core.presentation.toUiText
import dev.italopaulino.droidtunes.feature.album.domain.repository.AlbumRepository
import dev.italopaulino.droidtunes.feature.album.domain.usecase.GetAlbumWithSongsUseCase
import dev.italopaulino.droidtunes.feature.album.navigation.AlbumRoute
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class AlbumViewModel(
    private val getAlbumWithSongsUseCase: GetAlbumWithSongsUseCase,
    private val albumRepository: AlbumRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {
    private val collectionId = savedStateHandle.toRoute<AlbumRoute>().collectionId
    private val _state = MutableStateFlow(AlbumState())
    val state: StateFlow<AlbumState> = _state.asStateFlow()

    private val _events = Channel<AlbumEvent>()
    val events = _events.receiveAsFlow()

    private var refreshJob: Job? = null

    init {
        viewModelScope.launch {
            getAlbumWithSongsUseCase(collectionId)
                .collect { albumWithSongs ->
                    _state.update {
                        it.copy(
                            albumWithSongs = albumWithSongs,
                            isLoading = false,
                            isEmptyState = albumWithSongs == null,
                        )
                    }
                }
        }
    }

    fun onAction(action: AlbumAction) {
        when (action) {
            AlbumAction.OnRefresh -> refresh()
        }
    }

    private fun refresh() {
        if (refreshJob?.isActive == true) return
        refreshJob = viewModelScope.launch {
            _state.update { it.copy(isRefreshing = true) }
            albumRepository
                .refreshAlbum(collectionId)
                .onSuccess {
                    _state.update { it.copy(isRefreshing = false) }
                }.onFailure { error ->
                    _state.update { it.copy(isRefreshing = false) }
                    _events.send(AlbumEvent.ShowSnackbar(error.toUiText()))
                }
        }
    }
}
