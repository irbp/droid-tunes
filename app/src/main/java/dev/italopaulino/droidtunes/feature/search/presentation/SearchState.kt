package dev.italopaulino.droidtunes.feature.search.presentation

import dev.italopaulino.droidtunes.core.presentation.UiText

data class SearchState(
    val query: String = "",
    val isSearchActive: Boolean = false,
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val songs: List<SongUi> = emptyList(),
    val recentlyPlayed: List<SongUi> = emptyList(),
    val hasMorePages: Boolean = false,
    val error: UiText? = null,
    val isEmptyState: Boolean = false,
    val selectedSong: SongUi? = null,
)
