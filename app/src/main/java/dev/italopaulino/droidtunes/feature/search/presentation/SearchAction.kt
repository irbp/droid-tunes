package dev.italopaulino.droidtunes.feature.search.presentation

sealed interface SearchAction {
    data object OnSearchIconClick : SearchAction

    data class OnQueryChange(
        val query: String,
    ) : SearchAction

    data object OnClearQueryClick : SearchAction

    data object OnLoadMore : SearchAction

    data object OnRefresh : SearchAction

    data class OnMoreOptionsClick(
        val song: SongUi,
    ) : SearchAction

    data object OnDismissBottomSheet : SearchAction
}
