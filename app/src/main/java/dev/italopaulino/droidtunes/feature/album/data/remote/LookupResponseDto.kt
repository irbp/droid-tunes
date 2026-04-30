package dev.italopaulino.droidtunes.feature.album.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

@Serializable
data class LookupResponseDto(
    @SerialName("resultCount") val resultCount: Int,
    @SerialName("results") val results: List<JsonObject>,
)
