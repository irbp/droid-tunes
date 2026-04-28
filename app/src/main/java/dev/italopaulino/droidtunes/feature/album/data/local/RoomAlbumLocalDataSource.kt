package dev.italopaulino.droidtunes.feature.album.data.local

import android.database.sqlite.SQLiteException
import android.util.Log
import dev.italopaulino.droidtunes.core.domain.DataError
import dev.italopaulino.droidtunes.core.domain.EmptyResult
import dev.italopaulino.droidtunes.core.domain.Result
import dev.italopaulino.droidtunes.core.domain.model.AlbumWithSongs
import dev.italopaulino.droidtunes.feature.album.data.entity.AlbumEntity
import dev.italopaulino.droidtunes.feature.album.data.mapper.toAlbum
import dev.italopaulino.droidtunes.feature.search.data.entity.SongEntity
import dev.italopaulino.droidtunes.feature.search.data.local.SongDao
import dev.italopaulino.droidtunes.feature.search.data.mapper.toSong
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

private const val TAG = "RoomAlbumLocalDataSource"

class RoomAlbumLocalDataSource(
    private val albumDao: AlbumDao,
    private val songDao: SongDao,
) : AlbumLocalDataSource {
    override fun getAlbumWithSongs(collectionId: Long): Flow<AlbumWithSongs?> =
        combine(
            albumDao.getAlbumByCollectionId(collectionId),
            songDao.getSongsByCollectionId(collectionId),
        ) { albumEntity, songEntities ->
            if (albumEntity == null) return@combine null
            AlbumWithSongs(
                album = albumEntity.toAlbum(),
                songs = songEntities.map { it.toSong() },
            )
        }

    override suspend fun saveAlbumWithSongs(
        album: AlbumEntity,
        songs: List<SongEntity>,
    ): EmptyResult<DataError.Local> =
        try {
            val existing = songDao
                .getSongsByTrackIds(songs.map { it.trackId })
                .associate { it.trackId to it.lastPlayedAt }
            val mergedSongs = songs.map { song ->
                song.copy(lastPlayedAt = existing[song.trackId] ?: song.lastPlayedAt)
            }
            albumDao.deleteAlbumByCollectionId(album.collectionId)
            albumDao.insertAlbum(album)
            songDao.insertAll(mergedSongs)
            Result.Success(Unit)
        } catch (e: SQLiteException) {
            Log.e(TAG, "Failed to save album with songs", e)
            Result.Error(DataError.Local.UNKNOWN)
        }
}
