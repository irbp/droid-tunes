package dev.italopaulino.droidtunes.feature.search.data.mapper

import dev.italopaulino.droidtunes.feature.search.data.dto.SongDto
import dev.italopaulino.droidtunes.feature.search.data.entity.SongEntity
import dev.italopaulino.droidtunes.feature.search.domain.model.Song

fun SongDto.toSong(): Song {
    val artwork100 = artworkUrl100.orEmpty()
    return Song(
        trackId = trackId,
        trackName = trackName,
        artistName = artistName.orEmpty(),
        collectionName = collectionName.orEmpty(),
        artworkUrl100 = artwork100,
        artworkUrl600 = artwork100.replace("100x100", "600x600"),
        previewUrl = previewUrl.orEmpty(),
        trackTimeMillis = trackTimeMillis ?: 0L,
    )
}

fun SongEntity.toSong(): Song =
    Song(
        trackId = trackId,
        trackName = trackName,
        artistName = artistName,
        collectionName = collectionName,
        artworkUrl100 = artworkUrl100,
        artworkUrl600 = artworkUrl600,
        previewUrl = previewUrl,
        trackTimeMillis = trackTimeMillis,
    )

fun Song.toEntity(searchQuery: String): SongEntity =
    SongEntity(
        trackId = trackId,
        trackName = trackName,
        artistName = artistName,
        collectionName = collectionName,
        artworkUrl100 = artworkUrl100,
        artworkUrl600 = artworkUrl600,
        previewUrl = previewUrl,
        trackTimeMillis = trackTimeMillis,
        searchQuery = searchQuery,
    )
