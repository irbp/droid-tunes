package dev.italopaulino.droidtunes.feature.album.data.remote

import dev.italopaulino.droidtunes.core.domain.DataError
import dev.italopaulino.droidtunes.core.domain.Result
import dev.italopaulino.droidtunes.core.network.NetworkClient
import dev.italopaulino.droidtunes.core.network.get
import dev.italopaulino.droidtunes.feature.album.data.dto.AlbumDto
import dev.italopaulino.droidtunes.feature.album.data.dto.LookupResponseDto
import dev.italopaulino.droidtunes.feature.search.data.dto.SongDto
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonPrimitive

class KtorAlbumRemoteDataSource(
    private val networkClient: NetworkClient,
) : AlbumRemoteDataSource {
    override suspend fun fetchAlbumWithSongs(
        collectionId: Long,
    ): Result<Pair<AlbumDto, List<SongDto>>, DataError.Network> {
        val responseResult = networkClient.get<LookupResponseDto>(
            route = "/lookup",
            queryParameters = mapOf(
                "id" to collectionId,
                "entity" to "song",
            ),
        )
        return when (responseResult) {
            is Result.Error -> responseResult
            is Result.Success -> {
                val json = Json { ignoreUnknownKeys = true }
                val albumDto = responseResult.data.results
                    .firstOrNull { it["wrapperType"]?.jsonPrimitive?.content == "collection" }
                    ?.let { json.decodeFromString(AlbumDto.serializer(), it.toString()) }
                    ?: return Result.Error(DataError.Network.NOT_FOUND)

                val songs = responseResult.data.results
                    .filter { it["wrapperType"]?.jsonPrimitive?.content == "track" }
                    .map { json.decodeFromString(SongDto.serializer(), it.toString()) }

                Result.Success(albumDto to songs)
            }
        }
    }
}
