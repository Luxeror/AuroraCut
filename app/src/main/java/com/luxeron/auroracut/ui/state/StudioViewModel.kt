package com.luxeron.auroracut.ui.state

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.luxeron.auroracut.R
import com.luxeron.auroracut.data.highlights.HighlightAnalyzer
import com.luxeron.auroracut.data.local.Moment
import com.luxeron.auroracut.data.moments.MomentLibrary
import com.luxeron.auroracut.domain.media.VideoAsset
import com.luxeron.auroracut.ui.theme.AccentWorld
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@HiltViewModel
class StudioViewModel @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val library: MomentLibrary,
    private val analyzer: HighlightAnalyzer,
) : ViewModel() {
    var state by mutableStateOf(AuroraUiState())
        private set
    var analyzing by mutableStateOf(false)
        private set
    var importing by mutableStateOf(false)
        private set
    private var scan: Job? = null
    private var imports: Job? = null
    private val messages = Channel<Int>(Channel.BUFFERED)
    val feedback = messages.receiveAsFlow()
    val moments = library.observe().flowOn(Dispatchers.IO).catch {
        messages.send(R.string.storage_error)
    }

    private val settings get() = context.getSharedPreferences("appearance", Context.MODE_PRIVATE)
    private var selectedByUser = false

    init {
        viewModelScope.launch {
            val name = withContext(Dispatchers.IO) { settings.getString("world", null) }
            val saved = AccentWorld.entries.find { it.name == name }
            if (!selectedByUser && saved != null) dispatch(AuroraAction.SelectWorld(saved))
        }
    }

    fun select(world: AccentWorld) {
        selectedByUser = true
        dispatch(AuroraAction.SelectWorld(world))
        settings.edit { putString("world", world.name) }
    }

    fun dispatch(action: AuroraAction) {
        state = AuroraReducer.reduce(state, action)
    }

    fun import(uris: List<Uri>) {
        if (uris.isEmpty()) return
        imports?.cancel()
        importing = true
        imports = viewModelScope.launch {
            try {
                val unique = uris.distinct()
                val videos = unique.mapNotNull { library.resolve(it) }
                ensureActive()
                dispatch(AuroraAction.AddMedia(videos))
                if (videos.size != unique.size) messages.send(R.string.import_error)
            } finally {
                if (imports == coroutineContext[Job]) importing = false
            }
        }
    }

    fun mark(video: VideoAsset, position: Long) {
        viewModelScope.launch {
            try {
                val count = library.save(video, listOf(position), automatic = false)
                messages.send(if (count > 0) R.string.moment_saved else R.string.already_saved)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                messages.send(R.string.storage_error)
            }
        }
    }

    fun remove(moment: Moment) {
        viewModelScope.launch {
            try {
                library.remove(moment)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                messages.send(R.string.storage_error)
            }
        }
    }

    fun cancelScan() {
        scan?.cancel()
        analyzing = false
    }

    fun findMoments(video: VideoAsset? = null, uri: Uri? = null) {
        cancelScan()
        dispatch(AuroraAction.Navigate(AuroraDestination.MOMENTS))
        analyzing = true
        scan = viewModelScope.launch {
            try {
                val source = video ?: library.resolve(requireNotNull(uri)) ?: error("Unreadable document")
                val positions = analyzer.analyze(source)
                ensureActive()
                val count = library.save(source, positions, automatic = true)
                messages.send(if (count > 0) R.string.moments_saved else R.string.already_saved)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                messages.send(R.string.analysis_failed)
            } finally {
                if (scan == coroutineContext[Job]) analyzing = false
            }
        }
    }
}
