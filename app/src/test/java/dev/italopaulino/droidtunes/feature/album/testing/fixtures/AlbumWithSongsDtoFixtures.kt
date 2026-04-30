package dev.italopaulino.droidtunes.feature.album.testing.fixtures

import dev.italopaulino.droidtunes.feature.album.data.remote.AlbumDto
import dev.italopaulino.droidtunes.feature.songs.data.remote.SongDto
import dev.italopaulino.droidtunes.feature.songs.testing.fixtures.aSongDto

fun anAlbumWithSongsDto(
    album: AlbumDto = anAlbumDto(),
    songs: List<SongDto> = emptyList(),
): Pair<AlbumDto, List<SongDto>> = album to songs

fun aRemoteAlbumWithSongsDto(
    collectionId: Long = 1L,
    collectionName: String = "Remote Album",
): Pair<AlbumDto, List<SongDto>> =
    anAlbumDto(
        collectionId = collectionId,
        collectionName = collectionName,
    ) to listOf(
        aSongDto(
            trackId = 10L,
            trackName = "Remote Song",
            collectionName = collectionName,
            collectionId = collectionId,
            previewUrl = "preview",
            trackTimeMillis = 100L,
            trackNumber = 1,
        ),
    )
