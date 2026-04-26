package dev.italopaulino.droidtunes.feature.album.testing.fixtures

import dev.italopaulino.droidtunes.core.domain.model.Song
import dev.italopaulino.droidtunes.feature.album.domain.model.Album
import dev.italopaulino.droidtunes.feature.album.domain.model.AlbumWithSongs

fun anAlbum(
    collectionId: Long = 1L,
    collectionName: String = "Album",
    artistName: String = "Artist",
    artworkUrlSmall: String = "url",
    artworkUrlLarge: String = "url600",
    trackCount: Int = 1,
    releaseDate: String = "2024-01-01",
    primaryGenreName: String = "Pop",
): Album =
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

fun anAlbumWithSongs(
    album: Album = anAlbum(),
    songs: List<Song> = emptyList(),
): AlbumWithSongs =
    AlbumWithSongs(
        album = album,
        songs = songs,
    )
