package com.snapfilters.feature.gallery.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.snapfilters.core.designsystem.theme.SnapTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class GalleryItem(
    val id: String,
    val title: String,
    val filterName: String?,
    val timestamp: Long,
    val displayUri: String? = null,
    val originalUri: String? = null,
    val editedUri: String? = null,
    val saveModeLabel: String = "LUT"
)

@Composable
fun GalleryRoute(
    viewModel: GalleryViewModel,
    onCameraClick: () -> Unit,
    onEditPhoto: (GalleryItem) -> Unit = {},
    onSharePhoto: (GalleryItem) -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()
    var inspectedItem by remember { mutableStateOf<GalleryItem?>(null) }

    GalleryScreen(
        items = uiState.items,
        onPhotoClick = { id ->
            inspectedItem = uiState.items.find { it.id == id }
        },
        onCameraClick = onCameraClick
    )

    val selected = inspectedItem
    if (selected != null) {
        GalleryDetailSheet(
            item = selected,
            onEdit = {
                inspectedItem = null
                onEditPhoto(selected)
            },
            onShare = {
                inspectedItem = null
                onSharePhoto(selected)
            },
            onDelete = {
                inspectedItem = null
                viewModel.deletePhoto(selected.id)
            },
            onDismiss = { inspectedItem = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GalleryScreen(
    items: List<GalleryItem> = emptyList(),
    onPhotoClick: (String) -> Unit = {},
    onCameraClick: () -> Unit = {}
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Snapfilters Library",
                            color = SnapTheme.colors.textPrimary,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${items.size} capture(s)",
                            color = SnapTheme.colors.textSecondary,
                            fontSize = 11.sp
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = SnapTheme.colors.surfaceBase
                ),
                actions = {
                    IconButton(onClick = onCameraClick) {
                        Icon(
                            imageVector = Icons.Default.CameraAlt,
                            contentDescription = "Open Camera",
                            tint = SnapTheme.colors.accent
                        )
                    }
                }
            )
        },
        containerColor = SnapTheme.colors.surfaceBase
    ) { innerPadding ->
        if (items.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(SnapTheme.colors.surfaceRaised),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.PhotoLibrary,
                            contentDescription = null,
                            tint = SnapTheme.colors.accent,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "No captures saved yet",
                        color = SnapTheme.colors.textPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Capture with live cinematic LUTs and tap Save to build your gallery",
                        color = SnapTheme.colors.textSecondary,
                        fontSize = 13.sp
                    )
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(items, key = { it.id }) { item ->
                    GalleryThumbnailTile(
                        item = item,
                        onClick = { onPhotoClick(item.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun GalleryThumbnailTile(
    item: GalleryItem,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    var thumbnail by remember(item.displayUri) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(item.displayUri) {
        val uri = item.displayUri ?: return@LaunchedEffect
        thumbnail = withContext(Dispatchers.IO) {
            decodeThumbnailBitmap(uri, context.contentResolver, targetPx = 360)
        }
    }

    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(10.dp))
            .background(SnapTheme.colors.surfaceRaised)
            .border(0.75.dp, SnapTheme.colors.surfaceSunken, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        val bmp = thumbnail
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Save mode pill top-right
        Text(
            text = item.saveModeLabel,
            color = Color.White,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(4.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Color.Black.copy(alpha = 0.6f))
                .padding(horizontal = 4.dp, vertical = 2.dp)
        )

        // Filter label bottom-left
        item.filterName?.let { filter ->
            Text(
                text = filter,
                color = Color.White,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(4.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color.Black.copy(alpha = 0.65f))
                    .padding(horizontal = 5.dp, vertical = 2.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GalleryDetailSheet(
    item: GalleryItem,
    onEdit: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SnapTheme.colors.surfaceBase
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .navigationBarsPadding()
        ) {
            Text(
                text = item.title,
                style = SnapTheme.typography.title,
                color = SnapTheme.colors.textPrimary
            )
            Text(
                text = "Save mode: ${item.saveModeLabel}",
                style = SnapTheme.typography.caption,
                color = SnapTheme.colors.textSecondary
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onEdit,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SnapTheme.colors.accent,
                        contentColor = SnapTheme.colors.surfaceBase
                    ),
                    shape = SnapTheme.shapes.control,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Edit LUT")
                }

                Button(
                    onClick = onShare,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SnapTheme.colors.surfaceRaised,
                        contentColor = SnapTheme.colors.textPrimary
                    ),
                    shape = SnapTheme.shapes.control,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                }

                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Delete record",
                        tint = SnapTheme.colors.danger
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

private fun decodeThumbnailBitmap(
    uriString: String,
    resolver: android.content.ContentResolver,
    targetPx: Int
): Bitmap? {
    return try {
        val uri = Uri.parse(uriString)
        val rawPath = uri.path
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }

        if (uri.scheme == "content") {
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        } else if (!rawPath.isNullOrBlank() && File(rawPath).exists()) {
            BitmapFactory.decodeFile(rawPath, bounds)
        } else {
            return null
        }

        var sample = 1
        while ((bounds.outWidth / sample) > targetPx && (bounds.outHeight / sample) > targetPx) {
            sample *= 2
        }

        val decode = BitmapFactory.Options().apply { inSampleSize = sample }
        if (uri.scheme == "content") {
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, decode) }
        } else {
            BitmapFactory.decodeFile(rawPath, decode)
        }
    } catch (_: Exception) {
        null
    }
}
