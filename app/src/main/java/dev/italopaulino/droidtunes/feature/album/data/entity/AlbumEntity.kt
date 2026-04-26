package dev.italopaulino.droidtunes.feature.album.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "albums")
data class AlbumEntity(
    @PrimaryKey
    @ColumnInfo(name = "collection_id")
    val collectionId: Long,
    @ColumnInfo(name = "collection_name")
    val collectionName: String,
    @ColumnInfo(name = "artist_name")
    val artistName: String,
    @ColumnInfo(name = "artwork_url_small")
    val artworkUrlSmall: String,
    @ColumnInfo(name = "artwork_url_large")
    val artworkUrlLarge: String,
    @ColumnInfo(name = "track_count")
    val trackCount: Int,
    @ColumnInfo(name = "release_date")
    val releaseDate: String,
    @ColumnInfo(name = "primary_genre_name")
    val primaryGenreName: String,
    @ColumnInfo(name = "timestamp")
    val timestamp: Long = System.currentTimeMillis(),
)
