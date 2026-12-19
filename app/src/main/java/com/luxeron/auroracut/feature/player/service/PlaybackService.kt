package com.luxeron.auroracut.feature.player.service

import android.app.PendingIntent
import android.content.Intent
import android.os.Binder
import android.os.IBinder
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.PlayerMessage
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommands
import com.google.common.util.concurrent.Futures
import com.luxeron.auroracut.MainActivity
import com.luxeron.auroracut.domain.media.VideoAsset

/** Owns playback across PiP, activity recreation and screen lock. */
@UnstableApi
class PlaybackService : MediaSessionService(), Player.Listener {
    companion object {
        internal const val ACTION_BIND_PLAYER = "com.luxeron.auroracut.BIND_PLAYER"
        const val ACTION_RESUME = "com.luxeron.auroracut.RESUME_PLAYBACK"

        // Main-thread snapshot. The exported activity never needs to trust URI extras on resume.
        var currentVideo: VideoAsset? = null
            private set
    }

    private lateinit var engine: ExoPlayer
    private lateinit var session: MediaSession
    private var boundary: PlayerMessage? = null
    internal val player: Player get() = engine
    internal var backgroundEnabled by mutableStateOf(true)
    internal var loop by mutableStateOf(PlaybackLoop.Empty)
        private set

    override fun onCreate() {
        super.onCreate()
        engine = ExoPlayer.Builder(this)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                    .build(),
                true
            )
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .setSeekBackIncrementMs(10_000)
            .setSeekForwardIncrementMs(10_000)
            .build()
        engine.addListener(this)
        val resume = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java)
                .setAction(ACTION_RESUME)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE
        )
        session = MediaSession.Builder(this, engine)
            .setSessionActivity(resume)
            .setCallback(TransportControls)
            .build()
        // The local UI binds directly, so register the session for Media3's foreground notification.
        addSession(session)
        setListener(object : MediaSessionService.Listener {
            override fun onForegroundServiceStartNotAllowedException() {
                engine.pause()
            }
        })
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession = session

    internal inner class LocalBinder : Binder() {
        fun attach(asset: VideoAsset): PlaybackService {
            if (currentVideo?.uri != asset.uri) {
                setLoop(-1, -1)
                backgroundEnabled = true
            }
            currentVideo = asset
            return this@PlaybackService
        }
    }

    override fun onBind(intent: Intent?): IBinder? {
        val mediaBinder = super.onBind(intent)
        return if (intent?.action == ACTION_BIND_PLAYER) LocalBinder() else mediaBinder
    }

    internal fun setLoop(a: Long, b: Long) {
        loop = PlaybackLoop.at(a, b, engine.duration)
        if (loop.active) engine.seekTo(loop.start)
        scheduleBoundary()
    }

    // A playback-clock message follows playback speed and buffering without a polling coroutine.
    private fun scheduleBoundary() {
        boundary?.cancel()
        boundary = null
        if (!loop.active || engine.currentMediaItem == null) return
        boundary = engine.createMessage { _, _ ->
            if (engine.playWhenReady && loop.active) engine.seekTo(loop.start)
        }.setPosition(loop.end)
            .setLooper(engine.applicationLooper)
            .setDeleteAfterDelivery(false)
            .send()
    }

    override fun onEvents(player: Player, events: Player.Events) {
        if (!loop.active) return
        // Replacing a media item to attach subtitles invalidates its old playback messages.
        if (events.contains(Player.EVENT_MEDIA_ITEM_TRANSITION)) scheduleBoundary()
        if (events.containsAny(
                Player.EVENT_POSITION_DISCONTINUITY,
                Player.EVENT_PLAY_WHEN_READY_CHANGED,
                Player.EVENT_PLAYBACK_STATE_CHANGED
            )
        ) {
            rewindIfNeeded()
        }
    }

    private fun rewindIfNeeded() {
        if (loop.shouldRewind(engine.currentPosition, engine.playWhenReady)) {
            engine.seekTo(loop.start)
        }
    }

    internal fun onScreenHidden() {
        if (!backgroundEnabled) engine.pause()
    }

    internal fun exitPlayer() {
        currentVideo = null
        setLoop(-1, -1)
        engine.stop()
        engine.clearMediaItems()
        pauseAllPlayersAndStopSelf()
    }

    override fun onDestroy() {
        currentVideo = null
        boundary?.cancel()
        clearListener()
        engine.removeListener(this)
        session.release()
        engine.release()
        super.onDestroy()
    }
}

// System media controls may operate the current item, never load a URI as this app.
@UnstableApi
private object TransportControls : MediaSession.Callback {
    private val commands = Player.Commands.Builder()
        .addAll(
            Player.COMMAND_GET_CURRENT_MEDIA_ITEM,
            Player.COMMAND_GET_TIMELINE,
            Player.COMMAND_GET_METADATA,
            Player.COMMAND_PLAY_PAUSE,
            Player.COMMAND_PREPARE,
            Player.COMMAND_SEEK_TO_DEFAULT_POSITION,
            Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM,
            Player.COMMAND_SEEK_BACK,
            Player.COMMAND_SEEK_FORWARD
        )
        .build()

    override fun onConnectAsync(session: MediaSession, controller: MediaSession.ControllerInfo) =
        Futures.immediateFuture(
            if (controller.isTrusted) {
                MediaSession.ConnectionResult.accept(SessionCommands.EMPTY, commands)
            } else {
                MediaSession.ConnectionResult.reject()
            }
        )
}
