package dev.italopaulino.droidtunes.feature.album.testing.fakes

import dev.italopaulino.droidtunes.core.domain.DataError
import dev.italopaulino.droidtunes.core.domain.EmptyResult
import dev.italopaulino.droidtunes.core.domain.Result
import dev.italopaulino.droidtunes.feature.album.data.entity.AlbumEntity
import dev.italopaulino.droidtunes.feature.album.data.local.AlbumLocalDataSource
import dev.italopaulino.droidtunes.feature.album.domain.model.Album
import dev.italopaulino.droidtunes.feature.album.domain.model.AlbumWithSongs
import dev.italopaulino.droidtunes.feature.album.testing.fixtures.anAlbumEntity
import dev.italopaulino.droidtunes.feature.search.data.entity.SongEntity
import dev.italopaulino.droidtunes.feature.search.data.mapper.toSong
import dev.italopaulino.droidtunes.feature.search.testing.fixtures.aSongEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class FakeAlbumLocalDataSource : AlbumLocalDataSource {
    private val albums = MutableStateFlow<List<AlbumEntity>>(emptyList())
    private val songs = MutableStateFlow<List<SongEntity>>(emptyList())
    var saveCallCount = 0

    override fun getAlbumWithSongs(collectionId: Long): Flow<AlbumWithSongs?> =
        albums.map { albumList ->
            val album = albumList.find { it.collectionId == collectionId }
            if (album == null) return@map null
            val albumSongs = songs.value
                .filter { it.collectionId == collectionId }
                .sortedBy { it.trackNumber }
            AlbumWithSongs(
                album = Album(
                    collectionId = album.collectionId,
                    collectionName = album.collectionName,
                    artistName = album.artistName,
                    artworkUrlSmall = album.artworkUrlSmall,
                    artworkUrlLarge = album.artworkUrlLarge,
                    trackCount = album.trackCount,
                    releaseDate = album.releaseDate,
                    primaryGenreName = album.primaryGenreName,
                ),
                songs = albumSongs.map { it.toSong() },
            )
        }

    override suspend fun saveAlbumWithSongs(
        album: AlbumEntity,
        songs: List<SongEntity>,
    ): EmptyResult<DataError.Local> {
        saveCallCount++
        this.albums.value = this.albums.value.filter { it.collectionId != album.collectionId } + album
        this.songs.value = this.songs.value.filter { it.collectionId != album.collectionId } + songs
        return Result.Success(Unit)
    }

    fun setAlbumWithSongs(albumWithSongs: AlbumWithSongs?) {
        if (albumWithSongs == null) {
            albums.value = emptyList()
            songs.value = emptyList()
            return
        }
        val album = anAlbumEntity(
            collectionId = albumWithSongs.album.collectionId,
            collectionName = albumWithSongs.album.collectionName,
            artistName = albumWithSongs.album.artistName,
            artworkUrlSmall = albumWithSongs.album.artworkUrlSmall,
            artworkUrlLarge = albumWithSongs.album.artworkUrlLarge,
            trackCount = albumWithSongs.album.trackCount,
            releaseDate = albumWithSongs.album.releaseDate,
            primaryGenreName = albumWithSongs.album.primaryGenreName,
        )
        val songEntities = albumWithSongs.songs.map {
            aSongEntity(
                trackId = it.trackId,
                trackName = it.trackName,
                artistName = it.artistName,
                collectionName = it.collectionName,
                collectionId = it.collectionId,
                artworkUrlSmall = it.artworkUrlSmall,
                artworkUrlLarge = it.artworkUrlLarge,
                previewUrl = it.previewUrl,
                trackTimeMillis = it.trackTimeMillis,
                trackNumber = it.trackNumber,
                searchQuery = null,
            )
        }
        albums.value = listOf(album)
        songs.value = songEntities
    }
}
