package dev.italopaulino.droidtunes.feature.search.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import dev.italopaulino.droidtunes.feature.search.data.entity.SongEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SongDao {
    @Query(
        """
        SELECT s.* FROM songs s
        INNER JOIN song_queries sq ON s.track_id = sq.track_id
        WHERE sq.query = :query COLLATE NOCASE
        ORDER BY sq.timestamp DESC
        """,
    )
    fun getSongsByQuery(query: String): Flow<List<SongEntity>>

    @Query("SELECT * FROM songs WHERE collection_id = :collectionId ORDER BY track_number ASC")
    fun getSongsByCollectionId(collectionId: Long): Flow<List<SongEntity>>

    @Query("SELECT * FROM songs WHERE track_id IN (:trackIds)")
    suspend fun getSongsByTrackIds(trackIds: List<Long>): List<SongEntity>

    @Query("SELECT * FROM songs WHERE track_id = :trackId")
    fun getSongByTrackId(trackId: Long): Flow<SongEntity?>

    @Query(
        "SELECT * FROM songs WHERE last_played_at IS NOT NULL ORDER BY last_played_at DESC LIMIT 20",
    )
    fun getRecentlyPlayed(): Flow<List<SongEntity>>

    @Query("UPDATE songs SET last_played_at = :timestamp WHERE track_id = :trackId")
    suspend fun updateLastPlayed(
        trackId: Long,
        timestamp: Long,
    )

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(songs: List<SongEntity>)
}
