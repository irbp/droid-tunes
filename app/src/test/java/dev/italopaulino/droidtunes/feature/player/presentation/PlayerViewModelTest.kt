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
import dev.italopaulino.droidtunes.feature.player.domain.AudioPlayerState
import dev.italopaulino.droidtunes.feature.player.domain.usecase.GetPlayerPlaylistUseCase
import dev.italopaulino.droidtunes.feature.player.testing.fakes.FakeAudioPlayer
import dev.italopaulino.droidtunes.feature.search.domain.usecase.MarkSongAsPlayedUseCase
import dev.italopaulino.droidtunes.feature.search.testing.fakes.FakeSongRepository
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
    private lateinit var markSongAsPlayedUseCase: MarkSongAsPlayedUseCase
    private lateinit var getPlayerPlaylistUseCase: GetPlayerPlaylistUseCase

    @Before
    fun setUp() {
        testDispatcher = UnconfinedTestDispatcher()
        Dispatchers.setMain(testDispatcher)
        fakeAudioPlayer = FakeAudioPlayer()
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
            audioPlayer = fakeAudioPlayer,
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
        testWithViewModel { viewModel ->
            val state = viewModel.state.value
            assertThat(state.isLoading).isTrue()
            assertThat(state.albumWithSongs).isNull()
        }

    // endregion

    // region No Album (single song)

    @Test
    fun `song without album loads as single item playlist`() =
        runTest(testDispatcher) {
            val viewModel = PlayerViewModel(
                audioPlayer = fakeAudioPlayer,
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
            }

            assertThat(fakeAudioPlayer.preparedPlaylist).isEqualTo(listOf(song))
            assertThat(fakeAudioPlayer.preparedStartIndex).isEqualTo(0)

            viewModel.viewModelScope.cancel()
        }

    @Test
    fun `null song without album shows empty state`() =
        runTest(testDispatcher) {
            val viewModel = PlayerViewModel(
                audioPlayer = fakeAudioPlayer,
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
    fun `album loaded prepares audio player with correct index`() =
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

                val playerState = awaitItem()
                assertThat(playerState.currentSongIndex).isEqualTo(1)
            }

            assertThat(fakeAudioPlayer.preparedPlaylist).isEqualTo(album.songs)
            assertThat(fakeAudioPlayer.preparedStartIndex).isEqualTo(1)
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
                assertThat(state.isLoading).isFalse()
            }

            assertThat(fakeAudioPlayer.preparedStartIndex).isEqualTo(0)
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

    // region AudioPlayer State Mapping

    @Test
    fun `audio player state is reflected in view model state`() =
        testWithViewModel { viewModel ->
            val album = anAlbumWithSongs(
                album = anAlbum(collectionId = 1L),
                songs = songs(2),
            )

            fakeRepository.emitAlbum(album)
            runCurrent()

            fakeAudioPlayer.emitState(
                AudioPlayerState(
                    isPlaying = true,
                    currentPositionMs = 3000L,
                    durationMs = 25000L,
                    currentSongIndex = 1,
                    isRepeatEnabled = true,
                    isLoading = false,
                ),
            )
            runCurrent()

            val state = viewModel.state.value
            assertThat(state.isPlaying).isTrue()
            assertThat(state.currentPositionMs).isEqualTo(3000L)
            assertThat(state.durationMs).isEqualTo(25000L)
            assertThat(state.currentSongIndex).isEqualTo(1)
            assertThat(state.isRepeatEnabled).isTrue()
        }

    // endregion

    // region Play / Pause

    @Test
    fun `play pause click delegates to audio player`() =
        testWithViewModel { viewModel ->
            val album = anAlbumWithSongs(
                album = anAlbum(collectionId = 1L),
                songs = songs(1),
            )

            fakeRepository.emitAlbum(album)
            runCurrent()

            fakeAudioPlayer.emitState(AudioPlayerState(isPlaying = true))
            runCurrent()

            viewModel.onAction(PlayerAction.OnPlayPauseClick)
            assertThat(fakeAudioPlayer.state.value.isPlaying).isFalse()

            viewModel.onAction(PlayerAction.OnPlayPauseClick)
            assertThat(fakeAudioPlayer.state.value.isPlaying).isTrue()
        }

    // endregion

    // region Next / Previous

    @Test
    fun `next click delegates to audio player`() =
        testWithViewModel(trackId = 1L) { viewModel ->
            val album = anAlbumWithSongs(
                album = anAlbum(collectionId = 1L),
                songs = songs(2),
            )

            fakeRepository.emitAlbum(album)
            runCurrent()

            fakeAudioPlayer.emitState(AudioPlayerState(currentSongIndex = 0))
            runCurrent()

            viewModel.onAction(PlayerAction.OnNextClick)
            assertThat(fakeAudioPlayer.state.value.currentSongIndex).isEqualTo(1)
        }

    @Test
    fun `previous click delegates to audio player`() =
        testWithViewModel(trackId = 2L) { viewModel ->
            val album = anAlbumWithSongs(
                album = anAlbum(collectionId = 1L),
                songs = songs(2),
            )

            fakeRepository.emitAlbum(album)
            runCurrent()

            fakeAudioPlayer.emitState(AudioPlayerState(currentSongIndex = 1))
            runCurrent()

            viewModel.onAction(PlayerAction.OnPreviousClick)
            assertThat(fakeAudioPlayer.state.value.currentSongIndex).isEqualTo(0)
        }

    // endregion

    // region Seek

    @Test
    fun `seek delegates to audio player`() =
        testWithViewModel { viewModel ->
            val album = anAlbumWithSongs(
                album = anAlbum(collectionId = 1L),
                songs = songs(1),
            )

            fakeRepository.emitAlbum(album)
            runCurrent()

            viewModel.onAction(PlayerAction.OnSeek(2000L))
            assertThat(fakeAudioPlayer.state.value.currentPositionMs).isEqualTo(2000L)
        }

    // endregion

    // region Repeat

    @Test
    fun `repeat toggle delegates to audio player`() =
        testWithViewModel { viewModel ->
            val album = anAlbumWithSongs(
                album = anAlbum(collectionId = 1L),
                songs = songs(1),
            )

            fakeRepository.emitAlbum(album)
            runCurrent()

            fakeAudioPlayer.emitState(AudioPlayerState(isRepeatEnabled = false))
            runCurrent()

            viewModel.onAction(PlayerAction.OnRepeatToggle)
            assertThat(fakeAudioPlayer.state.value.isRepeatEnabled).isTrue()

            viewModel.onAction(PlayerAction.OnRepeatToggle)
            assertThat(fakeAudioPlayer.state.value.isRepeatEnabled).isFalse()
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

            fakeRepository.emitAlbum(album)
            runCurrent()

            assertThat(fakeSongRepository.markedTrackIds).contains(1L)
        }

    @Test
    fun `audio player song index change marks new track as played`() =
        testWithViewModel(trackId = 1L) { viewModel ->
            val album = anAlbumWithSongs(
                album = anAlbum(collectionId = 1L),
                songs = songs(2),
            )

            fakeRepository.emitAlbum(album)
            runCurrent()

            fakeSongRepository.markedTrackIds.clear()
            fakeAudioPlayer.emitState(AudioPlayerState(currentSongIndex = 1))
            runCurrent()

            assertThat(fakeSongRepository.markedTrackIds).contains(2L)
        }

    @Test
    fun `same song index does not mark again`() =
        testWithViewModel(trackId = 1L) { viewModel ->
            val album = anAlbumWithSongs(
                album = anAlbum(collectionId = 1L),
                songs = songs(1),
            )

            fakeRepository.emitAlbum(album)
            runCurrent()

            fakeSongRepository.markedTrackIds.clear()
            fakeAudioPlayer.emitState(AudioPlayerState(currentPositionMs = 1000L))
            runCurrent()

            assertThat(fakeSongRepository.markedTrackIds).isEmpty()
        }

    // endregion

    // region Lifecycle

    @Test
    fun `onCleared releases audio player`() =
        runTest(testDispatcher) {
            val viewModel = PlayerViewModel(
                audioPlayer = fakeAudioPlayer,
                getPlayerPlaylistUseCase = getPlayerPlaylistUseCase,
                markSongAsPlayedUseCase = markSongAsPlayedUseCase,
                savedStateHandle = createSavedStateHandle(),
            )
            val store = androidx.lifecycle.ViewModelStore()
            store.put("vm", viewModel)

            assertThat(fakeAudioPlayer.wasReleased).isFalse()
            store.clear()
            assertThat(fakeAudioPlayer.wasReleased).isTrue()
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
    fun `album flow update does not re prepare audio player`() =
        testWithViewModel(trackId = 1L) { viewModel ->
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

            fakeRepository.emitAlbum(updatedAlbum)
            runCurrent()

            assertThat(fakeAudioPlayer.preparedPlaylist).isEqualTo(initialAlbum.songs)
            assertThat(fakeAudioPlayer.preparedStartIndex).isEqualTo(0)
        }

    // endregion
}
