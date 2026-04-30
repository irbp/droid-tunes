package dev.italopaulino.droidtunes.feature.songs.presentation

import dev.italopaulino.droidtunes.core.presentation.UiText

sealed interface SongsEvent {
    data class ShowSnackbar(
        val message: UiText,
    ) : SongsEvent
}
