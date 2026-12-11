package com.example.ui.screens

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.DateRangeFilter
import com.example.data.model.Shop
import com.example.ui.components.FormatUtils
import com.example.ui.components.SimpleBarChart
import com.example.ui.components.StatusPill
import com.example.ui.components.YellowHeaderBand
import com.example.ui.theme.FruitAmber
import com.example.ui.theme.FruitAmberSoft
import com.example.ui.theme.FruitBackground
import com.example.ui.theme.FruitBlue
import com.example.ui.theme.FruitBlueSoft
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
import com.example.ui.viewmodel.ActiveMemberInfo
import com.example.ui.viewmodel.DashboardMetrics

private data class SummaryMetricCardData(
    val title: String,
    val value: String,
    val subtitle: String,
    val icon: ImageVector,
    val accentBg: Color,
    val accentFg: Color,
    val tag: String
)

@Composable
fun DashboardScreen(
    shop: Shop,
    activeMember: ActiveMemberInfo = ActiveMemberInfo(),
    partnerCount: Int = 0,
    metrics: DashboardMetrics,
    dateFilter: DateRangeFilter,
    onSelectDateFilter: (DateRangeFilter) -> Unit,
    onOpenMessaging: () -> Unit = {},
    onNavigateToSales: () -> Unit,
    onNavigateToStock: () -> Unit,
    onNavigateToCustomers: () -> Unit,
    onNavigateToExpenses: () -> Unit
) {
    val headerSubtitle = if (activeMember.role == "PARTNER" && activeMember.name.isNotBlank()) {
        "Partner: ${activeMember.name} • Shop: ${shop.ownerName}"
    } else {
        "Owner: ${shop.ownerName} • ${shop.phone}"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FruitBackground)
    ) {
        YellowHeaderBand(
            title = shop.shopName,
            subtitle = headerSubtitle,
            trailingContent = {
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        onClick = onOpenMessaging,
                        shape = RoundedCornerShape(14.dp),
                        color = FruitInk,
                        contentColor = FruitYellow,
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .size(width = 56.dp, height = 40.dp)
                            .testTag("dashboard_messaging_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Chat,
                                    contentDescription = "Team Chat & Partners",
                                    modifier = Modifier.size(20.dp)
                                )
                                if (partnerCount > 0) {
                                    Text(
                                        text = "${partnerCount + 1}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = FruitWhite,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                    }
                    StatusPill(status = shop.subscriptionStatus)
                }
            },
            bottomContent = {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DateRangeFilter.entries.forEach { filter ->
                        val selected = filter == dateFilter
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectDateFilter(filter) },
                            label = {
                                Text(
                                    text = filter.label,
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = FruitInk,
                                selectedLabelColor = FruitWhite,
                                containerColor = FruitWhite.copy(alpha = 0.88f),
                                labelColor = FruitInk
                            ),
                            border = null,
                            modifier = Modifier.testTag("date_filter_${filter.name.lowercase()}")
                        )
                    }
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Selected Period Overview + Total Stock Value Highlight Banner
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = FruitInk),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "${dateFilter.label} Performance",
                            style = MaterialTheme.typography.labelLarge,
                            color = FruitYellow,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("Sales", style = MaterialTheme.typography.bodySmall, color = FruitWhite.copy(alpha = 0.78f))
                                Text(
                                    FormatUtils.bdt(metrics.filteredSales),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = FruitWhite,
                                    fontWeight = FontWeight.ExtraBold,
                                    textAlign = TextAlign.Center
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("Cash Received", style = MaterialTheme.typography.bodySmall, color = FruitWhite.copy(alpha = 0.78f))
                                Text(
                                    FormatUtils.bdt(metrics.filteredPaymentsReceived),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = FruitYellow,
                                    fontWeight = FontWeight.ExtraBold,
                                    textAlign = TextAlign.Center
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("Net Profit", style = MaterialTheme.typography.bodySmall, color = FruitWhite.copy(alpha = 0.78f))
                                Text(
                                    FormatUtils.bdt(metrics.filteredNetProfit),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    textAlign = TextAlign.Center,
                                    color = if (metrics.filteredNetProfit >= 0) Color(0xFF4ADE80) else Color(0xFFFCA5A5)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Surface(
                            onClick = onNavigateToStock,
                            color = FruitWhite.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("hero_total_stock_card")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(FruitYellow),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Default.Inventory2,
                                            contentDescription = "Total Stock Value",
                                            tint = FruitInk,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = "Total Stock Value",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = FruitYellow,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${FormatUtils.kg(metrics.totalStockKg)} • ${metrics.totalProductsInStock} fruits",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = FruitWhite.copy(alpha = 0.82f)
                                        )
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = FormatUtils.bdt(metrics.totalStockValue),
                                        style = MaterialTheme.typography.titleLarge,
                                        color = FruitWhite,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = "Retail ${FormatUtils.bdt(metrics.totalEstimatedSellingValue)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFF4ADE80),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 8 Required Summary Cards
            item {
                val cards = listOf(
                    SummaryMetricCardData(
                        title = "Today's Total Sales",
                        value = FormatUtils.bdt(metrics.todaysSales),
                        subtitle = "${dateFilter.label}: ${FormatUtils.bdt(metrics.filteredSales)}",
                        icon = Icons.Default.PointOfSale,
                        accentBg = FruitGreenSoft,
                        accentFg = FruitGreen,
                        tag = "card_todays_sales"
                    ),
                    SummaryMetricCardData(
                        title = "Today's Total Purchase",
                        value = FormatUtils.bdt(metrics.todaysPurchase),
                        subtitle = "${dateFilter.label}: ${FormatUtils.bdt(metrics.filteredPurchases)}",
                        icon = Icons.Default.ShoppingBag,
                        accentBg = FruitBlueSoft,
                        accentFg = FruitBlue,
                        tag = "card_todays_purchase"
                    ),
                    SummaryMetricCardData(
                        title = "Total Stock Value",
                        value = FormatUtils.bdt(metrics.totalStockValue),
                        subtitle = "${FormatUtils.kg(metrics.totalStockKg)} • Retail ${FormatUtils.bdt(metrics.totalEstimatedSellingValue)}",
                        icon = Icons.Default.Inventory2,
                        accentBg = FruitYellowSoft,
                        accentFg = FruitInk,
                        tag = "card_stock_value"
                    ),
                    SummaryMetricCardData(
                        title = "Products in Stock",
                        value = "${metrics.totalProductsInStock}",
                        subtitle = "${metrics.lowStockAlerts.size} low • ${metrics.outOfStockAlerts.size} out",
                        icon = Icons.Default.Storefront,
                        accentBg = FruitAmberSoft,
                        accentFg = FruitAmber,
                        tag = "card_products_in_stock"
                    ),
                    SummaryMetricCardData(
                        title = "Total Customer Due",
                        value = FormatUtils.bdt(metrics.totalCustomerDue),
                        subtitle = "Tap to view due ledger",
                        icon = Icons.Default.AccountBalanceWallet,
                        accentBg = FruitRedSoft,
                        accentFg = FruitRed,
                        tag = "card_customer_due"
                    ),
                    SummaryMetricCardData(
                        title = "Total Profit",
                        value = FormatUtils.bdt(metrics.totalProfit),
                        subtitle = "${dateFilter.label} net: ${FormatUtils.bdt(metrics.filteredNetProfit)}",
                        icon = Icons.AutoMirrored.Filled.TrendingUp,
                        accentBg = FruitGreenSoft,
                        accentFg = FruitGreen,
                        tag = "card_total_profit"
                    ),
                    SummaryMetricCardData(
                        title = "This Month's Sales",
                        value = FormatUtils.bdt(metrics.thisMonthSales),
                        subtitle = "Current calendar month",
                        icon = Icons.Default.CalendarMonth,
                        accentBg = FruitYellowSoft,
                        accentFg = FruitInk,
                        tag = "card_month_sales"
                    ),
                    SummaryMetricCardData(
                        title = "Total Expenses",
                        value = FormatUtils.bdt(metrics.totalExpenses),
                        subtitle = "${dateFilter.label} expenses",
                        icon = Icons.Default.ReceiptLong,
                        accentBg = FruitRedSoft,
                        accentFg = FruitRed,
                        tag = "card_total_expenses"
                    )
                )

                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val columns = if (maxWidth >= 680.dp) 4 else 2
                    val rows = cards.chunked(columns)
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        rows.forEach { rowCards ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                rowCards.forEach { item ->
                                    SummaryStatCard(
                                        data = item,
                                        modifier = Modifier.weight(1f),
                                        onClick = {
                                            when (item.tag) {
                                                "card_todays_sales", "card_month_sales" -> onNavigateToSales()
                                                "card_stock_value", "card_products_in_stock" -> onNavigateToStock()
                                                "card_customer_due" -> onNavigateToCustomers()
                                                "card_total_expenses", "card_total_profit" -> onNavigateToExpenses()
                                            }
                                        }
                                    )
                                }
                                repeat(columns - rowCards.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }

            // Daily & Monthly Charts
            item {
                SimpleBarChart(
                    title = "Daily Sales Chart (Last 7 Days)",
                    points = metrics.dailyChart,
                    barColor = FruitYellow
                )
            }

            item {
                SimpleBarChart(
                    title = "Monthly Sales Chart (Last 6 Months)",
                    points = metrics.monthlyChart,
                    barColor = FruitInk
                )
            }

            // Low-Stock Alerts
            if (metrics.lowStockAlerts.isNotEmpty() || metrics.outOfStockAlerts.isNotEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = FruitWhite),
                        border = BorderStroke(1.dp, FruitBorder),
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Warning, contentDescription = null, tint = FruitAmber)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Low & Out-of-Stock Alerts", style = MaterialTheme.typography.titleMedium, color = FruitInk)
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            (metrics.outOfStockAlerts + metrics.lowStockAlerts).take(6).forEachIndexed { index, product ->
                                if (index > 0) HorizontalDivider(color = FruitBorder, modifier = Modifier.padding(vertical = 6.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onNavigateToStock() },
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${product.emoji} ${product.nameEn} (${product.nameBn})",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = FruitInk,
                                        modifier = Modifier.weight(1f)
                                    )
                                    StatusPill(
                                        status = if (product.availableKg <= 0.0) "OUT" else "${FormatUtils.kg(product.availableKg)}"
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Recent Sales
            item {
                RecentActivityCard(
                    title = "Recent Sales",
                    icon = Icons.Default.ShoppingCart,
                    emptyText = "No sales recorded yet. Tap Sales to bill a customer.",
                    rows = metrics.recentSales.map { s ->
                        Triple(
                            "Inv #${s.invoiceNumber} • ${s.customerName ?: "Walk-in"}",
                            FormatUtils.dateTime(s.saleDateMs),
                            FormatUtils.bdt(s.grandTotal)
                        )
                    },
                    onHeaderClick = onNavigateToSales
                )
            }

            // Recent Purchases
            item {
                RecentActivityCard(
                    title = "Recent Purchases",
                    icon = Icons.Default.AttachMoney,
                    emptyText = "No stock purchases yet. Tap + to add fruit stock.",
                    rows = metrics.recentPurchases.map { p ->
                        Triple(
                            "${p.fruitName} (${FormatUtils.kg(p.quantityKg)})",
                            "${FormatUtils.dateShort(p.purchaseDateMs)}${p.supplierName?.let { " • $it" } ?: ""}",
                            FormatUtils.bdt(p.totalCost)
                        )
                    },
                    onHeaderClick = onNavigateToStock
                )
            }

            // Recent Customer Payments
            item {
                RecentActivityCard(
                    title = "Recent Customer Payments",
                    icon = Icons.Default.Payments,
                    emptyText = "No customer payments recorded yet.",
                    rows = metrics.recentPayments.map { pay ->
                        Triple(
                            pay.customerName,
                            FormatUtils.dateTime(pay.paymentDateMs),
                            FormatUtils.bdt(pay.amount)
                        )
                    },
                    onHeaderClick = onNavigateToCustomers
                )
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun SummaryStatCard(
    data: SummaryMetricCardData,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier
            .clickable(onClick = onClick)
            .testTag(data.tag),
        colors = CardDefaults.cardColors(containerColor = FruitWhite),
        border = BorderStroke(1.dp, FruitBorder),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(data.accentBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = data.icon,
                    contentDescription = data.title,
                    tint = data.accentFg,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = data.title,
                style = MaterialTheme.typography.labelLarge,
                color = FruitMutedInk,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = data.value,
                style = MaterialTheme.typography.titleLarge,
                color = FruitInk,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = data.subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = FruitMutedInk,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun RecentActivityCard(
    title: String,
    icon: ImageVector,
    emptyText: String,
    rows: List<Triple<String, String, String>>,
    onHeaderClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = FruitWhite),
        border = BorderStroke(1.dp, FruitBorder),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onHeaderClick),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(icon, contentDescription = null, tint = FruitInk, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(title, style = MaterialTheme.typography.titleMedium, color = FruitInk)
                }
                Text("View", style = MaterialTheme.typography.labelLarge, color = FruitMutedInk)
            }
            Spacer(modifier = Modifier.height(10.dp))
            if (rows.isEmpty()) {
                Text(emptyText, style = MaterialTheme.typography.bodySmall, color = FruitMutedInk)
            } else {
                rows.forEachIndexed { idx, row ->
                    if (idx > 0) HorizontalDivider(color = FruitBorder, modifier = Modifier.padding(vertical = 8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = row.first,
                                style = MaterialTheme.typography.bodyMedium,
                                color = FruitInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = row.second,
                                style = MaterialTheme.typography.bodySmall,
                                color = FruitMutedInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = row.third,
                            style = MaterialTheme.typography.titleSmall,
                            color = FruitInk,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
