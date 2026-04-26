package dev.italopaulino.droidtunes.feature.search.data.mapper

import dev.italopaulino.droidtunes.feature.search.data.dto.SongDto
import dev.italopaulino.droidtunes.feature.search.data.entity.SongEntity
import dev.italopaulino.droidtunes.feature.search.domain.model.Song

fun SongDto.toSong(): Song {
    val artworkSmall = artworkUrlSmall.orEmpty()
    return Song(
        trackId = trackId,
        trackName = trackName,
        artistName = artistName.orEmpty(),
        collectionName = collectionName.orEmpty(),
        artworkUrlSmall = artworkSmall,
        artworkUrlLarge = artworkSmall.replace("100x100", "600x600"),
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
        artworkUrlSmall = artworkUrlSmall,
        artworkUrlLarge = artworkUrlLarge,
        previewUrl = previewUrl,
        trackTimeMillis = trackTimeMillis,
    )

fun Song.toEntity(searchQuery: String): SongEntity =
    SongEntity(
        trackId = trackId,
        trackName = trackName,
        artistName = artistName,
        collectionName = collectionName,
        artworkUrlSmall = artworkUrlSmall,
        artworkUrlLarge = artworkUrlLarge,
        previewUrl = previewUrl,
        trackTimeMillis = trackTimeMillis,
        searchQuery = searchQuery,
    )
