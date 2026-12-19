package com.luxeron.auroracut.feature.player

import android.app.Activity
import android.app.PictureInPictureParams
import android.content.Context
import android.media.AudioManager
import android.content.ContextWrapper
import android.util.Rational
import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import kotlin.math.roundToInt
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.luxeron.auroracut.domain.media.VideoAsset
import kotlinx.coroutines.delay

@UnstableApi
@Composable
fun VideoPlayerScreen(
    asset: VideoAsset,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val player = remember(context) { ExoPlayer.Builder(context).build() }
    var selectedSpeed by rememberSaveable { mutableFloatStateOf(1f) }
    var pointA by rememberSaveable { mutableLongStateOf(-1L) }
    var pointB by rememberSaveable { mutableLongStateOf(-1L) }
    var playerView by remember { mutableStateOf<PlayerView?>(null) }
    val activity = remember(context) { context.findActivity() }
    val originalBrightness = remember(activity) {
        activity?.window?.attributes?.screenBrightness
            ?: WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
    }
    var brightness by remember(activity) {
        mutableFloatStateOf(if (originalBrightness >= 0f) originalBrightness else 0.5f)
    }
    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    }
    val maxMusicVolume = remember(audioManager) {
        audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
    }
    var musicVolume by remember(audioManager) {
        mutableIntStateOf(audioManager.getStreamVolume(AudioManager.STREAM_MUSIC))
    }
    var gestureLabel by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(gestureLabel) {
        if (gestureLabel != null) {
            delay(700)
            gestureLabel = null
        }
    }

    LaunchedEffect(asset.uri, player) {
        player.setMediaItem(MediaItem.fromUri(asset.uri))
        player.prepare()
        player.playWhenReady = true
    }

    LaunchedEffect(player, pointA, pointB) {
        if (pointA >= 0L && pointB > pointA) {
            while (true) {
                if (player.isPlaying && player.currentPosition >= pointB) {
                    player.seekTo(pointA)
                }
                delay(60)
            }
        }
    }

    DisposableEffect(player, activity, originalBrightness) {
        onDispose {
            player.release()
            activity?.window?.attributes = activity.window.attributes.apply {
                screenBrightness = originalBrightness
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(onClick = onBack) { Text("Назад") }
            Spacer(Modifier.width(12.dp))
            Text(
                text = asset.displayName,
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            OutlinedButton(
                onClick = {
                    context.findActivity()?.enterPictureInPictureMode(
                        PictureInPictureParams.Builder()
                            .setAspectRatio(Rational(16, 9))
                            .build()
                    )
                }
            ) { Text("PiP") }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(Color(0xFF080707))
        ) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { viewContext ->
                    PlayerView(viewContext).apply {
                        useController = true
                        controllerShowTimeoutMs = 3_000
                        this.player = player
                        playerView = this
                    }
                },
                update = {
                    it.player = player
                    playerView = it
                }
            )

            // Keep the bottom controller area unobstructed; gesture region handles
            // taps, double-tap seeking and temporary 2x hold-speed.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.78f)
                    .align(Alignment.TopCenter)
                    .pointerInput(player, selectedSpeed) {
                        var boosting = false
                        detectTapGestures(
                            onPress = {
                                tryAwaitRelease()
                                if (boosting) {
                                    boosting = false
                                    player.playbackParameters = PlaybackParameters(selectedSpeed)
                                }
                            },
                            onTap = { playerView?.showController() },
                            onDoubleTap = { offset ->
                                if (offset.x < size.width / 2f) {
                                    player.seekTo((player.currentPosition - 10_000L).coerceAtLeast(0L))
                                } else {
                                    player.seekTo(player.currentPosition + 10_000L)
                                }
                                playerView?.showController()
                            },
                            onLongPress = {
                                boosting = true
                                player.playbackParameters = PlaybackParameters(2f)
                            }
                        )
                    }
            ) {
                Row(Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .pointerInput(activity, originalBrightness) {
                                var currentBrightness = brightness
                                detectVerticalDragGestures { change, dragAmount ->
                                    change.consume()
                                    currentBrightness = (
                                        currentBrightness - dragAmount / size.height.coerceAtLeast(1)
                                    ).coerceIn(0.02f, 1f)
                                    brightness = currentBrightness
                                    activity?.window?.attributes = activity.window.attributes.apply {
                                        screenBrightness = currentBrightness
                                    }
                                    gestureLabel = "Яркость ${(currentBrightness * 100).roundToInt()}%"
                                }
                            }
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .pointerInput(audioManager, maxMusicVolume) {
                                var currentVolume =
                                    audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                                        .toFloat() / maxMusicVolume
                                detectVerticalDragGestures { change, dragAmount ->
                                    change.consume()
                                    currentVolume = (
                                        currentVolume - dragAmount / size.height.coerceAtLeast(1)
                                    ).coerceIn(0f, 1f)
                                    val targetVolume = (currentVolume * maxMusicVolume).roundToInt()
                                    runCatching {
                                        audioManager.setStreamVolume(
                                            AudioManager.STREAM_MUSIC,
                                            targetVolume.coerceIn(0, maxMusicVolume),
                                            0
                                        )
                                    }
                                    musicVolume = targetVolume.coerceIn(0, maxMusicVolume)
                                    gestureLabel = "Громкость ${(currentVolume * 100).roundToInt()}%"
                                }
                            }
                    )
                }
                if (gestureLabel != null) {
                    Text(
                        text = gestureLabel.orEmpty(),
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .background(Color.Black.copy(alpha = 0.72f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 14.dp, vertical = 9.dp)
                    )
                }
            }
        }

        Text(
            text = "СКОРОСТЬ ВОСПРОИЗВЕДЕНИЯ",
            color = Color(0xFFAAA2A1),
            fontSize = 10.sp,
            letterSpacing = 1.5.sp,
            fontWeight = FontWeight.Bold
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            listOf(0.25f, 0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f, 3f, 4f).forEach { speed ->
                val selected = selectedSpeed == speed
                Button(
                    onClick = {
                        selectedSpeed = speed
                        player.playbackParameters = PlaybackParameters(speed)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (selected) MaterialTheme.colorScheme.primary else Color(0xFF1A1718),
                        contentColor = Color(0xFFE8DCC4)
                    )
                ) {
                    Text("${speed}x", fontSize = 12.sp)
                }
            }
        }

        Text(
            text = "ТОЧНАЯ НАВИГАЦИЯ",
            color = Color(0xFFAAA2A1),
            fontSize = 10.sp,
            letterSpacing = 1.5.sp,
            fontWeight = FontWeight.Bold
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = { player.seekTo((player.currentPosition - 10_000L).coerceAtLeast(0L)) },
                modifier = Modifier.weight(1f)
            ) { Text("−10 сек") }
            OutlinedButton(
                onClick = { player.seekTo(player.currentPosition + 10_000L) },
                modifier = Modifier.weight(1f)
            ) { Text("+10 сек") }
        }

        Text(
            text = "ПОВТОР ФРАГМЕНТА A–B",
            color = Color(0xFFAAA2A1),
            fontSize = 10.sp,
            letterSpacing = 1.5.sp,
            fontWeight = FontWeight.Bold
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = {
                    pointA = player.currentPosition
                    pointB = -1L
                },
                modifier = Modifier.weight(1f)
            ) { Text(if (pointA >= 0L) "A · ${pointA / 1000}s" else "Установить A") }
            OutlinedButton(
                onClick = {
                    val current = player.currentPosition
                    if (pointA >= 0L && current > pointA) pointB = current
                    else {
                        pointA = current
                        pointB = -1L
                    }
                },
                modifier = Modifier.weight(1f)
            ) { Text(if (pointB >= 0L) "B · ${pointB / 1000}s" else "Установить B") }
            OutlinedButton(onClick = {
                pointA = -1L
                pointB = -1L
            }) {
                Text("Сброс")
            }
        }

        if (pointA >= 0L && pointB > pointA) {
            Text(
                text = "Повторяется от ${pointA / 1000}s до ${pointB / 1000}s",
                color = MaterialTheme.colorScheme.secondary,
                fontSize = 12.sp
            )
        }
    }
}


private fun Context.findActivity(): Activity? {
    var current: Context = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return current as? Activity
}
