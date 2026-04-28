package dev.italopaulino.droidtunes.feature.search.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import dev.italopaulino.droidtunes.feature.search.data.entity.SongQueryEntity

@Dao
interface SongQueryDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(queries: List<SongQueryEntity>)

    @Query("DELETE FROM song_queries WHERE query = :query")
    suspend fun deleteByQuery(query: String)
}
