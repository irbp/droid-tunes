package dev.italopaulino.droidtunes.database

import androidx.room.Database
import androidx.room.RoomDatabase
import dev.italopaulino.droidtunes.feature.album.data.local.AlbumDao
import dev.italopaulino.droidtunes.feature.album.data.local.AlbumEntity
import dev.italopaulino.droidtunes.feature.songs.data.local.SongDao
import dev.italopaulino.droidtunes.feature.songs.data.local.SongEntity
import dev.italopaulino.droidtunes.feature.songs.data.local.SongQueryDao
import dev.italopaulino.droidtunes.feature.songs.data.local.SongQueryEntity

@Database(
    entities = [
        SongEntity::class,
        SongQueryEntity::class,
        AlbumEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun songDao(): SongDao

    abstract fun songQueryDao(): SongQueryDao

    abstract fun albumDao(): AlbumDao
}
