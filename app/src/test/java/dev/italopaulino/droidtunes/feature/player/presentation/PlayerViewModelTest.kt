package dev.italopaulino.droidtunes.feature.player.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import app.cash.turbine.test
import assertk.assertThat
import assertk.assertions.contains
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isNull
import assertk.assertions.isTrue
import dev.italopaulino.droidtunes.core.testing.fakes.FakeAlbumRepository
import dev.italopaulino.droidtunes.core.testing.fixtures.aSong
import dev.italopaulino.droidtunes.core.testing.fixtures.anAlbum
import dev.italopaulino.droidtunes.core.testing.fixtures.anAlbumWithSongs
import dev.italopaulino.droidtunes.core.testing.fixtures.songs
import dev.italopaulino.droidtunes.feature.player.domain.AudioPlayerState
import dev.italopaulino.droidtunes.feature.player.domain.usecase.GetPlayerPlaylistUseCase
import dev.italopaulino.droidtunes.feature.player.testing.fakes.FakeAudioPlayer
import dev.italopaulino.droidtunes.feature.songs.testing.fakes.FakeSongRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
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
    private lateinit var fakeAudioPlayer: FakeAudioPlayer
    private lateinit var fakeRepository: FakeAlbumRepository
    private lateinit var fakeSongRepository: FakeSongRepository
    private lateinit var getPlayerPlaylistUseCase: GetPlayerPlaylistUseCase

    @Before
    fun setUp() {
        testDispatcher = UnconfinedTestDispatcher()
        Dispatchers.setMain(testDispatcher)
        fakeAudioPlayer = FakeAudioPlayer()
        fakeRepository = FakeAlbumRepository()
        fakeSongRepository = FakeSongRepository()
        getPlayerPlaylistUseCase = GetPlayerPlaylistUseCase(fakeRepository, fakeSongRepository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createSavedStateHandle(
        collectionId: Long = 1L,
        trackId: Long = 1L,
        forceRestart: Boolean = false,
    ): SavedStateHandle =
        SavedStateHandle(
            mapOf(
                "collectionId" to collectionId,
                "trackId" to trackId,
                "forceRestart" to forceRestart,
            ),
        )

    private fun createViewModel(
        collectionId: Long = 1L,
        trackId: Long = 1L,
        forceRestart: Boolean = false,
    ): PlayerViewModel =
        PlayerViewModel(
            audioPlayer = fakeAudioPlayer,
            getPlayerPlaylistUseCase = getPlayerPlaylistUseCase,
            savedStateHandle = createSavedStateHandle(collectionId, trackId, forceRestart),
        )

    private fun TestScope.givenPlayerState(state: AudioPlayerState) {
        fakeAudioPlayer.emitState(state)
        runCurrent()
    }

    private inline fun testWithViewModel(
        collectionId: Long = 1L,
        trackId: Long = 1L,
        forceRestart: Boolean = false,
        crossinline block: suspend TestScope.(PlayerViewModel) -> Unit,
    ) = runTest(testDispatcher) {
        val viewModel = createViewModel(collectionId, trackId, forceRestart)
        try {
            block(viewModel)
        } finally {
            viewModel.viewModelScope.cancel()
        }
    }

    // region Initial State

    @Test
    fun `initial state has isLoading true`() =
        testWithViewModel { viewModel ->
            // Then
            val state = viewModel.state.value
            assertThat(state.isLoading).isTrue()
            assertThat(state.albumWithSongs).isNull()
        }

    // endregion

    // region No Album (single song)

    @Test
    fun `song without album loads as single item playlist`() =
        runTest(testDispatcher) {
            // Given
            val viewModel = createViewModel(collectionId = 99L, trackId = 5L)
            val song = aSong(
                trackId = 5L,
                trackName = "Standalone Song",
                collectionName = "",
                collectionId = 0L,
            )

            // When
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
            }

            // Then
            assertThat(fakeAudioPlayer.preparedPlaylist).isEqualTo(listOf(song))
            assertThat(fakeAudioPlayer.preparedStartIndex).isEqualTo(0)

            viewModel.viewModelScope.cancel()
        }

    @Test
    fun `null song without album shows empty state`() =
        runTest(testDispatcher) {
            // Given
            val viewModel = createViewModel(collectionId = 99L, trackId = 5L)

            // When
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
    fun `album loaded prepares audio player with correct index`() =
        testWithViewModel(trackId = 2L) { viewModel ->
            // Given
            val album = anAlbumWithSongs(
                album = anAlbum(collectionId = 1L),
                songs = songs(3),
            )

            // When
            viewModel.state.test {
                val initialState = awaitItem()
                assertThat(initialState.isLoading).isTrue()

                fakeRepository.emitAlbum(album)
                runCurrent()

                val updatedState = awaitItem()
                assertThat(updatedState.isLoading).isFalse()

                val playerState = awaitItem()
                assertThat(playerState.currentSongIndex).isEqualTo(1)
            }

            // Then
            assertThat(fakeAudioPlayer.preparedPlaylist).isEqualTo(album.songs)
            assertThat(fakeAudioPlayer.preparedStartIndex).isEqualTo(1)
        }

    @Test
    fun `trackId not found falls back to index zero`() =
        testWithViewModel(trackId = 99L) { viewModel ->
            // Given
            val album = anAlbumWithSongs(
                album = anAlbum(collectionId = 1L),
                songs = songs(3),
            )

            // When
            viewModel.state.test {
                awaitItem() // loading
                fakeRepository.emitAlbum(album)
                runCurrent()

                val state = awaitItem()
                assertThat(state.isLoading).isFalse()
            }

            // Then
            assertThat(fakeAudioPlayer.preparedStartIndex).isEqualTo(0)
        }

    @Test
    fun `album with empty songs shows empty state`() =
        testWithViewModel { viewModel ->
            // Given
            val album = anAlbumWithSongs(
                album = anAlbum(collectionId = 1L),
                songs = emptyList(),
            )

            // When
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
            // When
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

    // region AudioPlayer State Mapping

    @Test
    fun `audio player state is reflected in view model state`() =
        testWithViewModel { viewModel ->
            // Given
            val album = anAlbumWithSongs(
                album = anAlbum(collectionId = 1L),
                songs = songs(2),
            )
            fakeRepository.emitAlbum(album)
            runCurrent()

            // When
            fakeAudioPlayer.emitState(
                AudioPlayerState(
                    isPlaying = true,
                    currentPositionMs = 3000L,
                    durationMs = 25000L,
                    currentSongIndex = 1,
                    isRepeatEnabled = true,
                    isLoading = false,
                    hasNext = true,
                    hasPrevious = true,
                ),
            )
            runCurrent()

            // Then
            val state = viewModel.state.value
            assertThat(state.isPlaying).isTrue()
            assertThat(state.currentPositionMs).isEqualTo(3000L)
            assertThat(state.durationMs).isEqualTo(25000L)
            assertThat(state.currentSongIndex).isEqualTo(1)
            assertThat(state.isRepeatEnabled).isTrue()
            assertThat(state.hasNext).isTrue()
            assertThat(state.hasPrevious).isTrue()
        }

    @Test
    fun `hasNext and hasPrevious come from audio player state not album`() =
        testWithViewModel { viewModel ->
            // Given
            val album = anAlbumWithSongs(
                album = anAlbum(collectionId = 1L),
                songs = songs(3),
            )
            fakeRepository.emitAlbum(album)
            runCurrent()

            // When - player says no next/previous even though album has more songs
            fakeAudioPlayer.emitState(
                AudioPlayerState(
                    currentSongIndex = 1,
                    hasNext = false,
                    hasPrevious = false,
                ),
            )
            runCurrent()

            // Then
            val state = viewModel.state.value
            assertThat(state.hasNext).isFalse()
            assertThat(state.hasPrevious).isFalse()
        }

    // endregion

    // region Play / Pause

    @Test
    fun `play pause click delegates to audio player`() =
        testWithViewModel { viewModel ->
            // Given
            val album = anAlbumWithSongs(
                album = anAlbum(collectionId = 1L),
                songs = songs(1),
            )
            fakeRepository.emitAlbum(album)
            runCurrent()
            givenPlayerState(AudioPlayerState(isPlaying = true))

            // When
            viewModel.onAction(PlayerAction.OnPlayPauseClick)

            // Then
            assertThat(fakeAudioPlayer.state.value.isPlaying).isFalse()

            // When
            viewModel.onAction(PlayerAction.OnPlayPauseClick)

            // Then
            assertThat(fakeAudioPlayer.state.value.isPlaying).isTrue()
        }

    // endregion

    // region Next / Previous

    @Test
    fun `next click delegates to audio player`() =
        testWithViewModel(trackId = 1L) { viewModel ->
            // Given
            val album = anAlbumWithSongs(
                album = anAlbum(collectionId = 1L),
                songs = songs(2),
            )
            fakeRepository.emitAlbum(album)
            runCurrent()
            givenPlayerState(AudioPlayerState(currentSongIndex = 0))

            // When
            viewModel.onAction(PlayerAction.OnNextClick)

            // Then
            assertThat(fakeAudioPlayer.state.value.currentSongIndex).isEqualTo(1)
        }

    @Test
    fun `previous click delegates to audio player`() =
        testWithViewModel(trackId = 2L) { viewModel ->
            // Given
            val album = anAlbumWithSongs(
                album = anAlbum(collectionId = 1L),
                songs = songs(2),
            )
            fakeRepository.emitAlbum(album)
            runCurrent()
            givenPlayerState(AudioPlayerState(currentSongIndex = 1))

            // When
            viewModel.onAction(PlayerAction.OnPreviousClick)

            // Then
            assertThat(fakeAudioPlayer.state.value.currentSongIndex).isEqualTo(0)
        }

    // endregion

    // region Seek

    @Test
    fun `seek delegates to audio player`() =
        testWithViewModel { viewModel ->
            // Given
            val album = anAlbumWithSongs(
                album = anAlbum(collectionId = 1L),
                songs = songs(1),
            )
            fakeRepository.emitAlbum(album)
            runCurrent()

            // When
            viewModel.onAction(PlayerAction.OnSeek(2000L))

            // Then
            assertThat(fakeAudioPlayer.state.value.currentPositionMs).isEqualTo(2000L)
        }

    // endregion

    // region Repeat

    @Test
    fun `repeat toggle delegates to audio player`() =
        testWithViewModel { viewModel ->
            // Given
            val album = anAlbumWithSongs(
                album = anAlbum(collectionId = 1L),
                songs = songs(1),
            )
            fakeRepository.emitAlbum(album)
            runCurrent()
            givenPlayerState(AudioPlayerState(isRepeatEnabled = false))

            // When
            viewModel.onAction(PlayerAction.OnRepeatToggle)

            // Then
            assertThat(fakeAudioPlayer.state.value.isRepeatEnabled).isTrue()

            // When
            viewModel.onAction(PlayerAction.OnRepeatToggle)

            // Then
            assertThat(fakeAudioPlayer.state.value.isRepeatEnabled).isFalse()
        }

    // endregion

    // region Song Restart

    @Test
    fun `when same song is re-selected with forceRestart true, it restarts to beginning`() =
        runTest(testDispatcher) {
            // Given: Song is already playing at 5000ms
            val song = aSong(trackId = 1L)
            val album = anAlbumWithSongs(songs = listOf(song))
            fakeRepository.emitAlbum(album)
            fakeAudioPlayer.prepare(listOf(song), 0, false)
            fakeAudioPlayer.seekTo(5000L)
            runCurrent()

            // When: Re-selected with forceRestart = true (simulates navigation to a new Player screen)
            val viewModel = createViewModel(trackId = 1L, forceRestart = true)
            fakeRepository.emitAlbum(album) // Trigger the flow in the new ViewModel
            runCurrent()

            // Then
            assertThat(fakeAudioPlayer.state.value.currentPositionMs).isEqualTo(0L)
            viewModel.viewModelScope.cancel()
        }

    @Test
    fun `when same song is opened without forceRestart, it resumes from current position`() =
        runTest(testDispatcher) {
            // Given: Song is already playing at 5000ms
            val song = aSong(trackId = 1L)
            val album = anAlbumWithSongs(songs = listOf(song))
            fakeRepository.emitAlbum(album)
            fakeAudioPlayer.prepare(listOf(song), 0, false)
            fakeAudioPlayer.seekTo(5000L)
            runCurrent()

            // When: Opened via notification (forceRestart = false)
            val viewModel = createViewModel(trackId = 1L, forceRestart = false)
            fakeRepository.emitAlbum(album)
            runCurrent()

            // Then
            assertThat(fakeAudioPlayer.state.value.currentPositionMs).isEqualTo(5000L)
            viewModel.viewModelScope.cancel()
        }

    @Test
    fun `when same song is re-selected while paused, it restarts and plays`() =
        runTest(testDispatcher) {
            // Given: Song is paused at 5000ms
            val song = aSong(trackId = 1L)
            val album = anAlbumWithSongs(songs = listOf(song))
            fakeRepository.emitAlbum(album)
            fakeAudioPlayer.prepare(listOf(song), 0, false)
            fakeAudioPlayer.seekTo(5000L)
            fakeAudioPlayer.pause()
            runCurrent()

            // When: Re-selected with forceRestart = true
            val viewModel = createViewModel(trackId = 1L, forceRestart = true)
            fakeRepository.emitAlbum(album)
            runCurrent()

            // Then
            assertThat(fakeAudioPlayer.state.value.currentPositionMs).isEqualTo(0L)
            assertThat(fakeAudioPlayer.state.value.isPlaying).isTrue()
            viewModel.viewModelScope.cancel()
        }

    // endregion

    // region Flow Update

    @Test
    fun `flow emits updated album reflects new song list`() =
        testWithViewModel(trackId = 1L) { viewModel ->
            // Given
            val initialAlbum = anAlbumWithSongs(
                album = anAlbum(collectionId = 1L),
                songs = songs(2),
            )
            val updatedAlbum = anAlbumWithSongs(
                album = anAlbum(collectionId = 1L),
                songs = songs(3),
            )

            // When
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
    fun `album flow update does not re prepare audio player`() =
        testWithViewModel(trackId = 1L) { viewModel ->
            // Given
            val initialAlbum = anAlbumWithSongs(
                album = anAlbum(collectionId = 1L),
                songs = songs(2),
            )
            val updatedAlbum = anAlbumWithSongs(
                album = anAlbum(collectionId = 1L),
                songs = songs(3),
            )
            fakeRepository.emitAlbum(initialAlbum)
            runCurrent()

            // When
            fakeRepository.emitAlbum(updatedAlbum)
            runCurrent()

            // Then
            assertThat(fakeAudioPlayer.preparedPlaylist).isEqualTo(initialAlbum.songs)
            assertThat(fakeAudioPlayer.preparedStartIndex).isEqualTo(0)
        }

    // endregion

    // region Smart Skip to Previous

    @Test
    fun `when skip to previous and song progress is above 3s, it restarts current song`() =
        testWithViewModel { viewModel ->
            // Given
            val album = anAlbumWithSongs(songs = songs(2))
            fakeRepository.emitAlbum(album)
            runCurrent()
            fakeAudioPlayer.updateState { copy(currentPositionMs = 5000L, currentSongIndex = 1) }
            runCurrent()

            // When
            viewModel.onAction(PlayerAction.OnPreviousClick)

            // Then
            assertThat(fakeAudioPlayer.state.value.currentPositionMs).isEqualTo(0L)
            assertThat(fakeAudioPlayer.state.value.currentSongIndex).isEqualTo(1)
        }

    @Test
    fun `when skip to previous and song progress is below 3s, it skips to previous track`() =
        testWithViewModel { viewModel ->
            // Given
            val album = anAlbumWithSongs(songs = songs(2))
            fakeRepository.emitAlbum(album)
            runCurrent()
            fakeAudioPlayer.updateState { copy(currentPositionMs = 1000L, currentSongIndex = 1) }
            runCurrent()

            // When
            viewModel.onAction(PlayerAction.OnPreviousClick)

            // Then
            assertThat(fakeAudioPlayer.state.value.currentSongIndex).isEqualTo(0)
        }

    // endregion

    // region More Options Bottom Sheet

    @Test
    fun `more options click shows bottom sheet`() =
        testWithViewModel { viewModel ->
            // When
            viewModel.onAction(PlayerAction.OnMoreOptionsClick)

            // Then
            assertThat(viewModel.state.value.isMoreOptionsVisible).isTrue()
        }

    @Test
    fun `dismiss bottom sheet hides it`() =
        testWithViewModel { viewModel ->
            // Given
            viewModel.onAction(PlayerAction.OnMoreOptionsClick)
            assertThat(viewModel.state.value.isMoreOptionsVisible).isTrue()

            // When
            viewModel.onAction(PlayerAction.OnDismissBottomSheet)

            // Then
            assertThat(viewModel.state.value.isMoreOptionsVisible).isFalse()
        }

    // endregion
}
