package dev.italopaulino.droidtunes.feature.songs.presentation

import dev.italopaulino.droidtunes.R
import dev.italopaulino.droidtunes.core.presentation.UiText
import dev.italopaulino.droidtunes.feature.songs.domain.SongsError

fun SongsError.toUiText(): UiText =
    when (this) {
        SongsError.EMPTY_QUERY -> UiText.StringResource(R.string.songs_error_empty_query)
        SongsError.INVALID_PAGINATION -> UiText.StringResource(R.string.error_unknown)
    }
