package com.luxeron.auroracut.feature.gallery

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.luxeron.auroracut.domain.media.GalleryRepository
import com.luxeron.auroracut.domain.media.VideoAsset
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@HiltViewModel
class GalleryViewModel @Inject constructor(
    private val galleryRepository: GalleryRepository
) : ViewModel() {
    private val mutableState = MutableStateFlow(GalleryUiState())
    val uiState = mutableState.asStateFlow()
    private var state: GalleryUiState
        get() = mutableState.value
        set(value) { mutableState.value = value }

    private val indexDispatcher = Dispatchers.Default.limitedParallelism(1)
    private var refreshJob: Job? = null
    private var indexJob: Job? = null
    private var placeJob: Job? = null

    fun refresh(access: GalleryAccess) {
        refreshJob?.cancel()
        stopLocating()
        if (access == GalleryAccess.NONE && state.access == access) return
        // The selected set can change without a change to the permission bit.
        if (access != GalleryAccess.FULL || access != state.access) {
            state = state.copy(
                access = access, videos = emptyList(), places = emptyMap(), feed = GalleryFeed(),
                mode = if (access == GalleryAccess.NONE && state.mode == GalleryMode.PLACES) GalleryMode.DATE else state.mode,
                isLoading = false, failed = false
            )
            rebuild()
        }
        if (access == GalleryAccess.NONE) return
        state = state.copy(isLoading = true, failed = false)
        refreshJob = viewModelScope.launch {
            try {
                val videos = galleryRepository.loadVideos()
                ensureActive()
                val previous = state.videos
                val unchanged = withContext(indexDispatcher) { previous == videos }
                state = state.copy(
                    videos = if (unchanged) previous else videos,
                    mode = if (videos.isEmpty() && state.mode == GalleryMode.PLACES) GalleryMode.DATE else state.mode,
                    isLoading = false,
                    places = if (unchanged) state.places else emptyMap()
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                ensureActive()
                state = state.copy(
                    videos = emptyList(), isLoading = false, failed = true,
                    places = emptyMap(), feed = GalleryFeed()
                )
            }
            rebuild()
        }
    }

    fun setImports(imports: List<VideoAsset>) {
        if (imports == state.imports) return
        stopLocating()
        state = state.copy(imports = imports, searchQuery = "", feed = GalleryFeed())
        rebuild()
    }

    fun setSearchQuery(query: String) {
        stopLocating()
        state = state.copy(searchQuery = query)
        rebuild()
    }

    fun selectMode(mode: GalleryMode) {
        if (mode == state.mode) return
        stopLocating()
        state = state.copy(mode = mode)
        rebuild()
    }

    fun locateNextBatch() {
        val batch = state.feed.nextBatch
        if (batch.isEmpty() || state.isLocating || indexJob?.isActive == true || state.isLoading) return
        state = state.copy(isLocating = true)
        placeJob = viewModelScope.launch {
            val tags = batch.associate { video ->
                ensureActive()
                video.uri to galleryRepository.readPlace(video)
            }
            ensureActive()
            state = state.copy(places = state.places + tags, isLocating = false)
            rebuild()
        }
    }

    fun stopLocating() {
        placeJob?.cancel()
        if (state.isLocating) state = state.copy(isLocating = false)
    }

    private fun rebuild() {
        indexJob?.cancel()
        val snapshot = state
        indexJob = viewModelScope.launch {
            val feed = withContext(indexDispatcher) { snapshot.project() }
            state = state.copy(feed = feed)
        }
    }
}
