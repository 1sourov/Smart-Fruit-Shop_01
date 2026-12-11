package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Store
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.model.CustomerEntity
import com.example.data.model.CustomerPaymentRecord
import com.example.data.model.DateRangeFilter
import com.example.data.model.InvoiceRecord
import com.example.data.model.SaleItemRecord
import com.example.data.model.SaleRecord
import com.example.data.model.Shop
import com.example.data.model.ShopSettings
import com.example.pdf.PdfGenerator
import com.example.ui.components.FormatUtils
import com.example.ui.components.InvoiceViewerDialog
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

enum class MoreSubScreen {
    HUB,
    CUSTOMERS,
    INVOICES,
    EXPENSES_ACCOUNTING,
    REPORTS,
    PROFILE_SETTINGS
}

@Composable
fun MoreHubScreen(
    shop: Shop,
    onNavigate: (MoreSubScreen) -> Unit,
    onOpenMessaging: () -> Unit = {},
    onLogout: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FruitBackground)
    ) {
        YellowHeaderBand(
            title = "Business & Tools",
            subtitle = shop.shopName
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SubscriptionProgressCard(shop = shop)

            MoreMenuCard(
                title = "Customers & Due Ledger",
                subtitle = "Manage customers, receive dues, call dialer & PDF statements",
                icon = Icons.Default.Groups,
                tag = "more_customers_btn",
                onClick = { onNavigate(MoreSubScreen.CUSTOMERS) }
            )
            MoreMenuCard(
                title = "Invoices & Receipts",
                subtitle = "View, download, print & share itemized PDF invoices",
                icon = Icons.Default.ReceiptLong,
                tag = "more_invoices_btn",
                onClick = { onNavigate(MoreSubScreen.INVOICES) }
            )
            MoreMenuCard(
                title = "Expenses & Accounting",
                subtitle = "Record daily expenses, custom categories & net profit summary",
                icon = Icons.Default.AccountBalanceWallet,
                tag = "more_expenses_btn",
                onClick = { onNavigate(MoreSubScreen.EXPENSES_ACCOUNTING) }
            )
            MoreMenuCard(
                title = "Reports & Analytics",
                subtitle = "10 business reports (Daily/Monthly/Profit/Stock/Due) with PDF",
                icon = Icons.Default.Assessment,
                tag = "more_reports_btn",
                onClick = { onNavigate(MoreSubScreen.REPORTS) }
            )
            MoreMenuCard(
                title = "Team Chat & Partners",
                subtitle = "Add partners, group chat, photo & voice sharing",
                icon = Icons.AutoMirrored.Filled.Chat,
                tag = "more_messaging_btn",
                onClick = onOpenMessaging
            )
            MoreMenuCard(
                title = "Shop Profile & Logo",
                subtitle = "Edit shop details, upload invoice logo & settings",
                icon = Icons.Default.Store,
                tag = "more_profile_btn",
                onClick = { onNavigate(MoreSubScreen.PROFILE_SETTINGS) }
            )

            OutlinedButton(
                onClick = onLogout,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("shop_logout_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Logout from Shop")
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun MoreMenuCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tag: String,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag(tag),
        colors = CardDefaults.cardColors(containerColor = FruitWhite),
        border = BorderStroke(1.dp, FruitBorder),
        shape = RoundedCornerShape(18.dp)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(FruitYellowSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = FruitInk)
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = FruitInk)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = FruitMutedInk)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = FruitMutedInk)
        }
    }
}

