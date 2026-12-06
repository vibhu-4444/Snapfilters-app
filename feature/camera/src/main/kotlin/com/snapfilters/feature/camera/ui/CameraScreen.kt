package com.snapfilters.feature.camera.ui

import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FlashAuto
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.snapfilters.core.common.filter.FilterCatalog
import com.snapfilters.core.common.filter.FilterItem
import com.snapfilters.core.designsystem.theme.SnapTheme
import com.snapfilters.feature.camera.model.CameraMode
import com.snapfilters.feature.camera.model.FlashMode
import com.snapfilters.feature.camera.model.TimerMode

/**
 * CameraScreen implements an Apple iOS Light Studio camera experience:
 * - Light porcelain studio backdrop framing a crisp bounded non-collapsing viewfinder
 * - Champagne gold (#C9A227) accent tokens and spring physics transitions
 * - Directly accessible live filter tray & intensity slider above the mode dial
 * - Tactile Apple dual-ring shutter, camera flip rotation, and settings access
 */
@Composable
fun CameraScreen(
    viewModel: CameraViewModel,
    onPreviewViewReady: (PreviewView) -> Unit,
    onNavigateToLibrary: () -> Unit,
    onNavigateToSettings: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val view = LocalView.current

    // FR-CAM-08: Countdown cancels on back press
    BackHandler(enabled = uiState.isCountingDown) {
        viewModel.cancelCountdown()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(SnapTheme.colors.surfaceBase)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 1. Apple Minimalist Studio Top Bar
            AppleCameraTopBar(
                uiState = uiState,
                onFlashToggle = {
                    viewModel.cycleFlashMode()
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                },
                onAspectRatioToggle = {
                    viewModel.cycleAspectRatio()
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                },
                onTimerToggle = {
                    viewModel.cycleTimerMode()
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                },
                onFilterTrayToggle = {
                    viewModel.toggleFilterDrawer()
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                },
                onGridToggle = {
                    viewModel.toggleGrid()
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                },
                onToggleExposure = {
                    viewModel.toggleExposureSlider()
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                },
                onOpenSettings = onNavigateToSettings,
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            )

            // 2. Active Filter Indicator Pill
            val isCustomFilterActive = uiState.settings.selectedFilterId != "original"
            AnimatedVisibility(
                visible = isCustomFilterActive,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                val currentFilter = FilterCatalog.getFilter(uiState.settings.selectedFilterId)
                Box(
                    modifier = Modifier
                        .padding(bottom = 6.dp)
                        .clip(CircleShape)
                        .background(SnapTheme.colors.accentTint)
                        .border(1.dp, SnapTheme.colors.accent.copy(alpha = 0.65f), CircleShape)
                        .clickable { viewModel.toggleFilterDrawer() }
                        .padding(horizontal = 14.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${currentFilter.name.uppercase()} • ${(uiState.settings.filterIntensity * 100).toInt()}%",
                        color = SnapTheme.colors.textPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                }
            }

            // 3. Non-Collapsing Optical Viewfinder Area
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                CameraViewfinder(
                    aspectRatio = uiState.settings.aspectRatio,
                    isGridVisible = uiState.settings.isGridVisible,
                    onPreviewViewReady = onPreviewViewReady,
                    onTapToFocus = viewModel::onFocusTapped,
                    onPinchZoom = viewModel::setZoomRatio,
                    selectedFilterId = uiState.settings.selectedFilterId,
                    filterIntensity = uiState.settings.filterIntensity,
                    currentZoomRatio = uiState.settings.zoomRatio,
                    minZoomRatio = uiState.capabilities.minZoomRatio,
                    maxZoomRatio = uiState.capabilities.maxZoomRatio,
                    focusPoint = uiState.focusPoint,
                    focusSequence = uiState.focusSequence,
                    isFocusLocked = uiState.settings.isFocusLocked,
                    onSelectZoomPreset = viewModel::setZoomRatio,
                    modifier = Modifier.fillMaxSize()
                )

                // Subtle AE/AF Lock Floating Button (Bottom-Right of Viewfinder)
                if (uiState.capabilities.supportsFocusLock) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 16.dp, bottom = 14.dp)
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(
                                if (uiState.settings.isFocusLocked) SnapTheme.colors.accent
                                else Color.Black.copy(alpha = 0.55f)
                            )
                            .border(0.5.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                            .clickable {
                                viewModel.toggleFocusLock()
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (uiState.settings.isFocusLocked) Icons.Default.Lock else Icons.Default.LockOpen,
                            contentDescription = "Toggle AE/AF Lock",
                            tint = if (uiState.settings.isFocusLocked) Color.Black else Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                // Exposure Compensation Slider (FR-CAM-05)
                if (uiState.showExposureSlider && uiState.capabilities.supportsExposureCompensation) {
                    AppleExposureSlider(
                        uiState = uiState,
                        onExposureChange = viewModel::setExposureCompensation,
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = 12.dp)
                    )
                }
            }

            // 4. Live Filter Tray & Intensity Slider
            val isFilterTrayVisible =
                uiState.settings.isFilterDrawerOpen || uiState.settings.cameraMode == CameraMode.Filters
            AnimatedVisibility(
                visible = isFilterTrayVisible,
                enter = fadeIn(spring(dampingRatio = Spring.DampingRatioLowBouncy)) + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(SnapTheme.colors.surfaceRaised)
                        .padding(top = 8.dp, bottom = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (uiState.settings.selectedFilterId != "original") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "INTENSITY",
                                color = SnapTheme.colors.textSecondary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Slider(
                                value = uiState.settings.filterIntensity,
                                onValueChange = viewModel::setFilterIntensity,
                                valueRange = 0f..1f,
                                colors = SliderDefaults.colors(
                                    thumbColor = SnapTheme.colors.accent,
                                    activeTrackColor = SnapTheme.colors.accent,
                                    inactiveTrackColor = SnapTheme.colors.surfaceSunken
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "${(uiState.settings.filterIntensity * 100).toInt()}%",
                                color = SnapTheme.colors.accent,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.width(38.dp)
                            )
                        }
                    }

                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        items(FilterCatalog.ALL_FILTERS, key = { it.id }) { filter ->
                            val isSelected = uiState.settings.selectedFilterId == filter.id
                            AppleFilterItemView(
                                filter = filter,
                                isSelected = isSelected,
                                onClick = {
                                    viewModel.selectFilter(filter.id)
                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                }
                            )
                        }
                    }
                }
            }

            // 5. Apple Mode Carousel Dial
            AppleModeDial(
                selectedMode = uiState.settings.cameraMode,
                onSelectMode = { mode ->
                    viewModel.setCameraMode(mode)
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 4.dp)
            )

            // 6. Apple Dual-Ring Shutter Row
            AppleShutterRow(
                uiState = uiState,
                onShutterClick = viewModel::onShutterPressed,
                onLensSwitch = {
                    viewModel.switchLens()
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                },
                onNavigateToLibrary = {
                    onNavigateToLibrary()
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(start = 24.dp, end = 24.dp, bottom = 18.dp, top = 4.dp)
            )
        }
    }
}

