package com.luxeron.auroracut.feature.gallery

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.luxeron.auroracut.domain.media.GalleryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class GalleryViewModel @Inject constructor(
    private val galleryRepository: GalleryRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(GalleryUiState())
    val uiState: StateFlow<GalleryUiState> = _uiState.asStateFlow()

    fun refresh() {
        if (_uiState.value.isLoading) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val videos = galleryRepository.loadVideos()
                _uiState.update {
                    it.copy(videos = videos, isLoading = false, hasLoaded = true)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: SecurityException) {
                _uiState.update {
                    it.copy(isLoading = false, hasLoaded = true, errorMessage = "Нет доступа к видео. Проверь разрешения приложения.")
                }
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(isLoading = false, hasLoaded = true, errorMessage = "Не удалось прочитать медиатеку: ${error.localizedMessage ?: "неизвестная ошибка"}")
                }
            }
        }
    }

    fun setSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }
}
