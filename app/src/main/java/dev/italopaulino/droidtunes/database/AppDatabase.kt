package dev.italopaulino.droidtunes.database

import androidx.room.Database
import androidx.room.RoomDatabase
import dev.italopaulino.droidtunes.feature.search.data.entity.SongEntity
import dev.italopaulino.droidtunes.feature.search.data.local.SongDao

@Database(
    entities = [SongEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun songDao(): SongDao
}
