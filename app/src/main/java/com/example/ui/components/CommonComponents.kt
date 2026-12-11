package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.example.R
import com.example.data.ai.FruitScanResult
import com.example.data.model.CatalogFruit
import com.example.data.model.InvoiceRecord
import com.example.data.model.SaleItemRecord
import com.example.data.model.Shop
import com.example.data.model.ShopSettings
import com.example.data.model.UiState
import com.example.data.repository.MediaStorageHelper
import com.example.pdf.PdfGenerator
import com.example.ui.theme.FruitBorder
import com.example.ui.theme.FruitGreen
import com.example.ui.theme.FruitGreenSoft
import com.example.ui.theme.FruitInk
import com.example.ui.theme.FruitMutedInk
import com.example.ui.theme.FruitRed
import com.example.ui.theme.FruitRedSoft
import com.example.ui.theme.FruitWhite
import com.example.ui.theme.FruitYellow
import com.example.ui.theme.FruitYellowSoft
import com.example.ui.viewmodel.ChartPoint
import kotlinx.coroutines.delay
import java.io.File

@Composable
fun YellowHeaderBand(
    title: String,
    subtitle: String? = null,
    trailingContent: @Composable () -> Unit = {},
    bottomContent: @Composable () -> Unit = {}
) {
    Surface(
        color = FruitYellow,
        shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp),
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = FruitInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = FruitInk.copy(alpha = 0.78f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                trailingContent()
            }
            bottomContent()
        }
    }
}

@Composable
fun FruitBadgeVisual(
    emoji: String,
    imageLocalPath: String?,
    size: Dp = 52.dp,
    modifier: Modifier = Modifier
) {
    val fileExists = remember(imageLocalPath) {
        !imageLocalPath.isNullOrBlank() && File(imageLocalPath).exists()
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(14.dp))
            .background(FruitYellowSoft)
            .border(1.dp, FruitBorder, RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center
    ) {
        if (fileExists) {
            AsyncImage(
                model = File(imageLocalPath!!),
                contentDescription = "Product image",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            Text(
                text = emoji.ifBlank { "🍎" },
                fontSize = (size.value * 0.52f).sp
            )
        }
    }
}

@Composable
fun SimpleBarChart(
    title: String,
    points: List<ChartPoint>,
    barColor: Color = FruitYellow,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = FruitWhite),
        border = androidx.compose.foundation.BorderStroke(1.dp, FruitBorder),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = FruitInk)
            Spacer(modifier = Modifier.height(12.dp))
            if (points.isEmpty() || points.all { it.value <= 0.0 }) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No sales recorded for this period yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = FruitMutedInk
                    )
                }
            } else {
                val maxVal = points.maxOf { it.value }.coerceAtLeast(1.0)
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                ) {
                    val slotWidth = size.width / points.size
                    val barWidth = (slotWidth * 0.54f).coerceAtMost(36.dp.toPx())
                    points.forEachIndexed { idx, pt ->
                        val ratio = (pt.value / maxVal).toFloat().coerceIn(0.04f, 1f)
                        val barH = size.height * ratio
                        val left = idx * slotWidth + (slotWidth - barWidth) / 2f
                        drawRoundRect(
                            color = barColor,
                            topLeft = Offset(left, size.height - barH),
                            size = Size(barWidth, barH),
                            cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    points.forEach { pt ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = pt.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = FruitMutedInk
                            )
                            Text(
                                text = FormatUtils.bdt(pt.value),
                                style = MaterialTheme.typography.labelSmall,
                                color = FruitInk,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SubscriptionProgressCard(
    shop: Shop,
    isAdminTheme: Boolean = false,
    onRenewClick: (() -> Unit)? = null
) {
    val now = System.currentTimeMillis()
    val start = shop.subscriptionStartDate ?: shop.registrationDate
    val expiry = shop.subscriptionExpiryDate
    val totalMs = if (expiry != null && expiry > start) (expiry - start).toFloat() else 365f * 86_400_000f
    val remainingMs = if (expiry != null) (expiry - now).coerceAtLeast(0L) else 0L
    val remainingDays = (remainingMs / 86_400_000L).toInt()
    val progress = if (shop.subscriptionStatus == "ACTIVE" && expiry != null && totalMs > 0f) {
        (remainingMs.toFloat() / totalMs).coerceIn(0f, 1f)
    } else 0f

    val bg = if (isAdminTheme) Color(0xFFFAFAFC) else FruitWhite
    val borderColor = if (isAdminTheme) Color(0xFFE0E0E5) else FruitBorder
    val accentColor = if (isAdminTheme) Color(0xFF111113) else FruitYellow

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = bg),
        border = androidx.compose.foundation.BorderStroke(1.dp, borderColor),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Subscription Status",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                StatusPill(status = shop.subscriptionStatus, isMonochrome = isAdminTheme)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Start: ${FormatUtils.dateShort(shop.subscriptionStartDate)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Expiry: ${FormatUtils.dateShort(shop.subscriptionExpiryDate)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = accentColor,
                trackColor = borderColor
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (shop.subscriptionStatus == "ACTIVE") "$remainingDays days remaining"
                    else "Status: ${shop.subscriptionStatus}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (onRenewClick != null && (shop.subscriptionStatus == "EXPIRED" || remainingDays <= 30)) {
                    OutlinedButton(onClick = onRenewClick) {
                        Text("Request Renewal")
                    }
                }
            }
        }
    }
}

