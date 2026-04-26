package dev.italopaulino.droidtunes.feature.album.data.local

import assertk.assertThat
import assertk.assertions.hasSize
import assertk.assertions.isEqualTo
import assertk.assertions.isNotNull
import assertk.assertions.isNull
import dev.italopaulino.droidtunes.core.domain.Result
import dev.italopaulino.droidtunes.feature.album.data.entity.AlbumEntity
import dev.italopaulino.droidtunes.feature.album.testing.fakes.FakeAlbumDao
import dev.italopaulino.droidtunes.feature.search.data.entity.SongEntity
import dev.italopaulino.droidtunes.feature.search.testing.fakes.FakeSongDao
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Test

class RoomAlbumLocalDataSourceTest {
    private val albumDao = FakeAlbumDao()
    private val songDao = FakeSongDao()
    private val dataSource = RoomAlbumLocalDataSource(albumDao, songDao)

    @Test
    fun `save and retrieve album with songs`() =
        runTest {
            val album = AlbumEntity(
                collectionId = 1,
                collectionName = "Album",
                artistName = "Artist",
                artworkUrlSmall = "url",
                artworkUrlLarge = "url600",
                trackCount = 2,
                releaseDate = "2024-01-01",
                primaryGenreName = "Pop",
            )
            val songs = listOf(
                SongEntity(
                    trackId = 10,
                    trackName = "Song 1",
                    artistName = "Artist",
                    collectionName = "Album",
                    collectionId = 1,
                    artworkUrlSmall = "url",
                    artworkUrlLarge = "url600",
                    previewUrl = "preview",
                    trackTimeMillis = 100,
                    trackNumber = 1,
                    searchQuery = null,
                ),
                SongEntity(
                    trackId = 11,
                    trackName = "Song 2",
                    artistName = "Artist",
                    collectionName = "Album",
                    collectionId = 1,
                    artworkUrlSmall = "url",
                    artworkUrlLarge = "url600",
                    previewUrl = "preview",
                    trackTimeMillis = 200,
                    trackNumber = 2,
                    searchQuery = null,
                ),
            )

            val saveResult = dataSource.saveAlbumWithSongs(album, songs)

            assertThat(saveResult is Result.Success).isEqualTo(true)
            val retrieved = dataSource.getAlbumWithSongs(1).first()
            assertThat(retrieved).isNotNull()
            assertThat(retrieved!!.album.collectionName).isEqualTo("Album")
            assertThat(retrieved.songs).hasSize(2)
            assertThat(retrieved.songs.first().trackName).isEqualTo("Song 1")
        }

    @Test
    fun `returns null when album not found`() =
        runTest {
            val result = dataSource.getAlbumWithSongs(999).first()

            assertThat(result).isNull()
        }
}
