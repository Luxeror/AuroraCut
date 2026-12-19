package com.luxeron.auroracut.domain.media

interface GalleryRepository {
    suspend fun loadVideos(): List<VideoAsset>
    suspend fun readPlace(video: VideoAsset): PlaceCell?
}
