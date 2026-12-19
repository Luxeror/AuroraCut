package com.luxeron.auroracut.feature.player

import android.app.PictureInPictureParams
import android.content.pm.PackageManager
import android.graphics.Rect
import android.os.Build
import android.util.Rational
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.app.PictureInPictureModeChangedInfo
import androidx.core.util.Consumer
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import com.luxeron.auroracut.R
import com.luxeron.auroracut.domain.media.VideoAsset
import com.luxeron.auroracut.feature.player.service.rememberPlayback

@UnstableApi
private fun Player.openClip(asset: VideoAsset, startMs: Long) {
    val item = MediaItem.Builder()
        .setUri(asset.uri)
        .setMediaId(asset.uri)
        .setMediaMetadata(MediaMetadata.Builder().setTitle(asset.displayName).build())
        .build()
    trackSelectionParameters = trackSelectionParameters.buildUpon()
        .clearOverridesOfType(C.TRACK_TYPE_TEXT)
        .setPreferredTextLabels()
        .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
        .build()
    setMediaItem(item, startMs.coerceAtLeast(0L))
    prepare()
    play()
}

@Composable
private fun rememberPip(activity: ComponentActivity?): Boolean {
    var pip by remember(activity) { mutableStateOf(activity?.isInPictureInPictureMode == true) }
    DisposableEffect(activity) {
        val listener = Consumer<PictureInPictureModeChangedInfo> { pip = it.isInPictureInPictureMode }
        activity?.addOnPictureInPictureModeChangedListener(listener)
        onDispose { activity?.removeOnPictureInPictureModeChangedListener(listener) }
    }
    return pip
}

private fun ComponentActivity.enterPip(bounds: Rect, player: Player) {
    val size = player.videoSize
    val ratio = (size.width * size.pixelWidthHeightRatio / size.height)
        .takeIf { it.isFinite() && it > 0 } ?: (16f / 9)
    val params = PictureInPictureParams.Builder()
        .setAspectRatio(Rational((ratio.coerceIn(0.42f, 2.38f) * 1000).toInt(), 1000))
        .setSourceRectHint(bounds)
        .apply { if (Build.VERSION.SDK_INT >= 31) setAutoEnterEnabled(false) }
        .build()
    val entered = try {
        enterPictureInPictureMode(params)
    } catch (_: IllegalStateException) {
        false
    } catch (_: IllegalArgumentException) {
        false
    } catch (_: SecurityException) {
        false
    }
    if (!entered) Toast.makeText(this, R.string.player_pip_failed, Toast.LENGTH_SHORT).show()
}

@Composable
private fun PlayerTitle(
    title: String,
    onExit: () -> Unit,
    onMark: (() -> Unit)?,
    onPip: (() -> Unit)?,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val back = stringResource(R.string.player_back)
        IconButton(onClick = onExit, modifier = Modifier.testTag("player_back").semantics { contentDescription = back }) {
            val ink = MaterialTheme.colorScheme.onBackground
            Canvas(Modifier.size(24.dp)) {
                val path = Path().apply {
                    moveTo(size.width * 0.65f, size.height * 0.16f)
                    lineTo(size.width * 0.30f, size.height * 0.50f)
                    lineTo(size.width * 0.65f, size.height * 0.84f)
                }
                drawPath(path, ink, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
            }
        }
        Text(
            text = title,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.titleMedium,
        )
        if (onMark != null) {
            val mark = stringResource(R.string.player_mark)
            IconButton(onClick = onMark, modifier = Modifier.testTag("mark").semantics { contentDescription = mark }) {
                val accent = MaterialTheme.colorScheme.primary
                Canvas(Modifier.size(24.dp)) {
                    drawPath(
                        Path().apply {
                            moveTo(size.width * 0.2f, size.height * 0.08f)
                            lineTo(size.width * 0.8f, size.height * 0.08f)
                            lineTo(size.width * 0.8f, size.height * 0.94f)
                            lineTo(size.width * 0.5f, size.height * 0.72f)
                            lineTo(size.width * 0.2f, size.height * 0.94f)
                            close()
                        },
                        accent,
                    )
                }
            }
        }
        if (onPip != null) {
            val hint = stringResource(R.string.player_pip)
            IconButton(onClick = onPip, modifier = Modifier.semantics { contentDescription = hint }) {
                val ink = MaterialTheme.colorScheme.onBackground
                Canvas(Modifier.size(24.dp)) {
                    drawRect(ink, Offset(0f, size.height * 0.15f), Size(size.width, size.height * 0.7f), style = Stroke(2.dp.toPx()))
                    drawRect(ink, Offset(size.width * 0.47f, size.height * 0.45f), Size(size.width * 0.4f, size.height * 0.27f))
                }
            }
        }
    }
}

