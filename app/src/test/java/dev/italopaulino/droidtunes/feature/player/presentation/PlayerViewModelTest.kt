package dev.italopaulino.droidtunes.feature.player.presentation

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isNull
import assertk.assertions.isTrue
import dev.italopaulino.droidtunes.core.domain.model.Song
import dev.italopaulino.droidtunes.core.domain.usecase.GetAlbumWithSongsUseCase
import dev.italopaulino.droidtunes.core.testing.fakes.FakeAlbumRepository
import dev.italopaulino.droidtunes.core.testing.fixtures.anAlbum
import dev.italopaulino.droidtunes.core.testing.fixtures.anAlbumWithSongs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Ignore
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
@Ignore
class PlayerViewModelTest {
    private lateinit var testDispatcher: TestDispatcher
    private lateinit var fakeRepository: FakeAlbumRepository
    private lateinit var getAlbumWithSongsUseCase: GetAlbumWithSongsUseCase

    @Before
    fun setUp() {
        testDispatcher = StandardTestDispatcher()
        Dispatchers.setMain(testDispatcher)
        fakeRepository = FakeAlbumRepository()
        getAlbumWithSongsUseCase = GetAlbumWithSongsUseCase(fakeRepository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createSavedStateHandle(
        collectionId: Long = 1L,
        trackId: Long = 1L,
    ): SavedStateHandle =
        SavedStateHandle(
            mapOf(
                "collectionId" to collectionId,
                "trackId" to trackId,
            ),
        )

    private fun songs(count: Int): List<Song> =
        (1..count).map { i ->
            Song(
                trackId = i.toLong(),
                trackName = "Song $i",
                artistName = "Artist",
                collectionName = "Album",
                collectionId = 1L,
                artworkUrlSmall = "url",
                artworkUrlLarge = "url600",
                previewUrl = "preview",
                trackTimeMillis = 5000L,
                trackNumber = i,
            )
        }

    // region Initial State

    @Test
    fun `initial state has isLoading true`() =
        runTest(testDispatcher) {
            val viewModel = PlayerViewModel(
                getAlbumWithSongsUseCase = getAlbumWithSongsUseCase,
                savedStateHandle = createSavedStateHandle(),
            )

            viewModel.state.test {
                val state = awaitItem()
                assertThat(state.isLoading).isTrue()
                assertThat(state.albumWithSongs).isNull()
            }
        }

    // endregion

    // region Album Loading

    @Test
    fun `album loaded with correct song index`() =
        runTest(testDispatcher) {
            val viewModel = PlayerViewModel(
                getAlbumWithSongsUseCase = getAlbumWithSongsUseCase,
                savedStateHandle = createSavedStateHandle(trackId = 2L),
            )
            val album = anAlbumWithSongs(
                album = anAlbum(collectionId = 1L),
                songs = songs(3),
            )

            viewModel.state.test {
                val initialState = awaitItem()
                assertThat(initialState.isLoading).isTrue()

                fakeRepository.emitAlbum(album)
                runCurrent()

                val updatedState = awaitItem()
                assertThat(updatedState.isLoading).isFalse()
                assertThat(updatedState.currentSongIndex).isEqualTo(1)
                assertThat(updatedState.isPlaying).isTrue()
            }
        }

    @Test
    fun `trackId not found falls back to index zero`() =
        runTest(testDispatcher) {
            val viewModel = PlayerViewModel(
                getAlbumWithSongsUseCase = getAlbumWithSongsUseCase,
                savedStateHandle = createSavedStateHandle(trackId = 99L),
            )
            val album = anAlbumWithSongs(
                album = anAlbum(collectionId = 1L),
                songs = songs(3),
            )

            viewModel.state.test {
                awaitItem() // loading
                fakeRepository.emitAlbum(album)
                runCurrent()

                val state = awaitItem()
                assertThat(state.currentSongIndex).isEqualTo(0)
                assertThat(state.isPlaying).isTrue()
            }
        }

    @Test
    fun `album with empty songs shows empty state`() =
        runTest(testDispatcher) {
            val viewModel = PlayerViewModel(
                getAlbumWithSongsUseCase = getAlbumWithSongsUseCase,
                savedStateHandle = createSavedStateHandle(),
            )
            val album = anAlbumWithSongs(
                album = anAlbum(collectionId = 1L),
                songs = emptyList(),
            )

            viewModel.state.test {
                awaitItem() // loading
                fakeRepository.emitAlbum(album)
                runCurrent()

                val state = awaitItem()
                assertThat(state.isEmptyState).isTrue()
                assertThat(state.isLoading).isFalse()
                assertThat(state.isPlaying).isFalse()
            }
        }

    @Test
    fun `null album shows empty state`() =
        runTest(testDispatcher) {
            val viewModel = PlayerViewModel(
                getAlbumWithSongsUseCase = getAlbumWithSongsUseCase,
                savedStateHandle = createSavedStateHandle(),
            )

            viewModel.state.test {
                awaitItem() // loading
                fakeRepository.emitAlbum(null)
                runCurrent()

                val state = awaitItem()
                assertThat(state.isEmptyState).isTrue()
                assertThat(state.isLoading).isFalse()
            }
        }

    // endregion

    // region Play / Pause

    @Test
    fun `play pause toggles isPlaying`() =
        runTest(testDispatcher) {
            val viewModel = PlayerViewModel(
                getAlbumWithSongsUseCase = getAlbumWithSongsUseCase,
                savedStateHandle = createSavedStateHandle(),
            )
            val album = anAlbumWithSongs(
                album = anAlbum(collectionId = 1L),
                songs = songs(1),
            )

            viewModel.state.test {
                awaitItem() // loading
                fakeRepository.emitAlbum(album)
                runCurrent()
                awaitItem() // content

                viewModel.onAction(PlayerAction.OnPlayPauseClick)
                val pausedState = awaitItem()
                assertThat(pausedState.isPlaying).isFalse()

                viewModel.onAction(PlayerAction.OnPlayPauseClick)
                val playingState = awaitItem()
                assertThat(playingState.isPlaying).isTrue()
            }
        }

    // endregion

    // region Timer

    @Test
    fun `timer advances currentPosition after one second`() =
        runTest(testDispatcher) {
            val viewModel = PlayerViewModel(
                getAlbumWithSongsUseCase = getAlbumWithSongsUseCase,
                savedStateHandle = createSavedStateHandle(),
            )
            val album = anAlbumWithSongs(
                album = anAlbum(collectionId = 1L),
                songs = songs(1),
            )

            viewModel.state.test {
                awaitItem() // loading
                fakeRepository.emitAlbum(album)
                runCurrent()
                val contentState = awaitItem()
                assertThat(contentState.currentPositionMs).isEqualTo(0L)

                advanceTimeBy(1000)
                val advancedState = awaitItem()
                assertThat(advancedState.currentPositionMs).isEqualTo(1000L)
            }
        }

    @Test
    fun `timer does not advance when paused`() =
        runTest(testDispatcher) {
            val viewModel = PlayerViewModel(
                getAlbumWithSongsUseCase = getAlbumWithSongsUseCase,
                savedStateHandle = createSavedStateHandle(),
            )
            val album = anAlbumWithSongs(
                album = anAlbum(collectionId = 1L),
                songs = songs(1),
            )

            viewModel.state.test {
                awaitItem() // loading
                fakeRepository.emitAlbum(album)
                runCurrent()
                awaitItem() // content

                viewModel.onAction(PlayerAction.OnPlayPauseClick)
                awaitItem() // paused

                advanceTimeBy(1000)
                expectNoEvents()
            }
        }

    // endregion

    // region Track End

    @Test
    fun `track end advances to next song`() =
        runTest(testDispatcher) {
            val viewModel = PlayerViewModel(
                getAlbumWithSongsUseCase = getAlbumWithSongsUseCase,
                savedStateHandle = createSavedStateHandle(trackId = 1L),
            )
            val album = anAlbumWithSongs(
                album = anAlbum(collectionId = 1L),
                songs = songs(2),
            )

            viewModel.state.test {
                awaitItem() // loading
                fakeRepository.emitAlbum(album)
                runCurrent()
                awaitItem() // content

                viewModel.onAction(PlayerAction.OnSeek(5000L))
                awaitItem() // seeked to end

                advanceTimeBy(1000)
                val nextSongState = awaitItem()
                assertThat(nextSongState.currentSongIndex).isEqualTo(1)
                assertThat(nextSongState.currentPositionMs).isEqualTo(0L)
                assertThat(nextSongState.isPlaying).isTrue()
            }
        }

    @Test
    fun `track end with repeat one restarts same song`() =
        runTest(testDispatcher) {
            val viewModel = PlayerViewModel(
                getAlbumWithSongsUseCase = getAlbumWithSongsUseCase,
                savedStateHandle = createSavedStateHandle(trackId = 1L),
            )
            val album = anAlbumWithSongs(
                album = anAlbum(collectionId = 1L),
                songs = songs(1),
            )

            viewModel.state.test {
                awaitItem() // loading
                fakeRepository.emitAlbum(album)
                runCurrent()
                awaitItem() // content

                viewModel.onAction(PlayerAction.OnRepeatToggle)
                awaitItem() // repeat enabled

                viewModel.onAction(PlayerAction.OnSeek(5000L))
                awaitItem() // seeked to end

                advanceTimeBy(1000)
                val restartedState = awaitItem()
                assertThat(restartedState.currentSongIndex).isEqualTo(0)
                assertThat(restartedState.currentPositionMs).isEqualTo(0L)
                assertThat(restartedState.isPlaying).isTrue()
            }
        }

    @Test
    fun `track end on last song goes back to first and pauses`() =
        runTest(testDispatcher) {
            val viewModel = PlayerViewModel(
                getAlbumWithSongsUseCase = getAlbumWithSongsUseCase,
                savedStateHandle = createSavedStateHandle(trackId = 2L),
            )
            val album = anAlbumWithSongs(
                album = anAlbum(collectionId = 1L),
                songs = songs(2),
            )

            viewModel.state.test {
                awaitItem() // loading
                fakeRepository.emitAlbum(album)
                runCurrent()
                awaitItem() // content

                viewModel.onAction(PlayerAction.OnSeek(5000L))
                awaitItem() // seeked to end

                advanceTimeBy(1000)
                val finalState = awaitItem()
                assertThat(finalState.currentSongIndex).isEqualTo(0)
                assertThat(finalState.currentPositionMs).isEqualTo(0L)
                assertThat(finalState.isPlaying).isFalse()
            }
        }

    // endregion

    // region Next / Previous

    @Test
    fun `next click advances song and resets position`() =
        runTest(testDispatcher) {
            val viewModel = PlayerViewModel(
                getAlbumWithSongsUseCase = getAlbumWithSongsUseCase,
                savedStateHandle = createSavedStateHandle(trackId = 1L),
            )
            val album = anAlbumWithSongs(
                album = anAlbum(collectionId = 1L),
                songs = songs(2),
            )

            viewModel.state.test {
                awaitItem() // loading
                fakeRepository.emitAlbum(album)
                runCurrent()
                awaitItem() // content

                viewModel.onAction(PlayerAction.OnSeek(2000L))
                awaitItem() // seeked

                viewModel.onAction(PlayerAction.OnNextClick)
                val nextState = awaitItem()
                assertThat(nextState.currentSongIndex).isEqualTo(1)
                assertThat(nextState.currentPositionMs).isEqualTo(0L)
            }
        }

    @Test
    fun `next click on last song does nothing`() =
        runTest(testDispatcher) {
            val viewModel = PlayerViewModel(
                getAlbumWithSongsUseCase = getAlbumWithSongsUseCase,
                savedStateHandle = createSavedStateHandle(trackId = 2L),
            )
            val album = anAlbumWithSongs(
                album = anAlbum(collectionId = 1L),
                songs = songs(2),
            )

            viewModel.state.test {
                awaitItem() // loading
                fakeRepository.emitAlbum(album)
                runCurrent()
                awaitItem() // content

                viewModel.onAction(PlayerAction.OnNextClick)
                expectNoEvents()
            }
        }

    @Test
    fun `previous click goes back and resets position`() =
        runTest(testDispatcher) {
            val viewModel = PlayerViewModel(
                getAlbumWithSongsUseCase = getAlbumWithSongsUseCase,
                savedStateHandle = createSavedStateHandle(trackId = 2L),
            )
            val album = anAlbumWithSongs(
                album = anAlbum(collectionId = 1L),
                songs = songs(2),
            )

            viewModel.state.test {
                awaitItem() // loading
                fakeRepository.emitAlbum(album)
                runCurrent()
                awaitItem() // content

                viewModel.onAction(PlayerAction.OnPreviousClick)
                val prevState = awaitItem()
                assertThat(prevState.currentSongIndex).isEqualTo(0)
                assertThat(prevState.currentPositionMs).isEqualTo(0L)
            }
        }

    @Test
    fun `previous click on first song does nothing`() =
        runTest(testDispatcher) {
            val viewModel = PlayerViewModel(
                getAlbumWithSongsUseCase = getAlbumWithSongsUseCase,
                savedStateHandle = createSavedStateHandle(trackId = 1L),
            )
            val album = anAlbumWithSongs(
                album = anAlbum(collectionId = 1L),
                songs = songs(2),
            )

            viewModel.state.test {
                awaitItem() // loading
                fakeRepository.emitAlbum(album)
                runCurrent()
                awaitItem() // content

                viewModel.onAction(PlayerAction.OnPreviousClick)
                expectNoEvents()
            }
        }

    // endregion

    // region Seek

    @Test
    fun `seek updates currentPosition within bounds`() =
        runTest(testDispatcher) {
            val viewModel = PlayerViewModel(
                getAlbumWithSongsUseCase = getAlbumWithSongsUseCase,
                savedStateHandle = createSavedStateHandle(),
            )
            val album = anAlbumWithSongs(
                album = anAlbum(collectionId = 1L),
                songs = songs(1),
            )

            viewModel.state.test {
                awaitItem() // loading
                fakeRepository.emitAlbum(album)
                runCurrent()
                awaitItem() // content

                viewModel.onAction(PlayerAction.OnSeek(2000L))
                val seekedState = awaitItem()
                assertThat(seekedState.currentPositionMs).isEqualTo(2000L)
            }
        }

    @Test
    fun `seek beyond duration is coerced to duration`() =
        runTest(testDispatcher) {
            val viewModel = PlayerViewModel(
                getAlbumWithSongsUseCase = getAlbumWithSongsUseCase,
                savedStateHandle = createSavedStateHandle(),
            )
            val album = anAlbumWithSongs(
                album = anAlbum(collectionId = 1L),
                songs = songs(1),
            )

            viewModel.state.test {
                awaitItem() // loading
                fakeRepository.emitAlbum(album)
                runCurrent()
                awaitItem() // content

                viewModel.onAction(PlayerAction.OnSeek(10000L))
                val seekedState = awaitItem()
                assertThat(seekedState.currentPositionMs).isEqualTo(5000L)
            }
        }

    @Test
    fun `seek below zero is coerced to zero`() =
        runTest(testDispatcher) {
            val viewModel = PlayerViewModel(
                getAlbumWithSongsUseCase = getAlbumWithSongsUseCase,
                savedStateHandle = createSavedStateHandle(),
            )
            val album = anAlbumWithSongs(
                album = anAlbum(collectionId = 1L),
                songs = songs(1),
            )

            viewModel.state.test {
                awaitItem() // loading
                fakeRepository.emitAlbum(album)
                runCurrent()
                awaitItem() // content

                viewModel.onAction(PlayerAction.OnSeek(-1000L))
                val seekedState = awaitItem()
                assertThat(seekedState.currentPositionMs).isEqualTo(0L)
            }
        }

    // endregion

    // region Repeat

    @Test
    fun `repeat toggle alternates isRepeatEnabled`() =
        runTest(testDispatcher) {
            val viewModel = PlayerViewModel(
                getAlbumWithSongsUseCase = getAlbumWithSongsUseCase,
                savedStateHandle = createSavedStateHandle(),
            )
            val album = anAlbumWithSongs(
                album = anAlbum(collectionId = 1L),
                songs = songs(1),
            )

            viewModel.state.test {
                awaitItem() // loading
                fakeRepository.emitAlbum(album)
                runCurrent()
                awaitItem() // content

                viewModel.onAction(PlayerAction.OnRepeatToggle)
                val enabledState = awaitItem()
                assertThat(enabledState.isRepeatEnabled).isTrue()

                viewModel.onAction(PlayerAction.OnRepeatToggle)
                val disabledState = awaitItem()
                assertThat(disabledState.isRepeatEnabled).isFalse()
            }
        }

    // endregion

    // region Flow Update

    @Test
    fun `flow emits updated album reflects new song list`() =
        runTest(testDispatcher) {
            val viewModel = PlayerViewModel(
                getAlbumWithSongsUseCase = getAlbumWithSongsUseCase,
                savedStateHandle = createSavedStateHandle(trackId = 1L),
            )
            val initialAlbum = anAlbumWithSongs(
                album = anAlbum(collectionId = 1L),
                songs = songs(2),
            )
            val updatedAlbum = anAlbumWithSongs(
                album = anAlbum(collectionId = 1L),
                songs = songs(3),
            )

            viewModel.state.test {
                awaitItem() // loading
                fakeRepository.emitAlbum(initialAlbum)
                runCurrent()
                val initialState = awaitItem()
                assertThat(initialState.albumWithSongs?.songs?.size).isEqualTo(2)

                fakeRepository.emitAlbum(updatedAlbum)
                val updatedState = awaitItem()
                assertThat(updatedState.albumWithSongs?.songs?.size).isEqualTo(3)
            }
        }

    // endregion
}
