package dev.italopaulino.droidtunes.feature.songs.presentation

import dev.italopaulino.droidtunes.core.presentation.UiText
import dev.italopaulino.droidtunes.feature.songs.domain.model.Song

data class SongsState(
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
