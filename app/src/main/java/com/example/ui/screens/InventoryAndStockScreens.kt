package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.example.data.ai.FruitScanResult
import com.example.data.model.CatalogFruit
import com.example.data.model.FruitCatalog
import com.example.data.model.FruitEntity
import com.example.data.model.ProductEntity
import com.example.data.model.StockMovement
import com.example.data.model.UiState
import com.example.data.repository.MediaStorageHelper
import com.example.ui.components.AiFruitScannerDialog
import com.example.ui.components.FormatUtils
import com.example.ui.components.FruitBadgeVisual
import com.example.ui.components.StatusPill
import com.example.ui.components.YellowHeaderBand
import com.example.ui.theme.FruitBackground
import com.example.ui.theme.FruitBorder
import com.example.ui.theme.FruitGreen
import com.example.ui.theme.FruitInk
import com.example.ui.theme.FruitMutedInk
import com.example.ui.theme.FruitRed
import com.example.ui.theme.FruitWhite
import com.example.ui.theme.FruitYellow
import com.example.ui.theme.FruitYellowSoft
import java.io.File

private enum class UploadTarget { PRODUCT_IMAGE, INVOICE_DOC, COUPON_DOC }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddProductScreen(
    shopId: String,
    fruits: List<FruitEntity>,
    scanState: UiState<FruitScanResult>?,
    isLoading: Boolean,
    onScanBitmap: (android.graphics.Bitmap) -> Unit,
    onResetScan: () -> Unit,
    onSubmit: (
        fruitId: String,
        nameEn: String,
        nameBn: String,
        category: String,
        emoji: String,
        quantityKg: Double,
        purchasePricePerKg: Double,
        sellingPricePerKg: Double,
        purchaseDateMs: Long,
        supplierName: String?,
        imageLocalPath: String?,
        invoiceLocalPath: String?,
        documentLocalPath: String?,
        notes: String?
    ) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current

    val catalogList = remember(fruits) {
        if (fruits.isNotEmpty()) {
            fruits.map { CatalogFruit(it.id, it.nameEn, it.nameBn, it.category, it.emoji) }
        } else FruitCatalog.DEFAULT_FRUITS
    }

    var searchQuery by remember { mutableStateOf("") }
    var selectedFruit by remember { mutableStateOf<CatalogFruit?>(null) }
    var customFruitNameEn by remember { mutableStateOf("") }
    var customFruitNameBn by remember { mutableStateOf("") }
    var customCategory by remember { mutableStateOf("Local & Exotic") }
    var useCustomFruit by remember { mutableStateOf(false) }

    var quantityText by remember { mutableStateOf("") }
    var purchasePriceText by remember { mutableStateOf("") }
    var sellingPriceText by remember { mutableStateOf("") }
    var supplierName by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var purchaseDateMs by remember { mutableStateOf(System.currentTimeMillis()) }
    var showDatePicker by remember { mutableStateOf(false) }

    var productImagePath by remember { mutableStateOf<String?>(null) }
    var invoicePath by remember { mutableStateOf<String?>(null) }
    var documentPath by remember { mutableStateOf<String?>(null) }

    var showAiScanner by remember { mutableStateOf(false) }
    var activeUploadTarget by remember { mutableStateOf(UploadTarget.INVOICE_DOC) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    val galleryPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val saved = MediaStorageHelper.saveUriToInternalMedia(
                context = context,
                shopId = shopId,
                uri = uri,
                prefix = activeUploadTarget.name.lowercase()
            )
            when (activeUploadTarget) {
                UploadTarget.PRODUCT_IMAGE -> productImagePath = saved
                UploadTarget.INVOICE_DOC -> invoicePath = saved
                UploadTarget.COUPON_DOC -> documentPath = saved
            }
        }
    }

    val cameraCaptureLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            val saved = MediaStorageHelper.saveUriToInternalMedia(
                context = context,
                shopId = shopId,
                uri = uri,
                prefix = activeUploadTarget.name.lowercase()
            )
            when (activeUploadTarget) {
                UploadTarget.PRODUCT_IMAGE -> productImagePath = saved
                UploadTarget.INVOICE_DOC -> invoicePath = saved
                UploadTarget.COUPON_DOC -> documentPath = saved
            }
        }
    }

    val cameraPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val tmpFile = File(context.cacheDir, "cam_${System.currentTimeMillis()}.jpg")
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", tmpFile)
            pendingCameraUri = uri
            cameraCaptureLauncher.launch(uri)
        } else {
            Toast.makeText(context, "Camera permission denied. Use Gallery instead.", Toast.LENGTH_SHORT).show()
        }
    }

    fun launchCameraFor(target: UploadTarget) {
        activeUploadTarget = target
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            val tmpFile = File(context.cacheDir, "cam_${System.currentTimeMillis()}.jpg")
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", tmpFile)
            pendingCameraUri = uri
            cameraCaptureLauncher.launch(uri)
        } else {
            cameraPermLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    fun launchGalleryFor(target: UploadTarget) {
        activeUploadTarget = target
        galleryPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    val filteredFruits = remember(searchQuery, catalogList) {
        val q = searchQuery.trim().lowercase()
        if (q.isBlank()) catalogList
        else catalogList.filter {
            it.nameEn.lowercase().contains(q) ||
                it.nameBn.lowercase().contains(q) ||
                it.category.lowercase().contains(q)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FruitBackground)
    ) {
        YellowHeaderBand(
            title = "Add Fruit Stock",
            subtitle = "AI Camera Scan, Purchase & Invoice",
            trailingContent = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = FruitInk)
                }
            }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // AI Scanner Hero CTA
            Card(
                colors = CardDefaults.cardColors(containerColor = FruitInk),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        onResetScan()
                        showAiScanner = true
                    }
                    .testTag("add_product_ai_scan_button")
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(FruitYellow),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.CameraAlt, contentDescription = null, tint = FruitInk)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("AI Fruit Camera Scanner", style = MaterialTheme.typography.titleMedium, color = FruitWhite)
                        Text(
                            "Point camera at any fruit to auto-select from database",
                            style = MaterialTheme.typography.bodySmall,
                            color = FruitWhite.copy(alpha = 0.78f)
                        )
                    }
                }
            }

            // Manual Fruit Search & Selection Card
            Card(
                colors = CardDefaults.cardColors(containerColor = FruitWhite),
                border = BorderStroke(1.dp, FruitBorder),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("1. Select Fruit", style = MaterialTheme.typography.titleMedium, color = FruitInk)
                        TextButton(onClick = {
                            useCustomFruit = !useCustomFruit
                            if (useCustomFruit) selectedFruit = null
                        }) {
                            Text(if (useCustomFruit) "Pick from Database" else "+ Custom Fruit")
                        }
                    }

                    if (useCustomFruit) {
                        OutlinedTextField(
                            value = customFruitNameEn,
                            onValueChange = { customFruitNameEn = it },
                            label = { Text("Fruit Name (English) *") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = customFruitNameBn,
                            onValueChange = { customFruitNameBn = it },
                            label = { Text("Bengali Name (Optional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        if (selectedFruit != null) {
                            Surface(
                                color = FruitYellowSoft,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${selectedFruit!!.emoji} ${selectedFruit!!.nameEn} (${selectedFruit!!.nameBn}) • ${selectedFruit!!.category}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = FruitInk,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(onClick = { selectedFruit = null }) {
                                        Text("Change")
                                    }
                                }
                            }
                        } else {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                label = { Text("Search fruit (Apple, আম, Dragon Fruit...)") },
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("add_product_fruit_search")
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(175.dp)
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                filteredFruits.forEach { fruit ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { selectedFruit = fruit }
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "${fruit.emoji} ${fruit.nameEn} (${fruit.nameBn})",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = FruitInk
                                        )
                                        Text(fruit.category, style = MaterialTheme.typography.labelSmall, color = FruitMutedInk)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Quantity & Pricing Card
            Card(
                colors = CardDefaults.cardColors(containerColor = FruitWhite),
                border = BorderStroke(1.dp, FruitBorder),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("2. Weight, Pricing & Purchase Info", style = MaterialTheme.typography.titleMedium, color = FruitInk)

                    OutlinedTextField(
                        value = quantityText,
                        onValueChange = { quantityText = it },
                        label = { Text("Quantity in KG *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("add_product_qty_input")
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = purchasePriceText,
                            onValueChange = { purchasePriceText = it },
                            label = { Text("Purchase Price/KG *") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("add_product_purchase_price_input")
                        )
                        OutlinedTextField(
                            value = sellingPriceText,
                            onValueChange = { sellingPriceText = it },
                            label = { Text("Selling Price/KG *") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("add_product_selling_price_input")
                        )
                    }

                    OutlinedButton(
                        onClick = { showDatePicker = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Purchase Date: ${FormatUtils.dateShort(purchaseDateMs)}")
                    }

                    OutlinedTextField(
                        value = supplierName,
                        onValueChange = { supplierName = it },
                        label = { Text("Supplier Name (Optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Notes (Optional)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Attachments Card (Product photo, Invoice upload, Coupon/Doc upload via Camera or Gallery)
            Card(
                colors = CardDefaults.cardColors(containerColor = FruitWhite),
                border = BorderStroke(1.dp, FruitBorder),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("3. Photos, Invoice & Documents", style = MaterialTheme.typography.titleMedium, color = FruitInk)

                    AttachmentUploadRow(
                        label = "Product Photo",
                        attachedPath = productImagePath,
                        onCameraClick = { launchCameraFor(UploadTarget.PRODUCT_IMAGE) },
                        onGalleryClick = { launchGalleryFor(UploadTarget.PRODUCT_IMAGE) }
                    )
                    AttachmentUploadRow(
                        label = "Purchase Invoice Upload",
                        attachedPath = invoicePath,
                        onCameraClick = { launchCameraFor(UploadTarget.INVOICE_DOC) },
                        onGalleryClick = { launchGalleryFor(UploadTarget.INVOICE_DOC) }
                    )
                    AttachmentUploadRow(
                        label = "Coupon / Document Upload",
                        attachedPath = documentPath,
                        onCameraClick = { launchCameraFor(UploadTarget.COUPON_DOC) },
                        onGalleryClick = { launchGalleryFor(UploadTarget.COUPON_DOC) }
                    )
                }
            }

            Button(
                onClick = {
                    val qty = quantityText.toDoubleOrNull() ?: 0.0
                    val pPrice = purchasePriceText.toDoubleOrNull() ?: 0.0
                    val sPrice = sellingPriceText.toDoubleOrNull() ?: 0.0
                    val fruitName = if (useCustomFruit) customFruitNameEn.trim() else selectedFruit?.nameEn.orEmpty()
                    if (fruitName.isBlank()) {
                        Toast.makeText(context, "Please select or enter a fruit name.", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    if (qty <= 0.0 || pPrice <= 0.0 || sPrice <= 0.0) {
                        Toast.makeText(context, "Enter valid KG quantity and prices.", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    onSubmit(
                        if (useCustomFruit) "" else selectedFruit!!.id,
                        fruitName,
                        if (useCustomFruit) customFruitNameBn.trim() else selectedFruit!!.nameBn,
                        if (useCustomFruit) customCategory else selectedFruit!!.category,
                        if (useCustomFruit) "🍏" else selectedFruit!!.emoji,
                        qty,
                        pPrice,
                        sPrice,
                        purchaseDateMs,
                        supplierName.takeIf { it.isNotBlank() },
                        productImagePath,
                        invoicePath,
                        documentPath,
                        notes.takeIf { it.isNotBlank() }
                    )
                },
                enabled = !isLoading,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("submit_add_product_button"),
                colors = ButtonDefaults.buttonColors(containerColor = FruitYellow, contentColor = FruitInk),
                shape = RoundedCornerShape(16.dp)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), color = FruitInk, strokeWidth = 2.dp)
                } else {
                    Text("Save Stock & Record Purchase", style = MaterialTheme.typography.titleMedium)
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showAiScanner) {
        AiFruitScannerDialog(
            scanState = scanState,
            onScanBitmap = onScanBitmap,
            onFruitConfirmed = { fruit, bmp ->
                selectedFruit = fruit
                useCustomFruit = false
                if (bmp != null && productImagePath == null) {
                    productImagePath = MediaStorageHelper.saveBitmapToInternalMedia(context, shopId, bmp, "fruit")
                }
                showAiScanner = false
                onResetScan()
            },
            onResetScan = onResetScan,
            onDismiss = {
                showAiScanner = false
                onResetScan()
            }
        )
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = purchaseDateMs)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { purchaseDateMs = it }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@Composable
private fun AttachmentUploadRow(
    label: String,
    attachedPath: String?,
    onCameraClick: () -> Unit,
    onGalleryClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, FruitBorder, RoundedCornerShape(12.dp))
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            if (!attachedPath.isNullOrBlank() && File(attachedPath).exists()) {
                AsyncImage(
                    model = File(attachedPath),
                    contentDescription = label,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(8.dp)),
                    contentScale = ContentScale.Crop
                )
            } else {
                Icon(Icons.Default.Description, contentDescription = null, tint = FruitMutedInk)
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(label, style = MaterialTheme.typography.bodyMedium, color = FruitInk)
                Text(
                    text = if (attachedPath != null) "Attached" else "Optional",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (attachedPath != null) FruitGreen else FruitMutedInk
                )
            }
        }
        Row {
            IconButton(onClick = onCameraClick) {
                Icon(Icons.Default.CameraAlt, contentDescription = "$label via Camera", tint = FruitInk)
            }
            IconButton(onClick = onGalleryClick) {
                Icon(Icons.Default.PhotoLibrary, contentDescription = "$label via Gallery", tint = FruitInk)
            }
        }
    }
}

@Composable
fun StockAndInventoryScreen(
    products: List<ProductEntity>,
    movements: List<StockMovement>,
    scanState: UiState<FruitScanResult>?,
    onScanBitmap: (android.graphics.Bitmap) -> Unit,
    onResetScan: () -> Unit,
    onAdjustStock: (productId: String, movementType: String, deltaKg: Double, note: String) -> Unit,
    onUpdatePricing: (productId: String, purchasePrice: Double, sellingPrice: Double, thresholdKg: Double) -> Unit,
    onAddProductClick: () -> Unit
) {
    var selectedTab by remember { mutableStateOf(0) } // 0 = Inventory, 1 = Stock Movements
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var stockFilter by remember { mutableStateOf("All") } // All, In Stock, Low Stock, Out of Stock
    val revealedPurchasePrices = remember { mutableStateMapOf<String, Boolean>() }
    var showAiScanner by remember { mutableStateOf(false) }
    var editingProduct by remember { mutableStateOf<ProductEntity?>(null) }

    val filteredProducts = remember(products, searchQuery, selectedCategory, stockFilter) {
        val q = searchQuery.trim().lowercase()
        products.filter { p ->
            val matchQuery = q.isBlank() ||
                p.nameEn.lowercase().contains(q) ||
                p.nameBn.lowercase().contains(q)
            val matchCategory = selectedCategory == "All" || p.category == selectedCategory
            val matchStock = when (stockFilter) {
                "In Stock" -> p.availableKg > p.lowStockThresholdKg
                "Low Stock" -> p.availableKg > 0.0 && p.availableKg <= p.lowStockThresholdKg
                "Out of Stock" -> p.availableKg <= 0.0
                else -> true
            }
            matchQuery && matchCategory && matchStock
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FruitBackground)
    ) {
        YellowHeaderBand(
            title = "Stock & Inventory",
            subtitle = "${products.size} products • Purchase prices hidden by default",
            trailingContent = {
                OutlinedButton(
                    onClick = onAddProductClick,
                    colors = ButtonDefaults.outlinedButtonColors(containerColor = FruitWhite, contentColor = FruitInk)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add")
                }
            },
            bottomContent = {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search fruit...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .background(FruitWhite, RoundedCornerShape(14.dp))
                            .testTag("inventory_search_input")
                    )
                    Surface(
                        color = FruitInk,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .size(52.dp)
                            .clickable {
                                onResetScan()
                                showAiScanner = true
                            }
                            .testTag("inventory_ai_scan_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.CameraAlt, contentDescription = "Scan Fruit with Camera", tint = FruitYellow, modifier = Modifier.size(26.dp))
                        }
                    }
                }
            }
        )

        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = FruitWhite,
            contentColor = FruitInk
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Inventory (${products.size})") }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Stock History (${movements.size})") }
            )
        }

        if (selectedTab == 0) {
            // Horizontal scrollable category filters
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FruitCatalog.CATEGORIES.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = FruitYellow,
                            selectedLabelColor = FruitInk
                        )
                    )
                }
            }

            // Stock level filter pills
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("All", "In Stock", "Low Stock", "Out of Stock").forEach { st ->
                    FilterChip(
                        selected = stockFilter == st,
                        onClick = { stockFilter = st },
                        label = { Text(st) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = FruitInk,
                            selectedLabelColor = FruitWhite
                        )
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (filteredProducts.isEmpty()) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = FruitWhite),
                            border = BorderStroke(1.dp, FruitBorder),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("No fruits match your filter.", style = MaterialTheme.typography.titleMedium, color = FruitInk)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text("Tap + Add to stock fresh fruits in your shop.", style = MaterialTheme.typography.bodySmall, color = FruitMutedInk)
                            }
                        }
                    }
                } else {
                    items(filteredProducts, key = { it.id }) { product ->
                        val isRevealed = revealedPurchasePrices[product.id] == true
                        val stockStatus = when {
                            product.availableKg <= 0.0 -> "OUT OF STOCK"
                            product.availableKg <= product.lowStockThresholdKg -> "LOW STOCK"
                            else -> "ACTIVE"
                        }
                        Card(
                            colors = CardDefaults.cardColors(containerColor = FruitWhite),
                            border = BorderStroke(1.dp, FruitBorder),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        FruitBadgeVisual(emoji = product.emoji, imageLocalPath = product.imageLocalPath)
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column {
                                            Text(
                                                text = "${product.nameEn} (${product.nameBn})",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = FruitInk
                                            )
                                            Text(
                                                text = "${product.category} • Purchased ${FormatUtils.dateShort(product.purchaseDateMs)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = FruitMutedInk
                                            )
                                        }
                                    }
                                    IconButton(onClick = { editingProduct = product }) {
                                        Icon(Icons.Default.Edit, contentDescription = "Adjust stock or prices", tint = FruitInk)
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))
                                HorizontalDivider(color = FruitBorder)
                                Spacer(modifier = Modifier.height(8.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("Available KG", style = MaterialTheme.typography.labelSmall, color = FruitMutedInk)
                                        Text(
                                            text = FormatUtils.kg(product.availableKg),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = if (product.availableKg <= 0.0) FruitRed else FruitInk,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Column {
                                        Text("Selling Price", style = MaterialTheme.typography.labelSmall, color = FruitMutedInk)
                                        Text(
                                            text = "${FormatUtils.bdt(product.sellingPricePerKg)}/KG",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = FruitGreen,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("Stock Value", style = MaterialTheme.typography.labelSmall, color = FruitMutedInk)
                                        Text(
                                            text = FormatUtils.bdt(product.availableKg * product.sellingPricePerKg),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = FruitInk,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))
                                Surface(
                                    color = FruitYellowSoft,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = if (isRevealed) {
                                                    "Purchase: ${FormatUtils.bdt(product.purchasePricePerKg)}/KG • Cost Value: ${FormatUtils.bdt(product.availableKg * product.purchasePricePerKg)}"
                                                } else {
                                                    "Purchase Price: ••••••"
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = FruitInk,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                        IconButton(
                                            onClick = { revealedPurchasePrices[product.id] = !isRevealed },
                                            modifier = Modifier.testTag("toggle_purchase_price_${product.id}")
                                        ) {
                                            Icon(
                                                imageVector = if (isRevealed) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                                contentDescription = if (isRevealed) "Hide purchase price" else "Reveal purchase price",
                                                tint = FruitInk
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(movements, key = { it.id }) { m ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = FruitWhite),
                        border = BorderStroke(1.dp, FruitBorder),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${m.fruitName} • ${m.movementType}", style = MaterialTheme.typography.titleSmall, color = FruitInk)
                                Text(
                                    "Prev: ${FormatUtils.kg(m.previousKg)} → New: ${FormatUtils.kg(m.newKg)}${m.note?.let { " • $it" } ?: ""}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = FruitMutedInk
                                )
                            }
                            Text(
                                text = (if (m.quantityDeltaKg >= 0) "+" else "") + FormatUtils.kg(m.quantityDeltaKg),
                                style = MaterialTheme.typography.titleSmall,
                                color = if (m.quantityDeltaKg >= 0) FruitGreen else FruitRed,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAiScanner) {
        AiFruitScannerDialog(
            scanState = scanState,
            onScanBitmap = onScanBitmap,
            onFruitConfirmed = { fruit, _ ->
                searchQuery = fruit.nameEn
                showAiScanner = false
                onResetScan()
            },
            onResetScan = onResetScan,
            onDismiss = {
                showAiScanner = false
                onResetScan()
            }
        )
    }

    if (editingProduct != null) {
        StockAdjustmentDialog(
            product = editingProduct!!,
            onAdjustStock = { type, delta, note ->
                onAdjustStock(editingProduct!!.id, type, delta, note)
                editingProduct = null
            },
            onUpdatePricing = { pPrice, sPrice, threshold ->
                onUpdatePricing(editingProduct!!.id, pPrice, sPrice, threshold)
                editingProduct = null
            },
            onDismiss = { editingProduct = null }
        )
    }
}

@Composable
private fun StockAdjustmentDialog(
    product: ProductEntity,
    onAdjustStock: (type: String, deltaKg: Double, note: String) -> Unit,
    onUpdatePricing: (purchasePrice: Double, sellingPrice: Double, thresholdKg: Double) -> Unit,
    onDismiss: () -> Unit
) {
    var modeTab by remember { mutableStateOf(0) } // 0 = Stock Adjustment, 1 = Pricing
    var movementType by remember { mutableStateOf("WASTAGE") }
    var deltaText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    var purchasePriceText by remember { mutableStateOf(product.purchasePricePerKg.toString()) }
    var sellingPriceText by remember { mutableStateOf(product.sellingPricePerKg.toString()) }
    var thresholdText by remember { mutableStateOf(product.lowStockThresholdKg.toString()) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = FruitWhite,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text("${product.emoji} ${product.nameEn}", style = MaterialTheme.typography.titleLarge, color = FruitInk)
                Text("Current Stock: ${FormatUtils.kg(product.availableKg)}", style = MaterialTheme.typography.bodySmall, color = FruitMutedInk)
                Spacer(modifier = Modifier.height(10.dp))

                TabRow(selectedTabIndex = modeTab, containerColor = FruitYellowSoft, contentColor = FruitInk) {
                    Tab(selected = modeTab == 0, onClick = { modeTab = 0 }, text = { Text("Adjust Stock") })
                    Tab(selected = modeTab == 1, onClick = { modeTab = 1 }, text = { Text("Edit Prices") })
                }

                Spacer(modifier = Modifier.height(12.dp))
                if (modeTab == 0) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("WASTAGE", "RETURN", "ADJUSTMENT").forEach { t ->
                            FilterChip(
                                selected = movementType == t,
                                onClick = { movementType = t },
                                label = { Text(t) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = deltaText,
                        onValueChange = { deltaText = it },
                        label = { Text(if (movementType == "WASTAGE") "Damaged/Wasted KG" else "KG (+/-)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Reason / Note") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel") }
                        Button(
                            onClick = {
                                val raw = deltaText.toDoubleOrNull() ?: return@Button
                                val signed = if (movementType == "WASTAGE" && raw > 0) -raw else raw
                                onAdjustStock(movementType, signed, note.ifBlank { movementType })
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = FruitYellow, contentColor = FruitInk)
                        ) { Text("Apply") }
                    }
                } else {
                    OutlinedTextField(
                        value = purchasePriceText,
                        onValueChange = { purchasePriceText = it },
                        label = { Text("Purchase Price/KG") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = sellingPriceText,
                        onValueChange = { sellingPriceText = it },
                        label = { Text("Selling Price/KG") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = thresholdText,
                        onValueChange = { thresholdText = it },
                        label = { Text("Low Stock Alert (KG)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel") }
                        Button(
                            onClick = {
                                val p = purchasePriceText.toDoubleOrNull() ?: product.purchasePricePerKg
                                val s = sellingPriceText.toDoubleOrNull() ?: product.sellingPricePerKg
                                val t = thresholdText.toDoubleOrNull() ?: product.lowStockThresholdKg
                                onUpdatePricing(p, s, t)
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = FruitYellow, contentColor = FruitInk)
                        ) { Text("Save") }
                    }
                }
            }
        }
    }
}
