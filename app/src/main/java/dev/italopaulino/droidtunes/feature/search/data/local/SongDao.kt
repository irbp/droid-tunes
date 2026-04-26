package dev.italopaulino.droidtunes.feature.search.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import dev.italopaulino.droidtunes.feature.search.data.entity.SongEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SongDao {
    @Query("SELECT * FROM songs WHERE search_query = :query COLLATE NOCASE ORDER BY timestamp DESC")
    fun getSongsByQuery(query: String): Flow<List<SongEntity>>

    @Query("SELECT * FROM songs WHERE collection_id = :collectionId ORDER BY track_number ASC")
    fun getSongsByCollectionId(collectionId: Long): Flow<List<SongEntity>>

    @Query("SELECT * FROM songs ORDER BY timestamp DESC LIMIT 20")
    fun getRecentlyPlayed(): Flow<List<SongEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(songs: List<SongEntity>)

    @Query("DELETE FROM songs WHERE search_query = :query")
    suspend fun deleteByQuery(query: String)
}
