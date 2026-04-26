package dev.italopaulino.droidtunes.feature.album.presentation

import dev.italopaulino.droidtunes.core.presentation.UiText

sealed interface AlbumEvent {
    data class ShowSnackbar(
        val message: UiText,
    ) : AlbumEvent
}
