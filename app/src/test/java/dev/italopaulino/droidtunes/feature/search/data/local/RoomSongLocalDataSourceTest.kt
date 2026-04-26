package dev.italopaulino.droidtunes.feature.search.data.local

import assertk.assertThat
import assertk.assertions.hasSize
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import dev.italopaulino.droidtunes.core.domain.Result
import dev.italopaulino.droidtunes.feature.search.data.entity.SongEntity
import dev.italopaulino.droidtunes.feature.search.testing.fakes.FakeSongDao
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Test

class RoomSongLocalDataSourceTest {
    private val dao = FakeSongDao()
    private val dataSource = RoomSongLocalDataSource(dao)

    @Test
    fun `save songs inserts and retrieves by query`() =
        runTest {
            val entity = SongEntity(
                trackId = 1,
                trackName = "Song",
                artistName = "Artist",
                collectionName = "Album",
                artworkUrlSmall = "url",
                artworkUrlLarge = "url600",
                previewUrl = "preview",
                trackTimeMillis = 100,
                collectionId = 0L,
                trackNumber = 0,
                searchQuery = "query",
            )

            val result = dataSource.saveSongs("query", listOf(entity))

            assertThat(result is Result.Success).isEqualTo(true)
            val retrieved = dataSource.getSongs("query")
            assertThat(retrieved.first()).hasSize(1)
            assertThat(retrieved.first().first().trackName).isEqualTo("Song")
        }

    @Test
    fun `clear query removes songs`() =
        runTest {
            val entity = SongEntity(
                trackId = 1,
                trackName = "Song",
                artistName = "Artist",
                collectionName = "Album",
                artworkUrlSmall = "url",
                artworkUrlLarge = "url600",
                previewUrl = "preview",
                trackTimeMillis = 100,
                collectionId = 0L,
                trackNumber = 0,
                searchQuery = "query",
            )
            dataSource.saveSongs("query", listOf(entity))

            dataSource.clearQuery("query")

            val retrieved = dataSource.getSongs("query").first()
            assertThat(retrieved).isEmpty()
        }

    @Test
    fun `get recently played returns last inserted songs`() =
        runTest {
            val entity = SongEntity(
                trackId = 1,
                trackName = "Song",
                artistName = "Artist",
                collectionName = "Album",
                artworkUrlSmall = "url",
                artworkUrlLarge = "url600",
                previewUrl = "preview",
                trackTimeMillis = 100,
                collectionId = 0L,
                trackNumber = 0,
                searchQuery = "query",
            )
            dataSource.saveSongs("query", listOf(entity))

            val recent = dataSource.getRecentlyPlayed().first()

            assertThat(recent).hasSize(1)
            assertThat(recent.first().trackName).isEqualTo("Song")
        }

    @Test
    fun `save songs replaces previous songs for same query`() =
        runTest {
            val oldEntity = SongEntity(
                trackId = 1,
                trackName = "Old",
                artistName = "Artist",
                collectionName = "Album",
                artworkUrlSmall = "url",
                artworkUrlLarge = "url600",
                previewUrl = "preview",
                trackTimeMillis = 100,
                collectionId = 0L,
                trackNumber = 0,
                searchQuery = "query",
            )
            val newEntity = SongEntity(
                trackId = 2,
                trackName = "New",
                artistName = "Artist",
                collectionName = "Album",
                artworkUrlSmall = "url",
                artworkUrlLarge = "url600",
                previewUrl = "preview",
                trackTimeMillis = 100,
                collectionId = 0L,
                trackNumber = 0,
                searchQuery = "query",
            )
            dataSource.saveSongs("query", listOf(oldEntity))

            dataSource.saveSongs("query", listOf(newEntity))

            val retrieved = dataSource.getSongs("query").first()
            assertThat(retrieved).hasSize(1)
            assertThat(retrieved.first().trackName).isEqualTo("New")
        }

    @Test
    fun `flow emits updates after multiple saves`() =
        runTest {
            val entity1 = SongEntity(
                trackId = 1,
                trackName = "Song1",
                artistName = "Artist",
                collectionName = "Album",
                artworkUrlSmall = "url",
                artworkUrlLarge = "url600",
                previewUrl = "preview",
                trackTimeMillis = 100,
                collectionId = 0L,
                trackNumber = 0,
                searchQuery = "query",
            )
            val entity2 = SongEntity(
                trackId = 2,
                trackName = "Song2",
                artistName = "Artist",
                collectionName = "Album",
                artworkUrlSmall = "url",
                artworkUrlLarge = "url600",
                previewUrl = "preview",
                trackTimeMillis = 100,
                collectionId = 0L,
                trackNumber = 0,
                searchQuery = "query",
            )

            dataSource.saveSongs("query", listOf(entity1))

            val first = dataSource.getSongs("query").first()
            assertThat(first).hasSize(1)

            dataSource.saveSongs("query", listOf(entity2))

            val second = dataSource.getSongs("query").first()
            assertThat(second).hasSize(1)
            assertThat(second.first().trackName).isEqualTo("Song2")
        }

    @Test
    fun `getRecentlyPlayed respects limit of 20`() =
        runTest {
            val songs = (1..25).map {
                SongEntity(
                    trackId = it.toLong(),
                    trackName = "Song $it",
                    artistName = "Artist",
                    collectionName = "Album",
                    artworkUrlSmall = "url",
                    artworkUrlLarge = "url600",
                    previewUrl = "preview",
                    trackTimeMillis = 100,
                    collectionId = 0L,
                    trackNumber = 0,
                    searchQuery = "query",
                )
            }
            dataSource.saveSongs("query", songs)

            val recent = dataSource.getRecentlyPlayed().first()

            assertThat(recent).hasSize(20)
        }
}
