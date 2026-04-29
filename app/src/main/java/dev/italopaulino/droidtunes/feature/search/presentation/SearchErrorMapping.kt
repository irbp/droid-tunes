package dev.italopaulino.droidtunes.feature.search.presentation

import dev.italopaulino.droidtunes.R
import dev.italopaulino.droidtunes.core.presentation.UiText
import dev.italopaulino.droidtunes.feature.search.domain.SearchError

fun SearchError.toUiText(): UiText =
    when (this) {
        SearchError.EMPTY_QUERY -> UiText.StringResource(R.string.search_error_empty_query)
        SearchError.INVALID_PAGINATION -> UiText.StringResource(R.string.error_unknown)
    }
