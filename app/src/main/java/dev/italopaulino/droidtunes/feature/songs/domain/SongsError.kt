package dev.italopaulino.droidtunes.feature.songs.domain

import dev.italopaulino.droidtunes.core.domain.Error

enum class SongsError : Error {
    EMPTY_QUERY,
    INVALID_PAGINATION,
}
