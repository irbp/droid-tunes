package dev.italopaulino.droidtunes.feature.player.presentation

sealed interface PlayerAction {
    data object OnPlayPauseClick : PlayerAction

    data object OnNextClick : PlayerAction

    data object OnPreviousClick : PlayerAction

    data class OnSeek(
        val positionMs: Long,
    ) : PlayerAction

    data object OnRepeatToggle : PlayerAction

    data object OnMoreOptionsClick : PlayerAction

    data object OnDismissBottomSheet : PlayerAction
}
