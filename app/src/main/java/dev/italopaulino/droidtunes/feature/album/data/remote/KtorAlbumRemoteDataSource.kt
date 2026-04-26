package dev.italopaulino.droidtunes.feature.album.data.remote

import dev.italopaulino.droidtunes.core.domain.DataError
import dev.italopaulino.droidtunes.core.domain.Result
import dev.italopaulino.droidtunes.core.domain.map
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
    override suspend fun fetchAlbumWithSongs(collectionId: Long): Result<Pair<AlbumDto, List<SongDto>>, DataError.Network> =
        networkClient
            .get<LookupResponseDto>(
                route = "/lookup",
                queryParameters = mapOf(
                    "id" to collectionId,
                    "entity" to "song",
                ),
            ).map { response ->
                val json = Json { ignoreUnknownKeys = true }
                val albumDto = response.results
                    .firstOrNull { it["wrapperType"]?.jsonPrimitive?.content == "collection" }
                    ?.let { json.decodeFromString(AlbumDto.serializer(), it.toString()) }
                    ?: error("No album found in lookup response")

                val songs = response.results
                    .filter { it["wrapperType"]?.jsonPrimitive?.content == "track" }
                    .map { json.decodeFromString(SongDto.serializer(), it.toString()) }

                albumDto to songs
            }
}
