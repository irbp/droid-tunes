package dev.italopaulino.droidtunes.feature.search.data.mapper

import dev.italopaulino.droidtunes.core.domain.model.Song
import dev.italopaulino.droidtunes.feature.search.data.dto.SongDto
import dev.italopaulino.droidtunes.feature.search.data.entity.SongEntity

fun SongDto.toSong(): Song {
    val artworkSmall = artworkUrlSmall.orEmpty()
    return Song(
        trackId = trackId,
        trackName = trackName,
        artistName = artistName.orEmpty(),
        collectionName = collectionName.orEmpty(),
        collectionId = collectionId ?: 0L,
        artworkUrlSmall = artworkSmall,
        artworkUrlLarge = artworkSmall.replace("100x100", "600x600"),
        previewUrl = previewUrl.orEmpty(),
        trackTimeMillis = trackTimeMillis ?: 0L,
        trackNumber = trackNumber ?: 0,
    )
}

fun SongEntity.toSong(): Song =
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

fun Song.toEntity(
    searchQuery: String?,
    lastPlayedAt: Long? = null,
): SongEntity =
    SongEntity(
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
        searchQuery = searchQuery,
        lastPlayedAt = lastPlayedAt,
    )
