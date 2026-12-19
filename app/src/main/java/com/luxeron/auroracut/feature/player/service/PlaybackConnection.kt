package com.luxeron.auroracut.feature.player.service

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.IBinder
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import com.luxeron.auroracut.domain.media.VideoAsset

@UnstableApi
@Composable
internal fun rememberPlayback(asset: VideoAsset): PlaybackConnection {
    val context = LocalContext.current.applicationContext
    val connection = remember(asset.uri) { PlaybackConnection(asset) }
    DisposableEffect(context, connection) {
        connection.bind(context)
        onDispose { connection.unbind(context) }
    }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val activity = LocalActivity.current
    DisposableEffect(lifecycle, activity, connection) {
        // Visible PiP can be paused at the Activity level. Stop means the surface is hidden.
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP && activity?.isChangingConfigurations != true) {
                connection.onScreenHidden()
            }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    return connection
}

/** No Activity or PlayerView reference is retained by the service. */
@UnstableApi
internal class PlaybackConnection(private val asset: VideoAsset) : ServiceConnection {
    private var service by mutableStateOf<PlaybackService?>(null)
    private var registered = false
    var failed by mutableStateOf(false)
        private set
    val player: Player? get() = service?.player
    val backgroundEnabled: Boolean get() = service?.backgroundEnabled ?: true
    val loopA: Long get() = service?.loop?.start ?: -1
    val loopB: Long get() = service?.loop?.end ?: -1

    fun bind(context: Context) {
        val request = Intent(context, PlaybackService::class.java)
            .setAction(PlaybackService.ACTION_BIND_PLAYER)
        try {
            failed = !context.bindService(request, this, Context.BIND_AUTO_CREATE)
            registered = true
        } catch (_: SecurityException) {
            failed = true
        }
    }

    fun unbind(context: Context) {
        if (registered) context.unbindService(this)
        registered = false
        service = null
    }

    override fun onServiceConnected(name: ComponentName, binder: IBinder) {
        if (!registered) return
        service = (binder as? PlaybackService.LocalBinder)?.attach(asset)
        failed = service == null
    }

    override fun onServiceDisconnected(name: ComponentName) {
        service = null
        failed = true
    }

    override fun onBindingDied(name: ComponentName) = onServiceDisconnected(name)

    override fun onNullBinding(name: ComponentName) = onServiceDisconnected(name)

    fun setBackgroundEnabled(value: Boolean) {
        service?.backgroundEnabled = value
    }

    fun onScreenHidden() {
        service?.onScreenHidden()
    }

    fun setLoop(aMs: Long, bMs: Long) {
        service?.setLoop(aMs, bMs)
    }

    /** Called on explicit Back, never just because Android recreated the host. */
    fun stop() {
        service?.exitPlayer()
    }
}
