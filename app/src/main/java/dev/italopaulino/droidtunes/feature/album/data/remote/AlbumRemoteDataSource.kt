package dev.italopaulino.droidtunes.feature.album.data.remote

import dev.italopaulino.droidtunes.core.domain.DataError
import dev.italopaulino.droidtunes.core.domain.Result
import dev.italopaulino.droidtunes.feature.album.data.dto.AlbumDto
import dev.italopaulino.droidtunes.feature.search.data.dto.SongDto

interface AlbumRemoteDataSource {
    suspend fun fetchAlbumWithSongs(
        collectionId: Long,
    ): Result<Pair<AlbumDto, List<SongDto>>, DataError.Network>
}
