package dev.italopaulino.droidtunes.feature.songs.presentation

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
import dev.italopaulino.droidtunes.core.testing.fixtures.aPaginatedSongsError
import dev.italopaulino.droidtunes.core.testing.fixtures.aPaginatedSongsResult
import dev.italopaulino.droidtunes.core.testing.fixtures.aSong
import dev.italopaulino.droidtunes.core.testing.fixtures.anEmptyPaginatedResult
import dev.italopaulino.droidtunes.core.testing.fixtures.songs
import dev.italopaulino.droidtunes.feature.songs.domain.usecase.GetRecentlyPlayedUseCase
import dev.italopaulino.droidtunes.feature.songs.domain.usecase.SearchSongsUseCase
import dev.italopaulino.droidtunes.feature.songs.testing.fakes.FakeSongRepository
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
class SongsViewModelTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var fakeRepository: FakeSongRepository
    private lateinit var searchSongsUseCase: SearchSongsUseCase
    private lateinit var getRecentlyPlayedUseCase: GetRecentlyPlayedUseCase
    private lateinit var viewModel: SongsViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        fakeRepository = FakeSongRepository()
        searchSongsUseCase = SearchSongsUseCase(fakeRepository)
        getRecentlyPlayedUseCase = GetRecentlyPlayedUseCase(fakeRepository)
        viewModel = SongsViewModel(searchSongsUseCase, getRecentlyPlayedUseCase)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun givenSearchReturns(
        count: Int,
        total: Int = count,
    ) {
        fakeRepository.searchResult = aPaginatedSongsResult(count = count, total = total)
    }

    private fun givenSearchFails(error: DataError.Network = DataError.Network.SERVER_ERROR) {
        fakeRepository.searchResult = aPaginatedSongsError(error)
    }

    private fun givenRecentlyPlayed(count: Int) {
        fakeRepository.recentlyPlayedFlow.value = songs(count)
    }

    // region Init & Initial State

    @Test
    fun `initial state has search inactive and empty songs`() =
        runTest {
            // Given / When / Then
            viewModel.state.test {
                val state = awaitItem()
                assertThat(state.isSearchActive).isFalse()
                assertThat(state.isLoading).isFalse()
                assertThat(state.songs).isEmpty()
                assertThat(state.error).isEqualTo(null)
            }
        }

    @Test
    fun `recently played is collected on init`() =
        runTest {
            // Given
            givenRecentlyPlayed(5)

            // When / Then
            viewModel.state.test {
                val state = awaitItem()
                assertThat(state.recentlyPlayed.size).isEqualTo(5)
            }
        }

    @Test
    fun `recently played is empty on init when no songs played`() =
        runTest {
            // Given
            fakeRepository.recentlyPlayedFlow.value = emptyList()

            // When / Then
            viewModel.state.test {
                val state = awaitItem()
                assertThat(state.recentlyPlayed).isEmpty()
                assertThat(state.isSearchActive).isFalse()
            }
        }

    // endregion

    // region Search Activation

    @Test
    fun `on search icon click activates search`() =
        runTest {
            // When
            viewModel.onAction(SongsAction.OnSearchIconClick)

            // Then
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
            // Given
            givenSearchReturns(count = 20, total = 20)

            // When
            viewModel.onAction(SongsAction.OnQueryChange("query"))

            // Then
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
            // Given
            givenSearchReturns(count = 50, total = 50)

            // When
            viewModel.onAction(SongsAction.OnQueryChange("query"))
            advanceTimeBy(350)

            // Then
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
            // Given
            fakeRepository.searchResult = anEmptyPaginatedResult()

            // When
            viewModel.onAction(SongsAction.OnQueryChange("query"))
            advanceTimeBy(350)

            // Then
            viewModel.state.test {
                val state = awaitItem()
                assertThat(state.songs).isEmpty()
                assertThat(state.isEmptyState).isTrue()
            }
        }

    @Test
    fun `search initial error shows offline placeholder`() =
        runTest {
            // Given
            givenSearchFails(DataError.Network.SERVER_ERROR)

            // When
            viewModel.onAction(SongsAction.OnQueryChange("query"))
            advanceTimeBy(350)

            // Then
            viewModel.state.test {
                val state = awaitItem()
                assertThat(state.isNetworkErrorPlaceholder).isTrue()
                assertThat(state.hasMorePages).isFalse()
            }
        }

    @Test
    fun `search success after error clears offline placeholder`() =
        runTest {
            // Given
            givenSearchFails(DataError.Network.SERVER_ERROR)
            viewModel.onAction(SongsAction.OnQueryChange("query"))
            advanceTimeBy(350)
            givenSearchReturns(count = 20, total = 20)

            // When
            viewModel.onAction(SongsAction.OnQueryChange("new query"))
            advanceTimeBy(350)

            // Then
            viewModel.state.test {
                val state = awaitItem()
                assertThat(state.isNetworkErrorPlaceholder).isFalse()
                assertThat(state.songs).isNotEmpty()
            }
        }

    // endregion

    // region Load More

    @Test
    fun `load more appends results`() =
        runTest {
            // Given
            givenSearchReturns(count = 50, total = 50)

            // When
            viewModel.onAction(SongsAction.OnQueryChange("query"))
            advanceTimeBy(350)
            viewModel.onAction(SongsAction.OnLoadMore)

            // Then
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
            // Given
            givenSearchReturns(count = 50, total = 50)
            viewModel.onAction(SongsAction.OnQueryChange("query"))
            advanceTimeBy(350)
            givenSearchFails(DataError.Network.NO_INTERNET)

            // When
            viewModel.onAction(SongsAction.OnLoadMore)
            advanceTimeBy(350)

            // Then
            val event = viewModel.events.first()
            val snackbar = event as SongsEvent.ShowSnackbar
            val message = snackbar.message as UiText.StringResource
            assertThat(message.id).isEqualTo(R.string.error_no_internet)

            viewModel.state.test {
                val state = awaitItem()
                assertThat(state.songs.size).isEqualTo(20)
                assertThat(state.hasMorePages).isFalse()
                assertThat(state.isNetworkErrorPlaceholder).isFalse()
            }
        }

    @Test
    fun `refresh reloads from offset zero`() =
        runTest {
            // Given
            givenSearchReturns(count = 20, total = 20)
            viewModel.onAction(SongsAction.OnQueryChange("query"))
            advanceTimeBy(350)
            givenSearchReturns(count = 25, total = 25)

            // When
            viewModel.onAction(SongsAction.OnRefresh)

            // Then
            viewModel.state.test {
                val state = awaitItem()
                assertThat(state.songs.size).isEqualTo(20)
                assertThat(state.hasMorePages).isTrue()
            }
        }

    @Test
    fun `clear query with text keeps search active and resets state`() =
        runTest {
            // Given
            givenSearchReturns(count = 20, total = 20)
            viewModel.onAction(SongsAction.OnQueryChange("query"))
            advanceTimeBy(350)

            // When
            viewModel.onAction(SongsAction.OnClearQueryClick)

            // Then
            viewModel.state.test {
                val state = awaitItem()
                assertThat(state.query).isEmpty()
                assertThat(state.isSearchActive).isTrue()
                assertThat(state.songs).isEmpty()
                assertThat(state.hasMorePages).isFalse()
                assertThat(state.isLoading).isFalse()
                assertThat(state.isLoadingMore).isFalse()
                assertThat(state.isEmptyState).isFalse()
                assertThat(state.error).isEqualTo(null)
            }
        }

    @Test
    fun `clear query when empty closes search and resets state`() =
        runTest {
            // Given
            viewModel.onAction(SongsAction.OnSearchIconClick)

            // When
            viewModel.onAction(SongsAction.OnClearQueryClick)

            // Then
            viewModel.state.test {
                val state = awaitItem()
                assertThat(state.query).isEmpty()
                assertThat(state.isSearchActive).isFalse()
                assertThat(state.songs).isEmpty()
                assertThat(state.hasMorePages).isFalse()
                assertThat(state.isLoading).isFalse()
                assertThat(state.isLoadingMore).isFalse()
                assertThat(state.isEmptyState).isFalse()
                assertThat(state.error).isEqualTo(null)
            }
        }

    @Test
    fun `blank query clears results and shows recently played`() =
        runTest {
            // Given
            givenSearchReturns(count = 20, total = 20)
            viewModel.onAction(SongsAction.OnQueryChange("query"))
            advanceTimeBy(350)

            // When
            viewModel.onAction(SongsAction.OnQueryChange(""))

            // Then
            viewModel.state.test {
                val state = awaitItem()
                assertThat(state.songs).isEmpty()
                assertThat(state.isLoading).isFalse()
            }
        }

    @Test
    fun `rapid query changes cancel previous search`() =
        runTest {
            // Given
            givenSearchReturns(count = 20, total = 20)

            // When
            viewModel.onAction(SongsAction.OnQueryChange("a"))
            viewModel.onAction(SongsAction.OnQueryChange("ab"))
            viewModel.onAction(SongsAction.OnQueryChange("abc"))
            advanceTimeBy(350)

            // Then
            viewModel.state.test {
                val state = awaitItem()
                assertThat(state.query).isEqualTo("abc")
                assertThat(state.songs).isNotEmpty()
            }
        }

    @Test
    fun `refresh cancels pending debounced search`() =
        runTest {
            // Given
            givenSearchReturns(
                count = 1,
                total = 1,
            )
            viewModel.onAction(SongsAction.OnQueryChange("query"))
            advanceTimeBy(100)
            fakeRepository.searchResult = Result.Success(
                PaginatedData(
                    items = listOf(aSong(trackId = 2, trackName = "Refreshed")),
                    totalAvailable = 1,
                ),
            )

            // When
            viewModel.onAction(SongsAction.OnRefresh)
            advanceTimeBy(350)

            // Then
            viewModel.state.test {
                val state = awaitItem()
                assertThat(state.songs.first().trackName).isEqualTo("Refreshed")
                assertThat(fakeRepository.searchCallCount).isEqualTo(1)
            }
        }

    @Test
    fun `load more does not trigger when search job is active`() =
        runTest {
            // Given
            givenSearchReturns(count = 50, total = 50)
            viewModel.onAction(SongsAction.OnQueryChange("query"))
            advanceTimeBy(100)

            // When
            viewModel.onAction(SongsAction.OnLoadMore)
            advanceTimeBy(300)

            // Then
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
            // Given
            viewModel.onAction(SongsAction.OnSearchIconClick)

            // When / Then
            viewModel.state.test {
                val firstState = awaitItem()
                assertThat(firstState.isSearchActive).isTrue()
            }

            // When
            viewModel.onAction(SongsAction.OnSearchIconClick)

            // Then
            viewModel.state.test {
                val secondState = awaitItem()
                assertThat(secondState.isSearchActive).isTrue()
            }
        }

    @Test
    fun `search success on last page sets hasMorePages to false`() =
        runTest {
            // Given
            givenSearchReturns(count = 10, total = 10)

            // When
            viewModel.onAction(SongsAction.OnQueryChange("query"))
            advanceTimeBy(350)

            // Then
            viewModel.state.test {
                val state = awaitItem()
                assertThat(state.songs.size).isEqualTo(10)
                assertThat(state.hasMorePages).isFalse()
            }
        }

    @Test
    fun `refresh error shows offline placeholder`() =
        runTest {
            // Given
            givenSearchReturns(count = 20, total = 20)
            viewModel.onAction(SongsAction.OnQueryChange("query"))
            advanceTimeBy(350)
            givenSearchFails(DataError.Network.SERVER_ERROR)

            // When
            viewModel.onAction(SongsAction.OnRefresh)
            advanceTimeBy(350)

            // Then
            viewModel.state.test {
                val state = awaitItem()
                assertThat(state.songs.size).isEqualTo(20)
                assertThat(state.isNetworkErrorPlaceholder).isTrue()
                assertThat(state.hasMorePages).isFalse()
            }
        }

    @Test
    fun `refresh does not trigger when query is blank`() =
        runTest {
            // Given
            givenSearchReturns(count = 20, total = 20)

            // When
            viewModel.onAction(SongsAction.OnRefresh)
            advanceTimeBy(350)

            // Then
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
            // Given
            givenSearchReturns(count = 10, total = 10)
            viewModel.onAction(SongsAction.OnQueryChange("query"))
            advanceTimeBy(350)

            // When
            viewModel.onAction(SongsAction.OnLoadMore)

            // Then
            viewModel.state.test {
                val state = awaitItem()
                assertThat(state.songs.size).isEqualTo(10)
                assertThat(state.isLoadingMore).isFalse()
            }
        }

    @Test
    fun `load more does not trigger when query is blank`() =
        runTest {
            // Given
            givenSearchReturns(count = 50, total = 50)
            viewModel.onAction(SongsAction.OnQueryChange("query"))
            advanceTimeBy(350)
            viewModel.onAction(SongsAction.OnClearQueryClick)

            // When
            viewModel.onAction(SongsAction.OnLoadMore)

            // Then
            viewModel.state.test {
                val state = awaitItem()
                assertThat(state.songs).isEmpty()
                assertThat(state.isLoadingMore).isFalse()
            }
        }

    @Test
    fun `load more does not trigger after empty state`() =
        runTest {
            // Given
            fakeRepository.searchResult = anEmptyPaginatedResult()
            viewModel.onAction(SongsAction.OnQueryChange("query"))
            advanceTimeBy(350)

            // When
            viewModel.onAction(SongsAction.OnLoadMore)

            // Then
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
            // When
            viewModel.onAction(SongsAction.OnClearQueryClick)

            // Then
            viewModel.state.test {
                val state = awaitItem()
                assertThat(state.query).isEmpty()
                assertThat(state.isSearchActive).isFalse()
                assertThat(state.songs).isEmpty()
                assertThat(state.hasMorePages).isFalse()
                assertThat(state.isLoading).isFalse()
                assertThat(state.isLoadingMore).isFalse()
                assertThat(state.isEmptyState).isFalse()
                assertThat(state.error).isEqualTo(null)
            }
        }

    // endregion

    // region More Options Bottom Sheet

    @Test
    fun `on more options click sets selected song`() =
        runTest {
            // Given
            val song = aSong(trackName = "Song")

            // When
            viewModel.onAction(SongsAction.OnMoreOptionsClick(song))

            // Then
            viewModel.state.test {
                val state = awaitItem()
                assertThat(state.selectedSong).isEqualTo(song)
            }
        }

    @Test
    fun `on dismiss bottom sheet clears selected song`() =
        runTest {
            // Given
            val song = aSong(trackName = "Song")
            viewModel.onAction(SongsAction.OnMoreOptionsClick(song))

            // When
            viewModel.onAction(SongsAction.OnDismissBottomSheet)

            // Then
            viewModel.state.test {
                val state = awaitItem()
                assertThat(state.selectedSong).isEqualTo(null)
            }
        }

    // endregion
}
