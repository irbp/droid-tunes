package dev.italopaulino.droidtunes.feature.album.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import dev.italopaulino.droidtunes.feature.album.data.entity.AlbumEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AlbumDao {
    @Query("SELECT * FROM albums WHERE collection_id = :collectionId")
    fun getAlbumByCollectionId(collectionId: Long): Flow<AlbumEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAlbum(album: AlbumEntity)

    @Query("DELETE FROM albums WHERE collection_id = :collectionId")
    suspend fun deleteAlbumByCollectionId(collectionId: Long)
}
