package dev.italopaulino.droidtunes.feature.songs.testing.fakes

import dev.italopaulino.droidtunes.core.domain.DataError
import dev.italopaulino.droidtunes.core.domain.Result
import dev.italopaulino.droidtunes.core.domain.pagination.PaginatedData
import dev.italopaulino.droidtunes.feature.songs.data.remote.SongDto
import dev.italopaulino.droidtunes.feature.songs.data.remote.SongRemoteDataSource

class FakeSongRemoteDataSource : SongRemoteDataSource {
    var result: Result<PaginatedData<SongDto>, DataError.Network> =
        Result.Success(PaginatedData(emptyList(), 0))
    var callCount = 0

    override suspend fun searchSongs(
        query: String,
        limit: Int,
    ): Result<PaginatedData<SongDto>, DataError.Network> {
        callCount++
        return result
    }
}
