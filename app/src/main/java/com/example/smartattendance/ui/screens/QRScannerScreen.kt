package com.example.smartattendance.ui.screens

import androidx.lifecycle.repeatOnLifecycle
import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.smartattendance.data.repository.ApiResult
import com.example.smartattendance.data.repository.SmartAttendanceRepository
import com.example.smartattendance.ui.components.staggeredEntrance
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import kotlinx.coroutines.delay
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.util.concurrent.Executors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QrScannerScreen(
    courseId: String,
    studentId: String = "1",
    onScanComplete: (Boolean) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val viewModel = androidx.hilt.navigation.compose.hiltViewModel<QrScannerViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { granted -> hasCameraPermission = granted }

    var hasLocationPermission by remember { mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) }
    val locationLauncher = rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions()) {
        hasLocationPermission = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
    }
    val requestLocation = { locationLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)) }
    LaunchedEffect(Unit) {
        if (!hasCameraPermission) permissionLauncher.launch(Manifest.permission.CAMERA)
    }

    val located by viewModel.located.collectAsStateWithLifecycle()
    val scannerOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    LaunchedEffect(hasLocationPermission, state.success, scannerOwner) {
        if (hasLocationPermission && !state.success) scannerOwner.lifecycle.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.STARTED) {
            viewModel.keepLocationReady()
        }
    }

    val isScanning = state.message == null
    val isProcessing = state.processing
    val scanResult = state.message
    val scanSuccess = state.success
    var seconds by remember { mutableIntStateOf(5) }
    var navigated by remember { mutableStateOf(false) }
    val finish: () -> Unit = {
        if (!navigated) { navigated = true; onScanComplete(scanSuccess) }
    }
    LaunchedEffect(scanResult, scanSuccess) {
        if (scanResult != null && scanSuccess) {
            seconds = 5
            while (seconds > 0) { delay(1000); seconds-- }
            finish()
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "scan_line")
    val scanLineOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "scan_line_offset"
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Scan QR Code") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(380.dp)
                    .padding(16.dp)
                    .staggeredEntrance(0),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Crossfade(targetState = isScanning, label = "scan_state") { scanning ->
                        if (scanning) {
                            if (hasCameraPermission && hasLocationPermission) {
                                Box(modifier = Modifier.fillMaxSize()) {
                                    CameraPreview(
                                        onBarcodeDetected = { value ->
                                            viewModel.scan(value, studentId.toLongOrNull(), courseId.toLongOrNull())
                                        }
                                    )

                                    // Scan frame overlay
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.Center)
                                            .size(220.dp)
                                    ) {
                                        Card(
                                            modifier = Modifier.fillMaxSize(),
                                            shape = MaterialTheme.shapes.medium,
                                            border = androidx.compose.foundation.BorderStroke(
                                                3.dp, MaterialTheme.colorScheme.primary
                                            ),
                                            colors = CardDefaults.cardColors(containerColor = androidx.compose.ui.graphics.Color.Transparent)
                                        ) {}

                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(0.92f)
                                                .height(3.dp)
                                                .align(Alignment.TopCenter)
                                                .offset(y = (scanLineOffset * 210).dp)
                                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.85f))
                                        )
                                    }

                                    Text(
                                        if (located) "Location ready. Align the QR code in the frame" else "Finding your location…",
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .padding(12.dp),
                                        color = androidx.compose.ui.graphics.Color.White,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            } else if (hasCameraPermission) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("Precise location is required to verify classroom attendance.", modifier = Modifier.padding(16.dp))
                                    Button(onClick = requestLocation) { Text("Allow location") }
                                }
                            } else {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        Icons.Default.CameraAlt,
                                        contentDescription = null,
                                        modifier = Modifier.size(56.dp).alpha(0.6f),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text("Camera permission required", fontWeight = FontWeight.Bold)
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Button(onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }) {
                                        Text("Grant Camera Permission")
                                    }
                                    Spacer(modifier = Modifier.height(12.dp))
                                    OutlinedButton(onClick = {
                                        onBack()
                                    }) {
                                        Text("Back to Dashboard")
                                    }
                                }
                            }
                        } else {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    if (scanSuccess) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                                    contentDescription = null,
                                    modifier = Modifier.size(64.dp),
                                    tint = if (scanSuccess) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    scanResult ?: "Scan complete!",
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                if (scanSuccess) {
                                    Text("Returning in $seconds seconds")
                                    Button(onClick = finish) { Text("Done") }
                                } else {
                                    Button(onClick = viewModel::retry) { Text("Retry") }
                                    TextButton(onClick = finish) { Text("Back to Dashboard") }
                                }
                            }
                        }
                    }
                }

                if (isProcessing) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.4f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = androidx.compose.ui.graphics.Color.White)
                            Text(state.progress, color = androidx.compose.ui.graphics.Color.White, modifier = Modifier.padding(12.dp))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Instructions
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .staggeredEntrance(1),
                shape = MaterialTheme.shapes.large
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Instructions", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                    Spacer(modifier = Modifier.height(8.dp))
                    InstructionRow("Make sure you're in the classroom")
                    InstructionRow("Point camera at the QR code displayed by teacher")
                    InstructionRow("Scan before the attendance session expires")
                    InstructionRow("Location will be verified automatically")
                }
            }
        }
    }
}

