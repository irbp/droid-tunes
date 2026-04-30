package dev.italopaulino.droidtunes.core.domain.pagination

data class PaginatedData<T>(
    val items: List<T>,
    val totalAvailable: Int,
)
