package dev.italopaulino.droidtunes.feature.player.data.mapper

import android.os.Bundle
import androidx.core.net.toUri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import dev.italopaulino.droidtunes.feature.songs.domain.model.Song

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
                .setExtras(
                    Bundle().apply {
                        putLong(KEY_COLLECTION_ID, collectionId)
                        putLong(KEY_TRACK_ID, trackId)
                    },
                ).build(),
        ).build()

const val KEY_COLLECTION_ID = "collection_id"
const val KEY_TRACK_ID = "track_id"
