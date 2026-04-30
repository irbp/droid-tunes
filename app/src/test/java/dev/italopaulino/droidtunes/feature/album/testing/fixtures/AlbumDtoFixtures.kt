package dev.italopaulino.droidtunes.feature.album.testing.fixtures

import dev.italopaulino.droidtunes.feature.album.data.remote.AlbumDto

fun anAlbumDto(
    collectionId: Long = 1L,
    collectionName: String = "Album",
    artistName: String = "Artist",
    artworkUrlSmall: String = "https://artwork.com/100x100bb.jpg",
    trackCount: Int = 1,
    releaseDate: String = "2024-01-01",
    primaryGenreName: String = "Pop",
): AlbumDto =
    AlbumDto(
        collectionId = collectionId,
        collectionName = collectionName,
        artistName = artistName,
        artworkUrlSmall = artworkUrlSmall,
        trackCount = trackCount,
        releaseDate = releaseDate,
        primaryGenreName = primaryGenreName,
    )
