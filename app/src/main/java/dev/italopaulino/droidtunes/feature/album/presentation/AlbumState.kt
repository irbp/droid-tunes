package dev.italopaulino.droidtunes.feature.album.presentation

import dev.italopaulino.droidtunes.core.domain.model.AlbumWithSongs
import dev.italopaulino.droidtunes.core.presentation.UiText

data class AlbumState(
    val albumWithSongs: AlbumWithSongs? = null,
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isEmptyState: Boolean = false,
    val error: UiText? = null,
)
