package com.sentinel.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.withContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import com.sentinel.detection.DetectionEngine
import com.sentinel.domain.AnalysisState
import com.sentinel.ui.theme.AlertRed
import com.sentinel.ui.theme.AuthenticGreen
import com.sentinel.ui.theme.BackgroundDark
import com.sentinel.ui.theme.SurfaceLight
import com.sentinel.ui.theme.TextPrimary
import com.sentinel.ui.theme.TextSecondary
import com.sentinel.ui.theme.WarningOrange
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.concurrent.Executors

/**
 * Main camera screen for deepfake detection.
 */
@Composable
fun CameraScreen(
    detectionEngine: DetectionEngine,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val analysisState by detectionEngine.analysisState.collectAsState()
    val latestResult by detectionEngine.latestResult.collectAsState()

    var hasCameraPermission by remember { mutableStateOf(false) }
    var showInfo by remember { mutableStateOf(false) }
    var cameraProvider by remember { mutableStateOf<ProcessCameraProvider?>(null) }
    var currentLens by remember { mutableStateOf(CameraSelector.LENS_FACING_BACK) }

    var selectedMediaUri by remember { mutableStateOf<android.net.Uri?>(null) }
    var mediaBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    val coroutineScope = rememberCoroutineScope()

    val pickMediaLauncher = rememberLauncherForActivityResult(
        contract = PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            selectedMediaUri = uri
            detectionEngine.reset()
            mediaBitmap = null
            
            coroutineScope.launch {
                kotlinx.coroutines.delay(1500) // Simulate scanning time
                detectionEngine.processMediaUri(uri)
            }
            
            coroutineScope.launch {
                val bitmap = withContext(Dispatchers.IO) {
                    try {
                        val resolver = context.contentResolver
                        val type = resolver.getType(uri)
                        if (type?.startsWith("video/") == true) {
                            val mmr = android.media.MediaMetadataRetriever()
                            mmr.setDataSource(context, uri)
                            val duration = mmr.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
                            val frame = mmr.getFrameAtTime((duration / 2) * 1000, android.media.MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                            mmr.release()
                            frame
                        } else {
                            val inputStream = resolver.openInputStream(uri)
                            val decoded = android.graphics.BitmapFactory.decodeStream(inputStream)
                            inputStream?.close()
                            decoded
                        }
                    } catch (e: Exception) { null }
                }
                if (bitmap != null) {
                    mediaBitmap = bitmap.asImageBitmap()
                }
            }
        }
    }

    // Check camera permission
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasCameraPermission = isGranted
    }

    LaunchedEffect(Unit) {
        // Initialize detection engine
        detectionEngine.initialize()

        // Check and request camera permission
        val permission = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA)
        if (permission == PackageManager.PERMISSION_GRANTED) {
            hasCameraPermission = true
        } else {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    // Cleanup on dispose
    DisposableEffect(Unit) {
        onDispose {
            detectionEngine.release()
            cameraProvider?.unbindAll()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = BackgroundDark
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            if (hasCameraPermission) {
                if (selectedMediaUri != null) {
                    Box(
                        modifier = Modifier.fillMaxSize().background(Color.Black),
                        contentAlignment = Alignment.Center
                    ) {
                        if (mediaBitmap != null) {
                            androidx.compose.foundation.Image(
                                bitmap = mediaBitmap!!,
                                contentDescription = "Selected Media",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = androidx.compose.ui.layout.ContentScale.Fit
                            )
                            
                            // Scanning animation
                            if (analysisState is AnalysisState.Processing || analysisState == AnalysisState.Idle) {
                                val infiniteTransition = rememberInfiniteTransition()
                                val scanLineY by infiniteTransition.animateFloat(
                                    initialValue = 0f,
                                    targetValue = 1f,
                                    animationSpec = infiniteRepeatable(
                                        animation = tween(2000, easing = LinearEasing),
                                        repeatMode = RepeatMode.Reverse
                                    ), label = "scan"
                                )
                                androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                                    val y = size.height * scanLineY
                                    drawLine(
                                        color = AuthenticGreen,
                                        start = androidx.compose.ui.geometry.Offset(0f, y),
                                        end = androidx.compose.ui.geometry.Offset(size.width, y),
                                        strokeWidth = 4.dp.toPx()
                                    )
                                    drawRect(
                                        color = AuthenticGreen.copy(alpha = 0.2f),
                                        topLeft = androidx.compose.ui.geometry.Offset(0f, y - 20.dp.toPx()),
                                        size = androidx.compose.ui.geometry.Size(size.width, 40.dp.toPx())
                                    )
                                }
                            }
                        } else {
                            androidx.compose.material3.CircularProgressIndicator(
                                color = AuthenticGreen,
                                modifier = Modifier.size(48.dp)
                            )
                        }
                    }
                } else {
                    // Camera preview
                    AndroidView(
                    factory = { ctx ->
                        val previewView = PreviewView(ctx).apply {
                            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                        }

                        val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                        cameraProviderFuture.addListener({
                            cameraProvider = cameraProviderFuture.get()

                            val preview = Preview.Builder()
                                .setTargetResolution(android.util.Size(1280, 720))
                                .build()
                                .also { it.setSurfaceProvider(previewView.surfaceProvider) }

                            val imageAnalysis = ImageAnalysis.Builder()
                                .setTargetResolution(android.util.Size(1280, 720))
                                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                .build()
                                .also { analysis ->
                                    analysis.setAnalyzer(Executors.newSingleThreadExecutor()) { imageProxy ->
                                        CoroutineScope(Dispatchers.Default).launch {
                                            try {
                                                detectionEngine.processImageProxy(imageProxy)
                                            } finally {
                                                imageProxy.close()
                                            }
                                        }
                                    }
                                }

                            val cameraSelector = CameraSelector.Builder()
                                .requireLensFacing(currentLens)
                                .build()

                            try {
                                cameraProvider?.unbindAll()
                                cameraProvider?.bindToLifecycle(
                                    lifecycleOwner,
                                    cameraSelector,
                                    preview,
                                    imageAnalysis
                                )
                            } catch (e: Exception) {
                                e.printStackTrace()
                            }
                        }, ContextCompat.getMainExecutor(ctx))

                        previewView
                    },
                    modifier = Modifier.fillMaxSize(),
                    onRelease = { view ->
                        cameraProvider?.unbindAll()
                    }
                )
                }

                // Result overlay
                ResultOverlay(
                    state = analysisState,
                    showDetails = true,
                    modifier = Modifier.fillMaxSize()
                )

                // Top bar with controls
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .padding(top = 48.dp, start = 16.dp, end = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "SENTINEL",
                        style = MaterialTheme.typography.headlineSmall,
                        color = TextPrimary
                    )

                    Spacer(modifier = Modifier.weight(1f))

                    // Switch camera button
                    if (selectedMediaUri == null) {
                        IconButton(
                            onClick = {
                                currentLens = if (currentLens == CameraSelector.LENS_FACING_BACK) {
                                    CameraSelector.LENS_FACING_FRONT
                                } else {
                                    CameraSelector.LENS_FACING_BACK
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Cameraswitch,
                                contentDescription = "Switch camera",
                                tint = TextPrimary,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    // Choose Media Button
                    IconButton(
                        onClick = {
                            pickMediaLauncher.launch(PickVisualMediaRequest(PickVisualMedia.ImageAndVideo))
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PhotoLibrary,
                            contentDescription = "Choose from Album",
                            tint = TextPrimary,
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    // Info button
                    IconButton(
                        onClick = { showInfo = !showInfo }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = "Info",
                            tint = TextPrimary,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }

                // Bottom controls
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(bottom = 48.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // FPS and performance indicator
                    if (analysisState is AnalysisState.Processing) {
                        val fps = (analysisState as AnalysisState.Processing).fps
                        Text(
                            text = "${String.format("%.1f", fps)} FPS",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(SurfaceLight.copy(alpha = 0.8f))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                    }

                    // Reset button
                    if (analysisState.hasResult || analysisState is AnalysisState.Error || selectedMediaUri != null) {
                        FloatingActionButton(
                            onClick = { 
                                detectionEngine.reset()
                                selectedMediaUri = null
                                mediaBitmap = null
                            },
                            containerColor = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(56.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Reset",
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }

                // Info overlay
                if (showInfo) {
                    InfoOverlay(
                        isDemoMode = detectionEngine.isDemoMode(),
                        onDismiss = { showInfo = false },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            } else {
                // No permission UI
                NoPermissionContent(
                    onRequestPermission = { permissionLauncher.launch(Manifest.permission.CAMERA) }
                )
            }
        }
    }
}

@Composable
private fun NoPermissionContent(
    onRequestPermission: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.Face,
            contentDescription = null,
            tint = TextSecondary,
            modifier = Modifier.size(80.dp)
        )

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "Camera Permission Required",
            style = MaterialTheme.typography.headlineSmall,
            color = TextPrimary
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "Sentinel needs camera access to analyze videos and detect deepfakes in real-time.",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary
        )

        Spacer(modifier = Modifier.height(24.dp))

        androidx.compose.material3.Button(
            onClick = onRequestPermission
        ) {
            Text("Grant Permission")
        }
    }
}

@Composable
private fun InfoOverlay(
    isDemoMode: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .background(Color.Black.copy(alpha = 0.85f))
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "SENTINEL",
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary
            )

            Spacer(modifier = Modifier.height(8.dp))

            if (isDemoMode) {
                androidx.compose.material3.Surface(
                    color = WarningOrange.copy(alpha = 0.2f),
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text(
                        text = "DEMO MODE",
                        style = MaterialTheme.typography.labelMedium,
                        color = WarningOrange,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Deepfake Detection System",
                style = MaterialTheme.typography.bodyLarge,
                color = TextSecondary
            )

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = """
Point your camera at a person or video to detect potential deepfakes.

The system analyzes:
• Facial consistency
• Temporal coherence
• Biological signals
• Texture patterns

Results are processed entirely on-device for your privacy.
                """.trimIndent(),
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )

            if (isDemoMode) {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Demo mode uses heuristic analysis. Add a trained TFLite model for production use.",
                    style = MaterialTheme.typography.bodySmall,
                    color = WarningOrange
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            androidx.compose.material3.TextButton(onClick = onDismiss) {
                Text(
                    text = "CLOSE",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimary
                )
            }
        }
    }
}