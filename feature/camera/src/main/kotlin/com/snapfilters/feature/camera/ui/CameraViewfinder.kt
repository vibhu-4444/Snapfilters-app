package com.snapfilters.feature.camera.ui

import android.view.HapticFeedbackConstants
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.snapfilters.core.common.filter.FilterCatalog
import com.snapfilters.core.designsystem.theme.ColorAccent
import com.snapfilters.feature.camera.model.CameraAspectRatio
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * CameraViewfinder renders the CameraX PreviewView with Apple-inspired iOS Studio framing:
 * - Bounded BoxWithConstraints aspect ratio math guarantees zero collapse across 4:3, 16:9, 1:1
 * - Smooth spring-animated aspect-ratio transitions with 20dp rounded corners
 * - TextureView compatible mode for seamless Compose overlay compositing
 * - Real-time FilterCatalog grade overlay + rule-of-thirds overlay (never burned into capture)
 * - Animated yellow Apple focus reticle & capability-aware floating zoom pill
 */
@Composable
fun CameraViewfinder(
    aspectRatio: CameraAspectRatio,
    isGridVisible: Boolean,
    onPreviewViewReady: (PreviewView) -> Unit,
    onTapToFocus: (Float, Float) -> Unit,
    onPinchZoom: (Float) -> Unit,
    selectedFilterId: String = "original",
    filterIntensity: Float = 1.0f,
    currentZoomRatio: Float = 1.0f,
    minZoomRatio: Float = 1.0f,
    maxZoomRatio: Float = 8.0f,
    focusPoint: Pair<Float, Float>? = null,
    focusSequence: Long = 0L,
    isFocusLocked: Boolean = false,
    onSelectZoomPreset: (Float) -> Unit = onPinchZoom,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    var currentZoomScale by remember { mutableFloatStateOf(currentZoomRatio) }

    LaunchedEffect(currentZoomRatio) {
        currentZoomScale = currentZoomRatio
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        val containerWidth = maxWidth
        val containerHeight = maxHeight

        val targetRatio = when (aspectRatio) {
            CameraAspectRatio.Ratio4_3 -> 3f / 4f
            CameraAspectRatio.Ratio16_9 -> 9f / 16f
            CameraAspectRatio.Ratio1_1 -> 1f
        }

        val containerRatio = if (containerHeight.value > 0f) {
            containerWidth.value / containerHeight.value
        } else {
            targetRatio
        }

        val (targetWidth, targetHeight) = if (containerRatio > targetRatio) {
            val h = containerHeight
            val w = h * targetRatio
            Pair(w, h)
        } else {
            val w = containerWidth
            val h = w / targetRatio
            Pair(w, h)
        }

        val animatedWidth by animateDpAsState(
            targetValue = targetWidth,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow
            ),
            label = "viewfinderWidth"
        )
        val animatedHeight by animateDpAsState(
            targetValue = targetHeight,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow
            ),
            label = "viewfinderHeight"
        )

        Box(
            modifier = Modifier
                .size(width = animatedWidth, height = animatedHeight)
                .clip(RoundedCornerShape(20.dp))
                .border(
                    width = 1.dp,
                    color = Color.White.copy(alpha = 0.22f),
                    shape = RoundedCornerShape(20.dp)
                )
                .background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            // 1. CameraX PreviewView (TextureView COMPATIBLE mode avoids SurfaceView clipping issues)
            AndroidView(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(minZoomRatio, maxZoomRatio) {
                        detectTransformGestures { _, _, zoom, _ ->
                            currentZoomScale = (currentZoomScale * zoom).coerceIn(minZoomRatio, maxZoomRatio)
                            onPinchZoom(currentZoomScale)
                        }
                    }
                    .pointerInput(Unit) {
                        detectTapGestures { offset ->
                            if (size.width > 0 && size.height > 0) {
                                val normX = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                val normY = (offset.y / size.height.toFloat()).coerceIn(0f, 1f)
                                onTapToFocus(normX, normY)
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            }
                        }
                    },
                factory = { context ->
                    PreviewView(context).apply {
                        scaleType = PreviewView.ScaleType.FILL_CENTER
                        implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                        onPreviewViewReady(this)
                    }
                }
            )

            // 2. Real-time Live Filter Grading Overlay
            if (selectedFilterId != "original" && filterIntensity > 0.02f) {
                val filter = FilterCatalog.getFilter(selectedFilterId)
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val pColor = Color(filter.primaryColor)
                    val sColor = Color(filter.secondaryColor)
                    val alpha = (filterIntensity * 0.34f).coerceIn(0f, 0.42f)
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                pColor.copy(alpha = alpha * 0.85f),
                                sColor.copy(alpha = alpha)
                            )
                        ),
                        blendMode = BlendMode.Color
                    )
                }
            }

            // 3. FR-CAM-07: Rule-of-thirds grid overlay
            if (isGridVisible) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val gridColor = Color.White.copy(alpha = 0.35f)
                    val strokeWidth = 1.dp.toPx()

                    val colStep = size.width / 3f
                    drawLine(gridColor, Offset(colStep, 0f), Offset(colStep, size.height), strokeWidth)
                    drawLine(gridColor, Offset(colStep * 2f, 0f), Offset(colStep * 2f, size.height), strokeWidth)

                    val rowStep = size.height / 3f
                    drawLine(gridColor, Offset(0f, rowStep), Offset(size.width, rowStep), strokeWidth)
                    drawLine(gridColor, Offset(0f, rowStep * 2f), Offset(size.width, rowStep * 2f), strokeWidth)
                }
            }

            // 4. Apple-style Animated Tap-to-Focus Reticle
            FocusReticle(
                focusPoint = focusPoint,
                focusSequence = focusSequence,
                isFocusLocked = isFocusLocked
            )

            // 4b. Apple-style AE/AF LOCK Badge
            AnimatedVisibility(
                visible = isFocusLocked,
                enter = fadeIn(tween(150)),
                exit = fadeOut(tween(150)),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(ColorAccent)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "AE/AF LOCK",
                        color = Color.Black,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                }
            }

            // 5. Apple-style Capability-Aware Floating Zoom Pill
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 14.dp)
            ) {
                AppleZoomPill(
                    currentZoom = currentZoomRatio,
                    minZoom = minZoomRatio,
                    maxZoom = maxZoomRatio,
                    onSelectPreset = { preset ->
                        currentZoomScale = preset
                        onSelectZoomPreset(preset)
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    }
                )
            }
        }
    }
}

