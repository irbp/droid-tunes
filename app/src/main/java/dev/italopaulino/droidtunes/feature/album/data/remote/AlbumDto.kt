package dev.italopaulino.droidtunes.feature.album.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class AlbumDto(
    @SerialName("collectionId") val collectionId: Long,
    @SerialName("collectionName") val collectionName: String,
    @SerialName("artistName") val artistName: String? = null,
    @SerialName("artworkUrl100") val artworkUrlSmall: String? = null,
    @SerialName("trackCount") val trackCount: Int? = null,
    @SerialName("releaseDate") val releaseDate: String? = null,
    @SerialName("primaryGenreName") val primaryGenreName: String? = null,
)
