package com.luxeron.auroracut

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.core.content.IntentCompat
import androidx.media3.common.util.UnstableApi
import com.luxeron.auroracut.feature.gallery.GalleryViewModel
import com.luxeron.auroracut.feature.player.service.PlaybackService
import com.luxeron.auroracut.ui.AuroraRoot
import com.luxeron.auroracut.ui.state.AuroraAction
import com.luxeron.auroracut.ui.state.AuroraDestination
import com.luxeron.auroracut.ui.state.StudioViewModel
import dagger.hilt.android.AndroidEntryPoint

@UnstableApi
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val gallery: GalleryViewModel by viewModels()
    private val studio: StudioViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) handle(intent)
        setContent { AuroraRoot(studio, gallery) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handle(intent)
    }

    private fun handle(intent: Intent) {
        if (intent.action == PlaybackService.ACTION_RESUME || intent.action == Intent.ACTION_MAIN) {
            PlaybackService.currentVideo?.let {
                if (studio.state.playingVideo?.uri != it.uri) studio.dispatch(AuroraAction.PlayVideo(it))
            }
            return
        }
        if (intent.type?.startsWith("video/") != true) return
        val uris = try {
            when (intent.action) {
                Intent.ACTION_SEND -> listOfNotNull(
                    IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java),
                )
                Intent.ACTION_SEND_MULTIPLE ->
                    IntentCompat.getParcelableArrayListExtra(intent, Intent.EXTRA_STREAM, Uri::class.java).orEmpty()
                else -> return
            }.filterIsInstance<Uri>()
        } catch (_: RuntimeException) {
            return
        }
        // Never start untrusted shared content automatically or interrupt the active movie.
        if (studio.state.playingVideo == null) {
            studio.dispatch(AuroraAction.Navigate(AuroraDestination.GALLERY))
        }
        studio.import(uris)
    }
}
