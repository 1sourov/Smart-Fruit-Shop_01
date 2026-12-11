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
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.R
import com.example.data.model.CustomerEntity
import com.example.data.model.DateRangeFilter
import com.example.data.model.ExpenseCategory
import com.example.data.model.ExpenseRecord
import com.example.data.model.ProductEntity
import com.example.data.model.PurchaseRecord
import com.example.data.model.SaleItemRecord
import com.example.data.model.SaleRecord
import com.example.data.model.Shop
import com.example.data.model.ShopSettings
import com.example.data.repository.MediaStorageHelper
import com.example.pdf.PdfGenerator
import com.example.ui.components.FormatUtils
import com.example.ui.components.SubscriptionProgressCard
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
import com.example.ui.viewmodel.DashboardMetrics
import java.io.File

@Composable
fun ExpensesAndAccountingScreen(
    shopId: String,
    metrics: DashboardMetrics,
    dateFilter: DateRangeFilter,
    expenses: List<ExpenseRecord>,
    categories: List<ExpenseCategory>,
    shopSettings: ShopSettings?,
    onSelectDateFilter: (DateRangeFilter) -> Unit,
    onAddExpense: (title: String, amount: Double, catId: String, catName: String, dateMs: Long, desc: String?, receiptPath: String?) -> Unit,
    onDeleteExpense: (String) -> Unit,
    onAddCustomCategory: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    var selectedTab by remember { mutableStateOf(0) } // 0 = Accounting, 1 = Expenses
    var showAddExpenseDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FruitBackground)
    ) {
        YellowHeaderBand(
            title = "Expenses & Accounting",
            subtitle = "${dateFilter.label} Financial Overview",
            trailingContent = {
                Row {
                    IconButton(onClick = { showAddExpenseDialog = true }) {
                        Icon(Icons.Default.Add, contentDescription = "Add Expense", tint = FruitInk)
                    }
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = FruitInk)
                    }
                }
            },
            bottomContent = {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DateRangeFilter.entries.forEach { f ->
                        FilterChip(
                            selected = dateFilter == f,
                            onClick = { onSelectDateFilter(f) },
                            label = { Text(f.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = FruitInk,
                                selectedLabelColor = FruitWhite,
                                containerColor = FruitWhite.copy(alpha = 0.85f),
                                labelColor = FruitInk
                            ),
                            border = null
                        )
                    }
                }
            }
        )

        TabRow(selectedTabIndex = selectedTab, containerColor = FruitWhite, contentColor = FruitInk) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Accounting") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Expenses (${expenses.size})") })
        }

        if (selectedTab == 0) {
            val summaryLines = listOf(
                "Total Sales (${dateFilter.label})" to FormatUtils.bdt(metrics.filteredSales),
                "Total Purchases (${dateFilter.label})" to FormatUtils.bdt(metrics.filteredPurchases),
                "Total Expenses (${dateFilter.label})" to FormatUtils.bdt(metrics.filteredExpenses),
                "Total Payments Received" to FormatUtils.bdt(metrics.filteredPaymentsReceived),
                "Total Customer Dues (Receivable)" to FormatUtils.bdt(metrics.totalCustomerDue),
                "Estimated Gross Profit" to FormatUtils.bdt(metrics.filteredGrossProfit),
                "Net Profit" to FormatUtils.bdt(metrics.filteredNetProfit)
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = FruitWhite),
                    border = BorderStroke(1.dp, FruitBorder),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Financial Summary (${dateFilter.label})", style = MaterialTheme.typography.titleLarge, color = FruitInk)
                        HorizontalDivider(color = FruitBorder)
                        SummaryRow("Total Sales", FormatUtils.bdt(metrics.filteredSales), bold = true)
                        SummaryRow("Total Purchases", FormatUtils.bdt(metrics.filteredPurchases))
                        SummaryRow("Total Expenses", FormatUtils.bdt(metrics.filteredExpenses), valueColor = FruitRed)
                        SummaryRow("Cash Payments Received", FormatUtils.bdt(metrics.filteredPaymentsReceived), bold = true, valueColor = FruitGreen)
                        SummaryRow("Customer Dues (Not Counted as Cash)", FormatUtils.bdt(metrics.totalCustomerDue), valueColor = FruitRed)
                        HorizontalDivider(color = FruitBorder)
                        SummaryRow("Estimated Gross Profit", FormatUtils.bdt(metrics.filteredGrossProfit), bold = true)
                        SummaryRow(
                            "Net Profit (Gross - Expenses)",
                            FormatUtils.bdt(metrics.filteredNetProfit),
                            bold = true,
                            valueColor = if (metrics.filteredNetProfit >= 0) FruitGreen else FruitRed
                        )
                    }
                }

                // Export Accounting PDF
                Card(
                    colors = CardDefaults.cardColors(containerColor = FruitYellowSoft),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Accounting PDF Report", style = MaterialTheme.typography.titleMedium, color = FruitInk)
                        Spacer(modifier = Modifier.height(10.dp))
                        val expDetails = expenses.take(20).map { "${FormatUtils.dateShort(it.expenseDateMs)} - ${it.title} (${it.categoryName}): ${FormatUtils.bdt(it.amount)}" }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = {
                                    val f = PdfGenerator.generateBusinessReportPdf(context, "Accounting Summary", dateFilter.label, shopSettings, summaryLines, expDetails)
                                    PdfGenerator.viewPdf(context, f)
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("View")
                            }
                            OutlinedButton(
                                onClick = {
                                    val f = PdfGenerator.generateBusinessReportPdf(context, "Accounting Summary", dateFilter.label, shopSettings, summaryLines, expDetails)
                                    val res = PdfGenerator.saveToDownloads(context, f)
                                    Toast.makeText(context, res.getOrElse { "Saved" }, Toast.LENGTH_LONG).show()
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Save")
                            }
                            Button(
                                onClick = {
                                    val f = PdfGenerator.generateBusinessReportPdf(context, "Accounting Summary", dateFilter.label, shopSettings, summaryLines, expDetails)
                                    PdfGenerator.sharePdf(context, f, "Accounting Summary")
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
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (expenses.isEmpty()) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = FruitWhite),
                            border = BorderStroke(1.dp, FruitBorder),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(20.dp)) {
                                Text("No expenses recorded yet.", style = MaterialTheme.typography.titleMedium, color = FruitInk)
                                Spacer(modifier = Modifier.height(6.dp))
                                Button(
                                    onClick = { showAddExpenseDialog = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = FruitYellow, contentColor = FruitInk)
                                ) {
                                    Text("Record First Expense")
                                }
                            }
                        }
                    }
                } else {
                    items(expenses, key = { it.id }) { exp ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = FruitWhite),
                            border = BorderStroke(1.dp, FruitBorder),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(exp.title, style = MaterialTheme.typography.titleMedium, color = FruitInk)
                                    Text("${exp.categoryName} • ${FormatUtils.dateShort(exp.expenseDateMs)}", style = MaterialTheme.typography.bodySmall, color = FruitMutedInk)
                                    if (!exp.description.isNullOrBlank()) {
                                        Text(exp.description, style = MaterialTheme.typography.bodySmall, color = FruitMutedInk)
                                    }
                                }
                                Text(FormatUtils.bdt(exp.amount), style = MaterialTheme.typography.titleMedium, color = FruitRed, fontWeight = FontWeight.Bold)
                                IconButton(onClick = { onDeleteExpense(exp.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete expense", tint = FruitMutedInk)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddExpenseDialog) {
        var title by remember { mutableStateOf("") }
        var amountText by remember { mutableStateOf("") }
        var description by remember { mutableStateOf("") }
        var selectedCat by remember(categories) { mutableStateOf(categories.firstOrNull()) }
        var customCatName by remember { mutableStateOf("") }
        var showCustomCatInput by remember { mutableStateOf(false) }
        var receiptPath by remember { mutableStateOf<String?>(null) }

        val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) {
                receiptPath = MediaStorageHelper.saveUriToInternalMedia(context, shopId, uri, "expense")
            }
        }

        Dialog(onDismissRequest = { showAddExpenseDialog = false }) {
            Surface(shape = RoundedCornerShape(22.dp), color = FruitWhite, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Record Expense", style = MaterialTheme.typography.titleLarge, color = FruitInk)
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Expense Title *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it },
                        label = { Text("Amount (BDT) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Category", style = MaterialTheme.typography.titleSmall, color = FruitInk)
                        TextButton(onClick = { showCustomCatInput = !showCustomCatInput }) {
                            Text(if (showCustomCatInput) "Cancel Custom" else "+ Custom Category")
                        }
                    }

                    if (showCustomCatInput) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = customCatName,
                                onValueChange = { customCatName = it },
                                label = { Text("New Category") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = {
                                    if (customCatName.isNotBlank()) {
                                        onAddCustomCategory(customCatName.trim())
                                        showCustomCatInput = false
                                        customCatName = ""
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = FruitYellow, contentColor = FruitInk)
                            ) { Text("Add") }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        categories.forEach { cat ->
                            FilterChip(
                                selected = selectedCat?.id == cat.id,
                                onClick = { selectedCat = cat },
                                label = { Text(cat.name) }
                            )
                        }
                    }

                    OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description (Optional)") }, modifier = Modifier.fillMaxWidth())

                    OutlinedButton(
                        onClick = { galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (receiptPath != null) "Receipt Attached" else "Upload Receipt (Optional)")
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = { showAddExpenseDialog = false }, modifier = Modifier.weight(1f)) { Text("Cancel") }
                        Button(
                            onClick = {
                                val amt = amountText.toDoubleOrNull() ?: 0.0
                                if (title.isBlank() || amt <= 0.0) {
                                    Toast.makeText(context, "Enter valid title and amount.", Toast.LENGTH_SHORT).show()
                                    return@Button
                                }
                                onAddExpense(
                                    title.trim(),
                                    amt,
                                    selectedCat?.id ?: "cat_other",
                                    selectedCat?.name ?: "Other Expenses",
                                    System.currentTimeMillis(),
                                    description.takeIf { it.isNotBlank() },
                                    receiptPath
                                )
                                showAddExpenseDialog = false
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

private enum class ReportType(val title: String) {
    DAILY_SALES("Daily Sales"),
    WEEKLY_SALES("Weekly Sales"),
    MONTHLY_SALES("Monthly Sales"),
    YEARLY_SALES("Yearly Sales"),
    PRODUCT_WISE_SALES("Product-wise Sales"),
    PURCHASE_REPORT("Purchase Report"),
    STOCK_REPORT("Stock Report"),
    CUSTOMER_DUE("Customer Due"),
    EXPENSE_REPORT("Expense Report"),
    PROFIT_LOSS("Profit & Loss")
}

@Composable
fun ReportsScreen(
    sales: List<SaleRecord>,
    saleItems: List<SaleItemRecord>,
    purchases: List<PurchaseRecord>,
    products: List<ProductEntity>,
    customers: List<CustomerEntity>,
    expenses: List<ExpenseRecord>,
    shopSettings: ShopSettings?,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    var selectedReport by remember { mutableStateOf(ReportType.DAILY_SALES) }
    var dateFilter by remember { mutableStateOf(DateRangeFilter.MONTHLY) }

    val startMs = when (selectedReport) {
        ReportType.DAILY_SALES -> FormatUtils.startOfTodayMs()
        ReportType.WEEKLY_SALES -> FormatUtils.startOfWeekMs()
        ReportType.MONTHLY_SALES -> FormatUtils.startOfMonthMs()
        ReportType.YEARLY_SALES -> FormatUtils.startOfYearMs()
        else -> when (dateFilter) {
            DateRangeFilter.TODAY -> FormatUtils.startOfTodayMs()
            DateRangeFilter.WEEKLY -> FormatUtils.startOfWeekMs()
            DateRangeFilter.MONTHLY -> FormatUtils.startOfMonthMs()
            DateRangeFilter.YEARLY -> FormatUtils.startOfYearMs()
            DateRangeFilter.ALL -> 0L
        }
    }

    val (summaryPairs, detailRows) = remember(selectedReport, startMs, sales, saleItems, purchases, products, customers, expenses) {
        when (selectedReport) {
            ReportType.DAILY_SALES, ReportType.WEEKLY_SALES, ReportType.MONTHLY_SALES, ReportType.YEARLY_SALES -> {
                val fs = sales.filter { it.saleDateMs >= startMs }
                val total = fs.sumOf { it.grandTotal }
                val paid = fs.sumOf { it.paidAmount }
                val due = fs.sumOf { it.dueAmount }
                listOf(
                    "Invoices Count" to "${fs.size}",
                    "Total Sales" to FormatUtils.bdt(total),
                    "Total Collected" to FormatUtils.bdt(paid),
                    "Total Due" to FormatUtils.bdt(due)
                ) to fs.map { "#${it.invoiceNumber} • ${it.customerName ?: "Walk-in"} • ${FormatUtils.bdt(it.grandTotal)}" }
            }
            ReportType.PRODUCT_WISE_SALES -> {
                val fi = saleItems.filter { it.saleDateMs >= startMs }
                val grouped = fi.groupBy { it.fruitNameEn }.mapValues { (_, list) ->
                    list.sumOf { it.quantityKg } to list.sumOf { it.lineTotal }
                }.entries.sortedByDescending { it.value.second }
                listOf(
                    "Fruits Sold" to "${grouped.size} varieties",
                    "Total KG Sold" to FormatUtils.kg(fi.sumOf { it.quantityKg }),
                    "Total Revenue" to FormatUtils.bdt(fi.sumOf { it.lineTotal })
                ) to grouped.map { "${it.key}: ${FormatUtils.kg(it.value.first)} • ${FormatUtils.bdt(it.value.second)}" }
            }
            ReportType.PURCHASE_REPORT -> {
                val fp = purchases.filter { it.purchaseDateMs >= startMs }
                listOf(
                    "Purchases Count" to "${fp.size}",
                    "Total KG Purchased" to FormatUtils.kg(fp.sumOf { it.quantityKg }),
                    "Total Purchase Cost" to FormatUtils.bdt(fp.sumOf { it.totalCost })
                ) to fp.map { "${FormatUtils.dateShort(it.purchaseDateMs)} • ${it.fruitName} • ${FormatUtils.kg(it.quantityKg)} • ${FormatUtils.bdt(it.totalCost)}" }
            }
            ReportType.STOCK_REPORT -> {
                val costVal = products.sumOf { it.availableKg * it.purchasePricePerKg }
                val sellVal = products.sumOf { it.availableKg * it.sellingPricePerKg }
                listOf(
                    "Total SKUs" to "${products.size}",
                    "Total KG in Stock" to FormatUtils.kg(products.sumOf { it.availableKg }),
                    "Stock Cost Value" to FormatUtils.bdt(costVal),
                    "Stock Retail Value" to FormatUtils.bdt(sellVal)
                ) to products.map { "${it.nameEn} (${it.nameBn}): ${FormatUtils.kg(it.availableKg)} @ ${FormatUtils.bdt(it.sellingPricePerKg)}/KG" }
            }
            ReportType.CUSTOMER_DUE -> {
                val dueCusts = customers.filter { it.remainingDue > 0.0 }.sortedByDescending { it.remainingDue }
                listOf(
                    "Customers with Due" to "${dueCusts.size}",
                    "Total Receivable Due" to FormatUtils.bdt(dueCusts.sumOf { it.remainingDue })
                ) to dueCusts.map { "${it.name} (${it.phone}): Due ${FormatUtils.bdt(it.remainingDue)}" }
            }
            ReportType.EXPENSE_REPORT -> {
                val fe = expenses.filter { it.expenseDateMs >= startMs }
                listOf(
                    "Expenses Count" to "${fe.size}",
                    "Total Expense" to FormatUtils.bdt(fe.sumOf { it.amount })
                ) to fe.map { "${FormatUtils.dateShort(it.expenseDateMs)} • ${it.title} (${it.categoryName}): ${FormatUtils.bdt(it.amount)}" }
            }
            ReportType.PROFIT_LOSS -> {
                val fs = sales.filter { it.saleDateMs >= startMs }
                val fi = saleItems.filter { it.saleDateMs >= startMs }
                val fe = expenses.filter { it.expenseDateMs >= startMs }
                val rev = fs.sumOf { it.grandTotal }
                val cogs = fi.sumOf { it.quantityKg * it.purchasePricePerKg }
                val gross = rev - cogs
                val exp = fe.sumOf { it.amount }
                val net = gross - exp
                listOf(
                    "Total Sales Revenue" to FormatUtils.bdt(rev),
                    "Cost of Goods Sold" to FormatUtils.bdt(cogs),
                    "Gross Profit" to FormatUtils.bdt(gross),
                    "Operating Expenses" to FormatUtils.bdt(exp),
                    "Net Profit / Loss" to FormatUtils.bdt(net)
                ) to listOf(
                    "Revenue across ${fs.size} sales: ${FormatUtils.bdt(rev)}",
                    "Gross Margin: ${if (rev > 0) String.format("%.1f%%", (gross / rev) * 100) else "0%"}",
                    "Net Profit: ${FormatUtils.bdt(net)}"
                )
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FruitBackground)
    ) {
        YellowHeaderBand(
            title = "Reports & Analytics",
            subtitle = selectedReport.title,
            trailingContent = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = FruitInk)
                }
            }
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ReportType.entries.forEach { rt ->
                FilterChip(
                    selected = selectedReport == rt,
                    onClick = { selectedReport = rt },
                    label = { Text(rt.title) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = FruitYellow, selectedLabelColor = FruitInk)
                )
            }
        }

        if (selectedReport !in listOf(ReportType.DAILY_SALES, ReportType.WEEKLY_SALES, ReportType.MONTHLY_SALES, ReportType.YEARLY_SALES, ReportType.STOCK_REPORT, ReportType.CUSTOMER_DUE)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                DateRangeFilter.entries.forEach { df ->
                    FilterChip(
                        selected = dateFilter == df,
                        onClick = { dateFilter = df },
                        label = { Text(df.label) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = FruitInk, selectedLabelColor = FruitWhite)
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Card(
                colors = CardDefaults.cardColors(containerColor = FruitWhite),
                border = BorderStroke(1.dp, FruitBorder),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(selectedReport.title, style = MaterialTheme.typography.titleLarge, color = FruitInk)
                    HorizontalDivider(color = FruitBorder)
                    summaryPairs.forEach { (k, v) -> SummaryRow(k, v, bold = true) }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = {
                        val f = PdfGenerator.generateBusinessReportPdf(context, selectedReport.title, dateFilter.label, shopSettings, summaryPairs, detailRows)
                        PdfGenerator.viewPdf(context, f)
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("View PDF")
                }
                OutlinedButton(
                    onClick = {
                        val f = PdfGenerator.generateBusinessReportPdf(context, selectedReport.title, dateFilter.label, shopSettings, summaryPairs, detailRows)
                        val res = PdfGenerator.saveToDownloads(context, f)
                        Toast.makeText(context, res.getOrElse { "Saved" }, Toast.LENGTH_LONG).show()
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Download")
                }
                Button(
                    onClick = {
                        val f = PdfGenerator.generateBusinessReportPdf(context, selectedReport.title, dateFilter.label, shopSettings, summaryPairs, detailRows)
                        PdfGenerator.sharePdf(context, f, selectedReport.title)
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = FruitYellow, contentColor = FruitInk)
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Share")
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = FruitWhite),
                border = BorderStroke(1.dp, FruitBorder),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Report Breakdown (${detailRows.size})", style = MaterialTheme.typography.titleMedium, color = FruitInk)
                    HorizontalDivider(color = FruitBorder)
                    if (detailRows.isEmpty()) {
                        Text("No records for this selection.", style = MaterialTheme.typography.bodySmall, color = FruitMutedInk)
                    } else {
                        detailRows.take(30).forEach { line ->
                            Text(line, style = MaterialTheme.typography.bodySmall, color = FruitInk)
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun ShopProfileScreen(
    shop: Shop,
    settings: ShopSettings?,
    isLoading: Boolean,
    onSaveProfile: (shopName: String, ownerName: String, phone: String, address: String?, businessInfo: String?, logoPath: String?) -> Unit,
    onLogout: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current

    var shopName by remember(settings, shop) { mutableStateOf(settings?.shopName?.ifBlank { shop.shopName } ?: shop.shopName) }
    var ownerName by remember(settings, shop) { mutableStateOf(settings?.ownerName?.ifBlank { shop.ownerName } ?: shop.ownerName) }
    var phone by remember(settings, shop) { mutableStateOf(settings?.phone?.ifBlank { shop.phone } ?: shop.phone) }
    var address by remember(settings) { mutableStateOf(settings?.address.orEmpty()) }
    var businessInfo by remember(settings) { mutableStateOf(settings?.businessInfo.orEmpty()) }
    var logoPath by remember(settings) { mutableStateOf(settings?.logoLocalPath) }

    val logoBitmap = remember(logoPath) { MediaStorageHelper.decodeBitmapFromPath(logoPath, 240) }

    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            logoPath = MediaStorageHelper.saveUriToInternalMedia(context, shop.id, uri, "shop_logo")
        }
    }

    var pendingCamUri by remember { mutableStateOf<Uri?>(null) }
    val camLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok && pendingCamUri != null) {
            logoPath = MediaStorageHelper.saveUriToInternalMedia(context, shop.id, pendingCamUri!!, "shop_logo")
        }
    }
    val camPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) {
            val file = File(context.cacheDir, "logo_${System.currentTimeMillis()}.jpg")
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            pendingCamUri = uri
            camLauncher.launch(uri)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FruitBackground)
    ) {
        YellowHeaderBand(
            title = "Shop Profile & Logo",
            subtitle = "Used across invoices & PDF reports",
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SubscriptionProgressCard(shop = shop)

            Card(
                colors = CardDefaults.cardColors(containerColor = FruitWhite),
                border = BorderStroke(1.dp, FruitBorder),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (logoBitmap != null) {
                            Image(
                                bitmap = logoBitmap.asImageBitmap(),
                                contentDescription = "Shop Logo",
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(14.dp)),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Image(
                                painter = painterResource(id = R.drawable.img_default_shop_logo_1796906739744),
                                contentDescription = "Default Logo",
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(14.dp)),
                                contentScale = ContentScale.Crop
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Shop Invoice Logo", style = MaterialTheme.typography.titleMedium, color = FruitInk)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = {
                                    if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                                        val file = File(context.cacheDir, "logo_${System.currentTimeMillis()}.jpg")
                                        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                                        pendingCamUri = uri
                                        camLauncher.launch(uri)
                                    } else {
                                        camPermLauncher.launch(Manifest.permission.CAMERA)
                                    }
                                }) {
                                    Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Camera")
                                }
                                OutlinedButton(onClick = {
                                    galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                }) {
                                    Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Gallery")
                                }
                            }
                        }
                    }

                    OutlinedTextField(value = shopName, onValueChange = { shopName = it }, label = { Text("Shop Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = ownerName, onValueChange = { ownerName = it }, label = { Text("Owner Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone Number *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Shop Address") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = businessInfo, onValueChange = { businessInfo = it }, label = { Text("Business Tagline / Footer Note") }, modifier = Modifier.fillMaxWidth())

                    Button(
                        onClick = {
                            onSaveProfile(
                                shopName.trim(),
                                ownerName.trim(),
                                phone.trim(),
                                address.takeIf { it.isNotBlank() },
                                businessInfo.takeIf { it.isNotBlank() },
                                logoPath
                            )
                        },
                        enabled = !isLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = FruitYellow, contentColor = FruitInk)
                    ) {
                        Text("Save Shop Profile", style = MaterialTheme.typography.titleMedium)
                    }
                }
            }

            OutlinedButton(
                onClick = onLogout,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Logout")
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
