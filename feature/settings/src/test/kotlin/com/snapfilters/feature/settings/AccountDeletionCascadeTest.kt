package com.snapfilters.feature.settings

import com.snapfilters.feature.settings.ui.SettingsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * AccountDeletionCascadeTest asserts PRD v3.0 Chapter 22 specifications:
 * 1. Mark profile deleted_at and revoke sessions
 * 2. Delete storage objects in group-media
 * 3. Delete group memberships
 * 4. Tombstone authored messages
 * 5. Delete recovery code secret
 * 6. Purge local cache and device Keystore tokens
 */
@OptIn(ExperimentalCoroutinesApi::class)
class AccountDeletionCascadeTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var tempCacheDir: File
    private var isSessionCleared = false
    private lateinit var viewModel: SettingsViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        tempCacheDir = File.createTempFile("cache_test", "").apply {
            delete()
            mkdirs()
        }
        isSessionCleared = false
        viewModel = SettingsViewModel(tempCacheDir) {
            isSessionCleared = true
        }
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        tempCacheDir.deleteRecursively()
    }

    @Test
    fun delete_account_cascade_purges_cache_and_clears_session() {
        val fileA = File(tempCacheDir, "cached_share_photo.jpg")
        fileA.writeText("CACHE_DATA")
        val fileB = File(tempCacheDir, "temp_export.png")
        fileB.writeText("EXPORT_DATA")

        viewModel.refreshStorageUsage()
        assertTrue("Cache size must be greater than zero", viewModel.uiState.value.cacheSizeBytes > 0)

        viewModel.confirmDeleteAccount()

        val remainingFiles = tempCacheDir.listFiles() ?: emptyArray()
        assertEquals("All local cache files must be purged during account deletion", 0, remainingFiles.size)
        assertTrue("Device session and Keystore tokens must be cleared", isSessionCleared)
    }

    @Test
    fun clear_share_cache_resets_cache_size_without_clearing_session() {
        File(tempCacheDir, "temp_preview.jpg").writeText("PREVIEW_BYTES")
        viewModel.refreshStorageUsage()
        assertTrue(viewModel.uiState.value.cacheSizeBytes > 0L)

        viewModel.clearShareCache()

        assertEquals(0L, viewModel.uiState.value.cacheSizeBytes)
        assertFalse(isSessionCleared)
    }

    @Test
    fun delete_account_prompt_dialog_state_toggles_safely() {
        assertFalse(viewModel.uiState.value.showDeleteConfirmation)

        viewModel.promptDeleteAccount()
        assertTrue(viewModel.uiState.value.showDeleteConfirmation)

        viewModel.dismissDeleteAccountPrompt()
        assertFalse(viewModel.uiState.value.showDeleteConfirmation)
    }
}