@Composable
private fun AppleCameraTopBar(
    uiState: CameraUiState,
    onFlashToggle: () -> Unit,
    onAspectRatioToggle: () -> Unit,
    onTimerToggle: () -> Unit,
    onFilterTrayToggle: () -> Unit,
    onGridToggle: () -> Unit,
    onToggleExposure: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (uiState.capabilities.hasFlashUnit) {
            val isFlashActive = uiState.settings.flashMode != FlashMode.Off
            val flashIcon = when (uiState.settings.flashMode) {
                FlashMode.Off -> Icons.Default.FlashOff
                FlashMode.Auto -> Icons.Default.FlashAuto
                FlashMode.On, FlashMode.Torch -> Icons.Default.FlashOn
            }
            AppleStudioIconButton(
                icon = flashIcon,
                isActive = isFlashActive,
                onClick = onFlashToggle,
                contentDescription = "Flash"
            )
        }

        AppleStudioPill(
            text = uiState.settings.aspectRatio.displayName,
            isActive = true,
            onClick = onAspectRatioToggle
        )

        val isFilterActive =
            uiState.settings.selectedFilterId != "original" || uiState.settings.isFilterDrawerOpen
        AppleTripleRingButton(
            isActive = isFilterActive,
            onClick = onFilterTrayToggle
        )

        AppleStudioPill(
            text = uiState.settings.timerMode.displayName,
            isActive = uiState.settings.timerMode != TimerMode.Off,
            onClick = onTimerToggle
        )

        AppleStudioIconButton(
            icon = Icons.Default.GridOn,
            isActive = uiState.settings.isGridVisible,
            onClick = onGridToggle,
            contentDescription = "Grid"
        )

        if (uiState.capabilities.supportsExposureCompensation) {
            val evVal =
                uiState.settings.exposureCompensationIndex * uiState.capabilities.exposureCompensationStep
            val evText = if (uiState.settings.exposureCompensationIndex != 0) {
                String.format("%+.1f", evVal)
            } else {
                "±0"
            }
            AppleStudioPill(
                text = evText,
                isActive = uiState.settings.exposureCompensationIndex != 0 || uiState.showExposureSlider,
                onClick = onToggleExposure
            )
        }

        AppleStudioIconButton(
            icon = Icons.Default.Settings,
            isActive = false,
            onClick = onOpenSettings,
            contentDescription = "Settings"
        )
    }
}