@Composable
private fun FocusReticle(
    focusPoint: Pair<Float, Float>?,
    focusSequence: Long,
    isFocusLocked: Boolean = false
) {
    if (focusPoint == null) return

    var isVisible by remember(focusSequence, isFocusLocked) { mutableStateOf(true) }
    val reticleScale = remember(focusSequence) { Animatable(1.35f) }

    LaunchedEffect(focusSequence, isFocusLocked) {
        isVisible = true
        reticleScale.animateTo(
            targetValue = 1.0f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        )
        if (!isFocusLocked) {
            delay(2200)
            isVisible = false
        }
    }

    AnimatedVisibility(
        visible = isVisible,
        enter = fadeIn(tween(100)),
        exit = fadeOut(tween(400))
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val containerWidthPx = constraints.maxWidth.toFloat()
            val containerHeightPx = constraints.maxHeight.toFloat()

            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            x = (focusPoint.first * containerWidthPx - 32.dp.toPx()).roundToInt(),
                            y = (focusPoint.second * containerHeightPx - 32.dp.toPx()).roundToInt()
                        )
                    }
                    .size(64.dp)
                    .scale(reticleScale.value)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val yellow = ColorAccent
                    val stroke = 1.5.dp.toPx()
                    val cornerLen = 14.dp.toPx()

                    drawLine(yellow, Offset(0f, 0f), Offset(cornerLen, 0f), stroke)
                    drawLine(yellow, Offset(0f, 0f), Offset(0f, cornerLen), stroke)

                    drawLine(yellow, Offset(size.width, 0f), Offset(size.width - cornerLen, 0f), stroke)
                    drawLine(yellow, Offset(size.width, 0f), Offset(size.width, cornerLen), stroke)

                    drawLine(yellow, Offset(0f, size.height), Offset(cornerLen, size.height), stroke)
                    drawLine(yellow, Offset(0f, size.height), Offset(0f, size.height - cornerLen), stroke)

                    drawLine(yellow, Offset(size.width, size.height), Offset(size.width - cornerLen, size.height), stroke)
                    drawLine(yellow, Offset(size.width, size.height), Offset(size.width, size.height - cornerLen), stroke)
                }

                Icon(
                    imageVector = Icons.Default.WbSunny,
                    contentDescription = "Exposure point",
                    tint = ColorAccent,
                    modifier = Modifier
                        .size(16.dp)
                        .align(Alignment.CenterEnd)
                        .offset(x = 22.dp)
                )
            }
        }
    }
}

@Composable
private fun AppleZoomPill(
    currentZoom: Float,
    minZoom: Float,
    maxZoom: Float,
    onSelectPreset: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val presets = remember(minZoom, maxZoom) {
        buildList {
            if (minZoom <= 0.65f) add(0.5f to ".5")
            add(1.0f to "1x")
            if (maxZoom >= 2.0f) add(2.0f to "2")
            if (maxZoom >= 3.0f) add(3.0f to "3")
        }
    }

    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.58f))
            .border(0.5.dp, Color.White.copy(alpha = 0.22f), CircleShape)
            .padding(horizontal = 6.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        presets.forEach { (presetVal, label) ->
            val clampedPreset = presetVal.coerceIn(minZoom, maxZoom)
            val isSelected = abs(currentZoom - clampedPreset) < 0.35f

            val animatedScale by animateFloatAsState(
                targetValue = if (isSelected) 1.06f else 1.0f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy),
                label = "zoomScale"
            )

            Box(
                modifier = Modifier
                    .size(32.dp)
                    .scale(animatedScale)
                    .clip(CircleShape)
                    .background(if (isSelected) ColorAccent else Color.Transparent)
                    .clickable { onSelectPreset(clampedPreset) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    color = if (isSelected) Color.Black else Color.White,
                    fontSize = 12.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                )
            }
        }
    }
}
