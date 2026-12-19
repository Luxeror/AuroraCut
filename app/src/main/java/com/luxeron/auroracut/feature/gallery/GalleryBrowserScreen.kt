package com.luxeron.auroracut.feature.gallery

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.text.format.Formatter
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.luxeron.auroracut.R
import com.luxeron.auroracut.domain.media.VideoAsset
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun GalleryBrowserScreen(
    viewModel: GalleryViewModel,
    importedVideos: List<VideoAsset>,
    onImport: () -> Unit,
    onPlay: (VideoAsset) -> Unit,
    modifier: Modifier = Modifier,
    hero: @Composable () -> Unit = {}
) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var requested by rememberSaveable { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        // Most devices return the permission result before onResume.
        if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            viewModel.refresh(context.videoAccess())
        }
    }

    LifecycleResumeEffect(viewModel) {
        viewModel.refresh(context.videoAccess())
        onPauseOrDispose { viewModel.stopLocating() }
    }
    LaunchedEffect(importedVideos) { viewModel.setImports(importedVideos) }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 144.dp),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item("hero", span = { GridItemSpan(maxLineSpan) }) { hero() }
        item("actions", span = { GridItemSpan(maxLineSpan) }) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onImport,
                    modifier = Modifier.weight(1f).heightIn(min = 50.dp).testTag("import"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(stringResource(R.string.gallery_import), fontWeight = FontWeight.Bold)
                }
                if (state.access != GalleryAccess.NONE) {
                    OutlinedButton(
                        onClick = { viewModel.refresh(context.videoAccess()) },
                        enabled = !state.isLoading,
                        modifier = Modifier.heightIn(min = 50.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) { Text(stringResource(R.string.gallery_refresh)) }
                }
            }
        }
        if (state.access != GalleryAccess.FULL) {
            item("access", span = { GridItemSpan(maxLineSpan) }) {
                AccessCard(state.access == GalleryAccess.SELECTED, requested) {
                    requested = true
                    permissionLauncher.launch(requiredVideoPermissions())
                }
            }
        }
        if (state.isLoading) {
            item("loading", span = { GridItemSpan(maxLineSpan) }) {
                LinearProgressIndicator(Modifier.fillMaxWidth())
            }
        }
        if (state.failed) {
            item("error", span = { GridItemSpan(maxLineSpan) }) {
                Text(stringResource(R.string.gallery_error), color = MaterialTheme.colorScheme.onSurface)
            }
        }
        if (state.videos.isNotEmpty() || state.imports.isNotEmpty()) {
            item("filters", span = { GridItemSpan(maxLineSpan) }) {
                Filters(state, viewModel::setSearchQuery, viewModel::selectMode)
            }
            if (state.mode == GalleryMode.PLACES && state.videos.isNotEmpty()) {
                item("places", span = { GridItemSpan(maxLineSpan) }) {
                    PlaceControls(state, viewModel::locateNextBatch, viewModel::stopLocating)
                }
            }
            if (state.feed.sections.isEmpty() && state.searchQuery.isNotBlank()) {
                item("noResults", span = { GridItemSpan(maxLineSpan) }) {
                    Text(stringResource(R.string.gallery_no_matches))
                }
            }
            state.feed.sections.forEach { (heading, videos) ->
                item("heading:$heading", span = { GridItemSpan(maxLineSpan) }, contentType = "heading") {
                    SectionHeader(heading, videos.size)
                }
                items(videos, key = { it.uri }, contentType = { "video" }) { video ->
                    VideoCard(video, onPlay)
                }
            }
        } else if (state.access != GalleryAccess.NONE && !state.failed && !state.isLoading) {
            item("empty", span = { GridItemSpan(maxLineSpan) }) {
                Text(stringResource(R.string.gallery_empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun AccessCard(partial: Boolean, requested: Boolean, request: () -> Unit) {
    val context = LocalContext.current
    Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(18.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                stringResource(if (partial) R.string.gallery_partial else R.string.gallery_notice),
                style = MaterialTheme.typography.bodyMedium
            )
            Row(Modifier.horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(onClick = request, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(if (partial) R.string.gallery_reselect else R.string.gallery_request))
                }
                if (requested) {
                    TextButton(onClick = {
                        context.startActivity(
                            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
                        )
                    }) { Text(stringResource(R.string.gallery_settings)) }
                }
            }
        }
    }
}

@Composable
private fun Filters(state: GalleryUiState, search: (String) -> Unit, select: (GalleryMode) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
            value = state.searchQuery,
            onValueChange = search,
            modifier = Modifier.fillMaxWidth().testTag("gallerySearch"),
            singleLine = true,
            placeholder = { Text(stringResource(R.string.gallery_search)) },
            shape = RoundedCornerShape(14.dp),
            trailingIcon = if (state.searchQuery.isEmpty()) null else {
                { TextButton(onClick = { search("") }) { Text(stringResource(R.string.gallery_clear)) } }
            }
        )
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GalleryMode.entries.forEach { mode ->
                if (mode == GalleryMode.PLACES && state.videos.isEmpty()) return@forEach
                val active = mode == state.mode
                Surface(
                    onClick = { select(mode) },
                    modifier = Modifier.heightIn(min = 48.dp).semantics { selected = active },
                    shape = RoundedCornerShape(14.dp),
                    color = if (active) colors.secondary else colors.surfaceVariant,
                    contentColor = if (active) colors.onSecondary else colors.onSurfaceVariant
                ) {
                    Box(Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                        val label = when (mode) {
                            GalleryMode.DATE -> R.string.gallery_date
                            GalleryMode.FOLDER -> R.string.gallery_folder
                            GalleryMode.DURATION -> R.string.gallery_longest
                            GalleryMode.SIZE -> R.string.gallery_largest
                            GalleryMode.PLACES -> R.string.gallery_places
                        }
                        Text(stringResource(label), style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaceControls(state: GalleryUiState, locate: () -> Unit, cancel: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(R.string.gallery_place_info),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (state.isLocating) {
            LinearProgressIndicator(Modifier.fillMaxWidth())
            TextButton(onClick = cancel) { Text(stringResource(R.string.gallery_cancel)) }
        } else if (state.feed.nextBatch.isNotEmpty()) {
            OutlinedButton(onClick = locate, enabled = !state.isLoading, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.gallery_scan, state.feed.nextBatch.size))
            }
        }
    }
}

@Composable
private fun SectionHeader(heading: Heading, count: Int) {
    val locale = LocalConfiguration.current.locales[0]
    val title = when (heading) {
        Heading.Imports -> stringResource(R.string.gallery_imports)
        Heading.Largest -> stringResource(R.string.gallery_largest)
        Heading.Longest -> stringResource(R.string.gallery_longest)
        Heading.Unchecked -> stringResource(R.string.gallery_unchecked)
        is Heading.Folder -> heading.path.ifBlank { stringResource(R.string.gallery_unknown_folder) }
        is Heading.Day -> heading.date?.format(DateTimeFormatter.ofPattern("d MMMM yyyy", locale))
            ?: stringResource(R.string.gallery_unknown_date)
        is Heading.Place -> heading.area?.let {
            String.format(Locale.ROOT, "%.2f°   %.2f°", it.latitude / 100.0, it.longitude / 100.0)
        } ?: stringResource(R.string.gallery_unknown_place)
    }
    Row(
        Modifier.fillMaxWidth().padding(top = 6.dp).semantics { heading() },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            title,
            modifier = Modifier.weight(1f),
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            count.toString(),
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 8.dp)
        )
    }
}

