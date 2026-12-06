package com.snapfilters.feature.gallery

import com.snapfilters.core.common.dispatchers.CoroutineDispatchers
import com.snapfilters.core.database.dao.PhotoDao
import com.snapfilters.core.database.entity.PhotoRecordEntity
import com.snapfilters.core.database.entity.SaveMode
import com.snapfilters.feature.gallery.ui.GalleryViewModel
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class GalleryViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val testScope = TestScope(testDispatcher)

    private val testDispatchers = object : CoroutineDispatchers {
        override val main: CoroutineDispatcher get() = testDispatcher
        override val io: CoroutineDispatcher get() = testDispatcher
        override val default: CoroutineDispatcher get() = testDispatcher
        override val unconfined: CoroutineDispatcher get() = testDispatcher
    }

    @Test
    fun records_from_photoDao_map_to_gallery_items_with_display_uris() = testScope.runTest {
        val dao = mockk<PhotoDao>(relaxed = true)
        val record = PhotoRecordEntity(
            captureId = "cap-42",
            mode = SaveMode.BOTH,
            originalUri = "content://orig/1",
            editedUri = "content://edited/1",
            filterId = "meridian",
            intensity = 0.9f,
            createdAt = 1234567L
        )
        every { dao.getAllRecords() } returns flowOf(listOf(record))

        val vm = GalleryViewModel(photoDao = dao, dispatchers = testDispatchers)
        advanceUntilIdle()

        assertFalse(vm.uiState.value.isLoading)
        assertEquals(1, vm.uiState.value.items.size)
        val item = vm.uiState.value.items.first()
        assertEquals("cap-42", item.id)
        assertEquals("Meridian", item.filterName)
        assertEquals("ORIG + LUT", item.saveModeLabel)
        assertEquals("content://edited/1", item.displayUri)
    }

    @Test
    fun deletePhoto_forwards_captureId_to_photoDao() = testScope.runTest {
        val dao = mockk<PhotoDao>(relaxed = true)
        every { dao.getAllRecords() } returns flowOf(emptyList())

        val vm = GalleryViewModel(photoDao = dao, dispatchers = testDispatchers)
        vm.deletePhoto("cap-99")
        advanceUntilIdle()

        coVerify(exactly = 1) { dao.deleteRecord("cap-99") }
    }
}
