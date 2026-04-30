package dev.italopaulino.droidtunes.core.domain.pagination

object Paginator {
    fun calculateApiLimit(
        offset: Int,
        pageSize: Int,
        maxApiLimit: Int,
    ): Int = (offset + pageSize).coerceAtMost(maxApiLimit)

    fun <T> extractPage(
        allItems: List<T>,
        offset: Int,
        limit: Int,
        totalAvailable: Int,
        maxApiLimit: Int,
    ): PaginatedResult<T> {
        val items = allItems.drop(offset).take(limit)
        return PaginatedResult(
            items = items,
            hasMorePages =
                (offset + items.size < totalAvailable) && (offset + items.size < maxApiLimit),
        )
    }
}
