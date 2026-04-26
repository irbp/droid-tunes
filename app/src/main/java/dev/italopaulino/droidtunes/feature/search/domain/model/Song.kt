package dev.italopaulino.droidtunes.feature.search.domain.model

data class Song(
    val trackId: Long,
    val trackName: String,
    val artistName: String,
    val collectionName: String,
    val artworkUrlSmall: String,
    val artworkUrlLarge: String,
    val previewUrl: String,
    val trackTimeMillis: Long,
)