@Composable
private fun AppleStudioIconButton(
    icon: ImageVector,
    isActive: Boolean,
    onClick: () -> Unit,
    contentDescription: String
) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(if (isActive) SnapTheme.colors.accentTint else SnapTheme.colors.surfaceRaised)
            .border(
                0.75.dp,
                if (isActive) SnapTheme.colors.accent else SnapTheme.colors.surfaceSunken,
                CircleShape
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (isActive) SnapTheme.colors.accent else SnapTheme.colors.textPrimary,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun AppleStudioPill(
    text: String,
    isActive: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (isActive) SnapTheme.colors.accentTint else SnapTheme.colors.surfaceRaised)
            .border(
                0.75.dp,
                if (isActive) SnapTheme.colors.accent else SnapTheme.colors.surfaceSunken,
                CircleShape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (isActive) SnapTheme.colors.textPrimary else SnapTheme.colors.textSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun AppleTripleRingButton(
    isActive: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(if (isActive) SnapTheme.colors.accentTint else SnapTheme.colors.surfaceRaised)
            .border(
                0.75.dp,
                if (isActive) SnapTheme.colors.accent else SnapTheme.colors.surfaceSunken,
                CircleShape
            )
            .semantics { contentDescription = "Toggle Live Filters" }
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        val ringColor = if (isActive) SnapTheme.colors.accent else SnapTheme.colors.textPrimary
        Box(modifier = Modifier.size(19.dp)) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .align(Alignment.TopCenter)
                    .border(1.3.dp, ringColor, CircleShape)
            )
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .align(Alignment.BottomStart)
                    .border(1.3.dp, ringColor, CircleShape)
            )
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .align(Alignment.BottomEnd)
                    .border(1.3.dp, ringColor, CircleShape)
            )
        }
    }
}

@Composable
private fun AppleFilterItemView(
    filter: FilterItem,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val scaleAnim by animateFloatAsState(
        targetValue = if (isSelected) 1.1f else 1.0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy),
        label = "filterScale"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .scale(scaleAnim)
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .border(
                    width = if (isSelected) 2.5.dp else 1.dp,
                    color = if (isSelected) SnapTheme.colors.accent else SnapTheme.colors.surfaceSunken,
                    shape = CircleShape
                )
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color(filter.primaryColor),
                            Color(filter.secondaryColor)
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            if (isSelected) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.85f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = SnapTheme.colors.accent,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = filter.name.uppercase(),
            color = if (isSelected) SnapTheme.colors.accent else SnapTheme.colors.textSecondary,
            fontSize = 10.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            letterSpacing = 0.4.sp
        )
    }
}

@Composable
private fun AppleModeDial(
    selectedMode: CameraMode,
    onSelectMode: (CameraMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val modes = listOf(
        CameraMode.Portrait,
        CameraMode.Photo,
        CameraMode.Cinematic,
        CameraMode.Filters,
        CameraMode.Pro
    )

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        modes.forEach { mode ->
            val isSelected = selectedMode == mode
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clickable { onSelectMode(mode) }
                    .padding(horizontal = 9.dp, vertical = 4.dp)
            ) {
                Text(
                    text = mode.displayName,
                    color = if (isSelected) SnapTheme.colors.accent else SnapTheme.colors.textSecondary,
                    fontSize = 12.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                    letterSpacing = 0.9.sp
                )
                Spacer(modifier = Modifier.height(3.dp))
                Box(
                    modifier = Modifier
                        .size(4.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) SnapTheme.colors.accent else Color.Transparent)
                )
            }
        }
    }
}

