package com.snapfilters.feature.filters

import com.snapfilters.feature.filters.repository.LutRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class LutRepositoryTest {

    @Test
    fun importLut_persists_cube_file_by_sha256_prefix_and_retrieves_from_cache() {
        val tempDir = File.createTempFile("lut_cache_test", "").apply {
            delete()
            mkdirs()
        }
        try {
            val repo = LutRepository(tempDir)
            val sb = StringBuilder()
                .appendLine("TITLE \"TestImported\"")
                .appendLine("LUT_3D_SIZE 17")
            val step = 1.0f / 16f
            for (b in 0 until 17) {
                for (g in 0 until 17) {
                    for (r in 0 until 17) {
                        sb.appendLine("${r * step} ${g * step} ${b * step}")
                    }
                }
            }
            val bytes = sb.toString().toByteArray(Charsets.UTF_8)
            val (hashId, importedCube) = repo.importLut(bytes)

            assertEquals(16, hashId.length)
            assertEquals("TestImported", importedCube.title)
            assertTrue(File(tempDir, "$hashId.cube").exists())
            assertEquals(importedCube, repo.getLut(hashId))
        } finally {
            tempDir.deleteRecursively()
        }
    }
}
