package dev.italopaulino.droidtunes.feature.album.domain.model

data class Album(
    val collectionId: Long,
    val collectionName: String,
    val artistName: String,
    val artworkUrlSmall: String,
    val artworkUrlLarge: String,
    val trackCount: Int,
    val releaseDate: String,
    val primaryGenreName: String,
)
