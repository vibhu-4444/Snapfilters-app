package com.snapfilters.core.designsystem

import androidx.compose.ui.unit.dp
import com.snapfilters.core.designsystem.theme.ColorAccent
import com.snapfilters.core.designsystem.theme.DarkSnapColors
import com.snapfilters.core.designsystem.theme.LightSnapColors
import com.snapfilters.core.designsystem.theme.SnapMotion
import com.snapfilters.core.designsystem.theme.SnapSpacing
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DesignSystemTokensTest {

    @Test
    fun spacing_tokens_follow_prd_scale() {
        val spacing = SnapSpacing()
        assertEquals(4.dp, spacing.xs)
        assertEquals(8.dp, spacing.sm)
        assertEquals(12.dp, spacing.md)
        assertEquals(16.dp, spacing.lg)
        assertEquals(24.dp, spacing.xl)
    }

    @Test
    fun light_and_dark_themes_preserve_gold_accent_and_polarity() {
        assertFalse(LightSnapColors.isDark)
        assertTrue(DarkSnapColors.isDark)
        assertEquals(ColorAccent, LightSnapColors.accent)
        assertEquals(ColorAccent, DarkSnapColors.accent)
    }

    @Test
    fun motion_tokens_provide_positive_timings() {
        val motion = SnapMotion()
        assertTrue(motion.quickFadeMillis > 0)
        assertTrue(motion.reticleHoldMillis > 0L)
    }
}
