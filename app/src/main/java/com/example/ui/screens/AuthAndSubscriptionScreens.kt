package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AdminMeta
import com.example.data.model.Shop
import com.example.data.model.SubscriptionSettings
import com.example.ui.components.FormatUtils
import com.example.ui.components.StatusPill
import com.example.ui.theme.AdminBackground
import com.example.ui.theme.AdminBlack
import com.example.ui.theme.AdminBorder
import com.example.ui.theme.AdminMutedInk
import com.example.ui.theme.AdminWhite
import com.example.ui.theme.FruitBackground
import com.example.ui.theme.FruitBorder
import com.example.ui.theme.FruitInk
import com.example.ui.theme.FruitMutedInk
import com.example.ui.theme.FruitRed
import com.example.ui.theme.FruitRedSoft
import com.example.ui.theme.FruitWhite
import com.example.ui.theme.FruitYellow
import com.example.ui.theme.FruitYellowSoft
import com.example.ui.viewmodel.AuthScreenRoute

data class AuthFormDraft(
    val loginOwner: String = "",
    val loginPhone: String = "",
    val loginPassword: String = "",
    val regOwner: String = "",
    val regPhone: String = "",
    val regShop: String = "",
    val regPass: String = "",
    val regConfirm: String = "",
    val adminEmail: String = "",
    val adminPassword: String = "",
    val adminConfirm: String = ""
)

