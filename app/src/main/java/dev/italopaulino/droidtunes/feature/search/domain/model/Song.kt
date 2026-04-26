package dev.italopaulino.droidtunes.feature.search.domain.model

data class Song(
    val trackId: Long,
    val trackName: String,
    val artistName: String,
    val collectionName: String,
    val artworkUrl100: String,
    val artworkUrl600: String,
    val previewUrl: String,
    val trackTimeMillis: Long,
)
