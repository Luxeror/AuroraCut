package com.luxeron.auroracut.ui.state

import androidx.annotation.StringRes
import com.luxeron.auroracut.R
import com.luxeron.auroracut.domain.media.VideoAsset
import com.luxeron.auroracut.ui.theme.AccentWorld

enum class AuroraDestination(@param:StringRes val title: Int) {
    GALLERY(R.string.library_tab),
    MOMENTS(R.string.moments_tab),
    WORLDS(R.string.worlds_tab),
}

data class AuroraUiState(
    val destination: AuroraDestination = AuroraDestination.GALLERY,
    val world: AccentWorld = AccentWorld.MOROK,
    val selectedMedia: List<VideoAsset> = emptyList(),
    val playingVideo: VideoAsset? = null,
    val startMs: Long = 0,
)

sealed interface AuroraAction {
    data class Navigate(val destination: AuroraDestination) : AuroraAction
    data class SelectWorld(val world: AccentWorld) : AuroraAction
    data class AddMedia(val videos: List<VideoAsset>) : AuroraAction
    data class PlayVideo(val asset: VideoAsset, val startMs: Long = 0) : AuroraAction
    data object ClosePlayer : AuroraAction
}

object AuroraReducer {
    fun reduce(state: AuroraUiState, action: AuroraAction): AuroraUiState =
        when (action) {
            is AuroraAction.Navigate -> state.copy(destination = action.destination, playingVideo = null, startMs = 0)
            is AuroraAction.SelectWorld -> state.copy(world = action.world)
            is AuroraAction.AddMedia -> state.copy(
                selectedMedia = (action.videos + state.selectedMedia).distinctBy { it.uri },
            )
            is AuroraAction.PlayVideo -> state.copy(playingVideo = action.asset, startMs = action.startMs.coerceAtLeast(0))
            AuroraAction.ClosePlayer -> state.copy(playingVideo = null, startMs = 0)
        }
}
