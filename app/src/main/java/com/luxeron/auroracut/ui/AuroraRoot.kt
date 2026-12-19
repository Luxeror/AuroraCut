package com.luxeron.auroracut.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.util.UnstableApi
import com.luxeron.auroracut.feature.gallery.GalleryBrowserScreen
import com.luxeron.auroracut.feature.gallery.GalleryViewModel
import com.luxeron.auroracut.feature.moments.MomentsScreen
import com.luxeron.auroracut.feature.player.VideoPlayerScreen
import com.luxeron.auroracut.ui.state.AuroraAction
import com.luxeron.auroracut.ui.state.AuroraDestination
import com.luxeron.auroracut.ui.state.StudioViewModel
import com.luxeron.auroracut.ui.theme.AuroraTheme
import com.luxeron.auroracut.ui.theme.GalleryHero
import com.luxeron.auroracut.ui.theme.WorldsScreen
import kotlinx.coroutines.flow.collectLatest

@UnstableApi
@Composable
fun AuroraRoot(studio: StudioViewModel, gallery: GalleryViewModel) {
    val state = studio.state
    val slots = rememberSaveableStateHolder()
    val resources = LocalResources.current
    val snackbars = remember { SnackbarHostState() }
    LaunchedEffect(studio, resources) {
        studio.feedback.collectLatest { snackbars.showSnackbar(resources.getString(it)) }
    }
    val importPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) {
        studio.import(it)
    }
    val highlightPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) {
        if (it != null) studio.findMoments(uri = it)
    }
    val video = state.playingVideo
    BackHandler(video == null && state.destination != AuroraDestination.GALLERY) {
        studio.dispatch(AuroraAction.Navigate(AuroraDestination.GALLERY))
    }

    AuroraTheme(world = state.world) {
        if (video != null) {
            Box(Modifier.fillMaxSize()) {
                key(video.uri) {
                    VideoPlayerScreen(
                        asset = video,
                        onBack = { studio.dispatch(AuroraAction.ClosePlayer) },
                        onMark = { studio.mark(video, it) },
                        onFindMoments = { studio.findMoments(video) },
                        startMs = state.startMs,
                    )
                }
                SnackbarHost(snackbars, Modifier.align(Alignment.BottomCenter).safeDrawingPadding())
            }
        } else {
            Scaffold(
                snackbarHost = { SnackbarHost(snackbars) },
                bottomBar = {
                    Destinations(state.destination) { studio.dispatch(AuroraAction.Navigate(it)) }
                },
            ) { padding ->
                Box(Modifier.fillMaxSize().padding(padding)) {
                    slots.SaveableStateProvider(state.destination.name) {
                        when (state.destination) {
                            AuroraDestination.GALLERY -> GalleryBrowserScreen(
                                viewModel = gallery,
                                importedVideos = state.selectedMedia,
                                onImport = { importPicker.launch(arrayOf("video/*")) },
                                onPlay = { studio.dispatch(AuroraAction.PlayVideo(it)) },
                                hero = { GalleryHero(state.world) },
                            )
                            AuroraDestination.MOMENTS -> {
                                val moments by studio.moments.collectAsStateWithLifecycle(initialValue = emptyList())
                                MomentsScreen(
                                    moments = moments,
                                    analyzing = studio.analyzing,
                                    onChoose = { highlightPicker.launch(arrayOf("video/*")) },
                                    onCancel = studio::cancelScan,
                                    onDelete = studio::remove,
                                    onPlay = { studio.dispatch(AuroraAction.PlayVideo(it.video(), it.positionMs)) },
                                )
                            }
                            AuroraDestination.WORLDS -> WorldsScreen(state.world, studio::select)
                        }
                    }
                    if (studio.importing) LinearProgressIndicator(Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
private fun Destinations(current: AuroraDestination, onSelect: (AuroraDestination) -> Unit) {
    val colors = MaterialTheme.colorScheme
    NavigationBar(containerColor = colors.surface, tonalElevation = 0.dp) {
        AuroraDestination.entries.forEach { tab ->
            NavigationBarItem(
                modifier = Modifier.testTag("tab_" + tab.name),
                selected = current == tab,
                onClick = { onSelect(tab) },
                label = { Text(stringResource(tab.title)) },
                colors = NavigationBarItemDefaults.colors(
                    indicatorColor = colors.primary,
                    selectedIconColor = colors.onPrimary,
                    selectedTextColor = colors.primary,
                    unselectedIconColor = colors.onSurfaceVariant,
                    unselectedTextColor = colors.onSurfaceVariant,
                ),
                icon = {
                    val ink = androidx.compose.material3.LocalContentColor.current
                    Canvas(Modifier.size(24.dp)) {
                        val u = size.width / 24
                        val stroke = Stroke(1.7f * u)
                        when (tab) {
                            AuroraDestination.GALLERY -> {
                                for (x in listOf(3, 14)) for (y in listOf(3, 14)) {
                                    drawRect(ink, Offset(x*u, y*u), Size(7*u, 7*u), style = stroke)
                                }
                            }
                            AuroraDestination.MOMENTS -> drawPath(
                                Path().apply {
                                    moveTo(5*u, 3*u)
                                    lineTo(19*u, 3*u)
                                    lineTo(19*u, 21*u)
                                    lineTo(12*u, 16*u)
                                    lineTo(5*u, 21*u)
                                    close()
                                }, ink, style = stroke,
                            )
                            AuroraDestination.WORLDS -> {
                                drawCircle(ink, radius = 9*u, style = stroke)
                                drawArc(ink, -90f, 180f, true, Offset(3*u, 3*u), Size(18*u, 18*u))
                            }
                        }
                    }
                },
            )
        }
    }
}
