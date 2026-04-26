package dev.italopaulino.droidtunes.feature.search.data.local

import android.database.sqlite.SQLiteException
import android.util.Log
import dev.italopaulino.droidtunes.core.domain.DataError
import dev.italopaulino.droidtunes.core.domain.EmptyResult
import dev.italopaulino.droidtunes.core.domain.Result
import dev.italopaulino.droidtunes.feature.search.data.entity.SongEntity
import kotlinx.coroutines.flow.Flow

private const val TAG = "RoomSongLocalDataSource"

class RoomSongLocalDataSource(
    private val songDao: SongDao,
) : SongLocalDataSource {
    override fun getSongs(query: String): Flow<List<SongEntity>> = songDao.getSongsByQuery(query)

    override fun getRecentlyPlayed(): Flow<List<SongEntity>> = songDao.getRecentlyPlayed()

    override suspend fun saveSongs(
        query: String?,
        songs: List<SongEntity>,
    ): EmptyResult<DataError.Local> =
        try {
            query?.let { songDao.deleteByQuery(it) }
            songDao.insertAll(songs)
            Result.Success(Unit)
        } catch (e: SQLiteException) {
            Log.e(TAG, "Failed to save songs", e)
            Result.Error(DataError.Local.UNKNOWN)
        }

    override suspend fun clearQuery(query: String): EmptyResult<DataError.Local> =
        try {
            songDao.deleteByQuery(query)
            Result.Success(Unit)
        } catch (e: SQLiteException) {
            Log.e(TAG, "Failed to clear query", e)
            Result.Error(DataError.Local.UNKNOWN)
        }
}
