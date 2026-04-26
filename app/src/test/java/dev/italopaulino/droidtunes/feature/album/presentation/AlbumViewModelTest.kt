package dev.italopaulino.droidtunes.feature.album.presentation

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isNull
import assertk.assertions.isTrue
import dev.italopaulino.droidtunes.R
import dev.italopaulino.droidtunes.core.domain.DataError
import dev.italopaulino.droidtunes.core.domain.Result
import dev.italopaulino.droidtunes.core.presentation.UiText
import dev.italopaulino.droidtunes.core.testing.fixtures.songs
import dev.italopaulino.droidtunes.feature.album.testing.fakes.FakeAlbumRepository
import dev.italopaulino.droidtunes.feature.album.testing.fixtures.anAlbum
import dev.italopaulino.droidtunes.feature.album.testing.fixtures.anAlbumWithSongs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AlbumViewModelTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var fakeRepository: FakeAlbumRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        fakeRepository = FakeAlbumRepository()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createSavedStateHandle(collectionId: Long = 1L): SavedStateHandle = SavedStateHandle(mapOf("collectionId" to collectionId))

    // region Initial State

    @Test
    fun `initial state has isLoading true and null album`() =
        runTest {
            val viewModel = AlbumViewModel(
                albumRepository = fakeRepository,
                savedStateHandle = createSavedStateHandle(1L),
            )

            viewModel.state.test {
                val state = awaitItem()
                assertThat(state.isLoading).isTrue()
                assertThat(state.albumWithSongs).isNull()
            }
        }

    // endregion

    // region Album Collection

    @Test
    fun `album collection emits album and stops loading`() =
        runTest {
            val viewModel = AlbumViewModel(
                albumRepository = fakeRepository,
                savedStateHandle = createSavedStateHandle(1L),
            )
            val album = anAlbumWithSongs(
                album = anAlbum(collectionId = 1L),
                songs = songs(5),
            )

            viewModel.state.test {
                val initialState = awaitItem()
                assertThat(initialState.isLoading).isTrue()

                fakeRepository.emitAlbum(album)

                val updatedState = awaitItem()
                assertThat(updatedState.isLoading).isFalse()
                assertThat(updatedState.albumWithSongs).isEqualTo(album)
                assertThat(updatedState.isEmptyState).isFalse()
            }
        }

    @Test
    fun `album collection emits null and shows empty state`() =
        runTest {
            val viewModel = AlbumViewModel(
                albumRepository = fakeRepository,
                savedStateHandle = createSavedStateHandle(1L),
            )

            viewModel.state.test {
                val initialState = awaitItem()
                assertThat(initialState.isLoading).isTrue()

                fakeRepository.emitAlbum(null)

                val updatedState = awaitItem()
                assertThat(updatedState.isLoading).isFalse()
                assertThat(updatedState.albumWithSongs).isNull()
                assertThat(updatedState.isEmptyState).isTrue()
            }
        }

    @Test
    fun `flow emits updated album after subsequent emission`() =
        runTest {
            val viewModel = AlbumViewModel(
                albumRepository = fakeRepository,
                savedStateHandle = createSavedStateHandle(1L),
            )
            val initialAlbum = anAlbumWithSongs(
                album = anAlbum(collectionId = 1L),
                songs = songs(3),
            )
            val updatedAlbum = anAlbumWithSongs(
                album = anAlbum(collectionId = 1L),
                songs = songs(5),
            )

            viewModel.state.test {
                val initialState = awaitItem()
                assertThat(initialState.isLoading).isTrue()

                fakeRepository.emitAlbum(initialAlbum)
                val stateWithInitial = awaitItem()
                assertThat(stateWithInitial.albumWithSongs?.songs?.size).isEqualTo(3)

                fakeRepository.emitAlbum(updatedAlbum)
                val stateWithUpdate = awaitItem()
                assertThat(stateWithUpdate.albumWithSongs?.songs?.size).isEqualTo(5)
            }
        }

    // endregion

    // region Refresh

    @Test
    fun `on refresh triggers repository refresh and completes`() =
        runTest {
            val viewModel = AlbumViewModel(
                albumRepository = fakeRepository,
                savedStateHandle = createSavedStateHandle(1L),
            )
            fakeRepository.refreshResult = Result.Success(Unit)

            viewModel.onAction(AlbumAction.OnRefresh)

            assertThat(fakeRepository.refreshCallCount).isEqualTo(1)

            viewModel.state.test {
                val state = awaitItem()
                assertThat(state.isRefreshing).isFalse()
            }
        }

    @Test
    fun `refresh sets isRefreshing while in progress`() =
        runTest {
            val viewModel = AlbumViewModel(
                albumRepository = fakeRepository,
                savedStateHandle = createSavedStateHandle(1L),
            )
            fakeRepository.refreshDelayMs = 1000L

            viewModel.state.test {
                val initialState = awaitItem()
                assertThat(initialState.isRefreshing).isFalse()

                viewModel.onAction(AlbumAction.OnRefresh)

                val refreshingState = awaitItem()
                assertThat(refreshingState.isRefreshing).isTrue()

                advanceTimeBy(1000)

                val completedState = awaitItem()
                assertThat(completedState.isRefreshing).isFalse()
            }
        }

    @Test
    fun `refresh error emits ShowSnackbar and clears isRefreshing`() =
        runTest {
            val viewModel = AlbumViewModel(
                albumRepository = fakeRepository,
                savedStateHandle = createSavedStateHandle(1L),
            )
            fakeRepository.refreshResult = Result.Error(DataError.Network.NO_INTERNET)

            viewModel.onAction(AlbumAction.OnRefresh)

            val event = viewModel.events.first()
            val snackbar = event as AlbumEvent.ShowSnackbar
            val message = snackbar.message as UiText.StringResource
            assertThat(message.id).isEqualTo(R.string.error_no_internet)

            viewModel.state.test {
                val state = awaitItem()
                assertThat(state.isRefreshing).isFalse()
            }
        }

    @Test
    fun `refresh while already refreshing is ignored`() =
        runTest {
            val viewModel = AlbumViewModel(
                albumRepository = fakeRepository,
                savedStateHandle = createSavedStateHandle(1L),
            )
            fakeRepository.refreshDelayMs = 1000L
            fakeRepository.refreshResult = Result.Success(Unit)

            viewModel.onAction(AlbumAction.OnRefresh)
            viewModel.onAction(AlbumAction.OnRefresh)

            assertThat(fakeRepository.refreshCallCount).isEqualTo(1)
        }

    @Test
    fun `refresh server error emits correct snackbar message`() =
        runTest {
            val viewModel = AlbumViewModel(
                albumRepository = fakeRepository,
                savedStateHandle = createSavedStateHandle(1L),
            )
            fakeRepository.refreshResult = Result.Error(DataError.Network.SERVER_ERROR)

            viewModel.onAction(AlbumAction.OnRefresh)

            val event = viewModel.events.first()
            val snackbar = event as AlbumEvent.ShowSnackbar
            val message = snackbar.message as UiText.StringResource
            assertThat(message.id).isEqualTo(R.string.error_server)
        }

    // endregion
}