@Composable
private fun AppleShutterRow(
    uiState: CameraUiState,
    onShutterClick: () -> Unit,
    onLensSwitch: () -> Unit,
    onNavigateToLibrary: () -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 1. Photo Library Shortcut
        Box(
            modifier = Modifier
                .size(50.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(SnapTheme.colors.surfaceRaised)
                .border(1.dp, SnapTheme.colors.surfaceSunken, RoundedCornerShape(14.dp))
                .clickable(onClick = onNavigateToLibrary),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.PhotoLibrary,
                contentDescription = "Photo Library",
                tint = SnapTheme.colors.textPrimary,
                modifier = Modifier.size(24.dp)
            )
        }

        // 2. Apple Light-Studio Dual-Ring Shutter
        var isPressedInternal by remember { mutableStateOf(false) }
        val isPressed = uiState.isTakingPicture || isPressedInternal

        val discScale by animateFloatAsState(
            targetValue = if (isPressed) 0.87f else 1.0f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessMediumLow
            ),
            label = "shutterScale"
        )

        val ringColor = if (uiState.isCountingDown) SnapTheme.colors.accent else SnapTheme.colors.textPrimary
        val discColor = if (uiState.isCountingDown) SnapTheme.colors.accent else SnapTheme.colors.textPrimary

        Box(
            modifier = Modifier
                .size(76.dp)
                .semantics { contentDescription = "Camera Shutter" }
                .border(width = 3.5.dp, color = ringColor, shape = CircleShape)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onPress = {
                            isPressedInternal = true
                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            tryAwaitRelease()
                            isPressedInternal = false
                        },
                        onTap = { onShutterClick() }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(62.dp)
                    .scale(discScale)
                    .clip(CircleShape)
                    .background(discColor),
                contentAlignment = Alignment.Center
            ) {
                if (uiState.isCountingDown && uiState.countdownSecondsRemaining != null) {
                    Text(
                        text = uiState.countdownSecondsRemaining.toString(),
                        color = SnapTheme.colors.surfaceBase,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // 3. Camera Flip Button
        var rotationDegrees by remember { mutableFloatStateOf(0f) }
        val animatedRotation by animateFloatAsState(
            targetValue = rotationDegrees,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessMediumLow
            ),
            label = "cameraFlipRotation"
        )

        Box(
            modifier = Modifier
                .size(50.dp)
                .clip(CircleShape)
                .background(SnapTheme.colors.surfaceRaised)
                .border(1.dp, SnapTheme.colors.surfaceSunken, CircleShape)
                .clickable {
                    rotationDegrees += 180f
                    onLensSwitch()
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Cameraswitch,
                contentDescription = "Switch Camera",
                tint = SnapTheme.colors.textPrimary,
                modifier = Modifier
                    .size(24.dp)
                    .rotate(animatedRotation)
            )
        }
    }
}

@Composable
private fun AppleExposureSlider(
    uiState: CameraUiState,
    onExposureChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val caps = uiState.capabilities
    val current = uiState.settings.exposureCompensationIndex.toFloat()

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(SnapTheme.colors.surfaceBase.copy(alpha = 0.92f))
            .border(1.dp, SnapTheme.colors.surfaceSunken, RoundedCornerShape(16.dp))
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        val evValue = current * caps.exposureCompensationStep
        Text(
            text = String.format("%+.1f EV", evValue),
            color = SnapTheme.colors.accent,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )

        Slider(
            value = current,
            onValueChange = { onExposureChange(it.toInt()) },
            valueRange = caps.minExposureIndex.toFloat()..caps.maxExposureIndex.toFloat(),
            steps = (caps.maxExposureIndex - caps.minExposureIndex - 1).coerceAtLeast(0),
            colors = SliderDefaults.colors(
                thumbColor = SnapTheme.colors.accent,
                activeTrackColor = SnapTheme.colors.accent,
                inactiveTrackColor = SnapTheme.colors.surfaceSunken
            ),
            modifier = Modifier.width(110.dp)
        )
    }
}
