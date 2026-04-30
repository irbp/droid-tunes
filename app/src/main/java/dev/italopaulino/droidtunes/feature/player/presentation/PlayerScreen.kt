package dev.italopaulino.droidtunes.feature.player.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults.topAppBarColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.italopaulino.droidtunes.R
import dev.italopaulino.droidtunes.core.designsystem.component.AlbumArtwork
import dev.italopaulino.droidtunes.core.designsystem.component.MoreOptionsBottomSheet
import dev.italopaulino.droidtunes.core.presentation.formatDuration
import dev.italopaulino.droidtunes.feature.album.domain.model.Album
import dev.italopaulino.droidtunes.feature.album.domain.model.AlbumWithSongs
import dev.italopaulino.droidtunes.feature.songs.domain.model.Song
import dev.italopaulino.droidtunes.ui.theme.DroidTunesTheme
import dev.italopaulino.droidtunes.ui.theme.SurfaceDark
import org.koin.androidx.compose.koinViewModel

@Composable
fun PlayerRoot(
    onNavigateBack: () -> Unit,
    onNavigateToAlbum: (Long) -> Unit,
    viewModel: PlayerViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    PlayerScreen(
        state = state,
        onAction = viewModel::onAction,
        onNavigateBack = onNavigateBack,
        onNavigateToAlbum = onNavigateToAlbum,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerScreen(
    state: PlayerState,
    onAction: (PlayerAction) -> Unit,
    onNavigateBack: () -> Unit,
    onNavigateToAlbum: (Long) -> Unit,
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
                            contentDescription = stringResource(R.string.common_cd_back_button),
                            tint = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                },
                actions = {
                    if (state.currentSong != null) {
                        IconButton(onClick = { onAction(PlayerAction.OnMoreOptionsClick) }) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = stringResource(
                                    R.string.player_cd_more_options,
                                ),
                                tint = MaterialTheme.colorScheme.onBackground,
                            )
                        }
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

    state.currentSong?.let { song ->
        if (state.isMoreOptionsVisible) {
            MoreOptionsBottomSheet(
                trackName = song.trackName,
                artistName = song.artistName,
                onDismiss = { onAction(PlayerAction.OnDismissBottomSheet) },
                onViewAlbumClick = {
                    onAction(PlayerAction.OnDismissBottomSheet)
                    onNavigateToAlbum(song.collectionId)
                },
            )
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
            text = stringResource(R.string.album_empty_songs),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(16.dp))
        IconButton(onClick = onNavigateBack) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.common_cd_back_button),
                tint = MaterialTheme.colorScheme.onBackground,
            )
        }
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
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

        AlbumArtwork(
            imageUrl = song.artworkUrlLarge,
            contentDescription = stringResource(R.string.player_cd_artwork),
            modifier = Modifier
                .size(264.dp)
                .clip(RoundedCornerShape(20.dp)),
        )

        Spacer(modifier = Modifier.weight(1f))

        Text(
            text = song.trackName,
            color = MaterialTheme.colorScheme.onBackground,
            style = MaterialTheme.typography.headlineSmall.copy(
                fontSize = 32.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Start,
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = song.artistName,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
            style = MaterialTheme.typography.bodyLarge.copy(
                fontWeight = FontWeight.Medium,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Start,
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(modifier = Modifier.height(20.dp))

        val duration = state.durationMs
        val position = state.currentPositionMs.coerceIn(0L, duration)

        var isDragging by remember { mutableStateOf(false) }
        var dragPosition by remember { mutableFloatStateOf(0f) }

        val sliderValue = if (isDragging) dragPosition else position.toFloat()
        val displayPosition = if (isDragging) dragPosition.toLong() else position

        val interactionSource = remember { MutableInteractionSource() }

        Slider(
            value = sliderValue,
            onValueChange = { value ->
                isDragging = true
                dragPosition = value
            },
            onValueChangeFinished = {
                onAction(PlayerAction.OnSeek(dragPosition.toLong()))
                isDragging = false
            },
            valueRange = 0f..duration.toFloat(),
            modifier = Modifier.fillMaxWidth(),
            interactionSource = interactionSource,
            thumb = {
                SliderDefaults.Thumb(
                    interactionSource = interactionSource,
                    modifier = Modifier.size(16.dp),
                )
            },
            track = { sliderState ->
                SliderDefaults.Track(
                    sliderState = sliderState,
                    modifier = Modifier.height(4.dp),
                    thumbTrackGapSize = 0.dp,
                    drawStopIndicator = {},
                )
            },
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = displayPosition.formatDuration(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
            )
            Text(
                text = "-${(duration - displayPosition).formatDuration()}",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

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
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(SurfaceDark)
                    .clickable {
                        onAction(PlayerAction.OnPlayPauseClick)
                    },
            ) {
                Icon(
                    imageVector = if (state.isPlaying) {
                        Icons.Filled.Pause
                    } else {
                        Icons.Filled.PlayArrow
                    },
                    contentDescription = stringResource(
                        if (state.isPlaying) {
                            R.string.player_cd_pause
                        } else {
                            R.string.player_cd_play
                        },
                    ),
                    tint = MaterialTheme.colorScheme.onBackground,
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
                    contentDescription = stringResource(R.string.player_cd_previous),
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
                    contentDescription = stringResource(R.string.player_cd_next),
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
                        R.string.player_cd_repeat_enabled
                    } else {
                        R.string.player_cd_repeat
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
                hasNext = false,
                hasPrevious = false,
            ),
            onAction = {},
            onNavigateBack = {},
            onNavigateToAlbum = {},
        )
    }
}
