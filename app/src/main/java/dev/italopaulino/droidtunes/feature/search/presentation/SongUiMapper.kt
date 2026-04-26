package dev.italopaulino.droidtunes.feature.search.presentation

import dev.italopaulino.droidtunes.feature.search.domain.model.Song

fun Song.toSongUi(): SongUi =
    SongUi(
        trackId = trackId,
        trackName = trackName,
        artistName = artistName,
        artworkUrl100 = artworkUrl100,
        artworkUrl600 = artworkUrl600,
    )
