package dev.italopaulino.droidtunes.feature.player.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import app.cash.turbine.test
import assertk.assertThat
import assertk.assertions.contains
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isNull
import assertk.assertions.isTrue
import dev.italopaulino.droidtunes.core.domain.model.Song
import dev.italopaulino.droidtunes.core.testing.fakes.FakeAlbumRepository
import dev.italopaulino.droidtunes.core.testing.fixtures.anAlbum
import dev.italopaulino.droidtunes.core.testing.fixtures.anAlbumWithSongs
import dev.italopaulino.droidtunes.feature.player.domain.usecase.GetPlayerPlaylistUseCase
import dev.italopaulino.droidtunes.feature.search.domain.usecase.MarkSongAsPlayedUseCase
import dev.italopaulino.droidtunes.feature.search.testing.fakes.FakeSongRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PlayerViewModelTest {
    private lateinit var testDispatcher: TestDispatcher
    private lateinit var fakeRepository: FakeAlbumRepository
    private lateinit var fakeSongRepository: FakeSongRepository
    private lateinit var markSongAsPlayedUseCase: MarkSongAsPlayedUseCase
    private lateinit var getPlayerPlaylistUseCase: GetPlayerPlaylistUseCase

    @Before
    fun setUp() {
        testDispatcher = UnconfinedTestDispatcher()
        Dispatchers.setMain(testDispatcher)
        fakeRepository = FakeAlbumRepository()
        fakeSongRepository = FakeSongRepository()
        markSongAsPlayedUseCase = MarkSongAsPlayedUseCase(fakeSongRepository)
        getPlayerPlaylistUseCase = GetPlayerPlaylistUseCase(fakeRepository, fakeSongRepository)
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

    private inline fun testWithViewModel(
        collectionId: Long = 1L,
        trackId: Long = 1L,
        crossinline block: suspend TestScope.(PlayerViewModel) -> Unit,
    ) = runTest(testDispatcher) {
        val viewModel = PlayerViewModel(
            getPlayerPlaylistUseCase = getPlayerPlaylistUseCase,
            markSongAsPlayedUseCase = markSongAsPlayedUseCase,
            savedStateHandle = createSavedStateHandle(
                collectionId = collectionId,
                trackId = trackId,
            ),
        )
        try {
            block(viewModel)
        } finally {
            viewModel.viewModelScope.cancel()
        }
    }

    // region Initial State

    @Test
    fun `initial state has isLoading true`() =
        testWithViewModel {
            it.state.test {
                val state = awaitItem()
                assertThat(state.isLoading).isTrue()
                assertThat(state.albumWithSongs).isNull()
            }
        }

    // endregion

    // region No Album (single song)

    @Test
    fun `song without album loads as single item playlist`() =
        runTest(testDispatcher) {
            val viewModel = PlayerViewModel(
                getPlayerPlaylistUseCase = getPlayerPlaylistUseCase,
                markSongAsPlayedUseCase = markSongAsPlayedUseCase,
                savedStateHandle = createSavedStateHandle(collectionId = 99L, trackId = 5L),
            )
            val song = Song(
                trackId = 5L,
                trackName = "Standalone Song",
                artistName = "Artist",
                collectionName = "",
                collectionId = 0L,
                artworkUrlSmall = "url",
                artworkUrlLarge = "url600",
                previewUrl = "preview",
                trackTimeMillis = 5000L,
                trackNumber = 1,
            )

            viewModel.state.test {
                val initialState = awaitItem()
                assertThat(initialState.isLoading).isTrue()

                fakeRepository.emitAlbum(null)
                fakeSongRepository.emitSongByTrackId(song)
                runCurrent()

                val updatedState = awaitItem()
                assertThat(updatedState.isLoading).isFalse()
                assertThat(updatedState.isEmptyState).isFalse()
                assertThat(updatedState.currentSong?.trackId).isEqualTo(5L)
                assertThat(updatedState.currentSong?.trackName).isEqualTo("Standalone Song")
                assertThat(updatedState.isPlaying).isTrue()
                assertThat(updatedState.hasNext).isFalse()
                assertThat(updatedState.hasPrevious).isFalse()
            }

            viewModel.viewModelScope.cancel()
        }

    @Test
    fun `null song without album shows empty state`() =
        runTest(testDispatcher) {
            val viewModel = PlayerViewModel(
                getPlayerPlaylistUseCase = getPlayerPlaylistUseCase,
                markSongAsPlayedUseCase = markSongAsPlayedUseCase,
                savedStateHandle = createSavedStateHandle(collectionId = 99L, trackId = 5L),
            )

            viewModel.state.test {
                val initialState = awaitItem()
                assertThat(initialState.isLoading).isTrue()

                fakeRepository.emitAlbum(null)
                fakeSongRepository.emitSongByTrackId(null)
                runCurrent()

                val state = awaitItem()
                assertThat(state.isEmptyState).isTrue()
                assertThat(state.isLoading).isFalse()
            }

            viewModel.viewModelScope.cancel()
        }

    // endregion

    // region Album Loading

    @Test
    fun `album loaded with correct song index`() =
        testWithViewModel(trackId = 2L) { viewModel ->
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
        testWithViewModel(trackId = 99L) { viewModel ->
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
        testWithViewModel { viewModel ->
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
        testWithViewModel { viewModel ->
            viewModel.state.test {
                awaitItem() // loading
                fakeRepository.emitAlbum(null)
                fakeSongRepository.emitSongByTrackId(null)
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
        testWithViewModel { viewModel ->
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
        testWithViewModel { viewModel ->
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
        testWithViewModel { viewModel ->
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
        testWithViewModel(trackId = 1L) { viewModel ->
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
        testWithViewModel(trackId = 1L) { viewModel ->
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
        testWithViewModel(trackId = 2L) { viewModel ->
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
        testWithViewModel(trackId = 1L) { viewModel ->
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
        testWithViewModel(trackId = 2L) { viewModel ->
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
        testWithViewModel(trackId = 2L) { viewModel ->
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
        testWithViewModel(trackId = 1L) { viewModel ->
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

    @Test
    fun `next click when paused does not restart timer`() =
        testWithViewModel(trackId = 1L) { viewModel ->
            val album = anAlbumWithSongs(
                album = anAlbum(collectionId = 1L),
                songs = songs(2),
            )

            viewModel.state.test {
                awaitItem() // loading
                fakeRepository.emitAlbum(album)
                runCurrent()
                awaitItem() // content

                viewModel.onAction(PlayerAction.OnPlayPauseClick)
                awaitItem() // paused

                viewModel.onAction(PlayerAction.OnNextClick)
                val nextState = awaitItem()
                assertThat(nextState.currentSongIndex).isEqualTo(1)
                assertThat(nextState.isPlaying).isFalse()

                advanceTimeBy(1000)
                expectNoEvents()
            }
        }

    @Test
    fun `previous click when paused does not restart timer`() =
        testWithViewModel(trackId = 2L) { viewModel ->
            val album = anAlbumWithSongs(
                album = anAlbum(collectionId = 1L),
                songs = songs(2),
            )

            viewModel.state.test {
                awaitItem() // loading
                fakeRepository.emitAlbum(album)
                runCurrent()
                awaitItem() // content

                viewModel.onAction(PlayerAction.OnPlayPauseClick)
                awaitItem() // paused

                viewModel.onAction(PlayerAction.OnPreviousClick)
                val prevState = awaitItem()
                assertThat(prevState.currentSongIndex).isEqualTo(0)
                assertThat(prevState.isPlaying).isFalse()

                advanceTimeBy(1000)
                expectNoEvents()
            }
        }

    // endregion

    // region Seek

    @Test
    fun `seek updates currentPosition within bounds`() =
        testWithViewModel { viewModel ->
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
        testWithViewModel { viewModel ->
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
        testWithViewModel { viewModel ->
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
                awaitItem() // seeked to 2000

                viewModel.onAction(PlayerAction.OnSeek(-1000L))
                val seekedState = awaitItem()
                assertThat(seekedState.currentPositionMs).isEqualTo(0L)
            }
        }

    // endregion

    // region Repeat

    @Test
    fun `repeat toggle alternates isRepeatEnabled`() =
        testWithViewModel { viewModel ->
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
        testWithViewModel(trackId = 1L) { viewModel ->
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

    @Test
    fun `flow update recalculates song index when trackId moves position`() =
        testWithViewModel(trackId = 2L) { viewModel ->
            val initialAlbum = anAlbumWithSongs(
                album = anAlbum(collectionId = 1L),
                songs = songs(2),
            )
            val updatedSongs = listOf(
                songs(2)[1], // trackId=2 agora na posição 0
                songs(2)[0], // trackId=1 agora na posição 1
            )
            val updatedAlbum = anAlbumWithSongs(
                album = anAlbum(collectionId = 1L),
                songs = updatedSongs,
            )

            viewModel.state.test {
                awaitItem() // loading
                fakeRepository.emitAlbum(initialAlbum)
                runCurrent()
                val initialState = awaitItem()
                assertThat(initialState.currentSongIndex).isEqualTo(1)

                fakeRepository.emitAlbum(updatedAlbum)
                val updatedState = awaitItem()
                assertThat(updatedState.currentSongIndex).isEqualTo(0)
            }
        }

    @Test
    fun `flow update falls back to index zero when trackId is missing`() =
        testWithViewModel(trackId = 2L) { viewModel ->
            val initialAlbum = anAlbumWithSongs(
                album = anAlbum(collectionId = 1L),
                songs = songs(2),
            )
            val updatedAlbum = anAlbumWithSongs(
                album = anAlbum(collectionId = 1L),
                songs = listOf(songs(2)[0]), // só trackId=1
            )

            viewModel.state.test {
                awaitItem() // loading
                fakeRepository.emitAlbum(initialAlbum)
                runCurrent()
                val initialState = awaitItem()
                assertThat(initialState.currentSongIndex).isEqualTo(1)

                fakeRepository.emitAlbum(updatedAlbum)
                val updatedState = awaitItem()
                assertThat(updatedState.currentSongIndex).isEqualTo(0)
            }
        }

    // endregion

    // region Mark as Played

    @Test
    fun `init marks initial track as played`() =
        testWithViewModel(trackId = 1L) { viewModel ->
            val album = anAlbumWithSongs(
                album = anAlbum(collectionId = 1L),
                songs = songs(1),
            )

            viewModel.state.test {
                awaitItem() // loading
                fakeRepository.emitAlbum(album)
                runCurrent()
                awaitItem() // content

                assertThat(fakeSongRepository.markedTrackIds).contains(1L)
            }
        }

    @Test
    fun `next click marks new track as played`() =
        testWithViewModel(trackId = 1L) { viewModel ->
            val album = anAlbumWithSongs(
                album = anAlbum(collectionId = 1L),
                songs = songs(2),
            )

            viewModel.state.test {
                awaitItem() // loading
                fakeRepository.emitAlbum(album)
                runCurrent()
                awaitItem() // content

                fakeSongRepository.markedTrackIds.clear()
                viewModel.onAction(PlayerAction.OnNextClick)
                awaitItem() // next

                assertThat(fakeSongRepository.markedTrackIds).contains(2L)
            }
        }

    @Test
    fun `previous click marks new track as played`() =
        testWithViewModel(trackId = 2L) { viewModel ->
            val album = anAlbumWithSongs(
                album = anAlbum(collectionId = 1L),
                songs = songs(2),
            )

            viewModel.state.test {
                awaitItem() // loading
                fakeRepository.emitAlbum(album)
                runCurrent()
                awaitItem() // content

                fakeSongRepository.markedTrackIds.clear()
                viewModel.onAction(PlayerAction.OnPreviousClick)
                awaitItem() // previous

                assertThat(fakeSongRepository.markedTrackIds).contains(1L)
            }
        }

    @Test
    fun `track end advances and marks new track as played`() =
        testWithViewModel(trackId = 1L) { viewModel ->
            val album = anAlbumWithSongs(
                album = anAlbum(collectionId = 1L),
                songs = songs(2),
            )

            viewModel.state.test {
                awaitItem() // loading
                fakeRepository.emitAlbum(album)
                runCurrent()
                awaitItem() // content

                fakeSongRepository.markedTrackIds.clear()
                viewModel.onAction(PlayerAction.OnSeek(5000L))
                awaitItem() // seeked to end

                advanceTimeBy(1000)
                val nextSongState = awaitItem()
                assertThat(nextSongState.currentSongIndex).isEqualTo(1)
                assertThat(fakeSongRepository.markedTrackIds).contains(2L)
            }
        }

    @Test
    fun `track end with repeat one does not mark same track again`() =
        testWithViewModel(trackId = 1L) { viewModel ->
            val album = anAlbumWithSongs(
                album = anAlbum(collectionId = 1L),
                songs = songs(1),
            )

            viewModel.state.test {
                awaitItem() // loading
                fakeRepository.emitAlbum(album)
                runCurrent()
                awaitItem() // content

                fakeSongRepository.markedTrackIds.clear()
                viewModel.onAction(PlayerAction.OnRepeatToggle)
                awaitItem() // repeat enabled

                viewModel.onAction(PlayerAction.OnSeek(5000L))
                awaitItem() // seeked to end

                advanceTimeBy(1000)
                awaitItem() // restarted

                assertThat(fakeSongRepository.markedTrackIds).isEmpty()
            }
        }

    // endregion
}
