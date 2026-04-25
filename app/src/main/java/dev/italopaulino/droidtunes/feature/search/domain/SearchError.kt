package dev.italopaulino.droidtunes.feature.search.domain

import dev.italopaulino.droidtunes.core.domain.Error

enum class SearchError : Error {
    EMPTY_QUERY,
    INVALID_PAGINATION,
}
