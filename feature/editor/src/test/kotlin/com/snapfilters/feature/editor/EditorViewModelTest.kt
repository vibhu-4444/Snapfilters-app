package com.snapfilters.feature.editor

import com.snapfilters.core.database.entity.SaveMode
import com.snapfilters.feature.editor.ui.EditorViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EditorViewModelTest {

    @Test
    fun initializeOnce_only_applies_first_time_for_same_session_key() {
        val vm = EditorViewModel()
        vm.initializeOnce("photo_1", "halide", 0.7f)
        assertEquals("halide", vm.uiState.value.selectedFilterId)
        assertEquals(0.7f, vm.uiState.value.filterIntensity, 1e-4f)

        // User edits intensity
        vm.selectFilter("nocturne")
        vm.setFilterIntensity(0.4f)

        // Simulated recomposition with the same session key must NOT overwrite user edit
        vm.initializeOnce("photo_1", "halide", 0.7f)
        assertEquals("nocturne", vm.uiState.value.selectedFilterId)
        assertEquals(0.4f, vm.uiState.value.filterIntensity, 1e-4f)
    }

    @Test
    fun intensity_is_clamped_and_save_sheet_state_toggles() {
        val vm = EditorViewModel()
        vm.setFilterIntensity(2.5f)
        assertEquals(1.0f, vm.uiState.value.filterIntensity, 1e-4f)
        vm.setFilterIntensity(-1.0f)
        assertEquals(0.0f, vm.uiState.value.filterIntensity, 1e-4f)

        vm.setSaveMode(SaveMode.BOTH)
        assertEquals(SaveMode.BOTH, vm.uiState.value.saveMode)

        assertFalse(vm.uiState.value.showSaveSheet)
        vm.openSaveSheet()
        assertTrue(vm.uiState.value.showSaveSheet)
        vm.dismissSaveSheet()
        assertFalse(vm.uiState.value.showSaveSheet)
    }
}
