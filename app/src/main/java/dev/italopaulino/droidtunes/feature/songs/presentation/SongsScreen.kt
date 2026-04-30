package dev.italopaulino.droidtunes.feature.songs.presentation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults.topAppBarColors
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.italopaulino.droidtunes.R
import dev.italopaulino.droidtunes.core.designsystem.component.MoreOptionsBottomSheet
import dev.italopaulino.droidtunes.core.designsystem.component.PlaceholderMessage
import dev.italopaulino.droidtunes.core.presentation.ObserveAsEvents
import dev.italopaulino.droidtunes.core.presentation.UiText
import dev.italopaulino.droidtunes.feature.songs.domain.model.Song
import dev.italopaulino.droidtunes.feature.songs.presentation.components.SongItem
import dev.italopaulino.droidtunes.ui.theme.DroidTunesTheme
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

@Composable
@Suppress("LocalContextGetResourceValueCall")
fun SongsRoot(
    onNavigateToPlayer: (Song) -> Unit,
    onNavigateToAlbum: (Long) -> Unit,
    viewModel: SongsViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    ObserveAsEvents(viewModel.events) { event ->
        when (event) {
            is SongsEvent.ShowSnackbar -> {
                val message = when (event.message) {
                    is UiText.DynamicString -> event.message.value
                    is UiText.StringResource -> context.getString(
                        event.message.id,
                        *event.message.args,
                    )
                }
                scope.launch {
                    snackbarHostState.showSnackbar(message)
                }
            }
        }
    }

    SongsScreen(
        state = state,
        snackbarHostState = snackbarHostState,
        onAction = viewModel::onAction,
        onSongClick = onNavigateToPlayer,
        onMoreOptionsClick = { song ->
            viewModel.onAction(SongsAction.OnMoreOptionsClick(song))
        },
        onNavigateToAlbum = onNavigateToAlbum,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongsScreen(
    state: SongsState,
    snackbarHostState: SnackbarHostState,
    onAction: (SongsAction) -> Unit,
    onSongClick: (Song) -> Unit,
    onMoreOptionsClick: (Song) -> Unit,
    onNavigateToAlbum: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val lazyListState = rememberLazyListState()

    val shouldLoadMore by remember {
        derivedStateOf {
            val layoutInfo = lazyListState.layoutInfo
            val totalItems = layoutInfo.totalItemsCount
            val lastVisibleItem = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            totalItems > 0 && lastVisibleItem >= totalItems - 5
        }
    }

    val currentOnAction by rememberUpdatedState(onAction)
    LaunchedEffect(shouldLoadMore) {
        if (shouldLoadMore) {
            currentOnAction(SongsAction.OnLoadMore)
        }
    }

    LaunchedEffect(state.isSearchActive) {
        if (state.isSearchActive) {
            focusRequester.requestFocus()
            keyboardController?.show()
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.imePadding(),
                )
            },
            topBar = {
                SearchToolbar(
                    isSearchActive = state.isSearchActive,
                    onSearchIconClick = { onAction(SongsAction.OnSearchIconClick) },
                )
            },
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(innerPadding),
            ) {
                AnimatedVisibility(
                    visible = state.isSearchActive,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    SearchInputField(
                        query = state.query,
                        onQueryChange = { onAction(SongsAction.OnQueryChange(it)) },
                        onClearClick = {
                            onAction(SongsAction.OnClearQueryClick)
                            if (state.query.isEmpty()) {
                                keyboardController?.hide()
                            }
                        },
                        focusRequester = focusRequester,
                        keyboardController = keyboardController,
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                PullToRefreshBox(
                    isRefreshing = state.isLoading && state.songs.isNotEmpty(),
                    onRefresh = { onAction(SongsAction.OnRefresh) },
                    modifier = Modifier.weight(1f),
                ) {
                    SearchContent(
                        state = state,
                        lazyListState = lazyListState,
                        onSongClick = onSongClick,
                        onMoreOptionsClick = onMoreOptionsClick,
                    )
                }
            }
        }

        state.selectedSong?.let { song ->
            MoreOptionsBottomSheet(
                trackName = song.trackName,
                artistName = song.artistName,
                onDismiss = { onAction(SongsAction.OnDismissBottomSheet) },
                onViewAlbumClick = {
                    onAction(SongsAction.OnDismissBottomSheet)
                    onNavigateToAlbum(song.collectionId)
                },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SearchToolbar(
    isSearchActive: Boolean,
    onSearchIconClick: () -> Unit,
) {
    TopAppBar(
        title = {
            Text(
                text = stringResource(R.string.songs_title),
                color = MaterialTheme.colorScheme.onBackground,
                style = MaterialTheme.typography.headlineSmall,
            )
        },
        actions = {
            AnimatedVisibility(
                visible = !isSearchActive,
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                IconButton(onClick = onSearchIconClick) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = stringResource(R.string.songs_cd_search_icon),
                        tint = MaterialTheme.colorScheme.onBackground,
                    )
                }
            }
        },
        colors = topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
        ),
    )
}

@Composable
private fun SearchInputField(
    query: String,
    onQueryChange: (String) -> Unit,
    onClearClick: () -> Unit,
    focusRequester: FocusRequester,
    keyboardController: androidx.compose.ui.platform.SoftwareKeyboardController?,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .padding(horizontal = 16.dp)
            .background(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(12.dp),
            ).padding(horizontal = 16.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp),
            )

            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp)
                    .focusRequester(focusRequester),
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(
                    onSearch = { keyboardController?.hide() },
                ),
                cursorBrush = androidx.compose.ui.graphics.SolidColor(
                    MaterialTheme.colorScheme.onSurface,
                ),
                decorationBox = { innerTextField ->
                    if (query.isEmpty()) {
                        Text(
                            text = stringResource(R.string.songs_hint),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                    innerTextField()
                },
            )

            IconButton(
                onClick = onClearClick,
                modifier = Modifier.size(32.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Clear,
                    contentDescription = stringResource(R.string.songs_cd_clear_search),
                    modifier = Modifier.size(24.dp),
                )
            }
        }
    }
}

