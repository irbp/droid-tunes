package dev.italopaulino.droidtunes.feature.search.presentation

import dev.italopaulino.droidtunes.core.domain.model.Song
import dev.italopaulino.droidtunes.core.presentation.UiText

data class SearchState(
    val query: String = "",
    val isSearchActive: Boolean = false,
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val isLoadingRecent: Boolean = true,
    val songs: List<Song> = emptyList(),
    val recentlyPlayed: List<Song> = emptyList(),
    val hasMorePages: Boolean = false,
    val error: UiText? = null,
    val isEmptyState: Boolean = false,
    val isNetworkErrorPlaceholder: Boolean = false,
    val selectedSong: Song? = null,
)
