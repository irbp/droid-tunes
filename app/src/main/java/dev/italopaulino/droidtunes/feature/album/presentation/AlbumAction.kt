package dev.italopaulino.droidtunes.feature.album.presentation

sealed interface AlbumAction {
    data object OnRefresh : AlbumAction
}