@Composable
private fun SearchContent(
    state: SongsState,
    lazyListState: androidx.compose.foundation.lazy.LazyListState,
    onSongClick: (Song) -> Unit,
    onMoreOptionsClick: (Song) -> Unit,
) {
    when {
        state.isLoading && state.songs.isEmpty() -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.onBackground)
            }
        }

        state.isNetworkErrorPlaceholder -> {
            PlaceholderMessage(
                imageVector = Icons.Outlined.CloudOff,
                text = stringResource(R.string.songs_offline_placeholder),
                modifier = Modifier.fillMaxSize(),
            )
        }

        state.isEmptyState -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.songs_empty_results),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }

        else -> {
            SongList(
                state = state,
                lazyListState = lazyListState,
                onSongClick = onSongClick,
                onMoreOptionsClick = onMoreOptionsClick,
            )
        }
    }
}

@Composable
private fun SongList(
    state: SongsState,
    lazyListState: androidx.compose.foundation.lazy.LazyListState,
    onSongClick: (Song) -> Unit,
    onMoreOptionsClick: (Song) -> Unit,
) {
    LazyColumn(
        state = lazyListState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 16.dp),
    ) {
        if (!state.isSearchActive) {
            when {
                state.isLoadingRecent -> {
                    item(key = "loading_recent") {
                        Box(
                            modifier = Modifier.fillParentMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                        }
                    }
                }

                state.recentlyPlayed.isNotEmpty() -> {
                    items(
                        count = state.recentlyPlayed.size,
                        key = { index -> state.recentlyPlayed[index].trackId },
                    ) { index ->
                        val song = state.recentlyPlayed[index]
                        SongItem(
                            song = song,
                            onClick = { onSongClick(song) },
                            onMoreOptionsClick = { onMoreOptionsClick(song) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                else -> {
                    item(key = "empty_recently_played") {
                        PlaceholderMessage(
                            imageVector = Icons.Outlined.History,
                            text = stringResource(R.string.songs_empty_recently_played),
                            modifier = Modifier.fillParentMaxSize(),
                        )
                    }
                }
            }
        }

        if (state.songs.isNotEmpty()) {
            items(
                count = state.songs.size,
                key = { index -> state.songs[index].trackId },
            ) { index ->
                val song = state.songs[index]
                SongItem(
                    song = song,
                    onClick = { onSongClick(song) },
                    onMoreOptionsClick = { onMoreOptionsClick(song) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        if (state.isLoadingMore) {
            item(key = "loading_more") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.onBackground)
                }
            }
        }
    }
}

@Preview
@Composable
private fun SearchPreview() {
    DroidTunesTheme {
        SongsScreen(
            state = SongsState(
                isSearchActive = true,
                query = "Purple",
                songs = listOf(
                    Song(1, "Purple Rain", "Prince", "Album", 0L, "", "", "", 0, 1),
                    Song(
                        2,
                        "Power Of Equality",
                        "Red Hot Chili Peppers",
                        "Album",
                        0L,
                        "",
                        "",
                        "",
                        0,
                        2,
                    ),
                ),
            ),
            snackbarHostState = SnackbarHostState(),
            onAction = {},
            onSongClick = {},
            onMoreOptionsClick = {},
            onNavigateToAlbum = {},
        )
    }
}
