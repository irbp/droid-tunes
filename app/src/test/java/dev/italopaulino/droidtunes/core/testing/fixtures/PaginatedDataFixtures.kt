package dev.italopaulino.droidtunes.core.testing.fixtures

import dev.italopaulino.droidtunes.core.domain.DataError
import dev.italopaulino.droidtunes.core.domain.Result
import dev.italopaulino.droidtunes.core.domain.pagination.PaginatedData
import dev.italopaulino.droidtunes.feature.songs.domain.model.Song

fun aPaginatedSongsResult(
    count: Int,
    total: Int = count,
    startIndex: Int = 1,
): Result.Success<PaginatedData<Song>> =
    Result.Success(
        PaginatedData(
            items = songs(count, startIndex = startIndex),
            totalAvailable = total,
        ),
    )

fun anEmptyPaginatedResult(): Result.Success<PaginatedData<Song>> =
    Result.Success(PaginatedData(emptyList(), 0))

fun aPaginatedSongsError(
    error: DataError.Network = DataError.Network.SERVER_ERROR,
): Result.Error<DataError> = Result.Error(error)