@UnstableApi
@Composable
fun VideoPlayerScreen(
    asset: VideoAsset,
    onBack: () -> Unit,
    onMark: (Long) -> Unit,
    onFindMoments: () -> Unit,
    startMs: Long = 0L,
) {
    val activity = LocalActivity.current as? ComponentActivity
    val pip = rememberPip(activity)
    val supportsPip = remember(activity) {
        activity?.packageManager?.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE) == true
    }
    val bounds = remember { Rect() }
    val playback = rememberPlayback(asset)
    val player = playback.player
    val state = player?.let { rememberTransport(it) }
    var expanded by remember(asset.uri) { mutableStateOf(false) }
    val controls = !pip && (!expanded || state == null || state.failed)
    fun exit() {
        playback.stop()
        onBack()
    }
    BackHandler {
        if (!controls) expanded = false else exit()
    }
    LaunchedEffect(player, asset.uri) {
        if (player != null && player.currentMediaItem?.mediaId != asset.uri) {
            player.openClip(asset, startMs)
        }
    }
    BoxWithConstraints(
        Modifier.fillMaxSize().background(Color.Black)
            .then(if (pip) Modifier else Modifier.windowInsetsPadding(WindowInsets.safeDrawing)),
    ) {
        val panelHeight = maxHeight * 0.48f
        Column(Modifier.fillMaxSize()) {
            if (controls) {
                val available = player?.takeIf { state?.failed == false }
                PlayerTitle(
                    title = asset.displayName,
                    onExit = ::exit,
                    onMark = available?.let { { onMark(it.currentPosition) } },
                    onPip = if (available != null && supportsPip && activity != null) {
                        { activity.enterPip(bounds, available) }
                    } else {
                        null
                    },
                )
            }
            if (player == null || state == null || state.failed) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    if (playback.failed || state?.failed == true) {
                        Column(
                            modifier = Modifier.verticalScroll(rememberScrollState()).padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = stringResource(if (player == null) R.string.player_unavailable else R.string.player_failed),
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            if (player != null) {
                                Button(onClick = { player.openClip(asset, startMs) }) {
                                    Text(stringResource(R.string.player_retry))
                                }
                            }
                        }
                    } else {
                        CircularProgressIndicator()
                    }
                }
            } else {
                VideoSurface(
                    player = player,
                    activity = activity,
                    pip = pip,
                    playing = state.playing,
                    onTap = { expanded = !expanded },
                    modifier = Modifier.fillMaxWidth().weight(1f).onGloballyPositioned {
                        val rect = it.boundsInWindow()
                        bounds.set(rect.left.toInt(), rect.top.toInt(), rect.right.toInt(), rect.bottom.toInt())
                    },
                )
                if (controls) {
                    PlayerControls(
                        player,
                        state,
                        playback,
                        onFindMoments = {
                            playback.stop()
                            onFindMoments()
                        },
                        modifier = Modifier.heightIn(max = panelHeight).padding(horizontal = 8.dp),
                    )
                }
            }
        }
    }
}
