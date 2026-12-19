package com.luxeron.auroracut.data.moments

import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.net.toUri
import com.luxeron.auroracut.R
import com.luxeron.auroracut.data.local.AuroraDatabase
import com.luxeron.auroracut.data.local.Moment
import com.luxeron.auroracut.domain.media.VideoAsset
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MomentLibrary @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val database: AuroraDatabase,
) {
    private val resolver get() = context.contentResolver
    private val permissionLock = Mutex()
    private val dao get() = database.momentDao()

    fun observe() = dao.observe()

    // SAF metadata is optional. Don't open every video decoder just to populate the shelf.
    suspend fun resolve(uri: Uri): VideoAsset? = withContext(Dispatchers.IO) {
        if (uri.scheme != ContentResolver.SCHEME_CONTENT || uri.authority.isNullOrEmpty()) {
            return@withContext null
        }
        try {
            val type = resolver.getType(uri)
            if (type != null && !type.startsWith("video/") && type != "application/octet-stream") {
                return@withContext null
            }
            val fields = arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE)
            resolver.query(uri, fields, null, null, null)?.use { cursor ->
                if (!cursor.moveToFirst()) return@use null
                val name = cursor.getColumnIndex(fields[0]).takeIf { it >= 0 }?.let(cursor::getString)
                val size = cursor.getColumnIndex(fields[1]).takeIf { it >= 0 }?.let(cursor::getLong)
                val key = uri.toString()
                VideoAsset(
                    key, key, name?.take(256)?.takeIf(String::isNotBlank) ?: context.getString(R.string.video_name),
                    0, 0, size ?: 0, 0, 0, null,
                )
            }
        } catch (_: RuntimeException) {
            null
        }
    }

    suspend fun save(video: VideoAsset, times: List<Long>, automatic: Boolean): Int =
        withContext(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            val marks = times.filter { it >= 0 }.distinct().map {
                Moment(video.uri, it, video.displayName, now, automatic)
            }
            permissionLock.withLock {
                val added = dao.insert(marks).count { it != -1L }
                // A shared URI may be temporary. MediaStore access is separately controlled by Android.
                if (marks.isNotEmpty()) {
                    try {
                        resolver.takePersistableUriPermission(video.uri.toUri(), Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    } catch (_: SecurityException) {
                        // This provider did not offer a long-term grant. Reopening may require re-selection.
                    }
                }
                added
            }
        }

    suspend fun remove(item: Moment) = withContext(Dispatchers.IO) {
        permissionLock.withLock {
            dao.delete(item)
            if (!dao.contains(item.uri)) {
                try {
                    resolver.releasePersistableUriPermission(item.uri.toUri(), Intent.FLAG_GRANT_READ_URI_PERMISSION)
                } catch (_: SecurityException) {
                    // Nothing persisted for a temporary or revoked grant.
                }
            }
        }
    }
}
