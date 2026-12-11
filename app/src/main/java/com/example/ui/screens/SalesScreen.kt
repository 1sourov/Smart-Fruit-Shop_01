package com.example.ui.screens

import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ai.FruitScanResult
import com.example.data.model.CartItem
import com.example.data.model.CatalogFruit
import com.example.data.model.CustomerEntity
import com.example.data.model.FruitCatalog
import com.example.data.model.FruitEntity
import com.example.data.model.PaymentOption
import com.example.data.model.ProductEntity
import com.example.data.model.UiState
import com.example.ui.components.AiFruitScannerDialog
import com.example.ui.components.FormatUtils
import com.example.ui.components.FruitBadgeVisual
import com.example.ui.components.SummaryRow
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

private val PRIORITY_CATALOG_IDS = listOf(
    "fruit_cherry",
    "fruit_avocado",
    "fruit_blueberry",
    "fruit_strawberry",
    "fruit_dragon_fruit",
    "fruit_kiwi",
    "fruit_apple",
    "fruit_mango",
    "fruit_grapes",
    "fruit_orange",
    "fruit_banana",
    "fruit_watermelon"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SalesScreen(
    products: List<ProductEntity>,
    fruits: List<FruitEntity> = emptyList(),
    customers: List<CustomerEntity>,
    cartItems: List<CartItem>,
    discount: Double,
    paymentOption: PaymentOption,
    customPaidAmount: Double,
    selectedCustomer: CustomerEntity?,
    scanState: UiState<FruitScanResult>?,
    isLoading: Boolean,
    onScanBitmap: (Bitmap) -> Unit,
    onResetScan: () -> Unit,
    onAddToCart: (ProductEntity, Double) -> Unit,
    onQuickStockAndAddToCart: (CatalogFruit, Double, Double, Double) -> Unit = { _, _, _, _ -> },
    onUpdateCartItem: (productId: String, kg: Double, pricePerKg: Double) -> Unit,
    onRemoveFromCart: (productId: String) -> Unit,
    onClearCart: () -> Unit,
    onSetDiscount: (Double) -> Unit,
    onSetPaymentOption: (PaymentOption) -> Unit,
    onSetCustomPaidAmount: (Double) -> Unit,
    onSelectCustomer: (CustomerEntity?) -> Unit,
    onCompleteSale: (newCustName: String?, newCustPhone: String?, saveCustomer: Boolean) -> Unit
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var showAiScanner by remember { mutableStateOf(false) }
    var showCartSheet by remember { mutableStateOf(false) }
    var quickStockFruit by remember { mutableStateOf<CatalogFruit?>(null) }

    val availableProducts = remember(products, searchQuery, selectedCategory) {
        val q = searchQuery.trim().lowercase()
        products.filter { p ->
            val matchQ = q.isBlank() ||
                p.nameEn.lowercase().contains(q) ||
                p.nameBn.lowercase().contains(q)
            val matchCat = selectedCategory == "All" || p.category == selectedCategory
            matchQ && matchCat
        }
    }

    val unstockedCatalogFruits = remember(fruits, products, searchQuery, selectedCategory) {
        val q = searchQuery.trim().lowercase()
        val combined = LinkedHashMap<String, CatalogFruit>()
        FruitCatalog.DEFAULT_FRUITS.forEach { combined[it.nameEn.lowercase()] = it }
        fruits.forEach { f ->
            combined.putIfAbsent(
                f.nameEn.lowercase(),
                CatalogFruit(f.id, f.nameEn, f.nameBn, f.category, f.emoji)
            )
        }
        val priorityRank = PRIORITY_CATALOG_IDS.withIndex().associate { it.value to it.index }
        combined.values
            .filter { cat ->
                val alreadyInProducts = products.any { p ->
                    p.fruitId == cat.id || p.nameEn.equals(cat.nameEn, ignoreCase = true)
                }
                val matchQ = q.isBlank() ||
                    cat.nameEn.lowercase().contains(q) ||
                    cat.nameBn.lowercase().contains(q)
                val matchCat = selectedCategory == "All" || cat.category == selectedCategory
                !alreadyInProducts && matchQ && matchCat
            }
            .sortedWith(
                compareBy<CatalogFruit> { priorityRank[it.id] ?: Int.MAX_VALUE }
                    .thenBy { it.nameEn }
            )
    }

    val subtotal = cartItems.sumOf { it.lineTotal }
    val grandTotal = (subtotal - discount).coerceAtLeast(0.0)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(FruitBackground)
    ) {
        val isWideTablet = maxWidth >= 840.dp

        Column(modifier = Modifier.fillMaxSize()) {
            YellowHeaderBand(
                title = "POS Sales & Billing",
                subtitle = "Tap fruits or AI Scan • Bargain prices per item",
                trailingContent = {
                    if (!isWideTablet) {
                        Surface(
                            color = FruitInk,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .clickable { showCartSheet = true }
                                .testTag("sales_open_cart_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.ShoppingCart, contentDescription = "Cart", tint = FruitYellow, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("${cartItems.size}", color = FruitWhite, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                },
                bottomContent = {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Search fruit to sell...") },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .background(FruitWhite, RoundedCornerShape(14.dp))
                                .testTag("sales_search_input")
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
                                .testTag("sales_ai_scan_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Default.CameraAlt,
                                    contentDescription = "Scan Fruit with Camera",
                                    tint = FruitYellow,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                    }
                }
            )

            Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                // Left Pane: Fruit Catalog
                Column(modifier = Modifier.weight(1.2f).fillMaxHeight()) {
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

                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (availableProducts.isNotEmpty()) {
                            item(key = "header_stocked") {
                                Text(
                                    text = "In-Stock Fruits (${availableProducts.size})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = FruitMutedInk,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                )
                            }
                            items(availableProducts, key = { it.id }) { product ->
                                val inCartQty = cartItems.firstOrNull { it.product.id == product.id }?.quantityKg ?: 0.0
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = FruitWhite),
                                    border = BorderStroke(
                                        width = if (inCartQty > 0) 2.dp else 1.dp,
                                        color = if (inCartQty > 0) FruitYellow else FruitBorder
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(enabled = product.availableKg > 0.0) {
                                            onAddToCart(product, 1.0)
                                        }
                                        .testTag("sale_product_card_${product.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                            FruitBadgeVisual(emoji = product.emoji, imageLocalPath = product.imageLocalPath, size = 36.dp)
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column {
                                                Text(
                                                    text = "${product.nameEn} (${product.nameBn})",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = FruitInk,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "${FormatUtils.bdt(product.sellingPricePerKg)}/KG • ${FormatUtils.kg(product.availableKg)}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (product.availableKg <= 0.0) FruitRed else FruitMutedInk
                                                )
                                            }
                                        }
                                        if (inCartQty > 0.0) {
                                            Surface(
                                                color = FruitYellow,
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Text(
                                                    text = FormatUtils.kg(inCartQty),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = FruitInk,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(6.dp))
                                        }
                                        Surface(
                                            color = if (product.availableKg > 0.0) FruitYellow else FruitBorder,
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .height(34.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable(enabled = product.availableKg > 0.0) {
                                                    onAddToCart(product, 1.0)
                                                }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(Icons.Default.Add, contentDescription = "Add to cart", tint = FruitInk, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(2.dp))
                                                Text("Add", style = MaterialTheme.typography.labelMedium, color = FruitInk, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (unstockedCatalogFruits.isNotEmpty()) {
                            item(key = "header_catalog_fruits") {
                                Text(
                                    text = if (availableProducts.isEmpty()) {
                                        "Quick Stock & Sell Fruits (Cherry, Avocado, etc.)"
                                    } else {
                                        "More Fruits — Tap to Quick Stock & Sell"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = FruitMutedInk,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = if (availableProducts.isEmpty()) 2.dp else 8.dp, bottom = 2.dp)
                                )
                            }
                            items(unstockedCatalogFruits, key = { "cat_${it.id}_${it.nameEn}" }) { fruit ->
                                Surface(
                                    color = FruitWhite,
                                    border = BorderStroke(1.dp, FruitBorder),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { quickStockFruit = fruit }
                                        .testTag("sale_catalog_fruit_${fruit.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                            Surface(
                                                color = FruitYellowSoft,
                                                shape = CircleShape,
                                                modifier = Modifier.size(34.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(fruit.emoji, fontSize = 18.sp)
                                                }
                                            }
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column {
                                                Text(
                                                    text = "${fruit.nameEn} (${fruit.nameBn})",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = FruitInk,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "${fruit.category} • Tap to set price & sell",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = FruitMutedInk,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                        Surface(
                                            color = FruitYellowSoft,
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.dp, FruitYellow)
                                        ) {
                                            Text(
                                                text = "Stock & Sell",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = FruitInk,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        } else if (availableProducts.isEmpty()) {
                            item {
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = FruitWhite),
                                    border = BorderStroke(1.dp, FruitBorder),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(20.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text("No fruits match your search.", style = MaterialTheme.typography.titleSmall, color = FruitInk)
                                        Text("Try another fruit name or use the camera icon.", style = MaterialTheme.typography.bodySmall, color = FruitMutedInk)
                                    }
                                }
                            }
                        }
                    }

                    // Bottom Sticky Cart Summary Bar on Phone
                    if (!isWideTablet && cartItems.isNotEmpty()) {
                        Surface(
                            color = FruitInk,
                            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                            shadowElevation = 6.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showCartSheet = true }
                                .testTag("sticky_cart_bar")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("${cartItems.size} Fruit(s) in Cart", style = MaterialTheme.typography.labelLarge, color = FruitYellow)
                                    Text("Tap to edit KG, bargain price & checkout", style = MaterialTheme.typography.bodySmall, color = FruitWhite.copy(alpha = 0.78f))
                                }
                                Text(
                                    text = FormatUtils.bdt(grandTotal),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = FruitWhite,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // Supporting Pane for Tablets / Desktop
                if (isWideTablet) {
                    Surface(
                        color = FruitWhite,
                        border = BorderStroke(1.dp, FruitBorder),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        CartCheckoutContent(
                            cartItems = cartItems,
                            customers = customers,
                            discount = discount,
                            paymentOption = paymentOption,
                            customPaidAmount = customPaidAmount,
                            selectedCustomer = selectedCustomer,
                            isLoading = isLoading,
                            onUpdateCartItem = onUpdateCartItem,
                            onRemoveFromCart = onRemoveFromCart,
                            onClearCart = onClearCart,
                            onSetDiscount = onSetDiscount,
                            onSetPaymentOption = onSetPaymentOption,
                            onSetCustomPaidAmount = onSetCustomPaidAmount,
                            onSelectCustomer = onSelectCustomer,
                            onCompleteSale = onCompleteSale
                        )
                    }
                }
            }
        }
    }

    if (showCartSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showCartSheet = false },
            sheetState = sheetState,
            containerColor = FruitWhite
        ) {
            CartCheckoutContent(
                cartItems = cartItems,
                customers = customers,
                discount = discount,
                paymentOption = paymentOption,
                customPaidAmount = customPaidAmount,
                selectedCustomer = selectedCustomer,
                isLoading = isLoading,
                onUpdateCartItem = onUpdateCartItem,
                onRemoveFromCart = onRemoveFromCart,
                onClearCart = onClearCart,
                onSetDiscount = onSetDiscount,
                onSetPaymentOption = onSetPaymentOption,
                onSetCustomPaidAmount = onSetCustomPaidAmount,
                onSelectCustomer = onSelectCustomer,
                onCompleteSale = { nName, nPhone, saveCust ->
                    onCompleteSale(nName, nPhone, saveCust)
                    showCartSheet = false
                }
            )
        }
    }

    if (showAiScanner) {
        AiFruitScannerDialog(
            scanState = scanState,
            onScanBitmap = onScanBitmap,
            onFruitConfirmed = { fruit, _ ->
                val matchedProduct = products.firstOrNull {
                    it.fruitId == fruit.id || it.nameEn.equals(fruit.nameEn, ignoreCase = true)
                }
                if (matchedProduct != null) {
                    if (matchedProduct.availableKg > 0.0) {
                        onAddToCart(matchedProduct, 1.0)
                        Toast.makeText(context, "Added ${matchedProduct.nameEn} to cart!", Toast.LENGTH_SHORT).show()
                    } else {
                        quickStockFruit = CatalogFruit(
                            id = matchedProduct.fruitId,
                            nameEn = matchedProduct.nameEn,
                            nameBn = matchedProduct.nameBn,
                            category = matchedProduct.category,
                            emoji = matchedProduct.emoji
                        )
                    }
                } else {
                    quickStockFruit = fruit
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

    val pendingQuickFruit = quickStockFruit
    if (pendingQuickFruit != null) {
        QuickStockAndSellDialog(
            fruit = pendingQuickFruit,
            onDismiss = { quickStockFruit = null },
            onConfirm = { qtyKg, buyPrice, sellPrice ->
                onQuickStockAndAddToCart(pendingQuickFruit, qtyKg, buyPrice, sellPrice)
                quickStockFruit = null
            }
        )
    }
}

@Composable
private fun QuickStockAndSellDialog(
    fruit: CatalogFruit,
    onDismiss: () -> Unit,
    onConfirm: (quantityKg: Double, buyPricePerKg: Double, sellPricePerKg: Double) -> Unit
) {
    val context = LocalContext.current
    var qtyText by remember { mutableStateOf("10") }
    var buyText by remember { mutableStateOf("") }
    var sellText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = FruitWhite,
        title = {
            Text(
                text = "${fruit.emoji} Quick Stock & Sell ${fruit.nameEn}",
                style = MaterialTheme.typography.titleMedium,
                color = FruitInk,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "${fruit.nameBn} • Enter stock KG and pricing to add directly to inventory & cart:",
                    style = MaterialTheme.typography.bodySmall,
                    color = FruitMutedInk
                )
                OutlinedTextField(
                    value = qtyText,
                    onValueChange = { qtyText = it },
                    label = { Text("Stock Quantity (KG)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = buyText,
                        onValueChange = { buyText = it },
                        label = { Text("Buy ৳/KG") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = sellText,
                        onValueChange = { sellText = it },
                        label = { Text("Sell ৳/KG") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val qty = qtyText.toDoubleOrNull()
                    val buy = buyText.toDoubleOrNull() ?: 0.0
                    val sell = sellText.toDoubleOrNull()
                    when {
                        qty == null || qty <= 0.0 ->
                            Toast.makeText(context, "Enter valid KG quantity.", Toast.LENGTH_SHORT).show()
                        sell == null || sell <= 0.0 ->
                            Toast.makeText(context, "Enter selling price per KG.", Toast.LENGTH_SHORT).show()
                        else -> onConfirm(qty, buy.coerceAtLeast(0.0), sell)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = FruitYellow, contentColor = FruitInk)
            ) {
                Text("Stock & Add to Cart", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun CartCheckoutContent(
    cartItems: List<CartItem>,
    customers: List<CustomerEntity>,
    discount: Double,
    paymentOption: PaymentOption,
    customPaidAmount: Double,
    selectedCustomer: CustomerEntity?,
    isLoading: Boolean,
    onUpdateCartItem: (productId: String, kg: Double, pricePerKg: Double) -> Unit,
    onRemoveFromCart: (productId: String) -> Unit,
    onClearCart: () -> Unit,
    onSetDiscount: (Double) -> Unit,
    onSetPaymentOption: (PaymentOption) -> Unit,
    onSetCustomPaidAmount: (Double) -> Unit,
    onSelectCustomer: (CustomerEntity?) -> Unit,
    onCompleteSale: (newCustName: String?, newCustPhone: String?, saveCustomer: Boolean) -> Unit
) {
    val context = LocalContext.current
    var discountText by remember(discount) { mutableStateOf(if (discount == 0.0) "" else discount.toString()) }
    var paidText by remember(customPaidAmount) { mutableStateOf(if (customPaidAmount == 0.0) "" else customPaidAmount.toString()) }
    var newCustomerName by remember { mutableStateOf("") }
    var newCustomerPhone by remember { mutableStateOf("") }
    var saveNewCustomer by remember { mutableStateOf(true) }
    var showCustomerPicker by remember { mutableStateOf(false) }

    val subtotal = cartItems.sumOf { it.lineTotal }
    val grandTotal = (subtotal - discount).coerceAtLeast(0.0)
    val effectivePaid = when (paymentOption) {
        PaymentOption.FULL -> grandTotal
        PaymentOption.PARTIAL -> customPaidAmount.coerceIn(0.0, grandTotal)
        PaymentOption.DUE -> 0.0
    }
    val remainingDue = (grandTotal - effectivePaid).coerceAtLeast(0.0)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Shopping Cart (${cartItems.size})", style = MaterialTheme.typography.titleLarge, color = FruitInk)
            if (cartItems.isNotEmpty()) {
                TextButton(onClick = onClearCart) { Text("Clear", color = FruitRed) }
            }
        }

        if (cartItems.isEmpty()) {
            Text("Cart is empty. Tap any fruit from the list to add.", style = MaterialTheme.typography.bodyMedium, color = FruitMutedInk)
            Spacer(modifier = Modifier.height(24.dp))
        } else {
            cartItems.forEach { item ->
                var qtyText by remember(item.product.id, item.quantityKg) { mutableStateOf(item.quantityKg.toString()) }
                var priceText by remember(item.product.id, item.sellingPricePerKg) { mutableStateOf(item.sellingPricePerKg.toString()) }

                Card(
                    colors = CardDefaults.cardColors(containerColor = FruitYellowSoft),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${item.product.emoji} ${item.product.nameEn} (${item.product.nameBn})",
                                style = MaterialTheme.typography.titleSmall,
                                color = FruitInk,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = FormatUtils.bdt(item.lineTotal),
                                style = MaterialTheme.typography.titleMedium,
                                color = FruitInk,
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(onClick = { onRemoveFromCart(item.product.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Remove item", tint = FruitRed)
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = qtyText,
                                onValueChange = { str ->
                                    qtyText = str
                                    val parsed = str.toDoubleOrNull()
                                    if (parsed != null && parsed > 0.0) {
                                        onUpdateCartItem(item.product.id, parsed, item.sellingPricePerKg)
                                    }
                                },
                                label = { Text("KG (max ${item.product.availableKg})") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .background(FruitWhite, RoundedCornerShape(10.dp))
                            )
                            OutlinedTextField(
                                value = priceText,
                                onValueChange = { str ->
                                    priceText = str
                                    val parsed = str.toDoubleOrNull()
                                    if (parsed != null && parsed >= 0.0) {
                                        onUpdateCartItem(item.product.id, item.quantityKg, parsed)
                                    }
                                },
                                label = { Text("Bargain Price/KG") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .background(FruitWhite, RoundedCornerShape(10.dp))
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = discountText,
                onValueChange = {
                    discountText = it
                    onSetDiscount(it.toDoubleOrNull() ?: 0.0)
                },
                label = { Text("Invoice Discount (BDT)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            // Optional Customer Section
            Surface(
                color = FruitBackground,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, FruitBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Customer (Optional)", style = MaterialTheme.typography.titleSmall, color = FruitInk)
                        TextButton(onClick = { showCustomerPicker = !showCustomerPicker }) {
                            Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (selectedCustomer != null) "Change" else "Select Saved")
                        }
                    }

                    if (selectedCustomer != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "${selectedCustomer.name} (${selectedCustomer.phone}) • Prev Due: ${FormatUtils.bdt(selectedCustomer.remainingDue)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = FruitInk,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { onSelectCustomer(null) }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear selected customer")
                            }
                        }
                    } else {
                        if (showCustomerPicker && customers.isNotEmpty()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(120.dp)
                                    .verticalScroll(rememberScrollState())
                            ) {
                                customers.forEach { c ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                onSelectCustomer(c)
                                                showCustomerPicker = false
                                            }
                                            .padding(vertical = 6.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("${c.name} (${c.phone})", style = MaterialTheme.typography.bodySmall, color = FruitInk)
                                        Text("Due: ${FormatUtils.bdt(c.remainingDue)}", style = MaterialTheme.typography.labelSmall, color = FruitMutedInk)
                                    }
                                }
                            }
                            HorizontalDivider(color = FruitBorder, modifier = Modifier.padding(vertical = 6.dp))
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = newCustomerName,
                                onValueChange = { newCustomerName = it },
                                label = { Text("Customer Name") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = newCustomerPhone,
                                onValueChange = { newCustomerPhone = it },
                                label = { Text("Phone") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (newCustomerName.isNotBlank()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = saveNewCustomer, onCheckedChange = { saveNewCustomer = it })
                                Text("Save customer to ledger", style = MaterialTheme.typography.bodySmall, color = FruitInk)
                            }
                        }
                    }
                }
            }

            // Payment Mode Options
            Text("Payment Option", style = MaterialTheme.typography.titleSmall, color = FruitInk)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PaymentOption.entries.forEach { opt ->
                    val label = when (opt) {
                        PaymentOption.FULL -> "Full Paid"
                        PaymentOption.PARTIAL -> "Partial"
                        PaymentOption.DUE -> "Due Sale"
                    }
                    FilterChip(
                        selected = paymentOption == opt,
                        onClick = { onSetPaymentOption(opt) },
                        label = { Text(label) },
                        modifier = Modifier.weight(1f),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = FruitYellow,
                            selectedLabelColor = FruitInk
                        )
                    )
                }
            }

            if (paymentOption == PaymentOption.PARTIAL) {
                OutlinedTextField(
                    value = paidText,
                    onValueChange = {
                        paidText = it
                        onSetCustomPaidAmount(it.toDoubleOrNull() ?: 0.0)
                    },
                    label = { Text("Paid Amount (BDT)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            HorizontalDivider(color = FruitBorder)
            SummaryRow("Subtotal", FormatUtils.bdt(subtotal))
            SummaryRow("Discount", FormatUtils.bdt(discount))
            SummaryRow("Grand Total", FormatUtils.bdt(grandTotal), bold = true)
            SummaryRow("Paid Amount", FormatUtils.bdt(effectivePaid), valueColor = FruitGreen)
            SummaryRow("Remaining Due", FormatUtils.bdt(remainingDue), bold = true, valueColor = if (remainingDue > 0) FruitRed else FruitGreen)

            Button(
                onClick = {
                    if (remainingDue > 0.01 && selectedCustomer == null && (newCustomerName.isBlank() || newCustomerPhone.isBlank())) {
                        Toast.makeText(context, "Enter Customer Name and Phone (6+ digits) for Due / Partial sales.", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    onCompleteSale(
                        newCustomerName.takeIf { it.isNotBlank() },
                        newCustomerPhone.takeIf { it.isNotBlank() },
                        saveNewCustomer
                    )
                },
                enabled = !isLoading,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("complete_sale_button"),
                colors = ButtonDefaults.buttonColors(containerColor = FruitYellow, contentColor = FruitInk),
                shape = RoundedCornerShape(16.dp)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), color = FruitInk, strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Default.CheckCircle, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Complete Sale & Invoice", style = MaterialTheme.typography.titleMedium)
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
