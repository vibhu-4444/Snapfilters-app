package com.snapfilters.core.common

import com.snapfilters.core.common.id.DefaultIdGenerator
import com.snapfilters.core.common.mnemonic.MnemonicGenerator
import com.snapfilters.core.common.result.AppResult
import com.snapfilters.core.common.result.map
import com.snapfilters.core.common.result.onError
import com.snapfilters.core.common.result.onSuccess
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MnemonicAndResultTest {

    @Test
    fun mnemonic_generation_produces_valid_words_and_case_insensitive_hash() {
        val words = MnemonicGenerator.generate12WordMnemonic()
        assertEquals(12, words.size)
        assertTrue(words.all { it in MnemonicGenerator.WORD_LIST })

        val upper = words.map { it.uppercase() }
        assertEquals(
            MnemonicGenerator.hashMnemonicHex(words),
            MnemonicGenerator.hashMnemonicHex(upper)
        )
    }

    @Test
    fun appResult_helpers_transform_and_unwrap_consistently() {
        val ok: AppResult<Int> = AppResult.Success(21)
        val mapped = ok.map { it * 2 }
        var seenValue = 0
        mapped.onSuccess { seenValue = it }

        assertTrue(mapped.isSuccess)
        assertEquals(42, mapped.getOrNull())
        assertEquals(42, mapped.getOrThrow())
        assertEquals(42, seenValue)

        val err: AppResult<Int> = AppResult.Error(IllegalStateException("boom"))
        var capturedMsg = ""
        err.onError { capturedMsg = it.message }
        assertTrue(err.isError)
        assertFalse(err.isLoading)
        assertNull(err.getOrNull())
        assertEquals("boom", capturedMsg)
    }

    @Test
    fun defaultIdGenerator_creates_non_empty_uuid_and_exact_byte_lengths() {
        val gen = DefaultIdGenerator()
        val u1 = gen.generateUuid()
        val u2 = gen.generateUuid()
        assertTrue(u1.isNotBlank() && u1 != u2)
        assertEquals(32, gen.generateSecureRandomBytes(32).size)
        assertEquals(16, gen.generateSecureRandomBytes(16).size)
    }
}
