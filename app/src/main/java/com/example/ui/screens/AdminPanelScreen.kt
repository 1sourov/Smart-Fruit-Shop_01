package com.example.ui.screens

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.model.AdminProfile
import com.example.data.model.Shop
import com.example.data.model.SubscriptionRecord
import com.example.data.model.SubscriptionRequest
import com.example.data.model.SubscriptionSettings
import com.example.ui.components.FormatUtils
import com.example.ui.components.StatusPill
import com.example.ui.components.SubscriptionProgressCard
import com.example.ui.theme.AdminBackground
import com.example.ui.theme.AdminBlack
import com.example.ui.theme.AdminBorder
import com.example.ui.theme.AdminInk
import com.example.ui.theme.AdminMutedInk
import com.example.ui.theme.AdminSurfaceVariant
import com.example.ui.theme.AdminWhite
import com.example.ui.theme.FruitRed
import com.example.ui.viewmodel.AdminDashboardStats

private enum class AdminShopTab(val label: String) {
    ALL("All Shops"),
    PENDING("Pending Requests"),
    APPROVED("Approved Shops"),
    ACTIVE("Active Subscriptions"),
    EXPIRED("Expired Subscriptions")
}

@Composable
fun AdminPanelScreen(
    adminProfile: AdminProfile?,
    stats: AdminDashboardStats,
    shops: List<Shop>,
    requests: List<SubscriptionRequest>,
    subscriptions: List<SubscriptionRecord>,
    settings: SubscriptionSettings,
    feedbackMessage: String?,
    onClearFeedback: () -> Unit,
    onApproveRequest: (SubscriptionRequest, String) -> Unit,
    onRejectRequest: (SubscriptionRequest, String) -> Unit,
    onSuspendShop: (Shop, String?) -> Unit,
    onReactivateShop: (Shop, String?) -> Unit,
    onExpireShop: (Shop) -> Unit,
    onResetShopPassword: (shopId: String, newPassword: String) -> Unit,
    onUpdateSubscriptionSettings: (feeBdt: Double, contactPhone: String, durationDays: Int) -> Unit,
    onUpdateAdminProfile: (name: String, email: String, newPassword: String?) -> Unit,
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableStateOf(AdminShopTab.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedShop by remember { mutableStateOf<Shop?>(null) }
    var showAdminSettingsDialog by remember { mutableStateOf(false) }

    val filteredShops = remember(shops, selectedTab, searchQuery) {
        val q = searchQuery.trim().lowercase()
        shops.filter { shop ->
            val matchQ = q.isBlank() ||
                shop.shopName.lowercase().contains(q) ||
                shop.ownerName.lowercase().contains(q) ||
                shop.phone.contains(q)
            val matchTab = when (selectedTab) {
                AdminShopTab.ALL -> true
                AdminShopTab.PENDING -> shop.subscriptionStatus == "PENDING"
                AdminShopTab.APPROVED -> shop.subscriptionStatus == "ACTIVE" || shop.subscriptionStatus == "EXPIRED"
                AdminShopTab.ACTIVE -> shop.subscriptionStatus == "ACTIVE"
                AdminShopTab.EXPIRED -> shop.subscriptionStatus == "EXPIRED" || shop.subscriptionStatus == "REJECTED" || shop.subscriptionStatus == "SUSPENDED"
            }
            matchQ && matchTab
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AdminBackground)
            .navigationBarsPadding()
    ) {
        // Strictly Black & White Admin Top Header
        Surface(color = AdminBlack) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Admin Control Center", style = MaterialTheme.typography.headlineSmall, color = AdminWhite)
                        Text(
                            adminProfile?.email ?: "Platform Administrator",
                            style = MaterialTheme.typography.bodySmall,
                            color = AdminWhite.copy(alpha = 0.72f)
                        )
                    }
                    Row {
                        IconButton(onClick = { showAdminSettingsDialog = true }, modifier = Modifier.testTag("admin_settings_button")) {
                            Icon(Icons.Default.Settings, contentDescription = "Admin Settings", tint = AdminWhite)
                        }
                        IconButton(onClick = onLogout, modifier = Modifier.testTag("admin_logout_button")) {
                            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Logout", tint = AdminWhite)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search shop, owner or phone...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(AdminWhite, RoundedCornerShape(14.dp))
                )
            }
        }

        if (feedbackMessage != null) {
            Surface(
                color = AdminBlack,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onClearFeedback() }
            ) {
                Text(
                    text = feedbackMessage,
                    color = AdminWhite,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 6 Admin KPI Cards
            item {
                val kpis = listOf(
                    "Total Registered Shops" to "${stats.totalShops}",
                    "Pending Requests" to "${stats.pendingShops}",
                    "Active Shops" to "${stats.activeShops}",
                    "Expired Shops" to "${stats.expiredShops}",
                    "Subscription Revenue" to FormatUtils.bdt(stats.totalRevenueBdt),
                    "Total Requests" to "${stats.totalRequests}"
                )
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val cols = if (maxWidth >= 640.dp) 3 else 2
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        kpis.chunked(cols).forEach { row ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                row.forEach { (label, valStr) ->
                                    Card(
                                        modifier = Modifier.weight(1f),
                                        colors = CardDefaults.cardColors(containerColor = AdminWhite),
                                        border = BorderStroke(1.dp, AdminBorder),
                                        shape = RoundedCornerShape(14.dp)
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Text(label, style = MaterialTheme.typography.labelSmall, color = AdminMutedInk)
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(valStr, style = MaterialTheme.typography.titleLarge, color = AdminInk, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                                repeat(cols - row.size) { Spacer(modifier = Modifier.weight(1f)) }
                            }
                        }
                    }
                }
            }

            // 5 Shop Management Tabs
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AdminShopTab.entries.forEach { tab ->
                        FilterChip(
                            selected = selectedTab == tab,
                            onClick = { selectedTab = tab },
                            label = { Text(tab.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AdminBlack,
                                selectedLabelColor = AdminWhite,
                                containerColor = AdminWhite,
                                labelColor = AdminInk
                            ),
                            modifier = Modifier.testTag("admin_tab_${tab.name.lowercase()}")
                        )
                    }
                }
            }

            // Pending Requests Quick Action Banner when on Pending tab
            if (selectedTab == AdminShopTab.PENDING) {
                val pendingReqs = requests.filter { it.status == "PENDING" }
                items(pendingReqs, key = { "req_${it.id}" }) { req ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = AdminWhite),
                        border = BorderStroke(1.5.dp, AdminBlack),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(req.shopName, style = MaterialTheme.typography.titleMedium, color = AdminInk)
                                    Text("Owner: ${req.ownerName} • ${req.phone}", style = MaterialTheme.typography.bodySmall, color = AdminMutedInk)
                                    Text("Fee: ${FormatUtils.bdt(req.feeBdt)}", style = MaterialTheme.typography.labelMedium, color = AdminInk)
                                }
                                if (req.phone.isNotBlank()) {
                                    IconButton(
                                        onClick = { FormatUtils.openPhoneDialer(context, req.phone) },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .background(AdminSurfaceVariant)
                                    ) {
                                        Icon(Icons.Default.Call, contentDescription = "Call owner", tint = AdminBlack)
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = { onRejectRequest(req, "Rejected by admin") },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Reject")
                                }
                                Button(
                                    onClick = { onApproveRequest(req, "Approved for ${settings.durationDays} days") },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("admin_approve_req_${req.id}"),
                                    colors = ButtonDefaults.buttonColors(containerColor = AdminBlack, contentColor = AdminWhite)
                                ) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Approve")
                                }
                            }
                        }
                    }
                }
            }

            if (filteredShops.isEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = AdminWhite),
                        border = BorderStroke(1.dp, AdminBorder),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No shops found under this filter.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = AdminMutedInk,
                            modifier = Modifier.padding(20.dp)
                        )
                    }
                }
            } else {
                items(filteredShops, key = { it.id }) { shop ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = AdminWhite),
                        border = BorderStroke(1.dp, AdminBorder),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedShop = shop }
                            .testTag("admin_shop_card_${shop.id}")
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(shop.shopName, style = MaterialTheme.typography.titleMedium, color = AdminInk)
                                    Text("Owner: ${shop.ownerName} • ${shop.phone}", style = MaterialTheme.typography.bodySmall, color = AdminMutedInk)
                                    Text("Registered: ${FormatUtils.dateShort(shop.registrationDate)}", style = MaterialTheme.typography.labelSmall, color = AdminMutedInk)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (shop.phone.isNotBlank()) {
                                        IconButton(
                                            onClick = { FormatUtils.openPhoneDialer(context, shop.phone) },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(CircleShape)
                                                .background(AdminSurfaceVariant)
                                        ) {
                                            Icon(Icons.Default.Call, contentDescription = "Call shop owner", tint = AdminBlack)
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    StatusPill(status = shop.subscriptionStatus, isMonochrome = true)
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            SubscriptionProgressCard(shop = shop, isAdminTheme = true)
                        }
                    }
                }
            }
        }
    }

    if (selectedShop != null) {
        val currentShop = shops.firstOrNull { it.id == selectedShop!!.id } ?: selectedShop!!
        val matchingReq = requests.firstOrNull { it.shopId == currentShop.id && it.status == "PENDING" }
        var adminNotes by remember(currentShop.id) { mutableStateOf(currentShop.adminNotes.orEmpty()) }
        var newOwnerPassword by remember(currentShop.id) { mutableStateOf("") }

        Dialog(onDismissRequest = { selectedShop = null }) {
            Surface(shape = RoundedCornerShape(22.dp), color = AdminWhite, modifier = Modifier.fillMaxWidth()) {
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
                        Text(currentShop.shopName, style = MaterialTheme.typography.titleLarge, color = AdminInk)
                        StatusPill(status = currentShop.subscriptionStatus, isMonochrome = true)
                    }
                    Text("Owner: ${currentShop.ownerName} • Phone: ${currentShop.phone}", style = MaterialTheme.typography.bodySmall, color = AdminMutedInk)
                    SubscriptionProgressCard(shop = currentShop, isAdminTheme = true)

                    OutlinedTextField(
                        value = adminNotes,
                        onValueChange = { adminNotes = it },
                        label = { Text("Admin Notes") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (matchingReq != null) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = {
                                    onRejectRequest(matchingReq, adminNotes.ifBlank { "Rejected" })
                                    selectedShop = null
                                },
                                modifier = Modifier.weight(1f)
                            ) { Text("Reject") }
                            Button(
                                onClick = {
                                    onApproveRequest(matchingReq, adminNotes.ifBlank { "Approved" })
                                    selectedShop = null
                                },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = AdminBlack, contentColor = AdminWhite)
                            ) { Text("Approve Subscription") }
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            if (currentShop.subscriptionStatus == "ACTIVE") {
                                OutlinedButton(
                                    onClick = {
                                        onSuspendShop(currentShop, adminNotes.takeIf { it.isNotBlank() })
                                        selectedShop = null
                                    },
                                    modifier = Modifier.weight(1f)
                                ) { Text("Suspend") }
                                OutlinedButton(
                                    onClick = {
                                        onExpireShop(currentShop)
                                        selectedShop = null
                                    },
                                    modifier = Modifier.weight(1f)
                                ) { Text("Mark Expired") }
                            } else {
                                Button(
                                    onClick = {
                                        onReactivateShop(currentShop, adminNotes.takeIf { it.isNotBlank() })
                                        selectedShop = null
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(containerColor = AdminBlack, contentColor = AdminWhite)
                                ) { Text("Activate / Renew Shop") }
                            }
                        }
                    }

                    HorizontalDivider(color = AdminBorder)
                    Text("Admin-Assisted Password Reset", style = MaterialTheme.typography.titleSmall, color = AdminInk)
                    OutlinedTextField(
                        value = newOwnerPassword,
                        onValueChange = { newOwnerPassword = it },
                        label = { Text("New Password (min 6 chars)") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedButton(
                        onClick = {
                            if (newOwnerPassword.length < 6) {
                                Toast.makeText(context, "Password must be at least 6 characters.", Toast.LENGTH_SHORT).show()
                            } else {
                                onResetShopPassword(currentShop.id, newOwnerPassword)
                                newOwnerPassword = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.LockReset, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Reset Shop Owner Password")
                    }

                    TextButton(onClick = { selectedShop = null }, modifier = Modifier.align(Alignment.End)) {
                        Text("Close")
                    }
                }
            }
        }
    }

    if (showAdminSettingsDialog) {
        var feeText by remember(settings) { mutableStateOf(settings.subscriptionFeeBdt.toString()) }
        var contactPhoneText by remember(settings) { mutableStateOf(settings.contactPhone) }
        var durationText by remember(settings) { mutableStateOf(settings.durationDays.toString()) }

        var adminName by remember(adminProfile) { mutableStateOf(adminProfile?.name.orEmpty()) }
        var adminEmail by remember(adminProfile) { mutableStateOf(adminProfile?.email.orEmpty()) }
        var newAdminPass by remember { mutableStateOf("") }

        Dialog(onDismissRequest = { showAdminSettingsDialog = false }) {
            Surface(shape = RoundedCornerShape(22.dp), color = AdminWhite, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Admin & Subscription Settings", style = MaterialTheme.typography.titleLarge, color = AdminInk)
                    OutlinedTextField(
                        value = feeText,
                        onValueChange = { feeText = it },
                        label = { Text("Annual Subscription Fee (BDT)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = contactPhoneText,
                        onValueChange = { contactPhoneText = it },
                        label = { Text("Payment Contact Phone") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = durationText,
                        onValueChange = { durationText = it },
                        label = { Text("Duration (Days)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            val fee = feeText.toDoubleOrNull() ?: 1000.0
                            val days = durationText.toIntOrNull() ?: 365
                            onUpdateSubscriptionSettings(fee, contactPhoneText.trim(), days)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = AdminBlack, contentColor = AdminWhite)
                    ) { Text("Save Subscription Settings") }

                    HorizontalDivider(color = AdminBorder)
                    Text("Admin Profile & Password", style = MaterialTheme.typography.titleSmall, color = AdminInk)
                    OutlinedTextField(value = adminName, onValueChange = { adminName = it }, label = { Text("Admin Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = adminEmail, onValueChange = { adminEmail = it }, label = { Text("Admin Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(
                        value = newAdminPass,
                        onValueChange = { newAdminPass = it },
                        label = { Text("New Admin Password (optional)") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedButton(
                        onClick = {
                            onUpdateAdminProfile(adminName, adminEmail, newAdminPass.takeIf { it.isNotBlank() })
                            newAdminPass = ""
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Update Admin Profile") }

                    HorizontalDivider(color = AdminBorder)
                    Text("Recent Subscription History (${subscriptions.size})", style = MaterialTheme.typography.titleSmall, color = AdminInk)
                    subscriptions.take(6).forEach { sub ->
                        Text(
                            "${sub.shopName} • ${FormatUtils.bdt(sub.feeBdt)} • ${FormatUtils.dateShort(sub.startDateMs)} → ${FormatUtils.dateShort(sub.expiryDateMs)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = AdminMutedInk
                        )
                    }

                    TextButton(onClick = { showAdminSettingsDialog = false }, modifier = Modifier.align(Alignment.End)) {
                        Text("Close")
                    }
                }
            }
        }
    }
}
