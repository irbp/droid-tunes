package dev.italopaulino.droidtunes.feature.player.data.service

import android.app.PendingIntent
import android.content.Intent
import androidx.core.net.toUri
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import dev.italopaulino.droidtunes.MainActivity
import dev.italopaulino.droidtunes.feature.player.data.mapper.KEY_COLLECTION_ID
import dev.italopaulino.droidtunes.feature.player.data.mapper.KEY_TRACK_ID
import dev.italopaulino.droidtunes.feature.songs.domain.usecase.MarkSongAsPlayedUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import org.koin.android.ext.android.get
import org.koin.android.ext.android.inject

@UnstableApi
class PlaybackService : MediaSessionService() {
    private var mediaSession: MediaSession? = null

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val markSongAsPlayedUseCase: MarkSongAsPlayedUseCase by inject()

    override fun onCreate() {
        super.onCreate()

        val player = createExoPlayer()
        mediaSession = MediaSession
            .Builder(this, player)
            .setSessionActivity(createDefaultSessionActivity())
            .build()

        player.addListener(object : Player.Listener {
            override fun onMediaItemTransition(
                mediaItem: MediaItem?,
                reason: Int,
            ) {
                handleMediaItemTransition(mediaItem)
            }
        })
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? =
        mediaSession

    override fun onTaskRemoved(rootIntent: Intent?) {
        pauseAllPlayersAndStopSelf()
    }

    override fun onDestroy() {
        serviceScope.cancel()
        mediaSession?.run {
            player.release()
            release()
        }
        mediaSession = null
        super.onDestroy()
    }

    private fun handleMediaItemTransition(mediaItem: MediaItem?) {
        val extras = mediaItem?.mediaMetadata?.extras ?: return
        val collectionId = extras.getLong(KEY_COLLECTION_ID, 0L)
        val trackId = extras.getLong(KEY_TRACK_ID, 0L)

        if (trackId != 0L) {
            serviceScope.launch {
                markSongAsPlayedUseCase(trackId)
            }
        }

        if (collectionId != 0L || trackId != 0L) {
            updateSessionActivity(collectionId, trackId)
        }
    }

    private fun createDefaultSessionActivity(): PendingIntent {
        val intent = Intent(this, MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            data = "droidtunes://player".toUri()
        }
        return PendingIntent.getActivity(
            this,
            0,
            intent,
            PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun updateSessionActivity(
        collectionId: Long,
        trackId: Long,
    ) {
        val intent = Intent(this, MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            data = "droidtunes://player/$collectionId/$trackId".toUri()
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        mediaSession?.setSessionActivity(pendingIntent)
    }

    private fun createExoPlayer(): ExoPlayer {
        val cache: SimpleCache = get()
        val dataSourceFactory = createCacheDataSourceFactory(cache)
        val audioAttributes = AudioAttributes
            .Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        return ExoPlayer
            .Builder(this)
            .setAudioAttributes(audioAttributes, true)
            .setMediaSourceFactory(
                DefaultMediaSourceFactory(this).setDataSourceFactory(dataSourceFactory),
            ).build()
    }

    private fun createCacheDataSourceFactory(cache: SimpleCache) =
        DefaultDataSource.Factory(
            this,
            CacheDataSource
                .Factory()
                .setCache(cache)
                .setUpstreamDataSourceFactory(DefaultHttpDataSource.Factory()),
        )
}