@Composable
fun CustomersScreen(
    customers: List<CustomerEntity>,
    sales: List<SaleRecord>,
    payments: List<CustomerPaymentRecord>,
    shopSettings: ShopSettings?,
    onAddCustomer: (name: String, phone: String, notes: String?) -> Unit,
    onUpdateCustomer: (id: String, name: String, phone: String, notes: String?) -> Unit,
    onDeleteCustomer: (CustomerEntity) -> Unit,
    onReceiveDuePayment: (customerId: String, amount: Double, note: String?) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedTab by remember { mutableStateOf(0) } // 0 = All, 1 = Due Customers
    var showAddDialog by remember { mutableStateOf(false) }
    var editingCustomer by remember { mutableStateOf<CustomerEntity?>(null) }
    var detailCustomer by remember { mutableStateOf<CustomerEntity?>(null) }

    val totalDue = remember(customers) { customers.sumOf { it.remainingDue } }
    val filtered = remember(customers, searchQuery, selectedTab) {
        val q = searchQuery.trim().lowercase()
        customers.filter { c ->
            val matchQ = q.isBlank() || c.name.lowercase().contains(q) || c.phone.contains(q)
            val matchTab = if (selectedTab == 1) c.remainingDue > 0.0 else true
            matchQ && matchTab
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FruitBackground)
    ) {
        YellowHeaderBand(
            title = "Customers & Dues",
            subtitle = "Total Receivable Due: ${FormatUtils.bdt(totalDue)}",
            trailingContent = {
                Row {
                    IconButton(onClick = { showAddDialog = true }) {
                        Icon(Icons.Default.Add, contentDescription = "Add Customer", tint = FruitInk)
                    }
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = FruitInk)
                    }
                }
            },
            bottomContent = {
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search customer name or phone...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(FruitWhite, RoundedCornerShape(14.dp))
                )
            }
        )

        TabRow(selectedTabIndex = selectedTab, containerColor = FruitWhite, contentColor = FruitInk) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("All (${customers.size})") })
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Due (${customers.count { it.remainingDue > 0 }})") }
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (filtered.isEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = FruitWhite),
                        border = BorderStroke(1.dp, FruitBorder),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No customers found. Add a customer or link one during POS sales.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = FruitMutedInk,
                            modifier = Modifier.padding(20.dp)
                        )
                    }
                }
            } else {
                items(filtered, key = { it.id }) { customer ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = FruitWhite),
                        border = BorderStroke(1.dp, FruitBorder),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { detailCustomer = customer }
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(customer.name, style = MaterialTheme.typography.titleMedium, color = FruitInk)
                                    Text(customer.phone.ifBlank { "No phone number" }, style = MaterialTheme.typography.bodySmall, color = FruitMutedInk)
                                }
                                if (customer.phone.isNotBlank()) {
                                    IconButton(
                                        onClick = { FormatUtils.openPhoneDialer(context, customer.phone) },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .background(FruitYellowSoft)
                                            .testTag("call_customer_${customer.id}")
                                    ) {
                                        Icon(Icons.Default.Call, contentDescription = "Call ${customer.name}", tint = FruitInk)
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            HorizontalDivider(color = FruitBorder)
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("Purchases", style = MaterialTheme.typography.labelSmall, color = FruitMutedInk)
                                    Text(FormatUtils.bdt(customer.totalPurchases), style = MaterialTheme.typography.titleSmall, color = FruitInk)
                                }
                                Column {
                                    Text("Paid", style = MaterialTheme.typography.labelSmall, color = FruitMutedInk)
                                    Text(FormatUtils.bdt(customer.totalPaid), style = MaterialTheme.typography.titleSmall, color = FruitGreen)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("Due", style = MaterialTheme.typography.labelSmall, color = FruitMutedInk)
                                    Text(
                                        FormatUtils.bdt(customer.remainingDue),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (customer.remainingDue > 0.0) FruitRed else FruitGreen,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog || editingCustomer != null) {
        val editing = editingCustomer
        var name by remember(editing) { mutableStateOf(editing?.name.orEmpty()) }
        var phone by remember(editing) { mutableStateOf(editing?.phone.orEmpty()) }
        var notes by remember(editing) { mutableStateOf(editing?.notes.orEmpty()) }
        Dialog(onDismissRequest = { showAddDialog = false; editingCustomer = null }) {
            Surface(shape = RoundedCornerShape(20.dp), color = FruitWhite, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(if (editing == null) "Add Customer" else "Edit Customer", style = MaterialTheme.typography.titleLarge, color = FruitInk)
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Customer Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone Number") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes (Optional)") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = { showAddDialog = false; editingCustomer = null }, modifier = Modifier.weight(1f)) { Text("Cancel") }
                        Button(
                            onClick = {
                                if (name.isBlank()) {
                                    Toast.makeText(context, "Enter customer name.", Toast.LENGTH_SHORT).show()
                                    return@Button
                                }
                                if (editing == null) onAddCustomer(name, phone, notes.takeIf { it.isNotBlank() })
                                else onUpdateCustomer(editing.id, name, phone, notes.takeIf { it.isNotBlank() })
                                showAddDialog = false
                                editingCustomer = null
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = FruitYellow, contentColor = FruitInk)
                        ) { Text("Save") }
                    }
                }
            }
        }
    }

    if (detailCustomer != null) {
        val currentCust = customers.firstOrNull { it.id == detailCustomer!!.id } ?: detailCustomer!!
        val custSales = remember(sales, currentCust.id) { sales.filter { it.customerId == currentCust.id }.sortedByDescending { it.saleDateMs } }
        val custPayments = remember(payments, currentCust.id) { payments.filter { it.customerId == currentCust.id }.sortedByDescending { it.paymentDateMs } }
        var payAmountText by remember { mutableStateOf("") }
        var payNote by remember { mutableStateOf("") }

        Dialog(onDismissRequest = { detailCustomer = null }) {
            Surface(shape = RoundedCornerShape(22.dp), color = FruitWhite, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(currentCust.name, style = MaterialTheme.typography.titleLarge, color = FruitInk)
                            Text(currentCust.phone, style = MaterialTheme.typography.bodySmall, color = FruitMutedInk)
                        }
                        Row {
                            IconButton(onClick = {
                                editingCustomer = currentCust
                                detailCustomer = null
                            }) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit customer", tint = FruitInk)
                            }
                            IconButton(onClick = {
                                if (currentCust.remainingDue > 0.0) {
                                    Toast.makeText(context, "Clear customer due before deleting.", Toast.LENGTH_SHORT).show()
                                } else {
                                    onDeleteCustomer(currentCust)
                                    detailCustomer = null
                                }
                            }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete customer", tint = FruitRed)
                            }
                        }
                    }

                    Surface(color = FruitYellowSoft, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            SummaryRow("Total Purchases", FormatUtils.bdt(currentCust.totalPurchases))
                            SummaryRow("Total Paid", FormatUtils.bdt(currentCust.totalPaid), valueColor = FruitGreen)
                            SummaryRow("Remaining Due", FormatUtils.bdt(currentCust.remainingDue), bold = true, valueColor = if (currentCust.remainingDue > 0) FruitRed else FruitGreen)
                        }
                    }

                    if (currentCust.remainingDue > 0.0) {
                        Text("Receive Due Payment", style = MaterialTheme.typography.titleSmall, color = FruitInk)
                        OutlinedTextField(
                            value = payAmountText,
                            onValueChange = { payAmountText = it },
                            label = { Text("Payment Amount (BDT)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = payNote,
                            onValueChange = { payNote = it },
                            label = { Text("Note (Optional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                val amt = payAmountText.toDoubleOrNull() ?: 0.0
                                if (amt <= 0.0) {
                                    Toast.makeText(context, "Enter a valid payment amount.", Toast.LENGTH_SHORT).show()
                                    return@Button
                                }
                                onReceiveDuePayment(currentCust.id, amt, payNote.takeIf { it.isNotBlank() })
                                payAmountText = ""
                                payNote = ""
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = FruitYellow, contentColor = FruitInk)
                        ) {
                            Icon(Icons.Default.Payments, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Record Payment")
                        }
                    }

                    // Customer Statement PDF actions
                    Text("Customer Statement PDF", style = MaterialTheme.typography.titleSmall, color = FruitInk)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                val f = PdfGenerator.generateCustomerStatementPdf(context, currentCust, custSales, custPayments, shopSettings)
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
                                val f = PdfGenerator.generateCustomerStatementPdf(context, currentCust, custSales, custPayments, shopSettings)
                                val res = PdfGenerator.saveToDownloads(context, f)
                                Toast.makeText(context, res.getOrElse { "Saved" }, Toast.LENGTH_LONG).show()
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Save")
                        }
                        OutlinedButton(
                            onClick = {
                                val f = PdfGenerator.generateCustomerStatementPdf(context, currentCust, custSales, custPayments, shopSettings)
                                PdfGenerator.sharePdf(context, f, "Statement_${currentCust.name}")
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Share")
                        }
                    }

                    HorizontalDivider(color = FruitBorder)
                    Text("Purchase History (${custSales.size})", style = MaterialTheme.typography.titleSmall, color = FruitInk)
                    custSales.take(8).forEach { s ->
                        Text(
                            "${FormatUtils.dateShort(s.saleDateMs)} • #${s.invoiceNumber} • Total: ${FormatUtils.bdt(s.grandTotal)} (Due: ${FormatUtils.bdt(s.dueAmount)})",
                            style = MaterialTheme.typography.bodySmall,
                            color = FruitMutedInk
                        )
                    }

                    Text("Payment Receipts (${custPayments.size})", style = MaterialTheme.typography.titleSmall, color = FruitInk)
                    custPayments.take(8).forEach { p ->
                        Text(
                            "${FormatUtils.dateShort(p.paymentDateMs)} • Received: ${FormatUtils.bdt(p.amount)}${p.note?.let { " • $it" } ?: ""}",
                            style = MaterialTheme.typography.bodySmall,
                            color = FruitGreen
                        )
                    }

                    TextButton(onClick = { detailCustomer = null }, modifier = Modifier.align(Alignment.End)) {
                        Text("Close")
                    }
                }
            }
        }
    }
}

