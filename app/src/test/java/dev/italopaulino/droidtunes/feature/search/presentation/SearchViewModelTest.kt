package dev.italopaulino.droidtunes.feature.search.presentation

import app.cash.turbine.test
import assertk.assertThat
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isNotEmpty
import assertk.assertions.isTrue
import dev.italopaulino.droidtunes.R
import dev.italopaulino.droidtunes.core.domain.DataError
import dev.italopaulino.droidtunes.core.domain.Result
import dev.italopaulino.droidtunes.core.domain.pagination.PaginatedData
import dev.italopaulino.droidtunes.core.presentation.UiText
import dev.italopaulino.droidtunes.feature.search.domain.model.Song
import dev.italopaulino.droidtunes.feature.search.domain.repository.SongRepository
import dev.italopaulino.droidtunes.feature.search.domain.usecase.SearchSongsUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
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
class SearchViewModelTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var fakeRepository: FakeSongRepository
    private lateinit var useCase: SearchSongsUseCase
    private lateinit var viewModel: SearchViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        fakeRepository = FakeSongRepository()
        useCase = SearchSongsUseCase(fakeRepository)
        viewModel = SearchViewModel(useCase, fakeRepository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createSongs(count: Int): List<Song> =
        (1..count).map {
            Song(
                trackId = it.toLong(),
                trackName = "Song $it",
                artistName = "Artist",
                collectionName = "Album",
                artworkUrlSmall = "url",
                artworkUrlLarge = "url600",
                previewUrl = "preview",
                trackTimeMillis = 100,
            )
        }

    // region Init & Initial State

    @Test
    fun `initial state has search inactive and empty songs`() =
        runTest {
            viewModel.state.test {
                val state = awaitItem()
                assertThat(state).isEqualTo(
                    SearchState(
                        isSearchActive = false,
                        isLoading = false,
                        error = null,
                    ),
                )
            }
        }

    @Test
    fun `recently played is collected on init`() =
        runTest {
            val songs = createSongs(5)
            fakeRepository.recentlyPlayedFlow.value = songs

            viewModel.state.test {
                val state = awaitItem()
                assertThat(state.recentlyPlayed.size).isEqualTo(5)
            }
        }

    // endregion

    // region Search Activation

    @Test
    fun `on search icon click activates search`() =
        runTest {
            viewModel.onAction(SearchAction.OnSearchIconClick)

            viewModel.state.test {
                val state = awaitItem()
                assertThat(state.isSearchActive).isTrue()
            }
        }

    // endregion

    // region Query Change & Debounce

    @Test
    fun `query change with debounce triggers search`() =
        runTest {
            fakeRepository.searchResult = Result.Success(
                PaginatedData(
                    items = createSongs(20),
                    totalAvailable = 20,
                ),
            )

            viewModel.onAction(SearchAction.OnQueryChange("query"))

            viewModel.state.test {
                assertThat(awaitItem().isLoading).isFalse()
                advanceTimeBy(350)
                val finalState = awaitItem()
                assertThat(finalState.songs.size).isEqualTo(20)
                assertThat(finalState.isLoading).isFalse()
            }
        }

    @Test
    fun `search success populates songs and hasMorePages`() =
        runTest {
            fakeRepository.searchResult = Result.Success(
                PaginatedData(
                    items = createSongs(50),
                    totalAvailable = 50,
                ),
            )

            viewModel.onAction(SearchAction.OnQueryChange("query"))
            advanceTimeBy(350)

            viewModel.state.test {
                val state = awaitItem()
                assertThat(state.songs.size).isEqualTo(20)
                assertThat(state.hasMorePages).isTrue()
                assertThat(state.isEmptyState).isFalse()
            }
        }

    @Test
    fun `search empty results shows empty state`() =
        runTest {
            fakeRepository.searchResult = Result.Success(
                PaginatedData(emptyList(), 0),
            )

            viewModel.onAction(SearchAction.OnQueryChange("query"))
            advanceTimeBy(350)

            viewModel.state.test {
                val state = awaitItem()
                assertThat(state.songs).isEmpty()
                assertThat(state.isEmptyState).isTrue()
            }
        }

    @Test
    fun `search error emits snackbar event`() =
        runTest {
            fakeRepository.searchResult = Result.Error(DataError.Network.SERVER_ERROR)

            viewModel.onAction(SearchAction.OnQueryChange("query"))
            advanceTimeBy(350)

            val event = viewModel.events.first()
            val snackbar = event as SearchEvent.ShowSnackbar
            val message = snackbar.message as UiText.StringResource
            assertThat(message.id).isEqualTo(R.string.error_server)
        }

    // endregion

    // region Load More

    @Test
    fun `load more appends results`() =
        runTest {
            fakeRepository.searchResult = Result.Success(
                PaginatedData(
                    items = createSongs(50),
                    totalAvailable = 50,
                ),
            )

            viewModel.onAction(SearchAction.OnQueryChange("query"))
            advanceTimeBy(350)

            viewModel.onAction(SearchAction.OnLoadMore)

            viewModel.state.test {
                val state = awaitItem()
                assertThat(state.songs.size).isEqualTo(40)
                assertThat(state.hasMorePages).isTrue()
                assertThat(state.isLoadingMore).isFalse()
            }
        }

    @Test
    fun `load more error emits snackbar and keeps previous list`() =
        runTest {
            fakeRepository.searchResult = Result.Success(
                PaginatedData(
                    items = createSongs(50),
                    totalAvailable = 50,
                ),
            )

            viewModel.onAction(SearchAction.OnQueryChange("query"))
            advanceTimeBy(350)

            fakeRepository.searchResult = Result.Error(DataError.Network.NO_INTERNET)

            viewModel.onAction(SearchAction.OnLoadMore)
            advanceTimeBy(350)

            val event = viewModel.events.first()
            val snackbar = event as SearchEvent.ShowSnackbar
            val message = snackbar.message as UiText.StringResource
            assertThat(message.id).isEqualTo(R.string.error_no_internet)

            viewModel.state.test {
                val state = awaitItem()
                assertThat(state.songs.size).isEqualTo(20)
            }
        }

    @Test
    fun `refresh reloads from offset zero`() =
        runTest {
            fakeRepository.searchResult = Result.Success(
                PaginatedData(
                    items = createSongs(20),
                    totalAvailable = 20,
                ),
            )

            viewModel.onAction(SearchAction.OnQueryChange("query"))
            advanceTimeBy(350)

            fakeRepository.searchResult = Result.Success(
                PaginatedData(
                    items = createSongs(25),
                    totalAvailable = 25,
                ),
            )

            viewModel.onAction(SearchAction.OnRefresh)

            viewModel.state.test {
                val state = awaitItem()
                assertThat(state.songs.size).isEqualTo(20)
                assertThat(state.hasMorePages).isTrue()
            }
        }

    @Test
    fun `clear query resets state`() =
        runTest {
            fakeRepository.searchResult = Result.Success(
                PaginatedData(
                    items = createSongs(20),
                    totalAvailable = 20,
                ),
            )

            viewModel.onAction(SearchAction.OnQueryChange("query"))
            advanceTimeBy(350)

            viewModel.onAction(SearchAction.OnClearQueryClick)

            viewModel.state.test {
                val state = awaitItem()
                assertThat(state).isEqualTo(SearchState())
            }
        }

    @Test
    fun `blank query clears results and shows recently played`() =
        runTest {
            fakeRepository.searchResult = Result.Success(
                PaginatedData(
                    items = createSongs(20),
                    totalAvailable = 20,
                ),
            )

            viewModel.onAction(SearchAction.OnQueryChange("query"))
            advanceTimeBy(350)

            viewModel.onAction(SearchAction.OnQueryChange(""))

            viewModel.state.test {
                val state = awaitItem()
                assertThat(state.songs).isEmpty()
                assertThat(state.isLoading).isFalse()
            }
        }

    @Test
    fun `rapid query changes cancel previous search`() =
        runTest {
            fakeRepository.searchResult = Result.Success(
                PaginatedData(
                    items = createSongs(20),
                    totalAvailable = 20,
                ),
            )

            viewModel.onAction(SearchAction.OnQueryChange("a"))
            viewModel.onAction(SearchAction.OnQueryChange("ab"))
            viewModel.onAction(SearchAction.OnQueryChange("abc"))
            advanceTimeBy(350)

            viewModel.state.test {
                val state = awaitItem()
                assertThat(state.query).isEqualTo("abc")
                assertThat(state.songs).isNotEmpty()
            }
        }

    @Test
    fun `refresh cancels pending debounced search`() =
        runTest {
            fakeRepository.searchResult = Result.Success(
                PaginatedData(
                    items = listOf(
                        Song(1, "First", "Artist", "Album", "url", "url600", "preview", 100),
                    ),
                    totalAvailable = 1,
                ),
            )

            viewModel.onAction(SearchAction.OnQueryChange("query"))
            advanceTimeBy(100)

            fakeRepository.searchResult = Result.Success(
                PaginatedData(
                    items = listOf(
                        Song(2, "Refreshed", "Artist", "Album", "url", "url600", "preview", 100),
                    ),
                    totalAvailable = 1,
                ),
            )

            viewModel.onAction(SearchAction.OnRefresh)
            advanceTimeBy(350)

            viewModel.state.test {
                val state = awaitItem()
                assertThat(state.songs.first().trackName).isEqualTo("Refreshed")
                assertThat(fakeRepository.searchCallCount).isEqualTo(1)
            }
        }

    @Test
    fun `load more does not trigger when search job is active`() =
        runTest {
            fakeRepository.searchResult = Result.Success(
                PaginatedData(
                    items = createSongs(50),
                    totalAvailable = 50,
                ),
            )

            viewModel.onAction(SearchAction.OnQueryChange("query"))
            advanceTimeBy(100)

            viewModel.onAction(SearchAction.OnLoadMore)

            advanceTimeBy(300)

            viewModel.state.test {
                val state = awaitItem()
                assertThat(state.songs.size).isEqualTo(20)
                assertThat(state.isLoadingMore).isFalse()
            }
        }

    // endregion

    // region Refresh

    @Test
    fun `search icon click when already active is no-op`() =
        runTest {
            viewModel.onAction(SearchAction.OnSearchIconClick)
            viewModel.state.test {
                val firstState = awaitItem()
                assertThat(firstState.isSearchActive).isTrue()
            }

            viewModel.onAction(SearchAction.OnSearchIconClick)

            viewModel.state.test {
                val secondState = awaitItem()
                assertThat(secondState.isSearchActive).isTrue()
            }
        }

    @Test
    fun `search success on last page sets hasMorePages to false`() =
        runTest {
            fakeRepository.searchResult = Result.Success(
                PaginatedData(
                    items = createSongs(10),
                    totalAvailable = 10,
                ),
            )

            viewModel.onAction(SearchAction.OnQueryChange("query"))
            advanceTimeBy(350)

            viewModel.state.test {
                val state = awaitItem()
                assertThat(state.songs.size).isEqualTo(10)
                assertThat(state.hasMorePages).isFalse()
            }
        }

    @Test
    fun `refresh error emits snackbar and keeps previous list`() =
        runTest {
            fakeRepository.searchResult = Result.Success(
                PaginatedData(
                    items = createSongs(20),
                    totalAvailable = 20,
                ),
            )

            viewModel.onAction(SearchAction.OnQueryChange("query"))
            advanceTimeBy(350)

            fakeRepository.searchResult = Result.Error(DataError.Network.SERVER_ERROR)

            viewModel.onAction(SearchAction.OnRefresh)
            advanceTimeBy(350)

            val event = viewModel.events.first()
            val snackbar = event as SearchEvent.ShowSnackbar
            val message = snackbar.message as UiText.StringResource
            assertThat(message.id).isEqualTo(R.string.error_server)

            viewModel.state.test {
                val state = awaitItem()
                assertThat(state.songs.size).isEqualTo(20)
            }
        }

    @Test
    fun `refresh does not trigger when query is blank`() =
        runTest {
            fakeRepository.searchResult = Result.Success(
                PaginatedData(
                    items = createSongs(20),
                    totalAvailable = 20,
                ),
            )

            viewModel.onAction(SearchAction.OnRefresh)
            advanceTimeBy(350)

            viewModel.state.test {
                val state = awaitItem()
                assertThat(state.songs).isEmpty()
                assertThat(fakeRepository.searchCallCount).isEqualTo(0)
            }
        }

    // endregion

    // region Clear & Reset

    @Test
    fun `load more does not trigger when hasMorePages is false`() =
        runTest {
            fakeRepository.searchResult = Result.Success(
                PaginatedData(
                    items = createSongs(10),
                    totalAvailable = 10,
                ),
            )

            viewModel.onAction(SearchAction.OnQueryChange("query"))
            advanceTimeBy(350)

            viewModel.onAction(SearchAction.OnLoadMore)

            viewModel.state.test {
                val state = awaitItem()
                assertThat(state.songs.size).isEqualTo(10)
                assertThat(state.isLoadingMore).isFalse()
            }
        }

    @Test
    fun `load more does not trigger when query is blank`() =
        runTest {
            fakeRepository.searchResult = Result.Success(
                PaginatedData(
                    items = createSongs(50),
                    totalAvailable = 50,
                ),
            )

            viewModel.onAction(SearchAction.OnQueryChange("query"))
            advanceTimeBy(350)

            viewModel.onAction(SearchAction.OnClearQueryClick)

            viewModel.onAction(SearchAction.OnLoadMore)

            viewModel.state.test {
                val state = awaitItem()
                assertThat(state.songs).isEmpty()
                assertThat(state.isLoadingMore).isFalse()
            }
        }

    @Test
    fun `load more does not trigger after empty state`() =
        runTest {
            fakeRepository.searchResult = Result.Success(
                PaginatedData(emptyList(), 0),
            )

            viewModel.onAction(SearchAction.OnQueryChange("query"))
            advanceTimeBy(350)

            viewModel.onAction(SearchAction.OnLoadMore)

            viewModel.state.test {
                val state = awaitItem()
                assertThat(state.songs).isEmpty()
                assertThat(state.isEmptyState).isTrue()
                assertThat(state.isLoadingMore).isFalse()
            }
        }

    @Test
    fun `clear query click without active search is no-op`() =
        runTest {
            viewModel.onAction(SearchAction.OnClearQueryClick)

            viewModel.state.test {
                val state = awaitItem()
                assertThat(state).isEqualTo(SearchState())
            }
        }

    // endregion

    // region More Options Bottom Sheet

    @Test
    fun `on more options click sets selected song`() =
        runTest {
            val song = Song(1, "Song", "Artist", "Album", "url", "url600", "preview", 100)

            viewModel.onAction(SearchAction.OnMoreOptionsClick(song))

            viewModel.state.test {
                val state = awaitItem()
                assertThat(state.selectedSong).isEqualTo(song)
            }
        }

    @Test
    fun `on dismiss bottom sheet clears selected song`() =
        runTest {
            val song = Song(1, "Song", "Artist", "Album", "url", "url600", "preview", 100)
            viewModel.onAction(SearchAction.OnMoreOptionsClick(song))

            viewModel.onAction(SearchAction.OnDismissBottomSheet)

            viewModel.state.test {
                val state = awaitItem()
                assertThat(state.selectedSong).isEqualTo(null)
            }
        }

    // endregion
}

private class FakeSongRepository : SongRepository {
    var searchResult: Result<PaginatedData<Song>, DataError> =
        Result.Success(PaginatedData(emptyList(), 0))
    val recentlyPlayedFlow = MutableStateFlow<List<Song>>(emptyList())
    var searchCallCount = 0

    override suspend fun searchSongs(
        query: String,
        limit: Int,
    ): Result<PaginatedData<Song>, DataError> {
        searchCallCount++
        return searchResult
    }

    override fun getRecentlyPlayed(): Flow<List<Song>> = recentlyPlayedFlow
}
