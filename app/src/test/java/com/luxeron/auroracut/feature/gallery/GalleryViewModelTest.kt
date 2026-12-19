package com.luxeron.auroracut.feature.gallery

import com.luxeron.auroracut.domain.media.GalleryRepository
import com.luxeron.auroracut.domain.media.PlaceCell
import com.luxeron.auroracut.domain.media.VideoAsset
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class GalleryViewModelTest {
    private val firstClip = VideoAsset("1", "content://media/1", "first.mp4", 100, 0, 0, 0, 0, null)
    private val secondClip = firstClip.copy(id = "2", uri = "content://media/2", displayName = "second.mp4")
    private val files = Channel<List<VideoAsset>>(Channel.UNLIMITED)
    private val started = CompletableDeferred<Unit>()
    private val cancelled = CompletableDeferred<Unit>()
    private val repository = object : GalleryRepository {
        override suspend fun loadVideos(): List<VideoAsset> = files.receive()

        override suspend fun readPlace(video: VideoAsset): PlaceCell? {
            started.complete(Unit)
            try {
                kotlinx.coroutines.awaitCancellation()
            } finally {
                cancelled.complete(Unit)
            }
        }
    }

    @Before
    fun setupMain() {
        Dispatchers.setMain(Dispatchers.Default.limitedParallelism(1))
    }

    @After
    fun resetMain() {
        Dispatchers.resetMain()
    }

    @Test
    fun reselectingWithSamePermissionHidesPreviousResultsBeforeNewQueryReturns() = runBlocking(Dispatchers.Main) {
        withTimeout(5_000) {
            val model = GalleryViewModel(repository)
            files.send(listOf(firstClip))
            model.refresh(GalleryAccess.SELECTED)
            model.uiState.first { it.feed.sections.isNotEmpty() }

            model.refresh(GalleryAccess.SELECTED)
            assertTrue(model.uiState.value.feed.sections.isEmpty())
            files.send(listOf(secondClip))
            val fresh = model.uiState.first { it.feed.sections.isNotEmpty() }
            assertEquals(listOf(secondClip), fresh.feed.sections.values.flatten())

            model.setImports(listOf(firstClip))
            model.refresh(GalleryAccess.NONE)
            val denied = model.uiState.first { it.feed.sections.isNotEmpty() }
            assertTrue(denied.videos.isEmpty())
            assertEquals(listOf(firstClip), denied.feed.sections.values.flatten())
        }
    }

    @Test
    fun leavingPlacesCancelsActiveReadAndNeverPublishesItsTags() = runBlocking(Dispatchers.Main) {
        withTimeout(5_000) {
            val model = GalleryViewModel(repository)
            files.send(listOf(firstClip, secondClip))
            model.refresh(GalleryAccess.FULL)
            model.selectMode(GalleryMode.PLACES)
            model.uiState.first { it.feed.nextBatch.isNotEmpty() }
            assertTrue(!started.isCompleted)
            model.locateNextBatch()
            started.await()
            model.selectMode(GalleryMode.SIZE)
            cancelled.await()
            val fresh = model.uiState.first { Heading.Largest in it.feed.sections }
            assertTrue(!fresh.isLocating)
            assertTrue(fresh.places.isEmpty())
        }
    }
}
