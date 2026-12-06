package com.snapfilters.feature.editor.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.snapfilters.core.common.filter.FilterCatalog
import com.snapfilters.core.common.filter.FilterItem
import com.snapfilters.core.designsystem.theme.SnapTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * EditorScreen per PRD v3.0 Chapter 6, 7 & 16:
 * - Decodes captured image at safe preview resolution
 * - Live FilterCatalog 4x5 ColorMatrix grading with 0–100% intensity slider
 * - Press-and-hold Original comparison gesture
 * - SaveBottomSheet workflow with export feedback banner
 */
@Composable
fun EditorScreen(
    viewModel: EditorViewModel,
    onNavigateBack: () -> Unit,
    photoUri: String = "",
    onShareRequest: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val view = LocalView.current

    var previewBitmap by remember(photoUri) { mutableStateOf<Bitmap?>(null) }
    var isComparingOriginal by remember { mutableStateOf(false) }

    LaunchedEffect(photoUri) {
        previewBitmap = withContext(Dispatchers.IO) {
            decodePreviewBitmap(photoUri, context.contentResolver)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(SnapTheme.colors.surfaceBase)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar: Back, Title/Status, Share (when saved), and Save
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = SnapTheme.spacing.md, vertical = SnapTheme.spacing.sm),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onNavigateBack) {
                    Icon(
                        imageVector = Icons.Default.ArrowBack,
                        contentDescription = "Back to camera",
                        tint = SnapTheme.colors.textPrimary
                    )
                }

                Text(
                    text = if (isComparingOriginal) "ORIGINAL" else FilterCatalog.getFilter(
                        uiState.selectedFilterId ?: "original"
                    ).name.uppercase(),
                    color = if (isComparingOriginal) SnapTheme.colors.textSecondary else SnapTheme.colors.accent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val savedUri = uiState.lastExportedUri
                    if (savedUri != null && onShareRequest != null) {
                        Box(
                            modifier = Modifier
                                .clip(SnapTheme.shapes.control)
                                .background(SnapTheme.colors.surfaceRaised)
                                .border(1.dp, SnapTheme.colors.surfaceSunken, SnapTheme.shapes.control)
                                .clickable { onShareRequest(savedUri) }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Share",
                                style = SnapTheme.typography.label,
                                color = SnapTheme.colors.textPrimary
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .clip(SnapTheme.shapes.control)
                            .background(SnapTheme.colors.accent)
                            .clickable(enabled = !uiState.isExporting) {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                viewModel.openSaveSheet()
                            }
                            .padding(horizontal = SnapTheme.spacing.lg, vertical = SnapTheme.spacing.sm),
                        contentAlignment = Alignment.Center
                    ) {
                        if (uiState.isExporting) {
                            CircularProgressIndicator(
                                color = SnapTheme.colors.surfaceBase,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                        } else {
                            Text(
                                text = "Save",
                                style = SnapTheme.typography.label,
                                color = SnapTheme.colors.surfaceBase
                            )
                        }
                    }
                }
            }

            // Full-bleed Photo Canvas with Live ColorMatrix Grade & Hold-to-Compare
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFF101012))
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onPress = {
                                isComparingOriginal = true
                                tryAwaitRelease()
                                isComparingOriginal = false
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                val bmp = previewBitmap
                if (bmp != null) {
                    val activeFilterId = uiState.selectedFilterId ?: "original"
                    val matrixFloats = if (isComparingOriginal) {
                        FilterCatalog.IDENTITY_MATRIX
                    } else {
                        FilterCatalog.interpolatedColorMatrix(activeFilterId, uiState.filterIntensity)
                    }
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Captured Photo Preview",
                        contentScale = ContentScale.Fit,
                        colorFilter = ColorFilter.colorMatrix(ColorMatrix(matrixFloats)),
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text(
                        text = if (photoUri.isBlank()) "No capture loaded" else "Rendering preview...",
                        style = SnapTheme.typography.body,
                        color = Color.White.copy(alpha = 0.65f)
                    )
                }

                // Hold-to-compare hint pill
                if (bmp != null && (uiState.selectedFilterId ?: "original") != "original") {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 12.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.55f))
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (isComparingOriginal) "Showing Original" else "Hold photo to compare",
                            color = Color.White,
                            fontSize = 11.sp
                        )
                    }
                }

                // Export Status Pill
                StatusBannerPill(
                    message = uiState.statusBanner,
                    onDismiss = viewModel::clearStatusBanner,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 12.dp)
                )
            }

            // Bottom Controls: Intensity Slider + Live Filter Carousel
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SnapTheme.colors.surfaceRaised)
                    .navigationBarsPadding()
                    .padding(vertical = SnapTheme.spacing.md)
            ) {
                val activeId = uiState.selectedFilterId
                if (activeId != null && activeId != "original") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = SnapTheme.spacing.xl),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (uiState.isDraggingSlider) {
                            Text(
                                text = "${(uiState.filterIntensity * 100).toInt()}%",
                                style = SnapTheme.typography.caption,
                                color = SnapTheme.colors.accent
                            )
                        }

                        Slider(
                            value = uiState.filterIntensity,
                            onValueChange = {
                                viewModel.setDraggingSlider(true)
                                viewModel.setFilterIntensity(it)
                            },
                            onValueChangeFinished = {
                                viewModel.setDraggingSlider(false)
                            },
                            valueRange = 0.0f..1.0f,
                            colors = SliderDefaults.colors(
                                thumbColor = SnapTheme.colors.accent,
                                activeTrackColor = SnapTheme.colors.accent,
                                inactiveTrackColor = SnapTheme.colors.surfaceSunken
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(SnapTheme.spacing.xs))

                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    contentPadding = PaddingValues(horizontal = SnapTheme.spacing.lg)
                ) {
                    items(FilterCatalog.ALL_FILTERS, key = { it.id }) { filter ->
                        val isSelected = (uiState.selectedFilterId ?: "original") == filter.id
                        EditorFilterSwatch(
                            filter = filter,
                            isSelected = isSelected,
                            onClick = {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                viewModel.selectFilter(filter.id)
                            }
                        )
                    }
                }
            }
        }

        if (uiState.showSaveSheet) {
            SaveBottomSheet(
                selectedMode = uiState.saveMode,
                onSelectMode = viewModel::setSaveMode,
                onConfirmSave = viewModel::confirmSave,
                onDismiss = viewModel::dismissSaveSheet,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
}

@Composable
private fun StatusBannerPill(
    message: String?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = message != null,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(SnapTheme.colors.surfaceBase.copy(alpha = 0.94f))
                .border(1.dp, SnapTheme.colors.accent, CircleShape)
                .clickable(onClick = onDismiss)
                .padding(horizontal = 14.dp, vertical = 6.dp)
        ) {
            Text(
                text = message.orEmpty(),
                color = SnapTheme.colors.textPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun EditorFilterSwatch(
    filter: FilterItem,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val scaleAnim by animateFloatAsState(
        targetValue = if (isSelected) 1.08f else 1.0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy),
        label = "editorFilterScale"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .scale(scaleAnim)
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(CircleShape)
                .border(
                    width = if (isSelected) 2.5.dp else 1.dp,
                    color = if (isSelected) SnapTheme.colors.accent else SnapTheme.colors.surfaceSunken,
                    shape = CircleShape
                )
                .background(
                    Brush.linearGradient(
                        colors = listOf(Color(filter.primaryColor), Color(filter.secondaryColor))
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            if (isSelected) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = SnapTheme.colors.accent,
                    modifier = Modifier
                        .size(20.dp)
                        .background(Color.White.copy(alpha = 0.85f), CircleShape)
                        .padding(2.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = filter.name,
            style = SnapTheme.typography.caption,
            color = if (isSelected) SnapTheme.colors.accent else SnapTheme.colors.textSecondary,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
        )
    }
}

private fun decodePreviewBitmap(
    photoUri: String,
    resolver: android.content.ContentResolver,
    maxDimension: Int = 2048
): Bitmap? {
    if (photoUri.isBlank()) return null
    return try {
        val parsed = Uri.parse(photoUri)
        val rawPath = parsed.path
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }

        if (parsed.scheme == "content") {
            resolver.openInputStream(parsed)?.use { BitmapFactory.decodeStream(it, null, boundsOpts) }
        } else if (!rawPath.isNullOrBlank() && File(rawPath).exists()) {
            BitmapFactory.decodeFile(rawPath, boundsOpts)
        } else {
            return null
        }

        var sampleSize = 1
        while ((boundsOpts.outWidth / sampleSize) > maxDimension || (boundsOpts.outHeight / sampleSize) > maxDimension) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        if (parsed.scheme == "content") {
            resolver.openInputStream(parsed)?.use { BitmapFactory.decodeStream(it, null, decodeOpts) }
        } else {
            BitmapFactory.decodeFile(rawPath, decodeOpts)
        }
    } catch (_: Exception) {
        null
    }
}
