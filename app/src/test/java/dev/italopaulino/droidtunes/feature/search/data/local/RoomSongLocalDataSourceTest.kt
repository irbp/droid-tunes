package dev.italopaulino.droidtunes.feature.search.data.local

import assertk.assertThat
import assertk.assertions.hasSize
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isNotNull
import dev.italopaulino.droidtunes.core.domain.Result
import dev.italopaulino.droidtunes.feature.search.data.entity.SongQueryEntity
import dev.italopaulino.droidtunes.feature.search.testing.fakes.FakeSongDao
import dev.italopaulino.droidtunes.feature.search.testing.fakes.FakeSongQueryDao
import dev.italopaulino.droidtunes.feature.search.testing.fixtures.aSongEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test

class RoomSongLocalDataSourceTest {
    private lateinit var sharedQueries: MutableStateFlow<List<SongQueryEntity>>
    private lateinit var dao: FakeSongDao
    private lateinit var queryDao: FakeSongQueryDao
    private lateinit var dataSource: RoomSongLocalDataSource

    @Before
    fun setUp() {
        sharedQueries = MutableStateFlow(emptyList())
        dao = FakeSongDao(sharedQueries)
        queryDao = FakeSongQueryDao(sharedQueries)
        dataSource = RoomSongLocalDataSource(dao, queryDao)
    }

    @Test
    fun `save songs inserts and retrieves by query`() =
        runTest {
            // Given
            val entity = aSongEntity(trackName = "Song")

            // When
            val result = dataSource.saveSongs("query", listOf(entity))

            // Then
            assertThat(result is Result.Success).isEqualTo(true)
            val retrieved = dataSource.getSongs("query")
            assertThat(retrieved.first()).hasSize(1)
            assertThat(retrieved.first().first().trackName).isEqualTo("Song")
        }

    @Test
    fun `clear query removes songs from that query only`() =
        runTest {
            // Given
            dataSource.saveSongs("query1", listOf(aSongEntity(trackId = 1)))
            dataSource.saveSongs("query2", listOf(aSongEntity(trackId = 1)))

            // When
            dataSource.clearQuery("query1")

            // Then
            assertThat(dataSource.getSongs("query1").first()).isEmpty()
            assertThat(dataSource.getSongs("query2").first()).hasSize(1)
        }

    @Test
    fun `get recently played returns only played songs`() =
        runTest {
            // Given
            dataSource.saveSongs(
                "query",
                listOf(
                    aSongEntity(trackId = 1, lastPlayedAt = 1000L),
                    aSongEntity(trackId = 2, lastPlayedAt = null),
                ),
            )

            // When
            val recent = dataSource.getRecentlyPlayed().first()

            // Then
            assertThat(recent).hasSize(1)
            assertThat(recent.first().trackId).isEqualTo(1L)
        }

    @Test
    fun `getRecentlyPlayed respects limit of 20`() =
        runTest {
            // Given
            val songs = (1..25).map {
                aSongEntity(trackId = it.toLong(), lastPlayedAt = it.toLong())
            }
            dataSource.saveSongs("query", songs)

            // When
            val recent = dataSource.getRecentlyPlayed().first()

            // Then
            assertThat(recent).hasSize(20)
        }

    @Test
    fun `markAsPlayed updates lastPlayedAt`() =
        runTest {
            // Given
            dataSource.saveSongs("query", listOf(aSongEntity(trackId = 1)))

            // When
            val result = dataSource.markAsPlayed(1L)

            // Then
            assertThat(result is Result.Success).isEqualTo(true)
            val recent = dataSource.getRecentlyPlayed().first()
            assertThat(recent).hasSize(1)
            assertThat(recent.first().lastPlayedAt).isNotNull()
        }

    @Test
    fun `getRecentlyPlayed orders by lastPlayedAt descending`() =
        runTest {
            // Given
            dataSource.saveSongs(
                "query",
                listOf(
                    aSongEntity(trackId = 1, lastPlayedAt = 1000L),
                    aSongEntity(trackId = 2, lastPlayedAt = 3000L),
                    aSongEntity(trackId = 3, lastPlayedAt = 2000L),
                ),
            )

            // When
            val recent = dataSource.getRecentlyPlayed().first()

            // Then
            assertThat(recent.map { it.trackId }).isEqualTo(listOf(2L, 3L, 1L))
        }

    @Test
    fun `save songs replaces previous results for same query`() =
        runTest {
            // Given
            val oldEntity = aSongEntity(trackId = 1, trackName = "Old")
            val newEntity = aSongEntity(trackId = 2, trackName = "New")
            dataSource.saveSongs("query", listOf(oldEntity))

            // When
            dataSource.saveSongs("query", listOf(newEntity))

            // Then
            val retrieved = dataSource.getSongs("query").first()
            assertThat(retrieved).hasSize(1)
            assertThat(retrieved.first().trackName).isEqualTo("New")
        }

    @Test
    fun `flow emits updates after multiple saves`() =
        runTest {
            // Given
            val entity1 = aSongEntity(trackId = 1, trackName = "Song1")
            val entity2 = aSongEntity(trackId = 2, trackName = "Song2")
            dataSource.saveSongs("query", listOf(entity1))

            val first = dataSource.getSongs("query").first()
            assertThat(first).hasSize(1)

            // When
            dataSource.saveSongs("query", listOf(entity2))

            // Then
            val second = dataSource.getSongs("query").first()
            assertThat(second).hasSize(1)
            assertThat(second.first().trackName).isEqualTo("Song2")
        }
}
