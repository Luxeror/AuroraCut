package com.luxeron.auroracut.feature.player

import android.app.Activity
import android.content.Context
import android.media.AudioManager
import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.PlayerView
import com.luxeron.auroracut.R
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

@UnstableApi
@Composable
internal fun VideoSurface(
    player: Player,
    activity: Activity?,
    pip: Boolean,
    playing: Boolean,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val currentTap by rememberUpdatedState(onTap)
    val audio = remember(context) { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val originalBrightness = remember(activity) {
        activity?.window?.attributes?.screenBrightness ?: WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
    }
    DisposableEffect(activity) {
        onDispose {
            activity?.window?.apply {
                attributes = attributes.apply { screenBrightness = originalBrightness }
            }
        }
    }

    var scale by remember(player) { mutableFloatStateOf(1f) }
    var message by remember { mutableStateOf<String?>(null) }
    var boosting by remember { mutableStateOf(false) }
    LaunchedEffect(message) {
        if (message != null) {
            delay(850)
            message = null
        }
    }
    Box(modifier.background(Color.Black).clipToBounds()) {
        AndroidView(
            factory = { viewContext ->
                PlayerView(viewContext).apply {
                    useController = false
                    setEnableComposeSurfaceSyncWorkaround(true)
                    setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING)
                }
            },
            modifier = Modifier.fillMaxSize(),
            onReset = null,
            onRelease = { it.player = null },
            update = { view ->
                view.player = player
                view.keepScreenOn = playing && !pip
                view.videoSurfaceView?.apply {
                    scaleX = if (pip) 1f else scale
                    scaleY = scaleX
                }
            },
        )
        if (pip) return@Box

        Box(
            Modifier
                .fillMaxSize()
                .pointerInput(player) {
                    var beforeBoost = 1f
                    detectTapGestures(
                        onTap = { currentTap() },
                        onDoubleTap = { offset ->
                            if (player.isCurrentMediaItemSeekable) {
                                val delta = if (offset.x < size.width / 2f) -10_000L else 10_000L
                                player.seekTo(seekTarget(player.currentPosition, delta, player.duration))
                                message = if (delta > 0) "+10" else "−10"
                            }
                        },
                        onLongPress = {
                            beforeBoost = player.playbackParameters.speed
                            boosting = true
                            player.setPlaybackSpeed(2f)
                        },
                        onPress = {
                            try {
                                tryAwaitRelease()
                            } finally {
                                if (boosting) {
                                    player.setPlaybackSpeed(beforeBoost)
                                    boosting = false
                                }
                            }
                        },
                    )
                }
                .pointerInput(activity, audio, resources) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val left = down.position.x < size.width / 2f
                        var pinching = false
                        var dragging = false
                        var level = 0f
                        var maxVolume = 1
                        var lastVolume = -1
                        do {
                            val event = awaitPointerEvent()
                            if (event.changes.count { it.pressed } > 1) pinching = true
                            if (pinching) {
                                val zoom = event.calculateZoom()
                                if (zoom.isFinite()) scale = (scale * zoom).coerceIn(1f, 4f)
                                event.changes.forEach { it.consume() }
                            } else {
                                val change = event.changes.first()
                                if (change.pressed && !change.isConsumed) {
                                    if (!dragging && abs(change.position.y - down.position.y) > viewConfiguration.touchSlop) {
                                        dragging = true
                                        level = if (left) {
                                            activity?.window?.attributes?.screenBrightness?.takeIf { it >= 0 } ?: 0.5f
                                        } else {
                                            maxVolume = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                                            lastVolume = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
                                            lastVolume.toFloat() / maxVolume
                                        }
                                    }
                                    if (dragging) {
                                        change.consume()
                                        val delta = (change.previousPosition.y - change.position.y) / size.height.coerceAtLeast(1)
                                        level = (level + delta).coerceIn(if (left) 0.02f else 0f, 1f)
                                        if (left) {
                                            activity?.window?.apply {
                                                attributes = attributes.apply { screenBrightness = level }
                                            }
                                            message = resources.getString(R.string.player_brightness, (level * 100).roundToInt())
                                        } else {
                                            val next = (level * maxVolume).roundToInt()
                                            if (next != lastVolume) {
                                                lastVolume = next
                                                message = try {
                                                    audio.setStreamVolume(AudioManager.STREAM_MUSIC, next, 0)
                                                    resources.getString(R.string.player_volume, (next * 100f / maxVolume).roundToInt())
                                                } catch (_: SecurityException) {
                                                    resources.getString(R.string.player_fixed_volume)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        } while (event.changes.any { it.pressed })
                    }
                },
        )
        val label = if (boosting) "2×" else message
        if (label != null) {
            Text(
                text = label,
                color = Color.White,
                modifier = Modifier
                    .align(Alignment.Center)
                    .background(Color.Black.copy(alpha = 0.8f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            )
        }
        if (scale > 1f) {
            Button(onClick = { scale = 1f }, modifier = Modifier.align(Alignment.TopEnd)) {
                Text(stringResource(R.string.player_reset_zoom, (scale * 100).roundToInt()))
            }
        }
    }
}
