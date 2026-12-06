package com.snapfilters.core.common

import com.snapfilters.core.common.filter.FilterCatalog
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FilterCatalogTest {

    @Test
    fun catalog_contains_thirteen_unique_filters_with_valid_matrices() {
        assertEquals(13, FilterCatalog.ALL_FILTERS.size)
        val ids = FilterCatalog.ALL_FILTERS.map { it.id }.toSet()
        assertEquals(13, ids.size)
        FilterCatalog.ALL_FILTERS.forEach { filter ->
            assertEquals(
                "Filter ${filter.id} matrix must have 20 entries",
                20,
                filter.colorMatrix.size
            )
            assertTrue(filter.name.isNotBlank())
        }
    }

    @Test
    fun interpolated_matrix_at_zero_matches_identity_and_at_one_matches_target() {
        val zeroMatrix = FilterCatalog.interpolatedColorMatrix("meridian", 0f)
        assertArrayEquals(FilterCatalog.IDENTITY_MATRIX, zeroMatrix, 1e-5f)

        val fullMatrix = FilterCatalog.interpolatedColorMatrix("meridian", 1f)
        assertArrayEquals(FilterCatalog.getFilter("meridian").colorMatrix, fullMatrix, 1e-5f)

        val halfMatrix = FilterCatalog.interpolatedColorMatrix("tri_x", 0.5f)
        val expectedHalfR = 1f + 0.5f * (0.35f - 1f)
        assertEquals(expectedHalfR, halfMatrix[0], 1e-5f)
    }

    @Test
    fun unknown_filter_falls_back_to_original() {
        assertEquals("original", FilterCatalog.getFilter("non_existent").id)
    }
}
