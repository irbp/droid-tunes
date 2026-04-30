package dev.italopaulino.droidtunes.core.testing.fixtures

import dev.italopaulino.droidtunes.feature.songs.domain.model.Song

fun aSong(
    trackId: Long = 1L,
    trackName: String = "Song",
    artistName: String = "Artist",
    collectionName: String = "Album",
    collectionId: Long = 1L,
    artworkUrlSmall: String = "url",
    artworkUrlLarge: String = "url600",
    previewUrl: String = "preview",
    trackTimeMillis: Long = 100L,
    trackNumber: Int = 1,
): Song =
    Song(
        trackId = trackId,
        trackName = trackName,
        artistName = artistName,
        collectionName = collectionName,
        collectionId = collectionId,
        artworkUrlSmall = artworkUrlSmall,
        artworkUrlLarge = artworkUrlLarge,
        previewUrl = previewUrl,
        trackTimeMillis = trackTimeMillis,
        trackNumber = trackNumber,
    )

fun songs(
    count: Int,
    startIndex: Int = 1,
): List<Song> =
    (1..count).map { i ->
        val id = (startIndex - 1) + i
        aSong(
            trackId = id.toLong(),
            trackName = "Song $id",
            trackNumber = id,
        )
    }