@androidx.annotation.OptIn(ExperimentalGetImage::class)
//@OptIn(androidx.camera.core.ExperimentalGetImage::class)
@Composable
internal fun CameraPreview(
    onBarcodeDetected: (String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner =
        androidx.lifecycle.compose.LocalLifecycleOwner.current
    val currentCallback by rememberUpdatedState(onBarcodeDetected)
    val scanner = remember { BarcodeScanning.getClient() }
    val executor = remember { Executors.newSingleThreadExecutor() }

    val providerFuture = remember { ProcessCameraProvider.getInstance(context) }
    var disposed by remember { mutableStateOf(false) }
    DisposableEffect(Unit) {
        onDispose {
            disposed = true
            if (providerFuture.isDone) runCatching { providerFuture.get().unbindAll() }
            scanner.close()
            executor.shutdown()
        }
    }
    AndroidView(
        modifier = Modifier
            .fillMaxSize()
            .clip(MaterialTheme.shapes.large),
        factory = { ctx ->
            val previewView = PreviewView(ctx)
            val cameraProviderFuture = providerFuture

            cameraProviderFuture.addListener({
                if (disposed) return@addListener
                val cameraProvider = cameraProviderFuture.get()

                val preview = Preview.Builder().build().also {
                    it.setSurfaceProvider(previewView.surfaceProvider)
                }

                val imageAnalysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                    .also { analysis ->
                        analysis.setAnalyzer(executor) { imageProxy ->
                            val mediaImage = imageProxy.image
                            if (mediaImage != null) {
                                val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
                                scanner.process(image)
                                    .addOnSuccessListener { barcodes ->
                                        for (barcode in barcodes) {
                                            if (barcode.valueType == Barcode.TYPE_TEXT || barcode.valueType == Barcode.TYPE_URL || barcode.rawValue != null) {
                                                barcode.rawValue?.let { if (!disposed) currentCallback(it) }
                                            }
                                        }
                                    }
                                    .addOnCompleteListener {
                                        imageProxy.close()
                                    }
                            } else {
                                imageProxy.close()
                            }
                        }
                    }

                val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA

                try {
                    cameraProvider.unbindAll()
                    cameraProvider.bindToLifecycle(
                        lifecycleOwner, cameraSelector, preview, imageAnalysis
                    )
                } catch (e: Exception) {
                }
            }, ContextCompat.getMainExecutor(ctx))

            previewView
        }
    )
}

@Composable
private fun InstructionRow(text: String) {
    Row(modifier = Modifier.padding(vertical = 3.dp)) {
        Text("•  ", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}
