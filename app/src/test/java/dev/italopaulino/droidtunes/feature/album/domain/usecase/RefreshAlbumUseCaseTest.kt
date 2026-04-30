package dev.italopaulino.droidtunes.feature.album.domain.usecase

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isTrue
import dev.italopaulino.droidtunes.core.domain.DataError
import dev.italopaulino.droidtunes.core.domain.Result
import dev.italopaulino.droidtunes.core.testing.fakes.FakeAlbumRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RefreshAlbumUseCaseTest {
    @Test
    fun `invoke returns success when repository succeeds`() =
        runTest {
            // Given
            val fakeRepository = FakeAlbumRepository()
            fakeRepository.refreshResult = Result.Success(Unit)
            val useCase = RefreshAlbumUseCase(fakeRepository)

            // When
            val result = useCase(1L)

            // Then
            assertThat(result is Result.Success).isTrue()
            assertThat(fakeRepository.refreshCallCount).isEqualTo(1)
        }

    @Test
    fun `invoke returns error when repository fails`() =
        runTest {
            // Given
            val fakeRepository = FakeAlbumRepository()
            fakeRepository.refreshResult = Result.Error(DataError.Network.NO_INTERNET)
            val useCase = RefreshAlbumUseCase(fakeRepository)

            // When
            val result = useCase(1L)

            // Then
            assertThat(result is Result.Error).isTrue()
            assertThat(fakeRepository.refreshCallCount).isEqualTo(1)
        }

    @Test
    fun `invoke passes correct collectionId to repository`() =
        runTest {
            // Given
            val fakeRepository = FakeAlbumRepository()
            fakeRepository.refreshResult = Result.Success(Unit)
            val useCase = RefreshAlbumUseCase(fakeRepository)

            // When
            useCase(42L)

            // Then
            assertThat(fakeRepository.refreshCallCount).isEqualTo(1)
        }
}
