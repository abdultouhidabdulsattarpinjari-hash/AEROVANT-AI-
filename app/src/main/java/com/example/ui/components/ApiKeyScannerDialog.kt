package com.example.ui.components

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.mlkit.vision.MlKitAnalyzer
import androidx.camera.view.CameraController
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.CustomApiKeysRepository
import com.example.data.KeyImportOutcome
import com.example.ui.theme.AerovantAmber
import com.example.ui.theme.AerovantCyan
import com.example.ui.theme.AerovantDeepNavy
import com.example.ui.theme.AerovantElectricBlue
import com.example.ui.theme.AerovantEmerald
import com.example.ui.theme.AerovantNavyBorder
import com.example.ui.theme.AerovantNavyCard
import com.example.ui.theme.AerovantNavySurface
import com.example.ui.theme.AerovantTextMuted
import com.example.ui.theme.AerovantTextPrimary
import com.example.ui.theme.AerovantTextSecondary
import com.example.ui.theme.AerovantViolet
import com.example.util.ApiKeyQrParser
import com.example.util.ParsedScannedKey
import com.example.util.ScannedKeyProvider
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ApiKeyScannerDialog(
    initialProviderHint: ScannedKeyProvider? = null,
    onDismiss: () -> Unit,
    onImported: (KeyImportOutcome) -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var permissionRequestedOnce by remember { mutableStateOf(false) }
    var useFrontCamera by remember { mutableStateOf(false) }
    var torchEnabled by remember { mutableStateOf(false) }

    var scannedKeys by remember { mutableStateOf<List<ParsedScannedKey>>(emptyList()) }
    var rawUnmatchedBarcode by remember { mutableStateOf<String?>(null) }
    var selectedProvider by remember {
        mutableStateOf(initialProviderHint ?: ScannedKeyProvider.FREEMODEL)
    }
    var customServiceLabel by remember { mutableStateOf("Custom API") }
    var importFeedback by remember { mutableStateOf<String?>(null) }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        permissionRequestedOnce = true
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission && !permissionRequestedOnce) {
            permissionRequestedOnce = true
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    fun handleRawBarcodeText(rawText: String) {
        val parsed = ApiKeyQrParser.parsePayload(rawText, initialProviderHint)
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        importFeedback = null
        if (parsed.isNotEmpty()) {
            scannedKeys = parsed
            rawUnmatchedBarcode = null
            selectedProvider = parsed.first().provider
            customServiceLabel = parsed.first().suggestedServiceName
        } else {
            scannedKeys = emptyList()
            rawUnmatchedBarcode = rawText.trim()
        }
    }

    // Zero-permission Photo Picker QR/Barcode fallback (Play Policy compliant)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val bmp = withContext(Dispatchers.IO) { decodeScaledBitmap(context, uri, 1600) }
                if (bmp == null) {
                    Toast.makeText(context, "Could not read selected image.", Toast.LENGTH_SHORT).show()
                    return@launch
                }
                val options = BarcodeScannerOptions.Builder()
                    .setBarcodeFormats(Barcode.FORMAT_ALL_FORMATS)
                    .build()
                val scanner = BarcodeScanning.getClient(options)
                val inputImage = InputImage.fromBitmap(bmp, 0)
                scanner.process(inputImage)
                    .addOnSuccessListener { barcodes ->
                        val firstVal = barcodes.firstNotNullOfOrNull { it.rawValue?.takeIf { v -> v.isNotBlank() } }
                        if (firstVal != null) {
                            handleRawBarcodeText(firstVal)
                        } else {
                            Toast.makeText(context, "No QR code or barcode detected in that image.", Toast.LENGTH_SHORT).show()
                        }
                    }
                    .addOnFailureListener { err ->
                        Toast.makeText(context, err.message ?: "Could not scan image.", Toast.LENGTH_SHORT).show()
                    }
                    .addOnCompleteListener {
                        scanner.close()
                    }
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BackHandler { onDismiss() }

        Surface(
            modifier = Modifier
                .fillMaxSize()
                .testTag("api_key_scanner_dialog"),
            color = AerovantDeepNavy
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                // Top Header Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.QrCodeScanner,
                            contentDescription = null,
                            tint = AerovantCyan,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "API KEY QR & BARCODE SCANNER",
                                style = MaterialTheme.typography.titleSmall,
                                color = AerovantTextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Scan FreeModel, Hugging Face, Pollinations or custom API keys",
                                style = MaterialTheme.typography.labelSmall,
                                color = AerovantTextSecondary,
                                fontSize = 11.sp
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("scanner_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close scanner",
                            tint = AerovantTextPrimary
                        )
                    }
                }

                // Main Content: Either Detected Result Card or Live Camera / Permission View
                if (scannedKeys.isNotEmpty() || !rawUnmatchedBarcode.isNullOrBlank()) {
                    ScannedKeyImportReviewPanel(
                        scannedKeys = scannedKeys,
                        rawUnmatchedBarcode = rawUnmatchedBarcode,
                        selectedProvider = selectedProvider,
                        onSelectProvider = { prov ->
                            selectedProvider = prov
                            if (prov == ScannedKeyProvider.CUSTOM_THIRD_PARTY && customServiceLabel.isBlank()) {
                                customServiceLabel = "Custom Third-Party API"
                            }
                            importFeedback = null
                        },
                        serviceLabel = customServiceLabel,
                        onServiceLabelChange = { customServiceLabel = it },
                        importFeedback = importFeedback,
                        onImportPrimary = { keyToSave ->
                            val result = CustomApiKeysRepository.importKeyToTarget(
                                context = context,
                                targetProvider = selectedProvider,
                                serviceName = customServiceLabel,
                                rawKey = keyToSave
                            )
                            result.onSuccess { outcome ->
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                Toast.makeText(context, outcome.message, Toast.LENGTH_SHORT).show()
                                onImported(outcome)
                            }.onFailure { err ->
                                importFeedback = err.message ?: "Could not save scanned key."
                            }
                        },
                        onImportAllDetected = {
                            var importedCount = 0
                            var lastOutcome: KeyImportOutcome? = null
                            scannedKeys.forEach { item ->
                                CustomApiKeysRepository.importKeyToTarget(
                                    context = context,
                                    targetProvider = item.provider,
                                    serviceName = item.suggestedServiceName,
                                    rawKey = item.key
                                ).onSuccess { outcome ->
                                    importedCount++
                                    lastOutcome = outcome
                                }
                            }
                            if (importedCount > 0 && lastOutcome != null) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                val summary = KeyImportOutcome(
                                    provider = lastOutcome!!.provider,
                                    serviceName = "$importedCount Keys",
                                    message = "Imported $importedCount API keys from QR bundle!"
                                )
                                Toast.makeText(context, summary.message, Toast.LENGTH_SHORT).show()
                                onImported(summary)
                            } else {
                                importFeedback = "None of the detected tokens matched a valid key format."
                            }
                        },
                        onScanAgain = {
                            scannedKeys = emptyList()
                            rawUnmatchedBarcode = null
                            importFeedback = null
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(AerovantNavyCard)
                    ) {
                        if (hasCameraPermission) {
                            CameraBarcodePreview(
                                useFrontCamera = useFrontCamera,
                                torchEnabled = torchEnabled,
                                onBarcodeDetected = { raw -> handleRawBarcodeText(raw) }
                            )
                            ScannerTargetingOverlay()

                            // Live Camera Controls Overlay
                            Row(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (!useFrontCamera) {
                                    Surface(
                                        shape = CircleShape,
                                        color = Color.Black.copy(alpha = 0.55f)
                                    ) {
                                        IconButton(
                                            onClick = { torchEnabled = !torchEnabled },
                                            modifier = Modifier.testTag("scanner_torch_button")
                                        ) {
                                            Icon(
                                                imageVector = if (torchEnabled) Icons.Default.FlashlightOn else Icons.Default.FlashlightOff,
                                                contentDescription = "Toggle flashlight",
                                                tint = if (torchEnabled) AerovantAmber else Color.White
                                            )
                                        }
                                    }
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = Color.Black.copy(alpha = 0.55f)
                                ) {
                                    IconButton(
                                        onClick = {
                                            useFrontCamera = !useFrontCamera
                                            if (useFrontCamera) torchEnabled = false
                                        },
                                        modifier = Modifier.testTag("scanner_switch_camera_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Cameraswitch,
                                            contentDescription = "Switch camera",
                                            tint = Color.White
                                        )
                                    }
                                }
                            }

                            Surface(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(16.dp),
                                shape = RoundedCornerShape(12.dp),
                                color = Color.Black.copy(alpha = 0.65f)
                            ) {
                                Text(
                                    text = "Point camera at an API key QR code or barcode\nSupports fm_, hf_, sk_, OpenRouter, .env & JSON bundles",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        } else {
                            // Graceful Camera Permission Denied / Rationale State
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = AerovantCyan.copy(alpha = 0.14f),
                                    modifier = Modifier.size(68.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.QrCodeScanner,
                                            contentDescription = null,
                                            tint = AerovantCyan,
                                            modifier = Modifier.size(34.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    text = "Camera Access Needed for Live Scanning",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = AerovantTextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Allow Camera permission to scan FreeModel or third-party API QR codes directly, or pick a screenshot/QR image from your gallery.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = AerovantTextSecondary,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(18.dp))
                                Button(
                                    onClick = { cameraPermissionLauncher.launch(Manifest.permission.CAMERA) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("scanner_grant_camera_button"),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = AerovantElectricBlue)
                                ) {
                                    Text("Allow Camera Access", fontWeight = FontWeight.Bold, color = Color.White)
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                OutlinedButton(
                                    onClick = {
                                        val intent = Intent(
                                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                            Uri.fromParts("package", context.packageName, null)
                                        )
                                        context.startActivity(intent)
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("Open App Settings", color = AerovantTextSecondary)
                                }
                            }
                        }
                    }
                }

                // Bottom Bar: Scan from Photo (Zero-Permission Android Photo Picker)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("scanner_pick_image_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PhotoLibrary,
                            contentDescription = null,
                            tint = AerovantCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Scan from Photo", color = AerovantCyan, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun CameraBarcodePreview(
    useFrontCamera: Boolean,
    torchEnabled: Boolean,
    onBarcodeDetected: (String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val mainExecutor = remember(context) { ContextCompat.getMainExecutor(context) }

    val cameraController = remember(context) {
        LifecycleCameraController(context).apply {
            setEnabledUseCases(CameraController.IMAGE_ANALYSIS)
        }
    }

    val barcodeScanner = remember {
        val options = BarcodeScannerOptions.Builder()
            .setBarcodeFormats(Barcode.FORMAT_ALL_FORMATS)
            .build()
        BarcodeScanning.getClient(options)
    }

    LaunchedEffect(useFrontCamera) {
        cameraController.cameraSelector = if (useFrontCamera) {
            CameraSelector.DEFAULT_FRONT_CAMERA
        } else {
            CameraSelector.DEFAULT_BACK_CAMERA
        }
    }

    LaunchedEffect(torchEnabled) {
        runCatching { cameraController.enableTorch(torchEnabled) }
    }

    DisposableEffect(lifecycleOwner) {
        var dispatched = false
        val analyzer = MlKitAnalyzer(
            listOf(barcodeScanner),
            CameraController.COORDINATE_SYSTEM_VIEW_REFERENCED,
            mainExecutor
        ) { result ->
            if (dispatched) return@MlKitAnalyzer
            val barcodes = result?.getValue(barcodeScanner).orEmpty()
            val raw = barcodes.firstNotNullOfOrNull { barcode ->
                barcode.rawValue?.takeIf { it.isNotBlank() }
            }
            if (raw != null) {
                dispatched = true
                onBarcodeDetected(raw)
            }
        }

        cameraController.setImageAnalysisAnalyzer(mainExecutor, analyzer)
        runCatching { cameraController.bindToLifecycle(lifecycleOwner) }

        onDispose {
            runCatching { cameraController.clearImageAnalysisAnalyzer() }
            runCatching { cameraController.unbind() }
            runCatching { barcodeScanner.close() }
        }
    }

    AndroidView(
        factory = { ctx ->
            PreviewView(ctx).apply {
                implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                scaleType = PreviewView.ScaleType.FILL_CENTER
                controller = cameraController
            }
        },
        update = { view ->
            if (view.controller !== cameraController) {
                view.controller = cameraController
            }
        },
        modifier = Modifier.fillMaxSize()
    )
}

@Composable
private fun ScannerTargetingOverlay() {
    val infiniteTransition = rememberInfiniteTransition(label = "scanner_laser")
    val laserProgress by infiniteTransition.animateFloat(
        initialValue = 0.08f,
        targetValue = 0.92f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "laser_y"
    )

    Canvas(modifier = Modifier.fillMaxSize()) {
        val boxSize = minOf(size.width, size.height) * 0.66f
        val left = (size.width - boxSize) / 2f
        val top = (size.height - boxSize) / 2.2f
        val right = left + boxSize
        val bottom = top + boxSize
        val cornerLen = boxSize * 0.14f
        val strokePx = 4.dp.toPx()

        // Dim outer frame slightly
        drawRect(color = Color.Black.copy(alpha = 0.42f))
        drawRoundRect(
            color = Color.Transparent,
            topLeft = Offset(left, top),
            size = Size(boxSize, boxSize),
            cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx()),
            blendMode = BlendMode.Clear
        )

        val accent = AerovantCyan
        // Top-left bracket
        drawLine(accent, Offset(left, top), Offset(left + cornerLen, top), strokePx, StrokeCap.Round)
        drawLine(accent, Offset(left, top), Offset(left, top + cornerLen), strokePx, StrokeCap.Round)
        // Top-right bracket
        drawLine(accent, Offset(right - cornerLen, top), Offset(right, top), strokePx, StrokeCap.Round)
        drawLine(accent, Offset(right, top), Offset(right, top + cornerLen), strokePx, StrokeCap.Round)
        // Bottom-left bracket
        drawLine(accent, Offset(left, bottom - cornerLen), Offset(left, bottom), strokePx, StrokeCap.Round)
        drawLine(accent, Offset(left, bottom), Offset(left + cornerLen, bottom), strokePx, StrokeCap.Round)
        // Bottom-right bracket
        drawLine(accent, Offset(right - cornerLen, bottom), Offset(right, bottom), strokePx, StrokeCap.Round)
        drawLine(accent, Offset(right, bottom - cornerLen), Offset(right, bottom), strokePx, StrokeCap.Round)

        // Animated laser line inside scan reticle
        val lineY = top + (boxSize * laserProgress)
        drawLine(
            color = AerovantEmerald.copy(alpha = 0.9f),
            start = Offset(left + 12.dp.toPx(), lineY),
            end = Offset(right - 12.dp.toPx(), lineY),
            strokeWidth = 2.5.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

@Composable
private fun ScannedKeyImportReviewPanel(
    scannedKeys: List<ParsedScannedKey>,
    rawUnmatchedBarcode: String?,
    selectedProvider: ScannedKeyProvider,
    onSelectProvider: (ScannedKeyProvider) -> Unit,
    serviceLabel: String,
    onServiceLabelChange: (String) -> Unit,
    importFeedback: String?,
    onImportPrimary: (String) -> Unit,
    onImportAllDetected: () -> Unit,
    onScanAgain: () -> Unit,
    modifier: Modifier = Modifier
) {
    val primary = scannedKeys.firstOrNull()
    val effectiveKey = primary?.key ?: rawUnmatchedBarcode.orEmpty()

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = AerovantNavyCard),
            border = BorderStroke(
                1.dp,
                if (primary != null) AerovantEmerald.copy(alpha = 0.6f) else AerovantAmber.copy(alpha = 0.5f)
            )
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (primary != null) Icons.Default.CheckCircle else Icons.Default.Key,
                        contentDescription = null,
                        tint = if (primary != null) AerovantEmerald else AerovantAmber,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (primary != null) {
                            if (scannedKeys.size > 1) "${scannedKeys.size} API Keys Detected" else "API Key Detected (${primary.sourceFormat})"
                        } else {
                            "Barcode / QR Content Read"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = AerovantTextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = AerovantNavySurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = if (primary != null) primary.maskedPreview else ApiKeyQrParser.maskSecret(effectiveKey),
                            style = MaterialTheme.typography.titleMedium,
                            color = AerovantCyan,
                            fontWeight = FontWeight.Bold
                        )
                        if (primary == null) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "This code didn't match a standard fm_/hf_/sk_ prefix. You can still import it as a Custom Third-Party API key below or scan again.",
                                style = MaterialTheme.typography.labelSmall,
                                color = AerovantTextMuted
                            )
                        }
                    }
                }

                if (scannedKeys.size > 1) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = onImportAllDetected,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("scanner_import_all_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AerovantViolet)
                    ) {
                        Text(
                            text = "Import All ${scannedKeys.size} Keys Automatically",
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "SAVE KEY TO PROVIDER",
                    style = MaterialTheme.typography.labelSmall,
                    color = AerovantTextMuted,
                    letterSpacing = 0.8.sp
                )
                Spacer(modifier = Modifier.height(6.dp))

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ScannedKeyProvider.entries) { provider ->
                        FilterChip(
                            selected = selectedProvider == provider,
                            onClick = { onSelectProvider(provider) },
                            label = { Text(provider.badgeLabel, fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AerovantEmerald,
                                selectedLabelColor = Color.White,
                                containerColor = AerovantNavySurface,
                                labelColor = AerovantTextSecondary
                            )
                        )
                    }
                }

                if (selectedProvider == ScannedKeyProvider.CUSTOM_THIRD_PARTY) {
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = serviceLabel,
                        onValueChange = onServiceLabelChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("scanner_custom_service_input"),
                        singleLine = true,
                        label = { Text("Provider / Service Name (e.g. OpenRouter, OpenAI, Groq)") },
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = AerovantNavySurface,
                            unfocusedContainerColor = AerovantNavySurface,
                            focusedBorderColor = AerovantCyan,
                            unfocusedBorderColor = AerovantNavyBorder,
                            focusedTextColor = AerovantTextPrimary,
                            unfocusedTextColor = AerovantTextPrimary
                        )
                    )
                }

                if (!importFeedback.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = importFeedback,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFFCA5A5)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onScanAgain,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("scanner_scan_again_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Scan Again")
                    }

                    Button(
                        onClick = { onImportPrimary(effectiveKey) },
                        enabled = effectiveKey.isNotBlank(),
                        modifier = Modifier
                            .weight(1.3f)
                            .height(48.dp)
                            .testTag("scanner_confirm_import_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AerovantEmerald)
                    ) {
                        Text("Import & Save", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

private fun decodeScaledBitmap(context: Context, uri: Uri, maxDim: Int): Bitmap? {
    return try {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, boundsOpts)
        }
        var sampleSize = 1
        val maxSide = maxOf(boundsOpts.outWidth, boundsOpts.outHeight)
        while (maxSide / sampleSize > maxDim) {
            sampleSize *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, decodeOpts)
        }
    } catch (_: Exception) {
        null
    }
}
