package dev.italopaulino.droidtunes.feature.album.presentation

import dev.italopaulino.droidtunes.core.presentation.UiText
import dev.italopaulino.droidtunes.feature.album.domain.model.AlbumWithSongs

data class AlbumState(
    val albumWithSongs: AlbumWithSongs? = null,
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isEmptyState: Boolean = false,
    val error: UiText? = null,
)
