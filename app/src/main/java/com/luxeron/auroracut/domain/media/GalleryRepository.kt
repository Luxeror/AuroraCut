package com.luxeron.auroracut.domain.media

interface GalleryRepository {
    suspend fun loadVideos(): List<VideoAsset>
}
