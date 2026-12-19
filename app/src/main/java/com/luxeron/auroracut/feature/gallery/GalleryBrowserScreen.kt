package com.luxeron.auroracut.feature.gallery

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.util.Size
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.luxeron.auroracut.domain.media.VideoAsset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun GalleryBrowserScreen(
    viewModel: GalleryViewModel,
    importedMediaCount: Int,
    onImport: () -> Unit,
    onPlay: (VideoAsset) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsState()
    var permissionRevision by remember { mutableIntStateOf(0) }
    val hasAccess = remember(permissionRevision) { hasVideoReadPermission(context) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        permissionRevision++
        if (hasVideoReadPermission(context)) viewModel.refresh()
    }

    LaunchedEffect(hasAccess) {
        if (hasAccess) viewModel.refresh()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .padding(horizontal = 18.dp)
            .padding(top = 20.dp, bottom = 8.dp)
    ) {
        Text(
            text = "AURORACUT  /  MOROK",
            color = MaterialTheme.colorScheme.secondary,
            fontSize = 10.sp,
            letterSpacing = 2.4.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Медиатека",
            color = MaterialTheme.colorScheme.onBackground,
            fontSize = 30.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 7.dp)
        )
        Text(
            text = "Твои видео. Без загрузки в облако.",
            color = Color(0xFFAAA2A1),
            fontSize = 13.sp,
            modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
        )

        if (importedMediaCount > 0) {
            Text(
                text = "Добавлено через импорт в этой сессии: $importedMediaCount",
                color = MaterialTheme.colorScheme.secondary,
                fontSize = 11.sp,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }

        if (hasAccess) {
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = viewModel::setSearchQuery,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("Поиск по названию или папке") },
                shape = RoundedCornerShape(14.dp)
            )
        }

        when {
            !hasAccess -> {
                PermissionState(
                    onRequest = {
                        permissionLauncher.launch(requiredVideoPermissions())
                    }
                )
            }
            state.isLoading -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.secondary)
                }
            }
            state.errorMessage != null -> {
                EmptyGalleryState(
                    title = "Не удалось открыть медиатеку",
                    description = state.errorMessage.orEmpty(),
                    actionLabel = "Повторить",
                    onAction = viewModel::refresh
                )
            }
            state.videos.isEmpty() -> {
                EmptyGalleryState(
                    title = "Видео пока не найдены",
                    description = "Добавь ролики в память устройства или импортируй их из файлов.",
                    actionLabel = "Импортировать видео",
                    onAction = onImport
                )
            }
            state.filteredVideos.isEmpty() -> {
                EmptyGalleryState(
                    title = "Ничего не найдено",
                    description = "Измени поисковый запрос, чтобы увидеть подходящие ролики.",
                    actionLabel = "Очистить поиск",
                    onAction = { viewModel.setSearchQuery("") }
                )
            }
            else -> {
                val groupedVideos = remember(state.filteredVideos) {
                    state.filteredVideos.groupBy { formatDay(it.dateAddedMs) }
                }
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 148.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = 12.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    groupedVideos.forEach { (day, dayVideos) ->
                        item(
                            key = "day-$day",
                            span = { GridItemSpan(maxLineSpan) }
                        ) {
                            Text(
                                text = day,
                                color = MaterialTheme.colorScheme.secondary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.7.sp,
                                modifier = Modifier.padding(top = 8.dp, bottom = 1.dp)
                            )
                        }
                        items(dayVideos, key = { it.id }) { video ->
                            VideoCard(video = video, onClick = { onPlay(video) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionState(onRequest: () -> Unit) {
    EmptyGalleryState(
        title = "Открой доступ к видео",
        description = "AuroraCut читает медиатеку только на устройстве. Разрешение нужно для списка роликов и миниатюр.",
        actionLabel = "Разрешить доступ",
        onAction = onRequest
    )
}

@Composable
private fun EmptyGalleryState(
    title: String,
    description: String,
    actionLabel: String,
    onAction: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "✧",
            color = MaterialTheme.colorScheme.secondary,
            fontSize = 30.sp
        )
        Text(
            text = title,
            color = MaterialTheme.colorScheme.onBackground,
            fontSize = 19.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 10.dp)
        )
        Text(
            text = description,
            color = Color(0xFFAAA2A1),
            fontSize = 13.sp,
            lineHeight = 19.sp,
            modifier = Modifier.padding(top = 7.dp, bottom = 18.dp)
        )
        Button(
            onClick = onAction,
            modifier = Modifier.fillMaxWidth().height(50.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = Color(0xFFFFF3E6)
            ),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text(actionLabel, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun VideoCard(
    video: VideoAsset,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        color = Color(0xFF100D0E),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, Color(0xFF282326))
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 10f)
                    .background(Color(0xFF211B1D))
            ) {
                VideoThumbnail(video.uri)
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp),
                    color = Color.Black.copy(alpha = 0.78f),
                    shape = RoundedCornerShape(5.dp)
                ) {
                    Text(
                        text = formatDuration(video.durationMs),
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                    )
                }
            }
            Text(
                text = video.displayName.ifBlank { "Видео" },
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 12.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 9.dp)
            )
            Text(
                text = if (video.width > 0 && video.height > 0) {
                    "${video.width} × ${video.height}"
                } else {
                    formatFileSize(video.sizeBytes)
                },
                color = Color(0xFF898183),
                fontSize = 10.sp,
                modifier = Modifier.padding(start = 9.dp, end = 9.dp, bottom = 9.dp)
            )
        }
    }
}

@Composable
private fun VideoThumbnail(uri: String) {
    val context = LocalContext.current
    val bitmap by produceState<ImageBitmap?>(initialValue = null, key1 = uri) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.loadThumbnail(
                    Uri.parse(uri),
                    Size(640, 400),
                    null
                ).asImageBitmap()
            }.getOrNull()
        }
    }

    if (bitmap != null) {
        Image(
            bitmap = bitmap!!,
            contentDescription = "Миниатюра видео",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    } else {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text("▶", color = Color(0xFFB3121A), fontSize = 27.sp)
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

private fun hasVideoReadPermission(context: Context): Boolean {
    fun granted(permission: String) =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

    return when {
        Build.VERSION.SDK_INT >= 34 ->
            granted(Manifest.permission.READ_MEDIA_VIDEO) ||
                granted(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED)
        Build.VERSION.SDK_INT >= 33 -> granted(Manifest.permission.READ_MEDIA_VIDEO)
        else -> granted(Manifest.permission.READ_EXTERNAL_STORAGE)
    }
}

private fun formatDuration(durationMs: Long): String {
    val totalSeconds = (durationMs / 1_000L).coerceAtLeast(0L)
    val hours = totalSeconds / 3_600L
    val minutes = (totalSeconds % 3_600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0) {
        String.format(Locale.getDefault(), "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.getDefault(), "%d:%02d", minutes, seconds)
    }
}

private fun formatFileSize(sizeBytes: Long): String = when {
    sizeBytes >= 1024L * 1024L * 1024L ->
        String.format(Locale.getDefault(), "%.1f ГБ", sizeBytes / (1024.0 * 1024.0 * 1024.0))
    sizeBytes >= 1024L * 1024L ->
        String.format(Locale.getDefault(), "%.0f МБ", sizeBytes / (1024.0 * 1024.0))
    else -> String.format(Locale.getDefault(), "%.0f КБ", sizeBytes / 1024.0)
}

private fun formatDay(timestampMs: Long): String =
    SimpleDateFormat("EEEE, d MMMM", Locale.getDefault())
        .format(Date(timestampMs))
        .replaceFirstChar { it.titlecase(Locale.getDefault()) }