@Composable
private fun VideoCard(video: VideoAsset, onPlay: (VideoAsset) -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        onClick = { onPlay(video) },
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(15.dp)
    ) {
        Column {
            Box(Modifier.fillMaxWidth().aspectRatio(1.6f)) {
                VideoThumbnail(video.uri, video.dateModifiedMs)
                if (video.durationMs > 0) {
                    Surface(
                        modifier = Modifier.align(Alignment.BottomEnd).padding(7.dp),
                        color = Color.Black.copy(alpha = 0.8f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = formatDuration(video.durationMs),
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }
                }
            }
            Column(Modifier.padding(10.dp)) {
                Text(
                    text = video.displayName.ifBlank { stringResource(R.string.gallery_video) },
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val metadata = listOfNotNull(
                    if (video.width > 0 && video.height > 0) "${video.width} × ${video.height}" else null,
                    if (video.sizeBytes > 0) Formatter.formatShortFileSize(LocalContext.current, video.sizeBytes) else null
                )
                if (metadata.isNotEmpty()) {
                    Text(
                        text = metadata.joinToString("  ·  "),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

private fun requiredVideoPermissions(): Array<String> = when {
    Build.VERSION.SDK_INT >= 34 -> arrayOf(
        Manifest.permission.READ_MEDIA_VIDEO,
        Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
    )
    Build.VERSION.SDK_INT >= 33 -> arrayOf(Manifest.permission.READ_MEDIA_VIDEO)
    else -> arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
}

private fun Context.videoAccess(): GalleryAccess {
    fun granted(permission: String) = ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED
    return when {
        Build.VERSION.SDK_INT >= 33 && granted(Manifest.permission.READ_MEDIA_VIDEO) -> GalleryAccess.FULL
        Build.VERSION.SDK_INT >= 34 && granted(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED) -> GalleryAccess.SELECTED
        Build.VERSION.SDK_INT < 33 && granted(Manifest.permission.READ_EXTERNAL_STORAGE) -> GalleryAccess.FULL
        else -> GalleryAccess.NONE
    }
}

internal fun formatDuration(durationMs: Long): String {
    val total = (durationMs / 1_000L).coerceAtLeast(0L)
    val hours = total / 3_600L
    val minutes = total % 3_600L / 60L
    val seconds = total % 60L
    return if (hours > 0) {
        String.format(Locale.ROOT, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.ROOT, "%d:%02d", minutes, seconds)
    }
}
