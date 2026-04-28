package dev.italopaulino.droidtunes.feature.search.testing.fixtures

import dev.italopaulino.droidtunes.feature.search.data.entity.SongEntity

fun aSongEntity(
    trackId: Long = 1L,
    trackName: String = "Song",
    artistName: String = "Artist",
    collectionName: String = "Album",
    collectionId: Long = 0L,
    artworkUrlSmall: String = "url",
    artworkUrlLarge: String = "url600",
    previewUrl: String = "preview",
    trackTimeMillis: Long = 100L,
    trackNumber: Int = 0,
    searchQuery: String? = "query",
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

fun songEntities(
    count: Int,
    searchQuery: String? = "query",
    lastPlayedAt: Long? = null,
): List<SongEntity> =
    (1..count).map { i ->
        aSongEntity(
            trackId = i.toLong(),
            trackName = "Song $i",
            searchQuery = searchQuery,
            lastPlayedAt = lastPlayedAt,
        )
    }
