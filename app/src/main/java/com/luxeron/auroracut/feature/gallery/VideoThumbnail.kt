package com.luxeron.auroracut.feature.gallery

import android.content.ContentResolver
import android.graphics.Bitmap
import android.os.CancellationSignal
import android.util.LruCache
import android.util.Size
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import java.io.IOException
import kotlin.coroutines.resume
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

private data class ThumbnailKey(val uri: String, val version: Long)

private val thumbnailDispatcher = Dispatchers.IO.limitedParallelism(3)
private val cacheBudget = minOf(Runtime.getRuntime().maxMemory() / 24, 12L * 1024 * 1024).toInt()
private val thumbnails = object : LruCache<ThumbnailKey, Bitmap>(cacheBudget) {
    override fun sizeOf(key: ThumbnailKey, value: Bitmap): Int = value.allocationByteCount
}

private suspend fun ContentResolver.thumbnail(id: ThumbnailKey): Bitmap? =
    withContext(thumbnailDispatcher) {
        thumbnails.get(id) ?: suspendCancellableCoroutine<Bitmap?> { continuation ->
            val signal = CancellationSignal()
            continuation.invokeOnCancellation { signal.cancel() }
            val bitmap = try {
                loadThumbnail(id.uri.toUri(), Size(480, 300), signal)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: IOException) {
                null
            } catch (_: RuntimeException) {
                // A documents provider may not implement thumbnails, or its grant was revoked.
                null
            }
            if (bitmap != null && continuation.isActive) thumbnails.put(id, bitmap)
            continuation.resume(bitmap)
        }
    }

@Composable
fun VideoThumbnail(uri: String, version: Long = 0) {
    val resolver = LocalContext.current.contentResolver
    val id = ThumbnailKey(uri, version)
    key(id) {
        val bitmap by produceState<Bitmap?>(initialValue = thumbnails.get(id)) {
            if (value == null) value = resolver.thumbnail(id)
        }
        val image = bitmap
        if (image != null) {
            Image(
                bitmap = image.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                val tint = MaterialTheme.colorScheme.primary
                Canvas(Modifier.size(24.dp)) {
                    drawPath(
                        Path().apply {
                            moveTo(size.width * .2f, 0f)
                            lineTo(size.width, center.y)
                            lineTo(size.width * .2f, size.height)
                            close()
                        },
                        tint
                    )
                }
            }
        }
    }
}
