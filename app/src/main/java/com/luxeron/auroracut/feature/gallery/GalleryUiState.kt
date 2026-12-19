package com.luxeron.auroracut.feature.gallery

import com.luxeron.auroracut.domain.media.VideoAsset

data class GalleryUiState(
    val videos: List<VideoAsset> = emptyList(),
    val isLoading: Boolean = false,
    val hasLoaded: Boolean = false,
    val errorMessage: String? = null,
    val searchQuery: String = ""
) {
    val filteredVideos: List<VideoAsset>
        get() = if (searchQuery.isBlank()) videos else videos.filter {
            it.displayName.contains(searchQuery, ignoreCase = true) ||
                it.relativePath.orEmpty().contains(searchQuery, ignoreCase = true)
        }
}
