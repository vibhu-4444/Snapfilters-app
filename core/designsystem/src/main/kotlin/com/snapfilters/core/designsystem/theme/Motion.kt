package com.snapfilters.core.designsystem.theme

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Apple-inspired tactile spring physics and transition timings for SnapTheme.
 */
@Immutable
data class SnapMotion(
    val snappySpring: SpringSpec<Float> = spring(
        dampingRatio = Spring.DampingRatioLowBouncy,
        stiffness = Spring.StiffnessMediumLow
    ),
    val gentleSpring: SpringSpec<Float> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessLow
    ),
    val quickFadeMillis: Int = 150,
    val reticleHoldMillis: Long = 2200L
)

val LocalSnapMotion = staticCompositionLocalOf { SnapMotion() }
