package dev.italopaulino.droidtunes.feature.songs.testing.fixtures

import dev.italopaulino.droidtunes.feature.songs.data.remote.SongDto

fun aSongDto(
    trackId: Long = 1L,
    trackName: String = "Song",
    artistName: String = "Artist",
    collectionName: String = "Album",
    collectionId: Long = 1L,
    artworkUrlSmall: String = "https://artwork.com/100x100bb.jpg",
    previewUrl: String = "https://preview.com/song.mp3",
    trackTimeMillis: Long = 200_000L,
    trackNumber: Int = 1,
): SongDto =
    SongDto(
        trackId = trackId,
        trackName = trackName,
        artistName = artistName,
        collectionName = collectionName,
        collectionId = collectionId,
        artworkUrlSmall = artworkUrlSmall,
        previewUrl = previewUrl,
        trackTimeMillis = trackTimeMillis,
        trackNumber = trackNumber,
    )
