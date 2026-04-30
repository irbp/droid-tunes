package dev.italopaulino.droidtunes.feature.album.domain.model

import dev.italopaulino.droidtunes.feature.songs.domain.model.Song

data class AlbumWithSongs(
    val album: Album,
    val songs: List<Song>,
)
