package com.luxeron.auroracut.ui.state

import android.net.Uri
import com.luxeron.auroracut.domain.media.VideoAsset
import com.luxeron.auroracut.ui.theme.AccentWorld

enum class AuroraDestination(val title: String, val glyph: String) {
    GALLERY("Галерея", "▦"),
    PROJECTS("Проекты", "◈"),
    CREATE("Создать", "+"),
    TEMPLATES("Шаблоны", "✧"),
    PROFILE("Профиль", "◉")
}

data class AuroraUiState(
    val destination: AuroraDestination = AuroraDestination.GALLERY,
    val world: AccentWorld = AccentWorld.MOROK,
    val selectedMedia: List<Uri> = emptyList(),
    val playingVideo: VideoAsset? = null
)

sealed interface AuroraAction {
    data class Navigate(val destination: AuroraDestination) : AuroraAction
    data class SelectWorld(val world: AccentWorld) : AuroraAction
    data class AddMedia(val uris: List<Uri>) : AuroraAction
    data class PlayVideo(val asset: VideoAsset) : AuroraAction
    data object ClosePlayer : AuroraAction
}

object AuroraReducer {
    fun reduce(state: AuroraUiState, action: AuroraAction): AuroraUiState =
        when (action) {
            is AuroraAction.Navigate -> state.copy(destination = action.destination, playingVideo = null)
            is AuroraAction.SelectWorld -> state.copy(world = action.world)
            is AuroraAction.AddMedia -> state.copy(
                selectedMedia = (state.selectedMedia + action.uris).distinct()
            )
            is AuroraAction.PlayVideo -> state.copy(playingVideo = action.asset)
            AuroraAction.ClosePlayer -> state.copy(playingVideo = null)
        }
}
