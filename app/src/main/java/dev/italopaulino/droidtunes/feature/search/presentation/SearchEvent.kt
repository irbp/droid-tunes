package dev.italopaulino.droidtunes.feature.search.presentation

import dev.italopaulino.droidtunes.core.presentation.UiText

sealed interface SearchEvent {
    data class ShowSnackbar(
        val message: UiText,
    ) : SearchEvent
}
