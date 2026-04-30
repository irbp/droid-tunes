package dev.italopaulino.droidtunes.feature.songs.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class SearchResponseDto(
    @SerialName("resultCount") val resultCount: Int,
    @SerialName("results") val results: List<SongDto>,
)

@Serializable
data class SongDto(
    @SerialName("trackId") val trackId: Long,
    @SerialName("trackName") val trackName: String,
    @SerialName("artistName") val artistName: String? = null,
    @SerialName("collectionName") val collectionName: String? = null,
    @SerialName("collectionId") val collectionId: Long? = null,
    @SerialName("artworkUrl100") val artworkUrlSmall: String? = null,
    @SerialName("previewUrl") val previewUrl: String? = null,
    @SerialName("trackTimeMillis") val trackTimeMillis: Long? = null,
    @SerialName("trackNumber") val trackNumber: Int? = null,
)
