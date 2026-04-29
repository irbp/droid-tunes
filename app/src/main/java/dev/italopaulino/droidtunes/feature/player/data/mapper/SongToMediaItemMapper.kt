package dev.italopaulino.droidtunes.feature.player.data.mapper

import androidx.core.net.toUri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import dev.italopaulino.droidtunes.core.domain.model.Song

fun Song.toMediaItem(): MediaItem =
    MediaItem
        .Builder()
        .setMediaId(trackId.toString())
        .setUri(previewUrl)
        .setMediaMetadata(
            MediaMetadata
                .Builder()
                .setTitle(trackName)
                .setArtist(artistName)
                .setAlbumTitle(collectionName)
                .setArtworkUri(artworkUrlLarge.toUri())
                .build(),
        ).build()
