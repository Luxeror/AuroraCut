package com.luxeron.auroracut.feature.moments

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luxeron.auroracut.R
import com.luxeron.auroracut.data.local.Moment
import com.luxeron.auroracut.feature.gallery.VideoThumbnail
import java.util.Locale

private fun clock(ms: Long): String =
    String.format(Locale.ROOT, "%02d:%02d.%03d", ms / 60000, ms / 1000 % 60, ms % 1000)

@Composable
fun MomentsScreen(
    moments: List<Moment>,
    analyzing: Boolean,
    onChoose: () -> Unit,
    onCancel: () -> Unit,
    onDelete: (Moment) -> Unit,
    onPlay: (Moment) -> Unit,
) {
    var deleting by remember { mutableStateOf<Moment?>(null) }
    val colors = MaterialTheme.colorScheme
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item("header") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    stringResource(R.string.moments_tab),
                    Modifier.semantics { heading() },
                    fontWeight = FontWeight.Bold,
                    fontSize = 26.sp,
                    fontFamily = FontFamily.Serif,
                )
                Text(stringResource(R.string.moments_info), color = colors.onSurfaceVariant)
                if (analyzing) {
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                    Text(stringResource(R.string.scanning))
                }
                Button(
                    onClick = if (analyzing) onCancel else onChoose,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("analyze"),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Text(stringResource(if (analyzing) R.string.cancel_scan else R.string.find_video))
                }
                Text(
                    stringResource(R.string.moments_note),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                )
            }
        }
        items(moments, key = { "${it.positionMs}:${it.uri}" }) { item ->
            Surface(
                onClick = { onPlay(item) },
                shape = RoundedCornerShape(16.dp),
                color = colors.surface,
                modifier = Modifier.fillMaxWidth().testTag("moment"),
            ) {
                Row(
                    Modifier.padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(72.dp).clip(RoundedCornerShape(10.dp))) { VideoThumbnail(item.uri) }
                    Column(Modifier.weight(1f)) {
                        Text(clock(item.positionMs), fontFamily = FontFamily.Monospace, color = colors.primary)
                        Text(item.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            stringResource(if (item.automatic) R.string.auto_mark else R.string.manual_mark),
                            color = colors.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    val description = stringResource(R.string.remove_mark)
                    IconButton(
                        onClick = { deleting = item },
                        modifier = Modifier.size(48.dp).semantics { contentDescription = description }.testTag("delete"),
                    ) {
                        Canvas(Modifier.size(14.dp)) {
                            drawLine(colors.onSurface, Offset.Zero, Offset(size.width, size.height), 2.dp.toPx())
                            drawLine(colors.onSurface, Offset(size.width, 0f), Offset(0f, size.height), 2.dp.toPx())
                        }
                    }
                }
            }
        }
    }
    deleting?.let { selected ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text(stringResource(R.string.remove_title, clock(selected.positionMs))) },
            text = { Text(selected.title) },
            confirmButton = {
                TextButton(onClick = {
                    deleting = null
                    onDelete(selected)
                }, modifier = Modifier.testTag("confirm_delete")) {
                    Text(stringResource(R.string.remove_mark))
                }
            },
            dismissButton = {
                TextButton(onClick = { deleting = null }) { Text(stringResource(R.string.keep_mark)) }
            },
        )
    }
}