@Composable
fun InvoicesScreen(
    invoices: List<InvoiceRecord>,
    saleItems: List<SaleItemRecord>,
    shopSettings: ShopSettings?,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    var searchQuery by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(DateRangeFilter.ALL) }
    var viewingInvoice by remember { mutableStateOf<InvoiceRecord?>(null) }

    val startMs = when (filter) {
        DateRangeFilter.TODAY -> FormatUtils.startOfTodayMs()
        DateRangeFilter.WEEKLY -> FormatUtils.startOfWeekMs()
        DateRangeFilter.MONTHLY -> FormatUtils.startOfMonthMs()
        DateRangeFilter.YEARLY -> FormatUtils.startOfYearMs()
        DateRangeFilter.ALL -> 0L
    }

    val filtered = remember(invoices, searchQuery, startMs) {
        val q = searchQuery.trim().lowercase()
        invoices.filter { inv ->
            val matchTime = inv.issuedAtMs >= startMs
            val matchQ = q.isBlank() ||
                inv.invoiceNumber.lowercase().contains(q) ||
                (inv.customerName?.lowercase()?.contains(q) == true) ||
                (inv.customerPhone?.contains(q) == true)
            matchTime && matchQ
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FruitBackground)
    ) {
        YellowHeaderBand(
            title = "Invoices & PDFs",
            subtitle = "${filtered.size} invoices",
            trailingContent = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = FruitInk)
                }
            },
            bottomContent = {
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search invoice # or customer...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(FruitWhite, RoundedCornerShape(14.dp))
                )
            }
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DateRangeFilter.entries.forEach { f ->
                FilterChip(
                    selected = filter == f,
                    onClick = { filter = f },
                    label = { Text(f.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = FruitYellow,
                        selectedLabelColor = FruitInk
                    )
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(filtered, key = { it.id }) { inv ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = FruitWhite),
                    border = BorderStroke(1.dp, FruitBorder),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewingInvoice = inv }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Invoice #${inv.invoiceNumber}", style = MaterialTheme.typography.titleMedium, color = FruitInk)
                            Text(
                                "${inv.customerName ?: "Walk-in"} • ${FormatUtils.dateTime(inv.issuedAtMs)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = FruitMutedInk
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(FormatUtils.bdt(inv.grandTotal), style = MaterialTheme.typography.titleMedium, color = FruitInk, fontWeight = FontWeight.Bold)
                            Text(
                                text = if (inv.dueAmount > 0) "Due: ${FormatUtils.bdt(inv.dueAmount)}" else "Paid",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (inv.dueAmount > 0) FruitRed else FruitGreen
                            )
                        }
                    }
                }
            }
        }
    }

    if (viewingInvoice != null) {
        val inv = viewingInvoice!!
        val itemsForInv = remember(saleItems, inv.saleId) { saleItems.filter { it.saleId == inv.saleId } }
        InvoiceViewerDialog(
            invoice = inv,
            items = itemsForInv,
            settings = shopSettings,
            onDismiss = { viewingInvoice = null }
        )
    }
}
