package dev.italopaulino.droidtunes.feature.songs.presentation

import dev.italopaulino.droidtunes.feature.songs.domain.model.Song

sealed interface SongsAction {
    data object OnSearchIconClick : SongsAction

    data class OnQueryChange(
        val query: String,
    ) : SongsAction

    data object OnClearQueryClick : SongsAction

    data object OnLoadMore : SongsAction

    data object OnRefresh : SongsAction

    data class OnMoreOptionsClick(
        val song: Song,
    ) : SongsAction

    data object OnDismissBottomSheet : SongsAction
}
