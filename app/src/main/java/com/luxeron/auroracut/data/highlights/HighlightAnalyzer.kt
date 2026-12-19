package com.luxeron.auroracut.data.highlights

import android.content.ContentResolver
import android.content.Context
import android.media.MediaMetadataRetriever
import androidx.core.net.toUri
import com.luxeron.auroracut.domain.highlights.HighlightPicker
import com.luxeron.auroracut.domain.media.VideoAsset
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import javax.inject.Inject

class HighlightAnalyzer @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    /** Returns one to five approximate playback positions, in chronological order. */
    suspend fun analyze(video: VideoAsset): List<Long> = withContext(decoder) {
        val uri = video.uri.toUri()
        require(uri.scheme == ContentResolver.SCHEME_CONTENT)
        MediaMetadataRetriever().use { retriever ->
            retriever.setDataSource(context, uri)
            val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()?.takeIf { it > 0 } ?: video.durationMs
            val picker = HighlightPicker(durationMs)
            for (timeMs in picker.sampleTimesMs) {
                // A native seek is blocking. Stop before starting another one when cancelled.
                ensureActive()
                val bitmap = retriever.getScaledFrameAtTime(
                    timeMs * 1_000,
                    MediaMetadataRetriever.OPTION_CLOSEST,
                    MAX_SIDE,
                    MAX_SIDE
                ) ?: continue
                try {
                    ensureActive()
                    val w = bitmap.width
                    val h = bitmap.height
                    check(w in 1..MAX_SIDE && h in 1..MAX_SIDE)
                    val pixels = IntArray(w * h)
                    bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
                    picker.add(timeMs, w, pixels)
                } finally {
                    bitmap.recycle()
                }
            }
            ensureActive()
            picker.select()
        }
    }

    private companion object {
        const val MAX_SIDE = 96
        // At most one extra local decoder, even during rapid video reselection.
        val decoder = Dispatchers.IO.limitedParallelism(1)
    }
}
