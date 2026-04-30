package dev.italopaulino.droidtunes.feature.album.testing.fakes

import dev.italopaulino.droidtunes.core.domain.DataError
import dev.italopaulino.droidtunes.core.domain.Result
import dev.italopaulino.droidtunes.feature.album.data.remote.AlbumDto
import dev.italopaulino.droidtunes.feature.album.data.remote.AlbumRemoteDataSource
import dev.italopaulino.droidtunes.feature.songs.data.remote.SongDto

class FakeAlbumRemoteDataSource : AlbumRemoteDataSource {
    var result: Result<Pair<AlbumDto, List<SongDto>>, DataError.Network> =
        Result.Error(DataError.Network.UNKNOWN)
    var callCount = 0

    override suspend fun fetchAlbumWithSongs(
        collectionId: Long,
    ): Result<Pair<AlbumDto, List<SongDto>>, DataError.Network> {
        callCount++
        return result
    }
}
