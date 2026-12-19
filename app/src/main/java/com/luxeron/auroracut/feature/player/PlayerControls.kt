package com.luxeron.auroracut.feature.player

import android.widget.Toast
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import com.luxeron.auroracut.R
import com.luxeron.auroracut.feature.player.service.PlaybackConnection
import kotlinx.coroutines.delay

internal data class TransportState(
    val running: Boolean,
    val playing: Boolean,
    val ended: Boolean,
    val failed: Boolean,
    val speed: Float,
    val tracks: Tracks,
    val seekable: Boolean,
    val duration: Long,
)

private fun Player.transportState() = TransportState(
    running = playWhenReady && playbackState != Player.STATE_ENDED,
    playing = isPlaying,
    ended = playbackState == Player.STATE_ENDED,
    failed = playerError != null,
    speed = playbackParameters.speed,
    tracks = currentTracks,
    seekable = isCurrentMediaItemSeekable,
    duration = duration,
)

@Composable
internal fun rememberTransport(player: Player): TransportState {
    var state by remember(player) { mutableStateOf(player.transportState()) }
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onEvents(player: Player, events: Player.Events) {
                state = player.transportState()
            }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }
    return state
}

@Composable
private fun SeekRow(player: Player, state: TransportState) {
    var position by remember(player) { mutableLongStateOf(player.currentPosition) }
    var scrub by remember(player) { mutableStateOf<Long?>(null) }
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(player, owner, state.playing) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            do {
                position = player.currentPosition
                delay(200)
            } while (state.playing)
        }
    }
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onEvents(player: Player, events: Player.Events) {
                position = player.currentPosition
            }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = timecode(scrub ?: position),
            style = MaterialTheme.typography.labelMedium,
            fontFamily = FontFamily.Monospace,
        )
        val duration = state.duration.coerceAtLeast(1L)
        val slider = remember(player) { SliderState() }
        val seekLabel = stringResource(R.string.player_seek)
        SideEffect {
            if (scrub == null) slider.value = (position.toFloat() / duration).coerceIn(0f, 1f)
        }
        Slider(
            slider,
            onValueChange = {
                slider.value = it
                scrub = (it * duration.toDouble()).toLong()
            },
            onValueChangeFinished = {
                scrub?.let {
                    player.seekTo(it)
                    position = it
                }
                scrub = null
            },
            enabled = state.seekable && state.duration > 0,
            modifier = Modifier.weight(1f).semantics { contentDescription = seekLabel },
        )
        Text(
            text = if (state.duration > 0) playbackClock(state.duration) else "−:−−",
            style = MaterialTheme.typography.labelMedium,
            fontFamily = FontFamily.Monospace,
        )
    }
}

@Composable
private fun TransportStrip(content: @Composable RowScope.() -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

@Composable
private fun StepRow(player: Player, fps: Float) {
    fun step(forward: Boolean) {
        player.pause()
        player.seekTo(frameTarget(player.currentPosition, fps, forward, player.duration))
    }
    TransportStrip {
        TextButton(onClick = { step(false) }) { Text(stringResource(R.string.player_prev_frame)) }
        Text(
            text = stringResource(R.string.player_frames, fps),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        TextButton(onClick = { step(true) }) { Text(stringResource(R.string.player_next_frame)) }
    }
}

@Composable
private fun SpeedButton(player: Player, speed: Float) {
    var dialog by remember { mutableStateOf(false) }
    TextButton(onClick = { dialog = true }) {
        Text(stringResource(R.string.player_speed) + "  $speed×")
    }
    if (!dialog) return
    AlertDialog(
        onDismissRequest = { dialog = false },
        title = { Text(stringResource(R.string.player_speed)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                listOf(0.25f, 0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f, 3f, 4f).forEach { value ->
                    TextButton(
                        onClick = {
                            player.setPlaybackSpeed(value)
                            dialog = false
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(if (speed == value) "✓  $value×" else "$value×") }
                }
            }
        },
        confirmButton = {},
    )
}

@UnstableApi
@Composable
private fun LoopRow(player: Player, playback: PlaybackConnection) {
    val context = LocalContext.current
    val a = playback.loopA
    val b = playback.loopB
    TransportStrip {
        TextButton(onClick = { playback.setLoop(player.currentPosition, -1) }) {
            Text(if (a >= 0) "A  " + timecode(a) else stringResource(R.string.player_loop_start))
        }
        TextButton(
            enabled = a >= 0,
            onClick = {
                val end = player.currentPosition
                if (end > a) {
                    playback.setLoop(a, end)
                } else {
                    Toast.makeText(context, R.string.player_loop_invalid, Toast.LENGTH_SHORT).show()
                }
            },
        ) { Text(if (b >= 0) "B  " + timecode(b) else stringResource(R.string.player_loop_end)) }
        TextButton(enabled = a >= 0, onClick = { playback.setLoop(-1, -1) }) {
            Text(stringResource(R.string.player_reset))
        }
    }
}

@UnstableApi
@Composable
internal fun PlayerControls(
    player: Player,
    state: TransportState,
    playback: PlaybackConnection,
    onFindMoments: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val fps = remember(state.tracks) {
        state.tracks.groups.firstNotNullOfOrNull { group ->
            if (group.type != C.TRACK_TYPE_VIDEO) return@firstNotNullOfOrNull null
            val index = (0 until group.length).firstOrNull(group::isTrackSelected)
            index?.let { group.getTrackFormat(it).frameRate }?.takeIf { it.isFinite() && it > 0 }
        }
    }
    Surface(modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 8.dp)) {
            SeekRow(player, state)
            TransportStrip {
                TextButton(
                    onClick = { player.seekTo(seekTarget(player.currentPosition, -10_000, state.duration)) },
                    enabled = state.seekable,
                ) { Text(stringResource(R.string.player_before)) }
                Button(
                    onClick = {
                        if (state.running) {
                            player.pause()
                        } else {
                            if (state.ended) player.seekTo(playback.loopA.coerceAtLeast(0))
                            player.play()
                        }
                    },
                ) { Text(stringResource(if (state.running) R.string.player_pause else R.string.player_play)) }
                TextButton(
                    onClick = { player.seekTo(seekTarget(player.currentPosition, 10_000, state.duration)) },
                    enabled = state.seekable,
                ) { Text(stringResource(R.string.player_after)) }
            }
            TransportStrip {
                SpeedButton(player, state.speed)
                SubtitleButton(player, state.tracks)
            }
            if (state.seekable) {
                if (fps != null) StepRow(player, fps)
                LoopRow(player, playback)
            }
            TextButton(
                onClick = onFindMoments,
                modifier = Modifier.fillMaxWidth().testTag("find_moments"),
            ) { Text(stringResource(R.string.player_find)) }
            Row(
                modifier = Modifier.fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .toggleable(
                        value = playback.backgroundEnabled,
                        role = Role.Switch,
                        onValueChange = playback::setBackgroundEnabled,
                    )
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.player_background),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Switch(checked = playback.backgroundEnabled, onCheckedChange = null)
            }
        }
    }
}
