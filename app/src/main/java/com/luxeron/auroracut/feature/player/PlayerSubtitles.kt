package com.luxeron.auroracut.feature.player

import android.content.ContentResolver
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import com.luxeron.auroracut.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@UnstableApi
private fun ContentResolver.readSubtitle(uri: Uri): MediaItem.SubtitleConfiguration? {
    if (uri.scheme != ContentResolver.SCHEME_CONTENT) return null
    val column = OpenableColumns.DISPLAY_NAME
    val file = query(uri, arrayOf(column), null, null, null)?.use {
        if (it.moveToFirst()) it.getString(0) else null
    } ?: return null
    val mime = when (file.substringAfterLast('.', "").lowercase()) {
        "srt" -> MimeTypes.APPLICATION_SUBRIP
        "vtt" -> MimeTypes.TEXT_VTT
        "ass", "ssa" -> MimeTypes.TEXT_SSA
        else -> return null
    }
    return MediaItem.SubtitleConfiguration.Builder(uri)
        .setMimeType(mime)
        .setLabel(file)
        .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
        .build()
}

@UnstableApi
@Composable
internal fun SubtitleButton(player: Player, tracks: Tracks) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showDialog by remember { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val item = player.currentMediaItem ?: return@rememberLauncherForActivityResult
        scope.launch {
            val subtitle = withContext(Dispatchers.IO) {
                try {
                    context.contentResolver.readSubtitle(uri)
                } catch (_: RuntimeException) {
                    null
                }
            }
            if (subtitle == null) {
                Toast.makeText(context, R.string.player_wrong_subtitle, Toast.LENGTH_LONG).show()
            } else if (item.mediaId == player.currentMediaItem?.mediaId) {
                player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                    .clearOverridesOfType(C.TRACK_TYPE_TEXT)
                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                    .setPreferredTextLabels(subtitle.label.orEmpty())
                    .build()
                player.setMediaItem(
                    item.buildUpon().setSubtitleConfigurations(listOf(subtitle)).build(),
                    player.currentPosition,
                )
                player.prepare()
            }
        }
    }

    TextButton(onClick = { showDialog = true }) { Text(stringResource(R.string.player_subtitles)) }
    if (!showDialog) return

    fun select(override: TrackSelectionOverride?) {
        player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
            .clearOverridesOfType(C.TRACK_TYPE_TEXT)
            .setPreferredTextLabels()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, override == null)
            .apply { if (override != null) setOverrideForType(override) }
            .build()
        showDialog = false
    }

    AlertDialog(
        onDismissRequest = { showDialog = false },
        title = { Text(stringResource(R.string.player_subtitles)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                TextButton(onClick = { select(null) }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.player_subtitles_off))
                }
                var number = 0
                tracks.groups.filter { it.type == C.TRACK_TYPE_TEXT }.forEach { group ->
                    for (index in 0 until group.length) {
                        if (!group.isTrackSupported(index)) continue
                        number++
                        val format = group.getTrackFormat(index)
                        val label = format.label ?: format.language ?: stringResource(R.string.player_track, number)
                        TextButton(
                            onClick = { select(TrackSelectionOverride(group.mediaTrackGroup, index)) },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(if (group.isTrackSelected(index)) "✓ $label" else label)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    showDialog = false
                    // File providers often report SRT / ASS as generic binary documents.
                    picker.launch(arrayOf("*/*"))
                },
            ) {
                Text(stringResource(R.string.player_choose_subtitle))
            }
        },
    )
}
