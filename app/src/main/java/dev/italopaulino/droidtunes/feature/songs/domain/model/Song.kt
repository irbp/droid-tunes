package dev.italopaulino.droidtunes.feature.songs.domain.model

data class Song(
    val trackId: Long,
    val trackName: String,
    val artistName: String,
    val collectionName: String,
    val collectionId: Long,
    val artworkUrlSmall: String,
    val artworkUrlLarge: String,
    val previewUrl: String,
    val trackTimeMillis: Long,
    val trackNumber: Int,
)
