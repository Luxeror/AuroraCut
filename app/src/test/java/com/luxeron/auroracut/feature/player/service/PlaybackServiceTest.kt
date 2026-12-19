package com.luxeron.auroracut.feature.player.service

import android.content.Intent
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import com.luxeron.auroracut.domain.media.VideoAsset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@UnstableApi
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PlaybackServiceTest {
    @Test
    fun rebindPreservesLoopUntilNewClipOrExplicitExit() {
        val controller = Robolectric.buildService(PlaybackService::class.java).create()
        try {
            val service = controller.get()
            val clip = VideoAsset("123", "content://media/123", "Lake", 6000L, 0, 0, 0, 0, null)
            assertNull(service.onBind(Intent("unrecognized")))
            val binder = service.onBind(Intent(PlaybackService.ACTION_BIND_PLAYER)) as PlaybackService.LocalBinder
            val player = binder.attach(clip).player
            assertSame(player, service.sessions.single().player)
            player.setMediaItem(MediaItem.fromUri(clip.uri))
            service.setLoop(1000, 3000)
            assertEquals(1000L, player.currentPosition)
            assertEquals(PlaybackLoop.at(1000, 3000, 6000), binder.attach(clip).loop)
            assertEquals(clip, PlaybackService.currentVideo)
            player.playWhenReady = true
            service.onScreenHidden()
            assertTrue(player.playWhenReady)
            service.backgroundEnabled = false
            binder.attach(clip).onScreenHidden()
            assertFalse(player.playWhenReady)

            val other = clip.copy(id = "456", uri = "content://media/456")
            assertEquals(PlaybackLoop.Empty, binder.attach(other).loop)
            assertEquals(other, PlaybackService.currentVideo)
            assertTrue(service.backgroundEnabled)
            service.exitPlayer()
            assertNull(PlaybackService.currentVideo)
            assertEquals(0, player.mediaItemCount)
        } finally {
            controller.destroy()
        }
    }
}
