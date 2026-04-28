package dev.italopaulino.droidtunes.core.domain.model

data class AlbumWithSongs(
    val album: Album,
    val songs: List<Song>,
)
