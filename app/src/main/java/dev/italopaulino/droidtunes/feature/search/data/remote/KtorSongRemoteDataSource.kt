package dev.italopaulino.droidtunes.feature.search.data.remote

import dev.italopaulino.droidtunes.core.domain.DataError
import dev.italopaulino.droidtunes.core.domain.Result
import dev.italopaulino.droidtunes.core.domain.map
import dev.italopaulino.droidtunes.core.domain.pagination.PaginatedData
import dev.italopaulino.droidtunes.core.network.NetworkClient
import dev.italopaulino.droidtunes.core.network.get
import dev.italopaulino.droidtunes.feature.search.data.dto.SearchResponseDto
import dev.italopaulino.droidtunes.feature.search.data.dto.SongDto

class KtorSongRemoteDataSource(
    private val networkClient: NetworkClient,
) : SongRemoteDataSource {
    override suspend fun searchSongs(
        query: String,
        limit: Int,
    ): Result<PaginatedData<SongDto>, DataError.Network> =
        networkClient
            .get<SearchResponseDto>(
                route = "/search",
                queryParameters = mapOf(
                    "term" to query,
                    "media" to "music",
                    "limit" to limit,
                    "entity" to "song",
                ),
            ).map { PaginatedData(it.results, it.resultCount) }
}
