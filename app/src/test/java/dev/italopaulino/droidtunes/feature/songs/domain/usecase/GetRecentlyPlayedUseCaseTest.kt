package dev.italopaulino.droidtunes.feature.songs.domain.usecase

import assertk.assertThat
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import dev.italopaulino.droidtunes.core.testing.fixtures.songs
import dev.italopaulino.droidtunes.feature.songs.testing.fakes.FakeSongRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class GetRecentlyPlayedUseCaseTest {
    @Test
    fun `invoke emits recently played songs from repository`() =
        runTest {
            // Given
            val fakeRepository = FakeSongRepository()
            val useCase = GetRecentlyPlayedUseCase(fakeRepository)
            val expected = songs(3)
            fakeRepository.recentlyPlayedFlow.value = expected

            // When
            val result = useCase().first()

            // Then
            assertThat(result.size).isEqualTo(3)
        }

    @Test
    fun `invoke emits empty list when no songs played`() =
        runTest {
            // Given
            val fakeRepository = FakeSongRepository()
            val useCase = GetRecentlyPlayedUseCase(fakeRepository)
            fakeRepository.recentlyPlayedFlow.value = emptyList()

            // When
            val result = useCase().first()

            // Then
            assertThat(result).isEmpty()
        }
}
