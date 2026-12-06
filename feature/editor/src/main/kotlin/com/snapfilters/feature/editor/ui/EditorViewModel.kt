package com.snapfilters.feature.editor.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.snapfilters.core.database.entity.SaveMode
import com.snapfilters.feature.editor.export.ExportResult
import com.snapfilters.feature.editor.export.ImageExporter
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

sealed interface EditorUiEvent {
    data class ExportComplete(
        val success: Boolean,
        val message: String,
        val savedUri: String? = null
    ) : EditorUiEvent
}

data class EditorUiState(
    val selectedFilterId: String? = "meridian",
    val filterIntensity: Float = 1.0f, // 0.0f - 1.0f (FR-FLT-02)
    val isDraggingSlider: Boolean = false,
    val showSaveSheet: Boolean = false,
    val isExporting: Boolean = false,
    val saveMode: SaveMode = SaveMode.FILTERED_ONLY,
    val lastExportedUri: String? = null,
    val statusBanner: String? = null
)

class EditorViewModel(
    private val imageExporter: ImageExporter? = null,
    private val sourceFile: File? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(EditorUiState())
    val uiState: StateFlow<EditorUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<EditorUiEvent>()
    val events: SharedFlow<EditorUiEvent> = _events.asSharedFlow()

    private var initializedKey: String? = null

    fun initializeOnce(sessionKey: String, filterId: String?, intensity: Float) {
        if (initializedKey == sessionKey) return
        initializedKey = sessionKey
        _uiState.update {
            it.copy(
                selectedFilterId = filterId ?: "meridian",
                filterIntensity = intensity.coerceIn(0.0f, 1.0f),
                statusBanner = null
            )
        }
    }

    fun selectFilter(filterId: String?) {
        _uiState.update { it.copy(selectedFilterId = filterId, statusBanner = null) }
    }

    fun setFilterIntensity(intensity: Float) {
        val clamped = intensity.coerceIn(0.0f, 1.0f)
        _uiState.update { it.copy(filterIntensity = clamped) }
    }

    fun setDraggingSlider(isDragging: Boolean) {
        _uiState.update { it.copy(isDraggingSlider = isDragging) }
    }

    fun openSaveSheet() {
        _uiState.update { it.copy(showSaveSheet = true) }
    }

    fun dismissSaveSheet() {
        _uiState.update { it.copy(showSaveSheet = false) }
    }

    fun setSaveMode(saveMode: SaveMode) {
        _uiState.update { it.copy(saveMode = saveMode) }
    }

    fun clearStatusBanner() {
        _uiState.update { it.copy(statusBanner = null) }
    }

    fun confirmSave() {
        val file = sourceFile ?: run {
            _uiState.update {
                it.copy(
                    showSaveSheet = false,
                    statusBanner = "No source file available to export."
                )
            }
            return
        }
        val currentState = _uiState.value

        _uiState.update { it.copy(isExporting = true, showSaveSheet = false, statusBanner = null) }

        viewModelScope.launch {
            val result = imageExporter?.exportPhoto(
                sourceFile = file,
                filterId = if (currentState.selectedFilterId == "original") null else currentState.selectedFilterId,
                intensity = currentState.filterIntensity,
                saveMode = currentState.saveMode
            )

            when (result) {
                is ExportResult.Success -> {
                    val savedUri = result.filteredUri ?: result.originalUri
                    _uiState.update {
                        it.copy(
                            isExporting = false,
                            lastExportedUri = savedUri,
                            statusBanner = "Saved to Pictures/Snapfilters"
                        )
                    }
                    _events.emit(
                        EditorUiEvent.ExportComplete(
                            success = true,
                            message = "Photograph saved successfully.",
                            savedUri = savedUri
                        )
                    )
                }
                is ExportResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isExporting = false,
                            statusBanner = result.message
                        )
                    }
                    _events.emit(EditorUiEvent.ExportComplete(false, result.message))
                }
                null -> {
                    _uiState.update {
                        it.copy(
                            isExporting = false,
                            statusBanner = "Exporter unavailable in preview mode."
                        )
                    }
                    _events.emit(EditorUiEvent.ExportComplete(false, "Exporter not configured."))
                }
            }
        }
    }
}
