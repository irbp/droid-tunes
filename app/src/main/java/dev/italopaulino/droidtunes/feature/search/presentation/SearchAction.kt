package dev.italopaulino.droidtunes.feature.search.presentation

import dev.italopaulino.droidtunes.feature.search.domain.model.Song

sealed interface SearchAction {
    data object OnSearchIconClick : SearchAction

    data class OnQueryChange(
        val query: String,
    ) : SearchAction

    data object OnClearQueryClick : SearchAction

    data object OnLoadMore : SearchAction

    data object OnRefresh : SearchAction

    data class OnMoreOptionsClick(
        val song: Song,
    ) : SearchAction

    data object OnDismissBottomSheet : SearchAction
}
