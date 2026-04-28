package dev.italopaulino.droidtunes.database

import androidx.room.Room
import dev.italopaulino.droidtunes.feature.album.data.local.AlbumDao
import dev.italopaulino.droidtunes.feature.search.data.local.SongDao
import dev.italopaulino.droidtunes.feature.search.data.local.SongQueryDao
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val databaseModule = module {
    single {
        Room
            .databaseBuilder(
                androidContext(),
                AppDatabase::class.java,
                "droidtunes_database",
            ).fallbackToDestructiveMigration(true)
            .build()
    }
    single<SongDao> { get<AppDatabase>().songDao() }
    single<SongQueryDao> { get<AppDatabase>().songQueryDao() }
    single<AlbumDao> { get<AppDatabase>().albumDao() }
}
