package com.luxeron.auroracut.feature.gallery

import com.luxeron.auroracut.domain.media.VideoAsset
import org.junit.Assert.assertEquals
import org.junit.Test

class GalleryUiStateTest {

    private val clips = listOf(
        VideoAsset(
            id = "1",
            uri = "content://media/external/video/media/1",
            displayName = "GoPro_Action.mp4",
            durationMs = 12_500,
            dateAddedMs = 1_700_000_000_000,
            sizeBytes = 12_000_000,
            width = 3840,
            height = 2160,
            relativePath = "Movies/Trips/"
        ),
        VideoAsset(
            id = "2",
            uri = "content://media/external/video/media/2",
            displayName = "Family_Day.mp4",
            durationMs = 45_000,
            dateAddedMs = 1_700_000_100_000,
            sizeBytes = 4_000_000,
            width = 1920,
            height = 1080,
            relativePath = "Movies/Family/"
        )
    )

    @Test
    fun blankSearchReturnsEveryVideo() {
        assertEquals(2, GalleryUiState(videos = clips).filteredVideos.size)
    }

    @Test
    fun searchMatchesFileNameWithoutCaseSensitivity() {
        val result = GalleryUiState(videos = clips, searchQuery = "gopro").filteredVideos
        assertEquals(listOf("1"), result.map { it.id })
    }

    @Test
    fun searchMatchesRelativeFolder() {
        val result = GalleryUiState(videos = clips, searchQuery = "family").filteredVideos
        assertEquals(listOf("2"), result.map { it.id })
    }
}
