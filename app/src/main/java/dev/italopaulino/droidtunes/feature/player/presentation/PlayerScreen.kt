package dev.italopaulino.droidtunes.feature.player.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults.topAppBarColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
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
import dev.italopaulino.droidtunes.core.presentation.formatDuration
import dev.italopaulino.droidtunes.ui.theme.DroidTunesTheme
import org.koin.androidx.compose.koinViewModel

@Composable
fun PlayerRoot(
    onNavigateBack: () -> Unit,
    viewModel: PlayerViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    PlayerScreen(
        state = state,
        onAction = viewModel::onAction,
        onNavigateBack = onNavigateBack,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerScreen(
    state: PlayerState,
    onAction: (PlayerAction) -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.player_title),
                        color = MaterialTheme.colorScheme.onBackground,
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back_button),
                            tint = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                },
                colors = topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
    ) { innerPadding ->
        Box(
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
                    PlayerEmptyState(onNavigateBack = onNavigateBack)
                }

                else -> {
                    state.currentSong?.let { song ->
                        PlayerContent(
                            song = song,
                            state = state,
                            onAction = onAction,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayerEmptyState(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = stringResource(R.string.empty_album),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(16.dp))
        IconButton(onClick = onNavigateBack) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.cd_back_button),
                tint = MaterialTheme.colorScheme.onBackground,
            )
        }
    }
}

@Composable
private fun PlayerContent(
    song: Song,
    state: PlayerState,
    onAction: (PlayerAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp)
            .padding(bottom = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Spacer(modifier = Modifier.height(72.dp))

        AsyncImage(
            model = ImageRequest
                .Builder(LocalContext.current)
                .data(song.artworkUrlLarge)
                .crossfade(true)
                .build(),
            contentDescription = stringResource(R.string.cd_player_artwork),
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(264.dp)
                .clip(RoundedCornerShape(20.dp)),
        )

        Spacer(modifier = Modifier.weight(1f))

        Text(
            text = song.trackName,
            color = MaterialTheme.colorScheme.onBackground,
            style = MaterialTheme.typography.headlineSmall,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Start,
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = song.artistName,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Start,
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(modifier = Modifier.height(22.dp))

        val duration = remember(song.trackTimeMillis) { song.trackTimeMillis }
        val position = state.currentPositionMs.coerceIn(0L, duration)

        Slider(
            value = position.toFloat(),
            onValueChange = { value ->
                onAction(PlayerAction.OnSeek(value.toLong()))
            },
            valueRange = 0f..duration.toFloat(),
            modifier = Modifier.fillMaxWidth(),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = position.formatDuration(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
            )
            Text(
                text = "-${(duration - position).formatDuration()}",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        PlayerControls(
            state = state,
            onAction = onAction,
        )
    }
}

@Composable
private fun PlayerControls(
    state: PlayerState,
    onAction: (PlayerAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilledIconButton(
                onClick = { onAction(PlayerAction.OnPlayPauseClick) },
                modifier = Modifier.size(72.dp),
            ) {
                Icon(
                    imageVector = if (state.isPlaying) {
                        Icons.Filled.Pause
                    } else {
                        Icons.Filled.PlayArrow
                    },
                    contentDescription = stringResource(
                        if (state.isPlaying) {
                            R.string.cd_pause
                        } else {
                            R.string.cd_play
                        },
                    ),
                    modifier = Modifier.size(36.dp),
                )
            }

            Spacer(modifier = Modifier.width(24.dp))

            IconButton(
                onClick = { onAction(PlayerAction.OnPreviousClick) },
                enabled = state.hasPrevious,
            ) {
                Icon(
                    imageVector = Icons.Filled.SkipPrevious,
                    contentDescription = stringResource(R.string.cd_previous),
                    tint = if (state.hasPrevious) {
                        MaterialTheme.colorScheme.onBackground
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(36.dp),
                )
            }

            Spacer(modifier = Modifier.width(24.dp))

            IconButton(
                onClick = { onAction(PlayerAction.OnNextClick) },
                enabled = state.hasNext,
            ) {
                Icon(
                    imageVector = Icons.Filled.SkipNext,
                    contentDescription = stringResource(R.string.cd_next),
                    tint = if (state.hasNext) {
                        MaterialTheme.colorScheme.onBackground
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(36.dp),
                )
            }
        }

        IconButton(onClick = { onAction(PlayerAction.OnRepeatToggle) }) {
            Icon(
                imageVector = if (state.isRepeatEnabled) {
                    Icons.Filled.RepeatOne
                } else {
                    Icons.Filled.Repeat
                },
                contentDescription = stringResource(
                    if (state.isRepeatEnabled) {
                        R.string.cd_repeat_enabled
                    } else {
                        R.string.cd_repeat
                    },
                ),
                tint = if (state.isRepeatEnabled) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onBackground
                },
                modifier = Modifier.size(28.dp),
            )
        }
    }
}

@Preview
@Composable
private fun PlayerPreview() {
    DroidTunesTheme {
        PlayerScreen(
            state = PlayerState(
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
                            trackName = "Get Lucky",
                            artistName = "Daft Punk feat. Pharrell Williams",
                            collectionName = "Random Access Memories",
                            collectionId = 1L,
                            artworkUrlSmall = "",
                            artworkUrlLarge = "",
                            previewUrl = "",
                            trackTimeMillis = 248000L,
                            trackNumber = 1,
                        ),
                    ),
                ),
                currentSongIndex = 0,
                isPlaying = true,
                currentPositionMs = 86000L,
                isLoading = false,
            ),
            onAction = {},
            onNavigateBack = {},
        )
    }
}
