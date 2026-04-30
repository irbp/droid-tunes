package dev.italopaulino.droidtunes.feature.album.data.mapper

import dev.italopaulino.droidtunes.feature.album.data.local.AlbumEntity
import dev.italopaulino.droidtunes.feature.album.data.remote.AlbumDto
import dev.italopaulino.droidtunes.feature.album.domain.model.Album

fun AlbumDto.toAlbum(): Album {
    val artworkSmall = artworkUrlSmall.orEmpty()
    return Album(
        collectionId = collectionId,
        collectionName = collectionName,
        artistName = artistName.orEmpty(),
        artworkUrlSmall = artworkSmall,
        artworkUrlLarge = artworkSmall.replace("100x100", "600x600"),
        trackCount = trackCount ?: 0,
        releaseDate = releaseDate.orEmpty(),
        primaryGenreName = primaryGenreName.orEmpty(),
    )
}

fun AlbumEntity.toAlbum(): Album =
    Album(
        collectionId = collectionId,
        collectionName = collectionName,
        artistName = artistName,
        artworkUrlSmall = artworkUrlSmall,
        artworkUrlLarge = artworkUrlLarge,
        trackCount = trackCount,
        releaseDate = releaseDate,
        primaryGenreName = primaryGenreName,
    )

fun Album.toEntity(): AlbumEntity =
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
