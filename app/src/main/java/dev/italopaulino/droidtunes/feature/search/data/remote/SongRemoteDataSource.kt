package dev.italopaulino.droidtunes.feature.search.data.remote

import dev.italopaulino.droidtunes.core.domain.DataError
import dev.italopaulino.droidtunes.core.domain.Result
import dev.italopaulino.droidtunes.core.domain.pagination.PaginatedData
import dev.italopaulino.droidtunes.feature.search.data.dto.SongDto

interface SongRemoteDataSource {
    suspend fun searchSongs(
        query: String,
        limit: Int,
    ): Result<PaginatedData<SongDto>, DataError.Network>
}
