package dev.italopaulino.droidtunes.feature.album.testing.fixtures

import dev.italopaulino.droidtunes.feature.album.data.entity.AlbumEntity

fun anAlbumEntity(
    collectionId: Long = 1L,
    collectionName: String = "Album",
    artistName: String = "Artist",
    artworkUrlSmall: String = "url",
    artworkUrlLarge: String = "url600",
    trackCount: Int = 1,
    releaseDate: String = "2024-01-01",
    primaryGenreName: String = "Pop",
): AlbumEntity =
    AlbumEntity(
        collectionId = collectionId,
        collectionName = collectionName,
        artistName = artistName,
        artworkUrlSmall = artworkUrlSmall,
        artworkUrlLarge = artworkUrlLarge,
        trackCount = trackCount,
        releaseDate = releaseDate,
        primaryGenreName = primaryGenreName,
    )
