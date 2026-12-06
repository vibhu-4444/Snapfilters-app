package com.snapfilters.core.database

import com.snapfilters.core.database.entity.CustomLutEntity
import com.snapfilters.core.database.entity.PhotoRecordEntity
import com.snapfilters.core.database.entity.SaveMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SnapDatabaseEntitiesTest {

    @Test
    fun photo_record_preserves_filter_pairing_and_timestamp() {
        val record = PhotoRecordEntity(
            captureId = "cap-001",
            mode = SaveMode.BOTH,
            originalUri = "content://media/external/images/media/10",
            editedUri = "content://media/external/images/media/11",
            filterId = "meridian",
            intensity = 0.8f
        )

        assertEquals("cap-001", record.captureId)
        assertEquals(SaveMode.BOTH, record.mode)
        assertEquals("meridian", record.filterId)
        assertEquals(0.8f, record.intensity, 1e-4f)
        assertTrue(record.createdAt > 0L)
    }

    @Test
    fun custom_lut_entity_stores_sha_and_grid_size() {
        val lut = CustomLutEntity(
            id = "a1b2c3d4",
            title = "Warm Kodachrome",
            size = 33,
            filePath = "/data/luts/a1b2c3d4.cube",
            byteSize = 480_120L
        )
        assertEquals(33, lut.size)
        assertEquals("a1b2c3d4", lut.id)
        assertTrue(lut.createdAt > 0L)
    }
}
