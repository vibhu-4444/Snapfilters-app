package com.snapfilters.feature.gallery.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.snapfilters.core.common.dispatchers.CoroutineDispatchers
import com.snapfilters.core.common.dispatchers.DefaultCoroutineDispatchers
import com.snapfilters.core.common.filter.FilterCatalog
import com.snapfilters.core.database.dao.PhotoDao
import com.snapfilters.core.database.entity.PhotoRecordEntity
import com.snapfilters.core.database.entity.SaveMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class GalleryUiState(
    val items: List<GalleryItem> = emptyList(),
    val isLoading: Boolean = false
)

class GalleryViewModel(
    private val photoDao: PhotoDao? = null,
    private val dispatchers: CoroutineDispatchers = DefaultCoroutineDispatchers()
) : ViewModel() {

    private val _uiState = MutableStateFlow(GalleryUiState(isLoading = photoDao != null))
    val uiState: StateFlow<GalleryUiState> = _uiState.asStateFlow()

    init {
        if (photoDao != null) {
            viewModelScope.launch(dispatchers.main) {
                photoDao.getAllRecords().collect { records ->
                    _uiState.update {
                        it.copy(
                            items = records.map { rec -> rec.toGalleryItem() },
                            isLoading = false
                        )
                    }
                }
            }
        }
    }

    fun deletePhoto(captureId: String) {
        if (photoDao == null) return
        viewModelScope.launch(dispatchers.io) {
            photoDao.deleteRecord(captureId)
        }
    }

    companion object {
        fun PhotoRecordEntity.toGalleryItem(): GalleryItem {
            val resolvedFilterName = filterId?.let { FilterCatalog.getFilter(it).name }
            val modeLabel = when (mode) {
                SaveMode.BOTH -> "ORIG + LUT"
                SaveMode.ORIGINAL_ONLY -> "ORIG"
                SaveMode.FILTERED_ONLY -> "LUT"
            }
            return GalleryItem(
                id = captureId,
                title = resolvedFilterName ?: "Original Capture",
                filterName = resolvedFilterName,
                timestamp = createdAt,
                displayUri = editedUri ?: originalUri,
                originalUri = originalUri,
                editedUri = editedUri,
                saveModeLabel = modeLabel
            )
        }
    }
}
