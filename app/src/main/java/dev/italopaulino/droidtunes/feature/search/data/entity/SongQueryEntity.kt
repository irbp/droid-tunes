package dev.italopaulino.droidtunes.feature.search.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity

@Entity(
    tableName = "song_queries",
    primaryKeys = ["track_id", "query"],
)
data class SongQueryEntity(
    @ColumnInfo(name = "track_id")
    val trackId: Long,
    @ColumnInfo(name = "query")
    val query: String,
    @ColumnInfo(name = "timestamp")
    val timestamp: Long = System.currentTimeMillis(),
)
