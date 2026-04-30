package dev.italopaulino.droidtunes.feature.search.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.italopaulino.droidtunes.R
import dev.italopaulino.droidtunes.core.domain.DataError
import dev.italopaulino.droidtunes.core.domain.Error
import dev.italopaulino.droidtunes.core.domain.model.Song
import dev.italopaulino.droidtunes.core.domain.onFailure
import dev.italopaulino.droidtunes.core.domain.onSuccess
import dev.italopaulino.droidtunes.core.domain.pagination.PaginatedResult
import dev.italopaulino.droidtunes.core.presentation.UiText
import dev.italopaulino.droidtunes.core.presentation.toUiText
import dev.italopaulino.droidtunes.feature.search.domain.SearchError
import dev.italopaulino.droidtunes.feature.search.domain.repository.SongRepository
import dev.italopaulino.droidtunes.feature.search.domain.usecase.SearchSongsUseCase
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class SearchViewModel(
    private val searchSongsUseCase: SearchSongsUseCase,
    private val songRepository: SongRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(SearchState())
    val state: StateFlow<SearchState> = _state.asStateFlow()

    private val _events = Channel<SearchEvent>()
    val events = _events.receiveAsFlow()

    private var searchJob: Job? = null

    init {
        viewModelScope.launch {
            songRepository
                .getRecentlyPlayed()
                .collect { recentlyPlayed ->
                    _state.update {
                        it.copy(
                            recentlyPlayed = recentlyPlayed,
                            isLoadingRecent = false,
                        )
                    }
                }
        }
    }

    fun onAction(action: SearchAction) {
        when (action) {
            SearchAction.OnSearchIconClick -> activateSearch()
            is SearchAction.OnQueryChange -> handleQueryChange(action.query)
            SearchAction.OnClearQueryClick -> clearSearch()
            SearchAction.OnLoadMore -> loadMore()
            SearchAction.OnRefresh -> refresh()
            is SearchAction.OnMoreOptionsClick -> showMoreOptions(action.song)
            SearchAction.OnDismissBottomSheet -> dismissBottomSheet()
        }
    }

    private fun showMoreOptions(song: Song) {
        _state.update { it.copy(selectedSong = song) }
    }

    private fun dismissBottomSheet() {
        _state.update { it.copy(selectedSong = null) }
    }

    private fun activateSearch() {
        _state.update { it.copy(isSearchActive = true) }
    }

    private fun handleQueryChange(query: String) {
        _state.update {
            it.copy(
                query = query,
                isEmptyState = false,
                error = null,
            )
        }
        searchJob?.cancel()
        if (query.isBlank()) {
            clearResults()
        } else {
            val trimmedQuery = query.trim()
            searchJob = viewModelScope.launch {
                delay(DEBOUNCE_MS)
                search(offset = 0, query = trimmedQuery)
            }
        }
    }

    private fun clearResults() {
        _state.update {
            it.copy(
                songs = emptyList(),
                hasMorePages = false,
                isLoading = false,
                isLoadingMore = false,
                isNetworkErrorPlaceholder = false,
            )
        }
    }

    private fun clearSearch() {
        searchJob?.cancel()
        val shouldClose = state.value.query.isEmpty()
        _state.update {
            it.copy(
                query = "",
                isSearchActive = !shouldClose,
                songs = emptyList(),
                hasMorePages = false,
                isLoading = false,
                isLoadingMore = false,
                isEmptyState = false,
                isNetworkErrorPlaceholder = false,
                error = null,
            )
        }
    }

    private fun loadMore() {
        val currentState = state.value
        val isBusy = currentState.isLoading ||
            currentState.isLoadingMore ||
            searchJob?.isActive == true
        if (!currentState.hasMorePages || currentState.query.isBlank() || isBusy) return

        searchJob = viewModelScope.launch {
            search(offset = currentState.songs.size, query = currentState.query.trim())
        }
    }

    private fun refresh() {
        val currentState = state.value
        if (currentState.query.isNotBlank()) {
            searchJob?.cancel()
            searchJob = viewModelScope.launch {
                search(offset = 0, query = currentState.query.trim())
            }
        }
    }

    private suspend fun search(
        offset: Int,
        query: String,
    ) {
        setLoading(offset)

        searchSongsUseCase(query = query, offset = offset)
            .onSuccess { handleSearchSuccess(it, offset) }
            .onFailure {
                val event = handleSearchError(it, offset)
                if (event != null) {
                    _events.send(event)
                }
            }
    }

    private fun setLoading(offset: Int) {
        if (offset == 0) {
            _state.update {
                it.copy(
                    isLoading = true,
                    hasMorePages = false,
                    isEmptyState = false,
                    isNetworkErrorPlaceholder = false,
                    error = null,
                )
            }
        } else {
            _state.update {
                it.copy(
                    isLoadingMore = true,
                    isNetworkErrorPlaceholder = false,
                    error = null,
                )
            }
        }
    }

    private fun handleSearchSuccess(
        paginatedResult: PaginatedResult<Song>,
        offset: Int,
    ) {
        val mapped = paginatedResult.items
        val newSongs = if (offset == 0) mapped else state.value.songs + mapped
        _state.update {
            it.copy(
                songs = newSongs,
                hasMorePages = paginatedResult.hasMorePages,
                isLoading = false,
                isLoadingMore = false,
                isEmptyState = newSongs.isEmpty(),
                isNetworkErrorPlaceholder = false,
                error = null,
            )
        }
    }

    private fun handleSearchError(
        error: Error,
        offset: Int,
    ): SearchEvent? {
        _state.update {
            it.copy(
                isLoading = false,
                isLoadingMore = false,
                hasMorePages = false,
                isNetworkErrorPlaceholder = offset == 0,
                error = null,
            )
        }
        if (offset == 0) {
            return null
        }
        val message = when (error) {
            is DataError -> error.toUiText()
            is SearchError -> error.toUiText()
            else -> UiText.StringResource(R.string.error_unknown)
        }
        return SearchEvent.ShowSnackbar(message)
    }

    companion object {
        private const val DEBOUNCE_MS = 300L
    }
}
