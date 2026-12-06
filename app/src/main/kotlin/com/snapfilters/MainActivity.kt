package com.snapfilters

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.snapfilters.core.designsystem.component.PermissionCard
import com.snapfilters.core.designsystem.component.PermissionState
import com.snapfilters.core.designsystem.theme.SnapTheme
import com.snapfilters.feature.camera.ui.CameraRoute
import com.snapfilters.feature.editor.ui.EditorScreen
import com.snapfilters.feature.editor.ui.EditorViewModel
import com.snapfilters.feature.gallery.ui.GalleryRoute
import com.snapfilters.feature.gallery.ui.GalleryViewModel
import com.snapfilters.feature.settings.ui.SettingsScreen
import com.snapfilters.feature.settings.ui.SettingsViewModel
import com.snapfilters.feature.sharing.ui.ShareBottomSheet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class MainActivity : ComponentActivity() {

    private var hasCameraPermission by mutableStateOf(false)
    private var isPermanentlyDenied by mutableStateOf(false)

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasCameraPermission = isGranted
        if (!isGranted) {
            isPermanentlyDenied = !shouldShowRequestPermissionRationale(Manifest.permission.CAMERA)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val appContainer = (application as SnapApplication).container
        checkAndMaybeRequestCameraPermission()

        setContent {
            SnapTheme(darkTheme = false) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(SnapTheme.colors.surfaceBase)
                ) {
                    if (hasCameraPermission) {
                        AppNavHost(
                            appContext = applicationContext,
                            container = appContainer
                        )
                    } else {
                        PermissionCard(
                            permissionName = "Camera",
                            rationale = "Snapfilters requires camera access to capture photographs and preview real-time cinematic filters.",
                            state = if (isPermanentlyDenied) PermissionState.PermanentlyDenied else PermissionState.Denied,
                            onRequestPermission = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                            onOpenSettings = {
                                val intent = android.content.Intent(
                                    android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                    Uri.fromParts("package", packageName, null)
                                )
                                startActivity(intent)
                            },
                            modifier = Modifier.align(Alignment.BottomCenter)
                        )
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        val granted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        hasCameraPermission = granted
    }

    private fun checkAndMaybeRequestCameraPermission() {
        val status = ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
        if (status == PackageManager.PERMISSION_GRANTED) {
            hasCameraPermission = true
        } else {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }
}

@Composable
fun AppNavHost(
    appContext: Context,
    container: SnapContainer
) {
    val navController = rememberNavController()
    val scope = rememberCoroutineScope()
    var pendingShareUri by remember { mutableStateOf<String?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = "camera"
        ) {
            composable("camera") {
                CameraRoute(
                    onNavigateToEditor = { captureResult ->
                        val encodedUri = Uri.encode(captureResult.uri.toString())
                        val filterParam = captureResult.filterId ?: "meridian"
                        val intensityParam = captureResult.intensity
                        navController.navigate(
                            "editor?photoUri=$encodedUri&filter=$filterParam&intensity=$intensityParam"
                        )
                    },
                    onNavigateToLibrary = {
                        navController.navigate("gallery")
                    },
                    onNavigateToSettings = {
                        navController.navigate("settings")
                    }
                )
            }

            composable(
                route = "editor?photoUri={photoUri}&filter={filter}&intensity={intensity}",
                arguments = listOf(
                    navArgument("photoUri") { type = NavType.StringType; defaultValue = "" },
                    navArgument("filter") { type = NavType.StringType; defaultValue = "meridian" },
                    navArgument("intensity") { type = NavType.FloatType; defaultValue = 1.0f }
                )
            ) { backStackEntry ->
                val rawEncoded = backStackEntry.arguments?.getString("photoUri").orEmpty()
                val decodedUri = Uri.decode(rawEncoded)
                val filterId = backStackEntry.arguments?.getString("filter") ?: "meridian"
                val intensity = backStackEntry.arguments?.getFloat("intensity") ?: 1.0f

                val parsedUri = Uri.parse(decodedUri)
                val sourceFile = parsedUri.path?.let { File(it) }

                val editorViewModel: EditorViewModel = viewModel(
                    key = "editor_$decodedUri",
                    factory = object : ViewModelProvider.Factory {
                        @Suppress("UNCHECKED_CAST")
                        override fun <T : ViewModel> create(modelClass: Class<T>): T {
                            return EditorViewModel(
                                imageExporter = container.imageExporter,
                                sourceFile = sourceFile
                            ) as T
                        }
                    }
                )

                LaunchedEffect(decodedUri, filterId, intensity) {
                    editorViewModel.initializeOnce(decodedUri, filterId, intensity)
                }

                EditorScreen(
                    viewModel = editorViewModel,
                    photoUri = decodedUri,
                    onNavigateBack = { navController.popBackStack() },
                    onShareRequest = { shareUri -> pendingShareUri = shareUri }
                )
            }

            composable("gallery") {
                val galleryViewModel: GalleryViewModel = viewModel(
                    factory = object : ViewModelProvider.Factory {
                        @Suppress("UNCHECKED_CAST")
                        override fun <T : ViewModel> create(modelClass: Class<T>): T {
                            return GalleryViewModel(photoDao = container.database.photoDao()) as T
                        }
                    }
                )

                GalleryRoute(
                    viewModel = galleryViewModel,
                    onCameraClick = { navController.popBackStack() },
                    onEditPhoto = { item ->
                        val targetUri = item.originalUri ?: item.displayUri.orEmpty()
                        if (targetUri.isNotBlank()) {
                            val encoded = Uri.encode(targetUri)
                            val filter = item.filterName?.lowercase()?.replace(" ", "_") ?: "meridian"
                            navController.navigate("editor?photoUri=$encoded&filter=$filter&intensity=1.0")
                        }
                    },
                    onSharePhoto = { item ->
                        pendingShareUri = item.displayUri ?: item.originalUri
                    }
                )
            }

            composable("settings") {
                val settingsViewModel: SettingsViewModel = viewModel(
                    factory = object : ViewModelProvider.Factory {
                        @Suppress("UNCHECKED_CAST")
                        override fun <T : ViewModel> create(modelClass: Class<T>): T {
                            return SettingsViewModel(
                                cacheDirectory = container.shareCacheDir,
                                onClearSessionCallback = {
                                    container.shareCacheDir.listFiles()?.forEach { it.deleteRecursively() }
                                }
                            ) as T
                        }
                    }
                )

                SettingsScreen(
                    viewModel = settingsViewModel,
                    onNavigateBack = { navController.popBackStack() }
                )
            }
        }

        val shareTarget = pendingShareUri
        if (shareTarget != null) {
            ShareBottomSheet(
                onSelectShareMode = { mode ->
                    pendingShareUri = null
                    scope.launch {
                        val file = prepareShareFile(appContext, container.shareCacheDir, shareTarget)
                        if (file != null) {
                            container.shareCoordinator.launchShare(file, mode)
                        }
                    }
                },
                onDismiss = { pendingShareUri = null },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
}

private suspend fun prepareShareFile(
    context: Context,
    shareDir: File,
    uriString: String
): File? = withContext(Dispatchers.IO) {
    try {
        shareDir.mkdirs()
        val parsed = Uri.parse(uriString)
        val outFile = File(shareDir, "SNAP_SHARE_${System.currentTimeMillis()}.jpg")
        if (parsed.scheme == "content") {
            context.contentResolver.openInputStream(parsed)?.use { input ->
                outFile.outputStream().use { output -> input.copyTo(output) }
            }
            if (outFile.exists() && outFile.length() > 0L) outFile else null
        } else {
            val existing = parsed.path?.let { File(it) }
            if (existing != null && existing.exists()) {
                existing.copyTo(outFile, overwrite = true)
            } else {
                null
            }
        }
    } catch (_: Exception) {
        null
    }
}
