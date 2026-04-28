package dev.italopaulino.droidtunes.feature.player.presentation

import dev.italopaulino.droidtunes.core.presentation.UiText

sealed interface PlayerEvent {
    data class ShowSnackbar(
        val message: UiText,
    ) : PlayerEvent
}
