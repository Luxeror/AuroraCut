package com.luxeron.auroracut.data.media

import android.content.ContentUris
import android.content.Context
import android.provider.MediaStore
import com.luxeron.auroracut.domain.media.GalleryRepository
import com.luxeron.auroracut.domain.media.VideoAsset
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Singleton
class MediaStoreGalleryRepository @Inject constructor(
    @param:ApplicationContext private val context: Context
) : GalleryRepository {

    override suspend fun loadVideos(): List<VideoAsset> = withContext(Dispatchers.IO) {
        val collection = MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        val projection = arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.DURATION,
            MediaStore.Video.Media.DATE_ADDED,
            MediaStore.Video.Media.SIZE,
            MediaStore.Video.Media.WIDTH,
            MediaStore.Video.Media.HEIGHT,
            MediaStore.Video.Media.RELATIVE_PATH
        )

        val videos = ArrayList<VideoAsset>()
        context.contentResolver.query(
            collection,
            projection,
            null,
            null,
            "${MediaStore.Video.Media.DATE_ADDED} DESC"
        )?.use { cursor ->
            val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
            val nameColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
            val durationColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
            val dateColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_ADDED)
            val sizeColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
            val widthColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.WIDTH)
            val heightColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.HEIGHT)
            val pathColumn = cursor.getColumnIndex(MediaStore.Video.Media.RELATIVE_PATH)

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idColumn)
                val uri = ContentUris.withAppendedId(collection, id)
                val dateAddedSeconds = cursor.getLong(dateColumn)
                videos += VideoAsset(
                    id = id.toString(),
                    uri = uri.toString(),
                    displayName = cursor.getString(nameColumn).orEmpty(),
                    durationMs = cursor.getLong(durationColumn),
                    dateAddedMs = dateAddedSeconds * 1_000L,
                    sizeBytes = cursor.getLong(sizeColumn),
                    width = cursor.getInt(widthColumn),
                    height = cursor.getInt(heightColumn),
                    relativePath = if (pathColumn >= 0 && !cursor.isNull(pathColumn)) {
                        cursor.getString(pathColumn)
                    } else {
                        null
                    }
                )
            }
        }
        videos
    }
}
