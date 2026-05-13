package dev.italopaulino.droidtunes.feature.player.data

import android.content.ComponentName
import android.content.Context
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.MoreExecutors
import dev.italopaulino.droidtunes.feature.player.data.mapper.toMediaItem
import dev.italopaulino.droidtunes.feature.player.data.service.PlaybackService
import dev.italopaulino.droidtunes.feature.player.domain.AudioPlayer
import dev.italopaulino.droidtunes.feature.player.domain.AudioPlayerState
import dev.italopaulino.droidtunes.feature.songs.domain.model.Song
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@UnstableApi
class Media3AudioPlayer(
    context: Context,
) : AudioPlayer {
    private val _state = MutableStateFlow(AudioPlayerState())
    override val state: StateFlow<AudioPlayerState> = _state.asStateFlow()

    private val coroutineScope = MainScope()
    private var mediaController: MediaController? = null
    private var positionUpdateJob: Job? = null
    private val playerListener = PlayerStateListener()

    init {
        val sessionToken = SessionToken(
            context,
            ComponentName(context, PlaybackService::class.java),
        )
        val controllerFuture = MediaController.Builder(context, sessionToken).buildAsync()
        controllerFuture.addListener(
            {
                mediaController = controllerFuture.get().apply {
                    addListener(playerListener)
                    syncFullState(this)
                }
            },
            MoreExecutors.directExecutor(),
        )
    }

    override fun prepare(
        playlist: List<Song>,
        startIndex: Int,
        forceRestart: Boolean,
    ) {
        val controller = mediaController ?: return
        val mediaItems = playlist.map { it.toMediaItem() }

        if (isSamePlaylist(controller, mediaItems) &&
            controller.currentMediaItemIndex == startIndex
        ) {
            if (forceRestart) {
                controller.seekTo(0L)
            }
            controller.play()
            syncFullState(controller)
            return
        }

        controller.setMediaItems(mediaItems, startIndex, 0L)
        controller.prepare()
        controller.play()
    }

    private fun isSamePlaylist(
        player: androidx.media3.common.Player,
        mediaItems: List<androidx.media3.common.MediaItem>,
    ): Boolean {
        if (player.mediaItemCount != mediaItems.size) {
            return false
        }
        return mediaItems.indices.all { index ->
            player.getMediaItemAt(index).mediaId == mediaItems[index].mediaId
        }
    }

    override fun play() {
        mediaController?.play()
    }

    override fun pause() {
        mediaController?.pause()
    }

    override fun seekTo(positionMs: Long) {
        mediaController?.seekTo(positionMs)
    }

    override fun skipToNext() {
        mediaController?.seekToNextMediaItem()
    }

    override fun skipToPrevious() {
        val controller = mediaController ?: return
        if (controller.currentPosition >= RESET_TO_START_THRESHOLD_MS) {
            controller.seekTo(0L)
        } else {
            controller.seekToPreviousMediaItem()
        }
    }

    override fun toggleRepeatMode() {
        val controller = mediaController ?: return
        val newMode = if (controller.repeatMode == Player.REPEAT_MODE_ONE) {
            Player.REPEAT_MODE_OFF
        } else {
            Player.REPEAT_MODE_ONE
        }
        controller.repeatMode = newMode
    }

    override fun release() {
        stopPositionUpdates()
        coroutineScope.cancel()
        mediaController?.removeListener(playerListener)
        mediaController?.release()
        mediaController = null
    }

    private fun startPositionUpdates() {
        stopPositionUpdates()
        positionUpdateJob = coroutineScope.launch {
            while (true) {
                mediaController?.let { syncPositionAndDuration(it) }
                delay(POSITION_UPDATE_INTERVAL_MS)
            }
        }
    }

    private fun stopPositionUpdates() {
        positionUpdateJob?.cancel()
        positionUpdateJob = null
    }

    private fun syncFullState(player: Player) {
        _state.value = AudioPlayerState(
            isPlaying = player.isPlaying,
            currentPositionMs = player.currentPosition,
            durationMs = player.duration.coerceAtLeast(0L),
            currentSongIndex = player.currentMediaItemIndex,
            isLoading = player.isLoading,
            hasNext = player.hasNextMediaItem(),
            hasPrevious = player.hasPreviousMediaItem(),
            isRepeatEnabled = player.repeatMode == Player.REPEAT_MODE_ONE,
            errorMessage = player.playerError?.message,
        )
    }

    private fun syncPositionAndDuration(player: Player) {
        _state.update {
            it.copy(
                currentPositionMs = player.currentPosition,
                durationMs = player.duration.coerceAtLeast(0L),
            )
        }
    }

    private inner class PlayerStateListener : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.update { it.copy(isPlaying = isPlaying) }
            if (isPlaying) {
                startPositionUpdates()
            } else {
                stopPositionUpdates()
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            mediaController?.let { player ->
                _state.update { it.copy(isLoading = player.isLoading) }
            }
        }

        override fun onPositionDiscontinuity(
            oldPosition: Player.PositionInfo,
            newPosition: Player.PositionInfo,
            reason: Int,
        ) {
            mediaController?.let { player ->
                _state.update { it.copy(currentPositionMs = player.currentPosition) }
            }
        }

        override fun onMediaItemTransition(
            mediaItem: androidx.media3.common.MediaItem?,
            reason: Int,
        ) {
            mediaController?.let { player ->
                _state.update {
                    it.copy(
                        currentSongIndex = player.currentMediaItemIndex,
                        durationMs = player.duration.coerceAtLeast(0L),
                        currentPositionMs = player.currentPosition,
                        hasNext = player.hasNextMediaItem(),
                        hasPrevious = player.hasPreviousMediaItem(),
                    )
                }
            }
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            _state.update {
                it.copy(isRepeatEnabled = repeatMode == Player.REPEAT_MODE_ONE)
            }
        }

        override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
            _state.update { it.copy(errorMessage = error.message) }
        }
    }

    companion object {
        private const val POSITION_UPDATE_INTERVAL_MS = 1000L
        private const val RESET_TO_START_THRESHOLD_MS = 3000L
    }
}
