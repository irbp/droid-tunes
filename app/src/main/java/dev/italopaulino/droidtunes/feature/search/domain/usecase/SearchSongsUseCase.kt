package dev.italopaulino.droidtunes.feature.search.domain.usecase

import dev.italopaulino.droidtunes.core.domain.Error
import dev.italopaulino.droidtunes.core.domain.Result
import dev.italopaulino.droidtunes.core.domain.map
import dev.italopaulino.droidtunes.core.domain.pagination.PaginatedResult
import dev.italopaulino.droidtunes.core.domain.pagination.Paginator
import dev.italopaulino.droidtunes.feature.search.domain.SearchError
import dev.italopaulino.droidtunes.feature.search.domain.model.Song
import dev.italopaulino.droidtunes.feature.search.domain.repository.SongRepository

class SearchSongsUseCase(
    private val songRepository: SongRepository,
) {
    suspend operator fun invoke(
        query: String,
        offset: Int,
        limit: Int = DEFAULT_LIMIT,
    ): Result<PaginatedResult<Song>, Error> {
        val validationError = validateInput(query, offset, limit)
        if (validationError != null) {
            return Result.Error(validationError)
        }

        val apiLimit = Paginator.calculateApiLimit(offset, limit, MAX_API_LIMIT)

        return songRepository
            .searchSongs(query.trim(), apiLimit)
            .map { data ->
                Paginator.extractPage(
                    allItems = data.items,
                    offset = offset,
                    limit = limit,
                    totalAvailable = data.totalAvailable,
                    maxApiLimit = MAX_API_LIMIT,
                )
            }
    }

    private fun validateInput(
        query: String,
        offset: Int,
        limit: Int,
    ): SearchError? =
        when {
            query.isBlank() -> SearchError.EMPTY_QUERY
            offset < 0 || limit <= 0 -> SearchError.INVALID_PAGINATION
            else -> null
        }

    companion object {
        const val DEFAULT_LIMIT = 20
        const val MAX_API_LIMIT = 200
    }
}
