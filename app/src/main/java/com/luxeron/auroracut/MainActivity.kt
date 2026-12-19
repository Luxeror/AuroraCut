package com.luxeron.auroracut

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.media3.common.util.UnstableApi
import androidx.activity.viewModels
import com.luxeron.auroracut.feature.gallery.GalleryViewModel
import com.luxeron.auroracut.ui.AuroraRoot
import dagger.hilt.android.AndroidEntryPoint

@UnstableApi
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val galleryViewModel: GalleryViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AuroraRoot(
                initialMedia = extractSharedMedia(intent),
                galleryViewModel = galleryViewModel
            )
        }
    }

    private fun extractSharedMedia(source: Intent?): List<Uri> {
        if (source == null || source.type?.startsWith("video/") != true) return emptyList()
        return when (source.action) {
            Intent.ACTION_SEND -> {
                @Suppress("DEPRECATION")
                listOfNotNull(source.getParcelableExtra<Uri>(Intent.EXTRA_STREAM))
            }
            Intent.ACTION_SEND_MULTIPLE -> {
                @Suppress("DEPRECATION")
                source.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM).orEmpty()
            }
            else -> emptyList()
        }
    }
}