@Composable
fun ShopAuthScreen(
    authRoute: AuthScreenRoute,
    ownerShops: List<Shop>,
    isLoading: Boolean,
    errorMessage: String?,
    successMessage: String?,
    formDraft: AuthFormDraft,
    onUpdateDraft: (AuthFormDraft) -> Unit,
    onSelectRoute: (AuthScreenRoute) -> Unit,
    onLogin: (ownerName: String, phone: String, password: String) -> Unit,
    onRegister: (ownerName: String, phone: String, shopName: String, password: String, confirm: String) -> Unit
) {
    var showLoginPassword by remember { mutableStateOf(false) }
    var showRegPassword by remember { mutableStateOf(false) }
    var showRegConfirmPassword by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FruitBackground)
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Yellow Hero Header with prominent top-right Admin Panel corner button
        Surface(
            color = FruitYellow,
            shape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)
        ) {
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
                        Text("Smart Fruit Shop", style = MaterialTheme.typography.headlineMedium, color = FruitInk)
                        Text(
                            text = "Fruit Inventory, POS & Accounting",
                            style = MaterialTheme.typography.bodySmall,
                            color = FruitInk.copy(alpha = 0.78f)
                        )
                    }
                    Surface(
                        color = FruitInk,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelectRoute(AuthScreenRoute.ADMIN_AUTH) }
                            .testTag("admin_panel_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Default.AdminPanelSettings,
                                contentDescription = "Open Admin Panel",
                                tint = FruitWhite,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Image(
                    painter = painterResource(id = R.drawable.img_signin_fruit_banner_1796932060491),
                    contentDescription = "Smart Fruit Shop fresh produce display",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(132.dp)
                        .clip(RoundedCornerShape(18.dp)),
                    contentScale = ContentScale.Crop
                )
            }
        }

        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            val selectedTab = if (authRoute == AuthScreenRoute.REGISTER) 1 else 0
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = FruitWhite,
                contentColor = FruitInk,
                modifier = Modifier.clip(RoundedCornerShape(14.dp))
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { onSelectRoute(AuthScreenRoute.LOGIN) },
                    modifier = Modifier.testTag("auth_tab_login"),
                    text = { Text("Sign In (Login)", fontWeight = FontWeight.SemiBold) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { onSelectRoute(AuthScreenRoute.REGISTER) },
                    modifier = Modifier.testTag("auth_tab_register"),
                    text = { Text("Sign Up (Register)", fontWeight = FontWeight.SemiBold) }
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (errorMessage != null) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = FruitRedSoft),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(errorMessage, color = FruitRed, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp))
                }
                Spacer(modifier = Modifier.height(10.dp))
            }
            if (successMessage != null) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = FruitYellowSoft),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(successMessage, color = FruitInk, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp))
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = FruitWhite),
                border = androidx.compose.foundation.BorderStroke(1.dp, FruitBorder),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    if (selectedTab == 0) {
                        Text("Sign in to your Shop", style = MaterialTheme.typography.titleLarge, color = FruitInk)
                        Spacer(modifier = Modifier.height(12.dp))

                        if (ownerShops.isNotEmpty()) {
                            Text("Registered shops in this account (tap to autofill name & phone):", style = MaterialTheme.typography.labelMedium, color = FruitMutedInk)
                            Spacer(modifier = Modifier.height(6.dp))
                            ownerShops.forEach { s ->
                                Surface(
                                    color = FruitYellowSoft,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 3.dp)
                                        .clickable {
                                            onUpdateDraft(
                                                formDraft.copy(
                                                    loginOwner = s.ownerName,
                                                    loginPhone = s.phone
                                                )
                                            )
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("${s.shopName} (${s.ownerName} • ${s.phone})", style = MaterialTheme.typography.bodySmall, color = FruitInk)
                                        StatusPill(status = s.subscriptionStatus)
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                        }

                        OutlinedTextField(
                            value = formDraft.loginOwner,
                            onValueChange = { onUpdateDraft(formDraft.copy(loginOwner = it)) },
                            label = { Text("Owner / Partner Name") },
                            leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("login_owner_input")
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = formDraft.loginPhone,
                            onValueChange = { onUpdateDraft(formDraft.copy(loginPhone = it)) },
                            label = { Text("Phone Number") },
                            leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("login_phone_input")
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = formDraft.loginPassword,
                            onValueChange = { onUpdateDraft(formDraft.copy(loginPassword = it)) },
                            label = { Text("Password") },
                            leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                            trailingIcon = {
                                IconButton(onClick = { showLoginPassword = !showLoginPassword }) {
                                    Icon(
                                        imageVector = if (showLoginPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = if (showLoginPassword) "Hide password" else "Show password"
                                    )
                                }
                            },
                            visualTransformation = if (showLoginPassword) VisualTransformation.None else PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("login_password_input")
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(
                            onClick = {
                                onLogin(formDraft.loginOwner, formDraft.loginPhone, formDraft.loginPassword)
                            },
                            enabled = !isLoading,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("login_submit_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = FruitYellow, contentColor = FruitInk),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = FruitInk, strokeWidth = 2.dp)
                            } else {
                                Text("Login to Shop", style = MaterialTheme.typography.titleMedium)
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        TextButton(
                            onClick = { onSelectRoute(AuthScreenRoute.REGISTER) },
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        ) {
                            Text("Don't have a shop account? Sign Up", color = FruitInk)
                        }
                        Text(
                            text = "Forgot password? Contact Platform Admin for a secure password reset.",
                            style = MaterialTheme.typography.bodySmall,
                            color = FruitMutedInk,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        Text("Create New Shop Account", style = MaterialTheme.typography.titleLarge, color = FruitInk)
                        Text(
                            "New accounts start with PENDING subscription status until approved by Admin.",
                            style = MaterialTheme.typography.bodySmall,
                            color = FruitMutedInk
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedTextField(
                            value = formDraft.regOwner,
                            onValueChange = { onUpdateDraft(formDraft.copy(regOwner = it)) },
                            label = { Text("Owner Name") },
                            leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("register_owner_input")
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = formDraft.regPhone,
                            onValueChange = { onUpdateDraft(formDraft.copy(regPhone = it)) },
                            label = { Text("Phone Number") },
                            leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("register_phone_input")
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = formDraft.regShop,
                            onValueChange = { onUpdateDraft(formDraft.copy(regShop = it)) },
                            label = { Text("Shop Name") },
                            leadingIcon = { Icon(Icons.Default.Store, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("register_shop_input")
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = formDraft.regPass,
                            onValueChange = { onUpdateDraft(formDraft.copy(regPass = it)) },
                            label = { Text("Password (min 6 chars)") },
                            leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                            trailingIcon = {
                                IconButton(onClick = { showRegPassword = !showRegPassword }) {
                                    Icon(
                                        imageVector = if (showRegPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = if (showRegPassword) "Hide password" else "Show password"
                                    )
                                }
                            },
                            visualTransformation = if (showRegPassword) VisualTransformation.None else PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("register_password_input")
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = formDraft.regConfirm,
                            onValueChange = { onUpdateDraft(formDraft.copy(regConfirm = it)) },
                            label = { Text("Confirm Password") },
                            leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                            trailingIcon = {
                                IconButton(onClick = { showRegConfirmPassword = !showRegConfirmPassword }) {
                                    Icon(
                                        imageVector = if (showRegConfirmPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = if (showRegConfirmPassword) "Hide password" else "Show password"
                                    )
                                }
                            },
                            visualTransformation = if (showRegConfirmPassword) VisualTransformation.None else PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("register_confirm_password_input")
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = {
                                onRegister(
                                    formDraft.regOwner,
                                    formDraft.regPhone,
                                    formDraft.regShop,
                                    formDraft.regPass,
                                    formDraft.regConfirm
                                )
                            },
                            enabled = !isLoading,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("register_submit_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = FruitYellow, contentColor = FruitInk),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = FruitInk, strokeWidth = 2.dp)
                            } else {
                                Text("Register Shop (Sign Up)", style = MaterialTheme.typography.titleMedium)
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        TextButton(
                            onClick = { onSelectRoute(AuthScreenRoute.LOGIN) },
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        ) {
                            Text("Already registered? Sign In", color = FruitInk)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminAuthScreen(
    adminMeta: AdminMeta?,
    isCloudSessionReady: Boolean,
    isLoading: Boolean,
    errorMessage: String?,
    formDraft: AuthFormDraft,
    onUpdateDraft: (AuthFormDraft) -> Unit,
    onSetupAdmin: (email: String, password: String, confirm: String) -> Unit,
    onLoginAdmin: (email: String, password: String) -> Unit,
    onBack: () -> Unit
) {
    var manualLoginToggle by remember { mutableStateOf(false) }
    var showPassword by remember { mutableStateOf(false) }
    var showConfirm by remember { mutableStateOf(false) }

    val serverBootstrapped = adminMeta?.bootstrapped == true
    val isFirstTimeSetup = if (serverBootstrapped) false else !manualLoginToggle

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AdminBackground)
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(color = AdminBlack) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = AdminWhite)
                }
                Spacer(modifier = Modifier.width(6.dp))
                Column {
                    Text("Admin Panel", style = MaterialTheme.typography.headlineSmall, color = AdminWhite)
                    Text(
                        if (isFirstTimeSetup) "First-Time Administrator Setup" else "Administrator Sign In",
                        style = MaterialTheme.typography.bodySmall,
                        color = AdminWhite.copy(alpha = 0.72f)
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .widthIn(max = 500.dp)
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            if (errorMessage != null) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = FruitRedSoft),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(errorMessage, color = FruitRed, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp))
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = AdminWhite),
                border = androidx.compose.foundation.BorderStroke(1.dp, AdminBorder),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = if (isFirstTimeSetup) "Create Admin Account" else "Admin Login",
                        style = MaterialTheme.typography.titleLarge,
                        color = AdminBlack
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (isFirstTimeSetup) {
                            "No admin password is set yet. Set your initial email & password once; future visits will require login."
                        } else {
                            "Enter your administrator email and password."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = AdminMutedInk
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    OutlinedTextField(
                        value = formDraft.adminEmail,
                        onValueChange = { onUpdateDraft(formDraft.copy(adminEmail = it)) },
                        label = { Text("Admin Email Address") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_email_input")
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = formDraft.adminPassword,
                        onValueChange = { onUpdateDraft(formDraft.copy(adminPassword = it)) },
                        label = { Text(if (isFirstTimeSetup) "Create Password (min 6 chars)" else "Password") },
                        trailingIcon = {
                            IconButton(onClick = { showPassword = !showPassword }) {
                                Icon(
                                    imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = if (showPassword) "Hide password" else "Show password"
                                )
                            }
                        },
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_password_input")
                    )
                    if (isFirstTimeSetup) {
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = formDraft.adminConfirm,
                            onValueChange = { onUpdateDraft(formDraft.copy(adminConfirm = it)) },
                            label = { Text("Confirm Password") },
                            trailingIcon = {
                                IconButton(onClick = { showConfirm = !showConfirm }) {
                                    Icon(
                                        imageVector = if (showConfirm) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = if (showConfirm) "Hide password" else "Show password"
                                    )
                                }
                            },
                            visualTransformation = if (showConfirm) VisualTransformation.None else PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_confirm_password_input")
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = {
                            if (isFirstTimeSetup) {
                                onSetupAdmin(formDraft.adminEmail, formDraft.adminPassword, formDraft.adminConfirm)
                            } else {
                                onLoginAdmin(formDraft.adminEmail, formDraft.adminPassword)
                            }
                        },
                        enabled = !isLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("admin_submit_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = AdminBlack, contentColor = AdminWhite),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = AdminWhite, strokeWidth = 2.dp)
                        } else {
                            Text(if (isFirstTimeSetup) "Create Admin Account" else "Login as Admin")
                        }
                    }

                    if (!serverBootstrapped && !isCloudSessionReady) {
                        Spacer(modifier = Modifier.height(8.dp))
                        TextButton(
                            onClick = { manualLoginToggle = !manualLoginToggle },
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        ) {
                            Text(
                                text = if (manualLoginToggle) {
                                    "First time here? Switch to Create Admin Account"
                                } else {
                                    "Already set up? Switch to Admin Login"
                                },
                                color = AdminBlack
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SubscriptionGateScreen(
    shop: Shop,
    settings: SubscriptionSettings,
    isLoading: Boolean,
    successMessage: String?,
    onRequestRenewal: () -> Unit,
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    val isExpired = shop.subscriptionStatus == "EXPIRED"
    val isRejected = shop.subscriptionStatus == "REJECTED"
    val isSuspended = shop.subscriptionStatus == "SUSPENDED"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FruitBackground)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Card(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = FruitWhite),
            border = androidx.compose.foundation.BorderStroke(1.dp, FruitBorder),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(FruitYellowSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Store, contentDescription = null, tint = FruitInk, modifier = Modifier.size(32.dp))
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(shop.shopName, style = MaterialTheme.typography.headlineSmall, color = FruitInk)
                Text("Owner: ${shop.ownerName} • ${shop.phone}", style = MaterialTheme.typography.bodySmall, color = FruitMutedInk)
                Spacer(modifier = Modifier.height(10.dp))
                StatusPill(status = shop.subscriptionStatus)
                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = when {
                        isExpired -> "Your annual subscription has expired. Renew your plan to restore full access. All your shop products, sales, invoices, and customer records are safely preserved."
                        isRejected -> "Your subscription request was rejected. ${shop.adminNotes ?: "Please contact the administrator for details."}"
                        isSuspended -> "Your shop account is currently suspended. ${shop.adminNotes ?: "Please contact the administrator."}"
                        else -> "Your shop account is pending admin approval. Please pay the annual subscription fee and contact the number below to activate your account."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = FruitInk,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(16.dp))
                Surface(
                    color = FruitYellowSoft,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            "Annual Subscription Fee: ${FormatUtils.bdt(settings.subscriptionFeeBdt)} / ${settings.durationDays} days",
                            style = MaterialTheme.typography.titleMedium,
                            color = FruitInk
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("Payment Contact Number:", style = MaterialTheme.typography.bodySmall, color = FruitMutedInk)
                                Text(
                                    settings.contactPhone,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = FruitInk,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            IconButton(
                                onClick = { FormatUtils.openPhoneDialer(context, settings.contactPhone) },
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(FruitYellow)
                            ) {
                                Icon(Icons.Default.Call, contentDescription = "Call payment contact", tint = FruitInk)
                            }
                        }
                    }
                }

                if (successMessage != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(successMessage, style = MaterialTheme.typography.bodySmall, color = FruitInk)
                }

                Spacer(modifier = Modifier.height(18.dp))
                if (isExpired || isRejected) {
                    Button(
                        onClick = onRequestRenewal,
                        enabled = !isLoading,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = FruitYellow, contentColor = FruitInk)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Submit Renewal Request")
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                OutlinedButton(
                    onClick = onLogout,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Back to Login")
                }
            }
        }
    }
}

@Composable
fun BrandedSplashScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(FruitYellow)
            .testTag("branded_splash_screen")
    ) {
        Image(
            painter = painterResource(id = R.drawable.splash_hero_yellow),
            contentDescription = "Smart Fruit Shop Splash",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color.Transparent,
                            0.58f to Color.Transparent,
                            0.80f to FruitInk.copy(alpha = 0.68f),
                            1.0f to FruitInk.copy(alpha = 0.92f)
                        )
                    )
                )
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Smart Fruit Shop",
                style = MaterialTheme.typography.headlineLarge,
                color = FruitYellow,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "POS • Inventory • Offline Ready & Cloud Sync",
                style = MaterialTheme.typography.bodyMedium,
                color = FruitWhite,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(16.dp))
            LinearProgressIndicator(
                modifier = Modifier
                    .widthIn(max = 220.dp)
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50)),
                color = FruitYellow,
                trackColor = FruitWhite.copy(alpha = 0.25f)
            )
        }
    }
}
