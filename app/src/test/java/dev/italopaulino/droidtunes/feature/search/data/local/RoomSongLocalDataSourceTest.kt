package dev.italopaulino.droidtunes.feature.search.data.local

import assertk.assertThat
import assertk.assertions.hasSize
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import dev.italopaulino.droidtunes.core.domain.Result
import dev.italopaulino.droidtunes.feature.search.testing.fakes.FakeSongDao
import dev.italopaulino.droidtunes.feature.search.testing.fixtures.aSongEntity
import dev.italopaulino.droidtunes.feature.search.testing.fixtures.songEntities
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Test

class RoomSongLocalDataSourceTest {
    private val dao = FakeSongDao()
    private val dataSource = RoomSongLocalDataSource(dao)

    @Test
    fun `save songs inserts and retrieves by query`() =
        runTest {
            val entity = aSongEntity(trackName = "Song")

            val result = dataSource.saveSongs("query", listOf(entity))

            assertThat(result is Result.Success).isEqualTo(true)
            val retrieved = dataSource.getSongs("query")
            assertThat(retrieved.first()).hasSize(1)
            assertThat(retrieved.first().first().trackName).isEqualTo("Song")
        }

    @Test
    fun `clear query removes songs`() =
        runTest {
            dataSource.saveSongs("query", listOf(aSongEntity()))

            dataSource.clearQuery("query")

            val retrieved = dataSource.getSongs("query").first()
            assertThat(retrieved).isEmpty()
        }

    @Test
    fun `get recently played returns last inserted songs`() =
        runTest {
            dataSource.saveSongs("query", listOf(aSongEntity()))

            val recent = dataSource.getRecentlyPlayed().first()

            assertThat(recent).hasSize(1)
            assertThat(recent.first().trackName).isEqualTo("Song")
        }

    @Test
    fun `save songs replaces previous songs for same query`() =
        runTest {
            val oldEntity = aSongEntity(trackId = 1, trackName = "Old")
            val newEntity = aSongEntity(trackId = 2, trackName = "New")
            dataSource.saveSongs("query", listOf(oldEntity))

            dataSource.saveSongs("query", listOf(newEntity))

            val retrieved = dataSource.getSongs("query").first()
            assertThat(retrieved).hasSize(1)
            assertThat(retrieved.first().trackName).isEqualTo("New")
        }

    @Test
    fun `flow emits updates after multiple saves`() =
        runTest {
            val entity1 = aSongEntity(trackId = 1, trackName = "Song1")
            val entity2 = aSongEntity(trackId = 2, trackName = "Song2")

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
            val songs = songEntities(count = 25)
            dataSource.saveSongs("query", songs)

            val recent = dataSource.getRecentlyPlayed().first()

            assertThat(recent).hasSize(20)
        }
}
