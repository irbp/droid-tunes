package dev.italopaulino.droidtunes.feature.album.data.local

import assertk.assertThat
import assertk.assertions.hasSize
import assertk.assertions.isEqualTo
import assertk.assertions.isNotNull
import assertk.assertions.isNull
import dev.italopaulino.droidtunes.core.domain.Result
import dev.italopaulino.droidtunes.feature.album.testing.fakes.FakeAlbumDao
import dev.italopaulino.droidtunes.feature.album.testing.fixtures.anAlbumEntity
import dev.italopaulino.droidtunes.feature.search.testing.fakes.FakeSongDao
import dev.italopaulino.droidtunes.feature.search.testing.fixtures.aSongEntity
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
            val album = anAlbumEntity(trackCount = 2)
            val songs = listOf(
                aSongEntity(
                    trackId = 10L,
                    trackName = "Song 1",
                    collectionId = 1L,
                    trackNumber = 1,
                    searchQuery = null,
                ),
                aSongEntity(
                    trackId = 11L,
                    trackName = "Song 2",
                    collectionId = 1L,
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
