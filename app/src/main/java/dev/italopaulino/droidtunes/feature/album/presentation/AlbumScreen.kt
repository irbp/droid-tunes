package dev.italopaulino.droidtunes.feature.album.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import dev.italopaulino.droidtunes.R
import dev.italopaulino.droidtunes.core.domain.model.Album
import dev.italopaulino.droidtunes.core.domain.model.AlbumWithSongs
import dev.italopaulino.droidtunes.core.domain.model.Song
import dev.italopaulino.droidtunes.core.presentation.ObserveAsEvents
import dev.italopaulino.droidtunes.core.presentation.UiText
import dev.italopaulino.droidtunes.ui.theme.DroidTunesTheme
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

@Composable
fun AlbumRoot(
    onNavigateBack: () -> Unit,
    onNavigateToPlayer: (Long, Long) -> Unit,
    viewModel: AlbumViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    ObserveAsEvents(viewModel.events) { event ->
        when (event) {
            is AlbumEvent.ShowSnackbar -> {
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

    AlbumScreen(
        state = state,
        snackbarHostState = snackbarHostState,
        onAction = viewModel::onAction,
        onNavigateBack = onNavigateBack,
        onNavigateToPlayer = onNavigateToPlayer,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlbumScreen(
    state: AlbumState,
    snackbarHostState: SnackbarHostState,
    onAction: (AlbumAction) -> Unit,
    onNavigateBack: () -> Unit,
    onNavigateToPlayer: (Long, Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    val density = LocalDensity.current
    val headerHeight = 240.dp
    val headerHeightPx = remember(density) {
        with(density) { headerHeight.toPx() }
    }

    val scrollProgress by remember(listState) {
        derivedStateOf {
            if (listState.firstVisibleItemIndex > 0) {
                1f
            } else {
                (listState.firstVisibleItemScrollOffset / headerHeightPx)
                    .coerceIn(0f, 1f)
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            AlbumTopBar(
                album = state.albumWithSongs?.album,
                scrollProgress = scrollProgress,
                onNavigateBack = onNavigateBack,
            )
        },
    ) { innerPadding ->
        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = { onAction(AlbumAction.OnRefresh) },
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            when {
                state.isLoading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                }

                state.isEmptyState -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.album_empty_songs),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                }

                else -> {
                    AlbumContent(
                        albumWithSongs = state.albumWithSongs!!,
                        listState = listState,
                        scrollProgress = scrollProgress,
                        onNavigateToPlayer = onNavigateToPlayer,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AlbumTopBar(
    album: Album?,
    scrollProgress: Float,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TopAppBar(
        modifier = modifier,
        title = {
            Row(
                modifier = Modifier.graphicsLayer {
                    alpha = scrollProgress
                },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AsyncImage(
                    model = ImageRequest
                        .Builder(LocalContext.current)
                        .data(album?.artworkUrlSmall)
                        .crossfade(true)
                        .build(),
                    contentDescription = stringResource(R.string.common_cd_album_art),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(MaterialTheme.shapes.small),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = album?.collectionName.orEmpty(),
                        color = MaterialTheme.colorScheme.onBackground,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = album?.artistName.orEmpty(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        },
        navigationIcon = {
            IconButton(onClick = onNavigateBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.common_cd_back_button),
                    tint = MaterialTheme.colorScheme.onBackground,
                )
            }
        },
        colors = topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
        ),
    )
}

@Composable
private fun AlbumContent(
    albumWithSongs: AlbumWithSongs,
    listState: LazyListState,
    scrollProgress: Float,
    onNavigateToPlayer: (Long, Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        state = listState,
        modifier = modifier,
        contentPadding = PaddingValues(bottom = 16.dp),
    ) {
        item(key = "header") {
            AlbumHeader(
                album = albumWithSongs.album,
                scrollProgress = scrollProgress,
            )
        }

        items(
            count = albumWithSongs.songs.size,
            key = { index -> albumWithSongs.songs[index].trackId },
        ) { index ->
            val song = albumWithSongs.songs[index]
            AlbumSongItem(
                song = song,
                onClick = { onNavigateToPlayer(song.collectionId, song.trackId) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun AlbumHeader(
    album: Album,
    scrollProgress: Float,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = 1f - scrollProgress
                translationY = -scrollProgress * 60f
            }.padding(horizontal = 24.dp)
            .padding(top = 16.dp, bottom = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AsyncImage(
            model = ImageRequest
                .Builder(LocalContext.current)
                .data(album.artworkUrlLarge)
                .crossfade(true)
                .build(),
            contentDescription = stringResource(R.string.common_cd_album_art),
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(120.dp)
                .clip(MaterialTheme.shapes.large),
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = album.collectionName,
            color = MaterialTheme.colorScheme.onBackground,
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = album.artistName,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun AlbumSongItem(
    song: Song,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AsyncImage(
            model = ImageRequest
                .Builder(LocalContext.current)
                .data(song.artworkUrlSmall)
                .crossfade(true)
                .build(),
            contentDescription = stringResource(R.string.common_cd_album_art),
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(44.dp)
                .clip(MaterialTheme.shapes.medium),
        )

        Spacer(modifier = Modifier.width(16.dp))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = song.trackName,
                color = MaterialTheme.colorScheme.onBackground,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = song.artistName,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Preview
@Composable
private fun AlbumPreview() {
    DroidTunesTheme {
        AlbumScreen(
            state = AlbumState(
                albumWithSongs = AlbumWithSongs(
                    album = Album(
                        collectionId = 1L,
                        collectionName = "Random Access Memories",
                        artistName = "Daft Punk",
                        artworkUrlSmall = "",
                        artworkUrlLarge = "",
                        trackCount = 8,
                        releaseDate = "2013-05-17",
                        primaryGenreName = "Electronic",
                    ),
                    songs = listOf(
                        Song(
                            trackId = 1L,
                            trackName = "Give Life Back to Music",
                            artistName = "Daft Punk",
                            collectionName = "Random Access Memories",
                            collectionId = 1L,
                            artworkUrlSmall = "",
                            artworkUrlLarge = "",
                            previewUrl = "",
                            trackTimeMillis = 100L,
                            trackNumber = 1,
                        ),
                        Song(
                            trackId = 2L,
                            trackName = "The Game of Love",
                            artistName = "Daft Punk",
                            collectionName = "Random Access Memories",
                            collectionId = 1L,
                            artworkUrlSmall = "",
                            artworkUrlLarge = "",
                            previewUrl = "",
                            trackTimeMillis = 100L,
                            trackNumber = 2,
                        ),
                    ),
                ),
                isLoading = false,
            ),
            snackbarHostState = SnackbarHostState(),
            onAction = {},
            onNavigateBack = {},
            onNavigateToPlayer = { _, _ -> },
        )
    }
}
