package dev.italopaulino.droidtunes.feature.player.domain.usecase

import dev.italopaulino.droidtunes.feature.album.domain.model.Album
import dev.italopaulino.droidtunes.feature.album.domain.model.AlbumWithSongs
import dev.italopaulino.droidtunes.feature.album.domain.repository.AlbumRepository
import dev.italopaulino.droidtunes.feature.songs.domain.model.Song
import dev.italopaulino.droidtunes.feature.songs.domain.repository.SongRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class GetPlayerPlaylistUseCase(
    private val albumRepository: AlbumRepository,
    private val songRepository: SongRepository,
) {
    operator fun invoke(
        collectionId: Long,
        trackId: Long,
    ): Flow<AlbumWithSongs?> =
        albumRepository.getAlbumWithSongs(collectionId).flatMapLatest { albumWithSongs ->
            if (albumWithSongs != null) {
                flowOf(albumWithSongs)
            } else {
                songRepository.getSongByTrackId(trackId).map { song ->
                    song?.let { buildVirtualAlbum(it) }
                }
            }
        }

    private fun buildVirtualAlbum(song: Song): AlbumWithSongs =
        AlbumWithSongs(
            album = Album(
                collectionId = 0L,
                collectionName = "",
                artistName = song.artistName,
                artworkUrlSmall = song.artworkUrlSmall,
                artworkUrlLarge = song.artworkUrlLarge,
                trackCount = 1,
                releaseDate = "",
                primaryGenreName = "",
            ),
            songs = listOf(song),
        )
}