@Composable
fun StatusPill(status: String, isMonochrome: Boolean = false) {
    val (bg, fg) = if (isMonochrome) {
        when (status.uppercase()) {
            "ACTIVE", "APPROVED" -> Color(0xFF111113) to Color.White
            "PENDING" -> Color(0xFFEAEAEF) to Color(0xFF111113)
            else -> Color(0xFFF3F3F6) to Color(0xFF55555C)
        }
    } else {
        when (status.uppercase()) {
            "ACTIVE", "APPROVED", "FULL" -> FruitGreenSoft to FruitGreen
            "PENDING", "PARTIAL" -> FruitYellowSoft to FruitInk
            else -> FruitRedSoft to FruitRed
        }
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = status.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun AiFruitScannerDialog(
    scanState: UiState<FruitScanResult>?,
    onScanBitmap: (Bitmap) -> Unit,
    onFruitConfirmed: (CatalogFruit, Bitmap?) -> Unit,
    onResetScan: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var capturedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var previewViewRef by remember { mutableStateOf<PreviewView?>(null) }
    var autoScanTriggered by remember { mutableStateOf(false) }

    fun scanInstantOrCapture() {
        val frame = previewViewRef?.bitmap
        if (frame != null && frame.width > 0 && frame.height > 0) {
            val scaled = MediaStorageHelper.scaleBitmap(frame, 320)
            capturedBitmap = scaled
            onScanBitmap(scaled)
        } else if (imageCapture != null) {
            captureFromCamera(context, imageCapture!!) { bmp ->
                capturedBitmap = bmp
                onScanBitmap(bmp)
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> hasCameraPermission = granted }

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val bmp = MediaStorageHelper.decodeScaledBitmapFromUri(context, uri, 384)
            if (bmp != null) {
                capturedBitmap = bmp
                onScanBitmap(bmp)
            }
        }
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    // Instant auto-scan 150ms after camera preview binds
    LaunchedEffect(hasCameraPermission, previewViewRef, imageCapture, autoScanTriggered) {
        if (hasCameraPermission && (previewViewRef != null || imageCapture != null) && !autoScanTriggered && scanState == null) {
            delay(150L)
            if (!autoScanTriggered && scanState == null) {
                autoScanTriggered = true
                scanInstantOrCapture()
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            shape = RoundedCornerShape(24.dp),
            color = FruitWhite
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.CameraAlt, contentDescription = null, tint = FruitInk)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Camera Fruit Scanner", style = MaterialTheme.typography.titleLarge, color = FruitInk)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close scanner")
                    }
                }
                Text(
                    "Point camera at any fruit for automatic AI identification, or pick a fruit photo from Gallery.",
                    style = MaterialTheme.typography.bodySmall,
                    color = FruitMutedInk
                )
                Spacer(modifier = Modifier.height(12.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xFF1A1606)),
                    contentAlignment = Alignment.Center
                ) {
                    if (capturedBitmap != null) {
                        Image(
                            bitmap = capturedBitmap!!.asImageBitmap(),
                            contentDescription = "Captured fruit",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else if (hasCameraPermission) {
                        AndroidView(
                            factory = { ctx ->
                                val previewView = PreviewView(ctx)
                                previewViewRef = previewView
                                val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                                cameraProviderFuture.addListener({
                                    try {
                                        val cameraProvider = cameraProviderFuture.get()
                                        val preview = Preview.Builder().build().also {
                                            it.setSurfaceProvider(previewView.surfaceProvider)
                                        }
                                        val capture = ImageCapture.Builder()
                                            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                                            .build()
                                        imageCapture = capture
                                        cameraProvider.unbindAll()
                                        cameraProvider.bindToLifecycle(
                                            lifecycleOwner,
                                            CameraSelector.DEFAULT_BACK_CAMERA,
                                            preview,
                                            capture
                                        )
                                    } catch (_: Exception) {
                                        // Emulator without camera sensor handled via Gallery fallback
                                    }
                                }, ContextCompat.getMainExecutor(ctx))
                                previewView
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(24.dp)
                        ) {
                            Icon(Icons.Default.CameraAlt, contentDescription = null, tint = FruitYellow, modifier = Modifier.size(48.dp))
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                "Camera permission is needed for live scanning.",
                                color = FruitWhite,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                                colors = ButtonDefaults.buttonColors(containerColor = FruitYellow, contentColor = FruitInk)
                            ) {
                                Text("Grant Camera Permission")
                            }
                        }
                    }

                    if (scanState is UiState.Loading) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.55f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(color = FruitYellow)
                                Spacer(modifier = Modifier.height(10.dp))
                                Text("Identifying fruit with AI...", color = FruitWhite, style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                when (scanState) {
                    is UiState.Success -> {
                        val res = scanState.data
                        val matched = res.matchedFruit
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = if (res.identified && matched != null) FruitGreenSoft else FruitYellowSoft
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = if (res.identified && matched != null) Icons.Default.CheckCircle else Icons.Default.Warning,
                                        contentDescription = null,
                                        tint = if (res.identified && matched != null) FruitGreen else FruitInk
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (res.identified && matched != null) {
                                            "${matched.emoji} ${matched.nameEn} (${matched.nameBn}) • ${res.confidence}"
                                        } else {
                                            "Uncertain (${res.confidence})"
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        color = FruitInk
                                    )
                                }
                                if (res.notes.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(res.notes, style = MaterialTheme.typography.bodySmall, color = FruitInk)
                                }
                                if (res.identified && matched != null) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Button(
                                        onClick = { onFruitConfirmed(matched, capturedBitmap) },
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = ButtonDefaults.buttonColors(containerColor = FruitYellow, contentColor = FruitInk)
                                    ) {
                                        Text("Use ${matched.nameEn} (${matched.nameBn})")
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    is UiState.Error -> {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = FruitRedSoft),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = scanState.message,
                                color = FruitRed,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    else -> Unit
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Gallery")
                    }
                    Button(
                        onClick = {
                            if (capturedBitmap != null) {
                                capturedBitmap = null
                                onResetScan()
                            } else if (hasCameraPermission && (previewViewRef != null || imageCapture != null)) {
                                scanInstantOrCapture()
                            } else {
                                galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("capture_scan_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = FruitYellow, contentColor = FruitInk)
                    ) {
                        Icon(
                            imageVector = if (capturedBitmap != null) Icons.Default.Refresh else Icons.Default.CameraAlt,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (capturedBitmap != null) "Rescan" else "Capture & Scan")
                    }
                }
            }
        }
    }
}

private fun captureFromCamera(
    context: android.content.Context,
    imageCapture: ImageCapture,
    onBitmapReady: (Bitmap) -> Unit
) {
    imageCapture.takePicture(
        ContextCompat.getMainExecutor(context),
        object : ImageCapture.OnImageCapturedCallback() {
            override fun onCaptureSuccess(image: ImageProxy) {
                val buffer = image.planes[0].buffer
                val bytes = ByteArray(buffer.remaining())
                buffer.get(bytes)
                val raw = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                val rotation = image.imageInfo.rotationDegrees.toFloat()
                image.close()
                if (raw != null) {
                    val rotated = if (rotation != 0f) {
                        val matrix = Matrix().apply { postRotate(rotation) }
                        Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
                    } else raw
                    onBitmapReady(MediaStorageHelper.scaleBitmap(rotated, 320))
                }
            }

            override fun onError(exception: ImageCaptureException) {
                Toast.makeText(context, "Camera capture unavailable; use Gallery.", Toast.LENGTH_SHORT).show()
            }
        }
    )
}

@Composable
fun InvoiceViewerDialog(
    invoice: InvoiceRecord,
    items: List<SaleItemRecord>,
    settings: ShopSettings?,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val logoBitmap = remember(settings?.logoLocalPath) {
        MediaStorageHelper.decodeBitmapFromPath(settings?.logoLocalPath, 160)
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = FruitWhite,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Invoice #${invoice.invoiceNumber}", style = MaterialTheme.typography.titleLarge, color = FruitInk)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close invoice")
                    }
                }

                // Professional Shop Receipt Preview
                Surface(
                    color = FruitYellowSoft,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (logoBitmap != null) {
                            Image(
                                bitmap = logoBitmap.asImageBitmap(),
                                contentDescription = "Shop logo",
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(10.dp)),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Image(
                                painter = painterResource(id = R.drawable.img_default_shop_logo_1796906739744),
                                contentDescription = "Default shop logo",
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(10.dp)),
                                contentScale = ContentScale.Crop
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(invoice.shopName, style = MaterialTheme.typography.titleMedium, color = FruitInk)
                            Text("Phone: ${invoice.shopPhone}", style = MaterialTheme.typography.bodySmall, color = FruitInk)
                            if (!invoice.shopAddress.isNullOrBlank()) {
                                Text(invoice.shopAddress, style = MaterialTheme.typography.bodySmall, color = FruitMutedInk)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text("Date: ${FormatUtils.dateTime(invoice.issuedAtMs)}", style = MaterialTheme.typography.bodySmall, color = FruitMutedInk)
                Text(
                    "Customer: ${invoice.customerName ?: "Walk-in Customer"} ${invoice.customerPhone?.let { "($it)" } ?: ""}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = FruitInk
                )
                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = FruitBorder)
                Spacer(modifier = Modifier.height(8.dp))

                items.forEach { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${item.fruitNameEn} (${item.fruitNameBn})", style = MaterialTheme.typography.bodyMedium, color = FruitInk)
                            Text("${FormatUtils.kg(item.quantityKg)} × ${FormatUtils.bdt(item.unitPricePerKg)}/KG", style = MaterialTheme.typography.bodySmall, color = FruitMutedInk)
                        }
                        Text(FormatUtils.bdt(item.lineTotal), style = MaterialTheme.typography.titleSmall, color = FruitInk)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider(color = FruitBorder)
                Spacer(modifier = Modifier.height(8.dp))

                SummaryRow("Subtotal", FormatUtils.bdt(invoice.subtotal))
                SummaryRow("Discount", FormatUtils.bdt(invoice.discount))
                SummaryRow("Grand Total", FormatUtils.bdt(invoice.grandTotal), bold = true)
                SummaryRow("Paid Amount", FormatUtils.bdt(invoice.paidAmount))
                SummaryRow(
                    "Remaining Due",
                    FormatUtils.bdt(invoice.dueAmount),
                    bold = true,
                    valueColor = if (invoice.dueAmount > 0.0) FruitRed else FruitGreen
                )

                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val file = PdfGenerator.generateInvoicePdf(context, invoice, items, settings)
                            PdfGenerator.viewPdf(context, file)
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("View")
                    }
                    OutlinedButton(
                        onClick = {
                            val file = PdfGenerator.generateInvoicePdf(context, invoice, items, settings)
                            val res = PdfGenerator.saveToDownloads(context, file)
                            Toast.makeText(
                                context,
                                res.getOrElse { it.localizedMessage ?: "Download failed" },
                                Toast.LENGTH_LONG
                            ).show()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Save PDF")
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val file = PdfGenerator.generateInvoicePdf(context, invoice, items, settings)
                            PdfGenerator.printPdf(context, file, "Invoice_${invoice.invoiceNumber}")
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Print")
                    }
                    Button(
                        onClick = {
                            val file = PdfGenerator.generateInvoicePdf(context, invoice, items, settings)
                            PdfGenerator.sharePdf(context, file, "Invoice #${invoice.invoiceNumber}")
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = FruitYellow, contentColor = FruitInk)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Share")
                    }
                }
            }
        }
    }
}

@Composable
fun SummaryRow(
    label: String,
    value: String,
    bold: Boolean = false,
    valueColor: Color = FruitInk
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
            color = FruitMutedInk
        )
        Text(
            text = value,
            style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
            color = valueColor
        )
    }
}
