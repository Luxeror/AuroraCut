package com.luxeron.auroracut.feature.player

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import com.luxeron.auroracut.R
import com.luxeron.auroracut.domain.media.VideoAsset
import com.luxeron.auroracut.feature.player.service.PlaybackConnection
import com.luxeron.auroracut.ui.theme.AuroraTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@UnstableApi
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PlayerControlsTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun playPauseSpeedSubtitleAndHighlightActionsReachTheirTargets() {
        val clip = VideoAsset("42", "content://media/42", "Sunset", 6000L, 0, 0, 0, 0, null)
        val playback = PlaybackConnection(clip)
        val activity = compose.activity
        val player = compose.runOnUiThread {
            ExoPlayer.Builder(activity).build().apply {
                // Leave the engine idle. This test exercises control messages, not device decoding.
                setMediaItem(MediaItem.fromUri(clip.uri))
            }
        }
        try {
            var requested = false
            compose.setContent {
                AuroraTheme {
                    PlayerControls(player, rememberTransport(player), playback, onFindMoments = { requested = true })
                }
            }

            compose.onNodeWithText(activity.getString(R.string.player_play)).performClick()
            compose.runOnIdle { assertTrue(player.playWhenReady) }
            compose.onNodeWithText(activity.getString(R.string.player_pause)).performClick()
            compose.runOnIdle { assertFalse(player.playWhenReady) }
            compose.onNodeWithText(activity.getString(R.string.player_speed), substring = true).performClick()
            compose.onNodeWithText("1.5×").performScrollTo().performClick()
            compose.runOnIdle { assertEquals(1.5f, player.playbackParameters.speed, 0f) }

            compose.onNodeWithText(activity.getString(R.string.player_subtitles)).performClick()
            compose.onNodeWithText(activity.getString(R.string.player_subtitles_off)).performClick()
            compose.runOnIdle { assertTrue(C.TRACK_TYPE_TEXT in player.trackSelectionParameters.disabledTrackTypes) }

            compose.onNodeWithTag("find_moments").performScrollTo().performClick()
            compose.runOnIdle { assertTrue(requested) }
        } finally {
            compose.runOnUiThread { player.release() }
        }
    }
}
