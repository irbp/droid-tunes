package dev.italopaulino.droidtunes.core.domain.pagination

data class PaginatedResult<T>(
    val items: List<T>,
    val hasMorePages: Boolean,
)
